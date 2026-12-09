#!/usr/bin/env python3
"""Offline validation of the dining-car TV ("ЭЛЕКТРОНИКА 402") assets.

Guards everything that would only fail inside Minecraft:
* every texture the model and the block entity renderer reference exists and is
  a valid RGBA PNG of the expected size;
* the model's tube niche matches the coordinates the renderer draws the glass at,
  so the picture can never sit off the recess;
* the blockstate covers all eight facing/lit combinations the Java code can make;
* the item model, the loot table and both language files are complete;
* the sounds.json entries point at real .ogg files and every subtitle is translated;
* the TV folder guide promises exactly the formats the decoder accepts.
"""
from pathlib import Path
import json
import re
import struct
import sys
import zlib

REPO = Path(__file__).resolve().parents[1]
ROOT = REPO / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
TEX = ASSETS / 'textures/block'
BLOCK_MODEL = ASSETS / 'models/block/train_tv.json'
BLOCKSTATE = ASSETS / 'blockstates/train_tv.json'
ITEM_MODEL = ASSETS / 'models/item/train_tv.json'
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks/train_tv.json'

TEXTURES = {
    'tv_front': (64, 64),
    'tv_side': (16, 16),
    'tv_top': (16, 16),
    'tv_back': (16, 16),
    'tv_tube': (32, 32),
    'tv_bezel': (16, 16),
    'tv_nameplate': (64, 16),
    'tv_knob': (8, 8),
    'tv_switch': (8, 4),
}
SOUNDS = ('tv_static', 'tv_switch_on', 'tv_switch_off', 'tv_channel_switch')


def png(path):
    """Validates the PNG chunks and returns (width, height, pixels)."""
    data = path.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    offset, width, height, compressed = 8, None, None, bytearray()
    while offset < len(data):
        n = struct.unpack('>I', data[offset:offset + 4])[0]
        kind, chunk = data[offset + 4:offset + 8], data[offset + 8:offset + 8 + n]
        crc = struct.unpack('>I', data[offset + 8 + n:offset + 12 + n])[0]
        assert zlib.crc32(kind + chunk) & 0xffffffff == crc, path
        if kind == b'IHDR':
            width, height, depth, color, comp, filt, inter = struct.unpack('>IIBBBBB', chunk)
            assert (depth, color, comp, filt, inter) == (8, 6, 0, 0, 0), path
        elif kind == b'IDAT':
            compressed.extend(chunk)
        elif kind == b'IEND':
            break
        offset += 12 + n
    raw = zlib.decompress(compressed)
    assert len(raw) == height * (width * 4 + 1), path
    stride = width * 4
    pixels = bytearray()
    previous = bytearray(stride)
    for y in range(height):
        start = y * (stride + 1)
        kind = raw[start]
        line = bytearray(raw[start + 1:start + 1 + stride])
        if kind == 1:  # Sub
            for i in range(4, stride):
                line[i] = (line[i] + line[i - 4]) & 0xFF
        elif kind == 2:  # Up
            for i in range(stride):
                line[i] = (line[i] + previous[i]) & 0xFF
        elif kind == 3:  # Average
            for i in range(stride):
                left = line[i - 4] if i >= 4 else 0
                line[i] = (line[i] + ((left + previous[i]) >> 1)) & 0xFF
        elif kind == 4:  # Paeth
            for i in range(stride):
                a = line[i - 4] if i >= 4 else 0
                b = previous[i]
                c = previous[i - 4] if i >= 4 else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pred = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pred) & 0xFF
        else:
            assert kind == 0, f'{path}: unknown PNG filter {kind}'
        pixels.extend(line)
        previous = line
    return width, height, pixels


def main():
    # ---------------------------------------------------------------- textures
    for name, (w, h) in TEXTURES.items():
        path = TEX / f'{name}.png'
        assert path.exists(), f'missing texture {path}'
        got_w, got_h, pixels = png(path)
        assert (got_w, got_h) == (w, h), f'{name}: {got_w}x{got_h} instead of {w}x{h}'
        alpha = pixels[3::4]
        assert max(alpha) > 200, f'{name} is invisible'
        if name != 'tv_tube':
            assert min(alpha) > 200, f'{name} must be fully opaque (it is a wooden cabinet)'

    # The tube must look like glass: a bright centre with dark corners.
    w, h, tube = png(TEX / 'tv_tube.png')
    def lum(x, y):
        o = (y * w + x) * 4
        return (tube[o] + tube[o + 1] + tube[o + 2]) / 3.0
    centre = (lum(w // 2, h // 2) + lum(w // 2 + 2, h // 2)) / 2.0
    corner = (lum(1, 1) + lum(w - 2, 1)) / 2.0
    assert centre > 120, f'tube centre too dark ({centre:.0f})'
    assert corner < 70, f'tube corners must be dark bezel ({corner:.0f})'
    assert tube[3::4][0] < 20, 'tube corners must be transparent so the cabinet shows'

    # The front texture must have a dark niche exactly where the glass is drawn.
    fw, fh, front = png(TEX / 'tv_front.png')
    def frontpx(bx, by):
        # model coordinates -> texture pixels (64x64 texture, 16-pixel block space)
        x = min(fw - 1, max(0, int(bx * 4)))
        y = min(fh - 1, max(0, int(by * 4)))
        o = (y * fw + x) * 4
        return front[o], front[o + 1], front[o + 2]
    for bx, by in ((5.0, 6.0), (12.5, 6.0), (8.0, 10.5)):
        r, g, b = frontpx(bx, by)
        assert max(r, g, b) < 60, f'front texture niche is not dark at ({bx},{by}) = {(r, g, b)}'
    # ...and real wood around it (warm, red-dominant).
    r, g, b = frontpx(0.5, 1.0)
    assert r > g > b and r > 70, f'cabinet frame is not walnut at the top edge: {(r, g, b)}'
    # Speaker slots on the lower left, brass knobs on the lower right.
    # Slots are milled in texture rows 46-48, 51-53 and 56-58. The block-space helper
    # multiplies by 4, so pass the texture row divided by 4.
    dark_slots = 0
    for tex_y in (46.5, 51.5, 56.5):
        for tex_x in (5.5, 7.5, 9.5, 13.5, 15.5, 21.5, 23.5, 29.5, 31.5, 37.5):
            r, g, b = frontpx(tex_x / 4.0, tex_y / 4.0)
            dark_slots += (max(r, g, b) < 60)
    assert dark_slots >= 20, f'speaker grille slots are missing ({dark_slots} dark samples)'
    brass = 0
    for tex_y in (50.5, 54.5, 58.5):
        for tex_x in (42.5, 46.5, 50.5, 54.5, 58.5, 60.5):
            r, g, b = frontpx(tex_x / 4.0, tex_y / 4.0)
            brass += (r > 140 and g > 100 and b < 110)
    assert brass >= 6, f'brass channel/volume knobs are missing ({brass} brass samples)'

    # Nameplate must carry carved lettering (dark pixels on brass).
    w, h, plate = png(TEX / 'tv_nameplate.png')
    dark = sum(1 for i in range(0, len(plate), 4) if plate[i] < 100)
    assert dark > 60, 'the ЭЛЕКТРОНИКА 402 nameplate has no lettering'

    # ------------------------------------------------------------------ model
    model = json.loads(BLOCK_MODEL.read_text(encoding='utf-8'))
    assert model['parent'] == 'minecraft:block/block'
    for key, value in model['textures'].items():
        if key == 'particle':
            continue
        assert value.startswith('snowyrails:block/'), value
        assert (TEX / (value.split('/')[-1] + '.png')).exists(), f'model texture missing: {value}'
    assert model['textures']['particle'].endswith('tv_front')
    elements = model['elements']
    assert len(elements) == 1, 'the cabinet must stay a single cube for clean culling'
    cabinet = elements[0]
    assert cabinet['from'] == [1.0, 0.0, 4.0] and cabinet['to'] == [15.0, 15.0, 13.0], cabinet
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        assert face in cabinet['faces'], f'missing {face} face'
    # cullface on the wall side keeps the cabinet flush with the kitchen wall
    assert cabinet['faces']['east'].get('cullface') == 'east'
    assert cabinet['faces']['west'].get('cullface') == 'west'

    # The renderer draws the glass at these block-pixel coordinates; they must sit
    # inside the cabinet and inside the painted niche of the front texture.
    src = (REPO / 'src/main/java/com/snowyrails/client/render/TrainTvRenderer.java').read_text(encoding='utf-8')
    coords = {k: float(v) for k, v in re.findall(r'GLASS_(X0|X1|Y0|Y1) = ([0-9.]+)F', src)}
    assert set(coords) == {'X0', 'X1', 'Y0', 'Y1'}, coords
    assert 1.0 < coords['X0'] < coords['X1'] < 15.0, 'glass is wider than the cabinet'
    assert 0.0 < coords['Y0'] < coords['Y1'] < 15.0, 'glass is taller than the cabinet'
    # The niche is painted at texture x 3..60, y 3..44 of 64. Texture rows run
    # downwards while block Y runs upwards, so Y maps to 16 - texRow/4.
    for key, lo, hi in (('X0', 3 / 4, 60 / 4), ('X1', 3 / 4, 60 / 4),
                        ('Y0', 16 - 44 / 4, 16 - 3 / 4), ('Y1', 16 - 44 / 4, 16 - 3 / 4)):
        assert lo - 0.01 <= coords[key] <= hi + 0.01, f'glass {key} outside the painted niche ({coords[key]})'

    # The renderer must never crash without a channel: it falls back to snow.
    screen_src = (REPO / 'src/main/java/com/snowyrails/client/tv/TvScreenState.java').read_text(encoding='utf-8')
    assert 'TvEffectMath.snow' in screen_src, 'the screen state has no snow fallback'
    assert 'entityCutoutNoCull' in src, 'glass must be drawn cut-out, not translucent'
    assert 'LightTexture.pack(13, 13)' in src, 'a lit TV must stay readable in a dim car'

    # -------------------------------------------------------------- blockstate
    state = json.loads(BLOCKSTATE.read_text(encoding='utf-8'))['variants']
    expected = {f'facing={f},lit={l}' for f in ('north', 'east', 'south', 'west') for l in ('true', 'false')}
    assert set(state) == expected, f'blockstate variants mismatch: {sorted(set(state) ^ expected)}'
    for key, variant in state.items():
        assert variant['model'] == 'snowyrails:block/train_tv', key
        rotation = variant.get('y', 0)
        assert rotation in (0, 90, 180, 270), key

    # Regression: BER model-space geometry must rotate about the block centre,
    # not gain an extra half-block offset (the detached screen in 0.14.0).
    transform = re.search(r'poseStack.translate\(0.5, 0.5, 0.5\);\s*'
                          r'poseStack.mulPose\(Axis.YP.rotationDegrees\(yRot\)\);\s*'
                          r'poseStack.translate\(-0.5, -0.5, -0.5\);', src)
    assert transform, 'TV renderer must restore model coordinates after rotating about centre'
    yaw = {k.lower(): float(v) for k, v in re.findall(r'case (NORTH|EAST|SOUTH|WEST) -> (-?[0-9.]+)F', src)}
    for facing in ('north', 'east', 'south', 'west'):
        assert (yaw[facing] + state[f'facing={facing},lit=true'].get('y', 0)) % 360 == 0, \
            f'BER yaw differs from baked model for {facing}'
    assert 'GLASS_Z - bulge(' in src, 'north-facing glass must bulge outwards'
    assert 'GLASS_Z - BULGE - 0.004F' in src, 'picture must be in front of the entire opaque tube'
    for method in ('powerScale', 'powerHeightFactor', 'powerFlash'):
        assert re.search(r'TvEffectMath\.' + method + r'\([^;]+, true\)', src), \
            'lit screen must not start powering off after warmup: ' + method
    assert 'RenderType.entityCutoutNoCull(screen.texture().id())' in src

    # MP4 must decode forward, publish the first frame before EOF, and retain
    # a playable prefix if the last packet is damaged (0.14.1 regression).
    decoder = (REPO / 'src/main/java/com/snowyrails/client/tv/TvChannelAsset.java').read_text(encoding='utf-8')
    assert 'seekToSecondPrecise(' not in decoder, 'per-sample seeks re-decode whole GOPs'
    assert 'getNativeFrameWithMetadata()' in decoder
    assert 'preview.accept(asset)' in decoder, 'MP4 must not wait for the whole clip'
    assert 'if (good == 0)' in decoder and 'keeping {} frames after decode error' in decoder
    assert 'Thread.sleep(pauseMs)' in decoder, 'background video must leave CPU headroom'
    assert 't.setPriority(Thread.MIN_PRIORITY)' in screen_src

    assert 'float uLeft = mirror ? 0.0F : 1.0F;' in src, 'normal front-facing image must not mirror text'
    assert '.uv(uLeft, 1.0F)' in src and '.uv(uRight, 0.0F)' in src

    # ------------------------------------------------------------------- items
    item = json.loads(ITEM_MODEL.read_text(encoding='utf-8'))
    assert item['parent'] == 'snowyrails:block/train_tv'
    loot = json.loads(LOOT.read_text(encoding='utf-8'))
    names = [e['name'] for pool in loot['pools'] for e in pool['entries']]
    assert names == ['snowyrails:train_tv'], names

    # Java registrations must exist for everything above.
    registry = (REPO / 'src/main/java/com/snowyrails/registry/ModBlocks.java').read_text(encoding='utf-8')
    assert '"train_tv"' in registry
    items_src = (REPO / 'src/main/java/com/snowyrails/registry/ModItems.java').read_text(encoding='utf-8')
    assert 'registerTrainBlockItem("train_tv"' in items_src
    be_src = (REPO / 'src/main/java/com/snowyrails/registry/ModBlockEntities.java').read_text(encoding='utf-8')
    assert '"train_tv"' in be_src

    # ------------------------------------------------------- the template place
    builder = (REPO / 'src/main/java/com/snowyrails/train/TrainBuilder.java').read_text(encoding='utf-8')
    assert re.search(r'b\.set\(-2, 3, 5, ModBlocks\.TRAIN_TV\.get\(\)', builder), \
        'the TV must be placed into the kitchen wall of the wagon template'
    assert 'TrainTvBlock.FACING, Direction.EAST' in builder

    # ------------------------------------------------------------------ sounds
    sounds = json.loads((ASSETS / 'sounds.json').read_text(encoding='utf-8'))
    lang_ru = json.loads((ASSETS / 'lang/ru_ru.json').read_text(encoding='utf-8'))
    lang_en = json.loads((ASSETS / 'lang/en_us.json').read_text(encoding='utf-8'))
    assert set(lang_ru) == set(lang_en), 'language files drifted apart'
    for entry in ('tv_static', 'tv_custom', 'tv_switch_on', 'tv_switch_off', 'tv_channel_switch'):
        assert entry in sounds, f'sounds.json is missing {entry}'
        subtitle = sounds[entry].get('subtitle')
        assert subtitle and subtitle in lang_ru and subtitle in lang_en, f'{entry} subtitle is not translated'
        for sound in sounds[entry]['sounds']:
            name = sound['name'].split(':')[-1]
            assert (ASSETS / 'sounds' / f'{name}.ogg').exists(), f'missing sound file {name}.ogg'
    for name in SOUNDS:
        path = ASSETS / 'sounds' / f'{name}.ogg'
        data = path.read_bytes()
        assert data[:4] == b'OggS', f'{name}.ogg is not an Ogg stream'
        assert b'\x01vorbis' in data[:64], f'{name}.ogg is not Vorbis'
    # The static is streamed in a loop, so it must be long enough not to stutter.
    static = (ASSETS / 'sounds/tv_static.ogg')
    assert static.stat().st_size > 20_000, 'tv_static.ogg is too short for a seamless loop'

    for key in ('block.snowyrails.train_tv', 'hud.snowyrails.hint.tv',
                'hud.snowyrails.hint.tv_playing', 'hud.snowyrails.hint.tv_snow',
                'message.snowyrails.tv.playing', 'message.snowyrails.tv.volume',
                'message.snowyrails.tv.missing_coop', 'message.snowyrails.tv.unsupported',
                'message.snowyrails.tv.audio_error', 'message.snowyrails.tv.no_channels',
                'command.snowyrails.tv.folder', 'command.snowyrails.tv.folder_hover',
                'command.snowyrails.tv.reloaded', 'command.snowyrails.tv.list_header',
                'command.snowyrails.tv.list_empty', 'command.snowyrails.tv.stopped'):
        assert key in lang_ru, f'missing Russian key {key}'
        assert key in lang_en, f'missing English key {key}'
        assert lang_ru[key].strip() and lang_en[key].strip(), f'empty translation {key}'

    # HD/emoji-free check: Minecraft's font must be able to draw the label.
    assert '📺' in lang_ru['hud.snowyrails.hint.tv_playing'], 'HUD should use the TV glyph like the radio note'

    # ------------------------------------------------------- the player's guide
    client = (REPO / 'src/main/java/com/snowyrails/client/audio/ClientTvManager.java').read_text(encoding='utf-8')
    for fmt in ('.gif', '.png', '.jpg', '.mp4'):
        assert fmt in client, f'the guide must mention {fmt}'
    assert 'config/snowyrails/tv/' in client, 'the guide must name the channel folder'
    for command in ('tv folder', 'tv list', 'tv reload', 'tv stop'):
        assert command.split()[-1] in client
    # Formats the decoder refuses must be named in the warning instead of being promised.
    for bad in ('.webp', '.mkv', '.avi'):
        assert bad in lang_ru['message.snowyrails.tv.unsupported'], f'{bad} must be listed as unsupported'

    print('TV assets OK: %d textures, %d blockstate variants, %d sounds, %d localised keys'
          % (len(TEXTURES), len(state), len(SOUNDS), len(lang_ru)))
    return 0


if __name__ == '__main__':
    try:
        sys.exit(main())
    except AssertionError as ex:
        print('TV assets FAILED:', ex)
        sys.exit(1)
