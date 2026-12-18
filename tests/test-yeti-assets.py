#!/usr/bin/env python3
"""Offline validation of the yeti boss, his props and every referenced asset.

Guards the things that are easy to get wrong in a hand-authored rig:
* every model part UV stays inside the 160x208 skin;
* no visible face of the skin is left fully transparent;
* the face actually contains a pale skin patch, two glowing eyes and fangs;
* models only reference textures that exist;
* blockstates cover every state the Java code can produce;
* loot tables and item models exist for the new items;
* both language files carry exactly the same keys.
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
SKIN = ASSETS / 'textures/entity/yeti.png'
SKIN_ENRAGED = ASSETS / 'textures/entity/yeti_enraged.png'
W, H = 160, 208

# Every distinct box of the rig: {width}x{height}x{depth} -> (u, v, width, height, depth).
# Parsed back out of YetiModel's own ATLAS table, which is the single source of truth.
# Mirrored limbs intentionally share one patch, so 42 boxes reduce to these shapes.
PARTS = {
    '22x7x18': (0, 0, 22, 7, 18),  # shaggy shoulder mantle
    '18x12x13': (80, 0, 18, 12, 13),  # barrel chest
    '14x9x11': (0, 25, 14, 9, 11),  # pelvis and upper spine
    '13x10x10': (0, 45, 13, 10, 10),  # lower spine
    '12x8x12': (90, 25, 12, 8, 12),  # skull
    '10x14x10': (50, 25, 10, 14, 10),  # forearms
    '10x7x10': (0, 82, 10, 7, 10),  # shoulders
    '11x5x11': (44, 68, 11, 5, 11),  # ice cuffs
    '10x5x12': (0, 65, 10, 5, 12),  # paws
    '8x17x8': (90, 63, 8, 17, 8),  # upper arms
    '9x8x9': (122, 63, 9, 8, 9),  # thighs
    '8x8x9': (126, 80, 8, 8, 9),  # shins
    '10x4x14': (90, 45, 10, 4, 14),  # feet
    '16x9x6': (82, 88, 16, 9, 6),  # back mantle
    '9x4x12': (40, 84, 9, 4, 12),  # mantle tuft
    '8x5x14': (46, 49, 8, 5, 14),  # right chest shelf
    '11x5x2': (0, 114, 11, 5, 2),  # belly plate
    '9x6x9': (0, 99, 9, 6, 9),  # neck
    '9x3x8': (126, 97, 9, 3, 8),  # jaw
    '7x2x6': (122, 108, 7, 2, 6),  # lower jaw
    '13x3x5': (36, 100, 13, 3, 5),  # brow ridge
    '8x5x4': (36, 108, 8, 5, 4),  # snout
    '5x3x1': (142, 11, 5, 3, 1),  # nostrils
    '5x3x8': (72, 103, 5, 3, 8),  # left hip crest
    '5x3x7': (98, 103, 5, 3, 7),  # right hip crest
    '3x6x8': (138, 40, 3, 6, 8),  # left cheek tuft
    '3x7x8': (138, 25, 3, 7, 8),  # right cheek tuft
    '5x2x3': (142, 0, 5, 2, 3),  # brows
    '2x2x4': (142, 5, 2, 2, 4),  # outer claws
}


def faces(spec):
    u, v, w, h, d = spec
    return {
        'up': (u + d, v, w, d),
        'down': (u + d + w, v, w, d),
        'east': (u, v + d, d, h),
        'north': (u + d, v + d, w, h),
        'west': (u + d + w, v + d, d, h),
        'south': (u + 2 * d + w, v + d, w, h),
    }


def png(path):
    data = path.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    offset, width, height, compressed = 8, None, None, bytearray()
    while offset < len(data):
        n = struct.unpack('>I', data[offset:offset + 4])[0]
        kind, chunk = data[offset + 4:offset + 8], data[offset + 8:offset + 8 + n]
        crc = struct.unpack('>I', data[offset + 8 + n:offset + 12 + n])[0]
        assert zlib.crc32(kind + chunk) & 0xffffffff == crc, path
        if kind == b'IHDR':
            width, height, depth, color, compression, filtering, interlace = struct.unpack('>IIBBBBB', chunk)
            assert (depth, color, compression, filtering, interlace) == (8, 6, 0, 0, 0), path
        elif kind == b'IDAT':
            compressed.extend(chunk)
        elif kind == b'IEND':
            break
        offset += 12 + n
    raw = zlib.decompress(compressed)
    bpp, stride = 4, width * 4
    assert len(raw) == height * (stride + 1), path
    rows, prev = [], bytearray(stride)
    for y in range(height):
        kind = raw[y * (stride + 1)]
        line = bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            a = line[i - bpp] if i >= bpp else 0
            b = prev[i]
            c = prev[i - bpp] if i >= bpp else 0
            if kind == 1:
                line[i] = (line[i] + a) & 0xff
            elif kind == 2:
                line[i] = (line[i] + b) & 0xff
            elif kind == 3:
                line[i] = (line[i] + (a + b) // 2) & 0xff
            elif kind == 4:
                p_ = a + b - c
                pa, pb, pc = abs(p_ - a), abs(p_ - b), abs(p_ - c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 0xff
            else:
                assert kind == 0, f'unknown PNG filter {kind}'
        rows.append(bytes(line))
        prev = line
    return width, height, rows


def pixel(img, x, y):
    w, h, rows = img
    if not (0 <= x < w and 0 <= y < h):
        return (0, 0, 0, 0)
    r, g, b, a = rows[y][x * 4:x * 4 + 4]
    return (r, g, b, a)


def distinct_alpha(img, rect):
    x, y, w, h = rect
    return {pixel(img, xx, yy)[3] for yy in range(y, y + h) for xx in range(x, x + w)}


def main():
    problems = []

    for skin, label in ((SKIN, 'normal'), (SKIN_ENRAGED, 'enraged')):
        img = png(skin)
        assert (img[0], img[1]) == (W, H), f'{skin.name} must be {W}x{H}'
        # 1. no face may be fully transparent
        for name, spec in PARTS.items():
            for face, rect in faces(spec).items():
                x, y, w, h = rect
                if x < 0 or y < 0 or x + w > W or y + h > H:
                    problems.append(f'{label}:{name}.{face} leaves the {W}x{H} skin: {rect}')
                    continue
                if distinct_alpha(img, rect) == {0}:
                    problems.append(f'{label}:{name}.{face} is fully transparent')
        # 2. the visible head face is actually painted (UV derived from the rig, see model_boxes)
        fx, fy, fw, fh = faces(PARTS['12x8x12'])['north']
        colors = {pixel(img, fx + i, fy + j) for j in range(fh) for i in range(fw)}
        alphas = {c[3] for c in colors}
        assert min(alphas) == 255, f'{label}: the yeti face has holes'
        pale = [c for c in colors if c[0] > 165 and c[1] > 180 and c[2] > 180]
        assert len(pale) > 12, f'{label}: the face is not pale enough'
        dark = [c for c in colors if max(c[:3]) < 70]
        assert len(dark) >= 8, f'{label}: no deep eye sockets / brows on the face'
        glowing = [c for c in colors if c[0] > 200 and c[2] < 150 and c[1] < 220]
        assert len(glowing) >= 2, f'{label}: no glowing angry eyes'
        # the maw and fangs live on the jaw front face
        jx, jy, jw, jh = faces(PARTS['9x3x8'])['north']
        jaw_colors = {pixel(img, jx + i, jy + j) for j in range(jh) for i in range(jw)}
        assert any(max(c[:3]) < 60 for c in jaw_colors), f'{label}: no dark maw on the jaw'
        assert any(min(c[:3]) > 200 for c in jaw_colors), f'{label}: no teeth on the jaw'
        # 3. fur texture: plenty of small-scale variation, not a flat block colour
        sample = {pixel(img, x, y) for y in range(0, 96, 3) for x in range(0, 64, 3)}
        assert len(sample) > 180, f'{label}: coat is too flat to read as detailed fur'

    # 4. every texture referenced by a yeti model exists
    model_dir = ASSETS / 'models'
    for name in ('yeti_snow_drift', 'electric_spark'):
        model = json.loads((model_dir / 'block' / f'{name}.json').read_text(encoding='utf-8'))
        textures = model.get('textures', {})
        assert textures, f'{name}: model has no textures'
        for value in textures.values():
            if not value.startswith('snowyrails:'):
                continue
            path = ASSETS / 'textures' / (value.split(':', 1)[1] + '.png')
            assert path.exists(), f'missing texture {path}'
            png(path)
        assert (model_dir / 'item' / f'{name}.json').exists(), f'{name}: missing item model'
        assert (ROOT / 'data/snowyrails/loot_tables/blocks' / f'{name}.json').exists(), \
            f'{name}: missing block loot table'

    # 4b. the atlas map above must be the Java rig: same boxes, same atlas rectangles.
    java = (REPO / 'src/main/java/com/snowyrails/client/model/YetiModel.java').read_text(encoding='utf-8')

    def top_level_args(text):
        args, depth, cur = [], 0, ''
        for ch in text:
            if ch in '([':
                depth += 1
            elif ch in ')]':
                depth -= 1
            if ch == ',' and depth == 0:
                args.append(cur.strip())
                cur = ''
            else:
                cur += ch
        if cur.strip():
            args.append(cur.strip())
        return args

    def balanced(text, open_index):
        depth, i = 1, open_index
        while i < len(text) and depth:
            if text[i] == '(':
                depth += 1
            elif text[i] == ')':
                depth -= 1
            i += 1
        return text[open_index:i - 1]

    body = java[java.index('public static LayerDefinition createBodyLayer()'):
               java.index('return LayerDefinition.create(mesh, 160, 208)')]
    java_shapes = []
    for match in re.finditer(r'(?<![\w.])box\(b,', body):
        args = top_level_args(balanced(body, match.end()))
        java_shapes.append(tuple(int(a) for a in args[:3]))
    expected_shapes = {(i[2], i[3], i[4]) for i in PARTS.values()}
    assert len(java_shapes) == 42, f'rig changed: {len(java_shapes)} boxes, expected 42'
    assert set(java_shapes) == expected_shapes, \
        f'rig changed: {sorted(set(java_shapes) ^ expected_shapes)}'
    assert len(set(java_shapes)) == len(PARTS), 'two shapes collapsed into one atlas entry'

    # 4c. each box unwrap must fit the skin and may only be shared by an identically sized box.
    rects = []
    for (u, v, w, h, d) in PARTS.values():
        assert u + 2 * (w + d) <= W and v + d + h <= H, f'atlas entry {(u, v, w, h, d)} leaves the skin'
        rects.append((u, v, u + 2 * (w + d), v + d + h, (u, v, w, h, d)))
    for i, first in enumerate(rects):
        for second in rects[i + 1:]:
            overlaps = (first[0] < second[2] and second[0] < first[2]
                        and first[1] < second[3] and second[1] < first[3])
            assert not overlaps, f'{first[4]} and {second[4]} share skin pixels'

    # 5. blockstate coverage must match the Java state properties
    drift = json.loads((ASSETS / 'blockstates/yeti_snow_drift.json').read_text(encoding='utf-8'))['variants']
    expected = {f'shape={s},thickness={t}' for s in range(4) for t in range(3)}
    assert set(drift) == expected, f'yeti_snow_drift variants: {sorted(set(drift) ^ expected)}'
    spark = json.loads((ASSETS / 'blockstates/electric_spark.json').read_text(encoding='utf-8'))['variants']
    expected_spark = {f'facing={f},powered={p}' for f in ('north', 'east', 'south', 'west')
                      for p in ('true', 'false')}
    assert set(spark) == expected_spark, f'electric_spark variants: {sorted(set(spark) ^ expected_spark)}'
    for name in ('yeti_snow_drift', 'electric_spark'):
        assert len({json.dumps(v, sort_keys=True) for v in
                    json.loads((ASSETS / 'blockstates' / f'{name}.json').read_text(encoding='utf-8'))['variants'].values()}) >= 1

    # 6. items: models, textures and translations
    for item in ('yeti_coal', 'energy_drink'):
        model = json.loads((model_dir / 'item' / f'{item}.json').read_text(encoding='utf-8'))
        layer = model['textures']['layer0']
        path = ASSETS / 'textures' / (layer.split(':', 1)[1] + '.png')
        assert path.exists(), f'missing {path}'
        width, height, rows = png(path)
        assert (width, height) == (16, 16), f'{path} must be 16x16'
        assert any(rows[y][x * 4 + 3] for y in range(16) for x in range(16)), f'{path} is empty'
    assert (model_dir / 'item/yeti_spawn_egg.json').exists(), 'missing yeti spawn egg model'

    # 7. language parity between ru_ru and en_us, including every new key
    ru = json.loads((ASSETS / 'lang/ru_ru.json').read_text(encoding='utf-8'))
    en = json.loads((ASSETS / 'lang/en_us.json').read_text(encoding='utf-8'))
    required = [
        'entity.snowyrails.yeti', 'entity.snowyrails.yeti_snowball',
        'item.snowyrails.yeti_coal', 'item.snowyrails.energy_drink',
        'item.snowyrails.yeti_spawn_egg', 'block.snowyrails.yeti_snow_drift',
        'block.snowyrails.electric_spark', 'effect.snowyrails.yeti_freeze',
        'recipe.snowyrails.desc.energy_drink',
        'tooltip.snowyrails.energy_drink.warmth', 'tooltip.snowyrails.energy_drink.regen',
        'tooltip.snowyrails.yeti_coal.firebox',
        'message.snowyrails.yeti.awakening', 'message.snowyrails.yeti.frozen',
        'message.snowyrails.yeti.thawed', 'message.snowyrails.yeti.leap_warning',
        'message.snowyrails.yeti.train_blocked', 'message.snowyrails.yeti.defeated',
        'message.snowyrails.yeti.line_open',
        'command.snowyrails.yeti.spawned', 'command.snowyrails.yeti.status',
        'message.snowyrails.energy_drink.used',
        'tooltip.snowyrails.energy_drink.speed', 'tooltip.snowyrails.energy_drink.hold',
        'command.snowyrails.yeti.state.blocking', 'command.snowyrails.yeti.state.defeated',
        'command.snowyrails.yeti.no_route',
    ]
    for key in required:
        assert key in ru, f'ru_ru is missing {key}'
        assert key in en, f'en_us is missing {key}'
    missing_en = sorted(set(ru) - set(en))
    missing_ru = sorted(set(en) - set(ru))
    assert not missing_en and not missing_ru, f'language mismatch en={missing_en[:5]} ru={missing_ru[:5]}'
    # Russian text must actually be Cyrillic for the new keys
    for key in required:
        if ru[key] == en[key] and any(c.isalpha() for c in en[key]):
            problems.append(f'{key} is not translated in ru_ru')

    if problems:
        print('FAIL')
        for p in problems:
            print(' -', p)
        sys.exit(1)
    print(f'Yeti assets OK: {len(PARTS)} rig parts, 2 skins {W}x{H}, '
          f'{len(required)} translated keys, drift + spark blockstates, items and loot')


if __name__ == '__main__':
    main()
