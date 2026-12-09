#!/usr/bin/env python3
"""Offline validation of Station 3 artwork and every referenced Minecraft asset."""
from pathlib import Path
import hashlib
import json
import math
import re
import struct
import sys
import zlib

REPO = Path(__file__).resolve().parents[1]
ROOT = REPO / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
sys.path.insert(0, str(REPO / 'tools'))
from city_model_parts import STOCK_PLANS, merchandise, stocked_shelf
WIDE_NAMES = ('six_sign', 'yellow_brown_sign', 'pharmacy_sign', 'grocer_sign', 'bread_sign', 'hardware_sign',
              'news_sign', 'vegetables_sign', 'books_sign', 'cafe_sign', 'post_sign', 'flowers_sign',
              'clothes_sign', 'toys_sign', 'radio_sign', 'butcher_sign', 'fish_sign', 'watches_sign',
              'wild_berries_sign', 'school_sign', 'hospital_sign', 'entry_sign', 'delivery_sign', 'garage_sign', 'station_sign')
POSTER_NAMES = ('poster_cinema', 'poster_concert', 'poster_medical', 'poster_food', 'poster_post',
                'poster_rail', 'poster_school', 'poster_tools', 'poster_flowers', 'poster_clothes',
                'poster_toys', 'poster_bottles', 'poster_parcels', 'poster_watches', 'poster_bread',
                'poster_vegetables', 'poster_cafe', 'poster_meat', 'poster_fish')
SHELF_NAMES = ('food_shelf', 'medicine_shelf', 'bottle_shelf')
DISPLAY_NAMES = ('display_bread', 'display_produce', 'display_tools', 'display_magazines', 'display_books',
                 'display_flowers', 'display_clothes', 'display_toys', 'display_electronics', 'display_meat',
                 'display_fish', 'display_watches', 'display_post', 'display_cafe', 'display_medical',
                 'display_parcels', 'display_kitchen')
INTERIOR_NAMES = (*DISPLAY_NAMES, 'shop_counter', 'pharmacy_counter', 'pickup_counter', 'pickup_terminal',
                  'pickup_parcel', 'first_aid_kit', 'fitting_curtain', 'fitting_mirror', 'school_blackboard', 'school_desk',
                  'school_chair', 'fluorescent_fixture', 'rug_red', 'rug_green', 'rug_blue',
                  'pickup_wall', 'pickup_tile', 'pharmacy_tile')
NAMES = ('road_line', 'road_zebra', 'car_wheel', 'car_window', 'car_grille', 'car_headlight', 'car_taillight', 'car_rear',
         'car_door_detail', 'ambulance_cross', 'pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light',
         'road_post', 'street_lamp',
         *WIDE_NAMES, *POSTER_NAMES, *SHELF_NAMES, 'cash_register', *INTERIOR_NAMES)


def load(path):
    return json.loads(path.read_text(encoding='utf-8'))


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
        elif kind == b'IDAT': compressed.extend(chunk)
        elif kind == b'IEND': break
        offset += 12 + n
    raw = zlib.decompress(compressed)
    assert width and height and len(raw) == height * (width * 4 + 1), path
    # Undo the five standard PNG filters so alpha/colour checks don't need Pillow.
    rows, prev, at = [], bytearray(width * 4), 0
    for _ in range(height):
        kind = raw[at]; at += 1
        src, row = raw[at:at + width * 4], bytearray(width * 4); at += width * 4
        for i, byte in enumerate(src):
            left, up, upper_left = (row[i - 4] if i >= 4 else 0), prev[i], (prev[i - 4] if i >= 4 else 0)
            if kind == 0: predictor = 0
            elif kind == 1: predictor = left
            elif kind == 2: predictor = up
            elif kind == 3: predictor = (left + up) // 2
            elif kind == 4:
                p = left + up - upper_left
                pa, pb, pc = abs(p - left), abs(p - up), abs(p - upper_left)
                predictor = left if pa <= pb and pa <= pc else up if pb <= pc else upper_left
            else: raise AssertionError((path, kind))
            row[i] = (byte + predictor) & 255
        rows.append(row); prev = row
    pixels = [tuple(row[x:x + 4]) for row in rows for x in range(0, width * 4, 4)]
    return width, height, pixels


blocks = (REPO / 'src/main/java/com/snowyrails/registry/ModBlocks.java').read_text(encoding='utf-8')
items = (REPO / 'src/main/java/com/snowyrails/registry/ModItems.java').read_text(encoding='utf-8')
tab = (REPO / 'src/main/java/com/snowyrails/registry/ModCreativeTabs.java').read_text(encoding='utf-8')
langs = [load(ASSETS / 'lang' / name) for name in ('ru_ru.json', 'en_us.json')]
hashes = set()

for suffix in NAMES:
    name = 'third_station_' + suffix
    assert '"' + name + '"' in blocks, f'block registration missing: {name}'
    register_fn = 'registerDoubleBlockItem' if suffix == 'fitting_curtain' else 'registerBlockItem'
    assert f'{register_fn}("{name}"' in items, f'item registration missing: {name}'
    item_line = next(line for line in items.splitlines() if f'{register_fn}("{name}"' in line)
    item_constant = item_line.split('> ')[1].split(' ')[0]
    assert f'output.accept(ModItems.{item_constant}.get())' in tab, f'creative item missing: {name}'
    assert all(lang.get('block.snowyrails.' + name) for lang in langs), f'translation missing: {name}'
    texture = ASSETS / 'textures/block' / (name + '.png')
    w, h, pixels = png(texture)
    assert (w, h) == ((128, 64) if suffix in WIDE_NAMES else (64, 64)), name
    minimum_colours = 4 if suffix in ('main_road_sign', 'stop_sign', 'ambulance_cross') else 6
    assert len(set(pixels)) >= minimum_colours, f'flat placeholder instead of illustrated texture: {name}'
    digest = hashlib.sha256(texture.read_bytes()).digest()
    assert digest not in hashes, f'duplicate texture: {name}'
    hashes.add(digest)
    if suffix in ('car_door_detail', 'ambulance_cross', 'car_wheel', 'stop_sign', 'main_road_sign'):
        assert any(p[3] == 0 for p in pixels) and any(p[3] == 255 for p in pixels), f'bad alpha: {name}'
    state = load(ASSETS / 'blockstates' / (name + '.json'))['variants']
    is_shop = suffix in WIDE_NAMES
    is_curtain = suffix == 'fitting_curtain'
    is_road_head = suffix in ('pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light', 'street_lamp')
    is_road_post = suffix == 'road_post'
    assert len(state) == (48 if is_road_head or is_road_post else 28 if suffix == 'car_wheel'
                          else 12 if suffix == 'car_window' else 16 if is_curtain else 8 if is_shop else 4), name
    for facing, rotation in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        keys = ([f'facing={facing},half={half},open={opened}'
                 for half in ('lower', 'upper') for opened in ('false', 'true')] if is_curtain
                else [f'facing={facing},right={right}' for right in ('false', 'true')] if is_shop
                else [f'facing={facing},paint={paint}' for paint in range(7)] if suffix == 'car_wheel'
                else [f'corner={corner},facing={facing}' for corner in range(3)] if suffix == 'car_window'
                else [f'facing={facing},mirror={mirror},variant={variant}'
                      for mirror in ('false', 'true') for variant in range(6)] if is_road_head
                else [f'facing={facing},segment={segment},variant={variant}'
                      for segment in range(2) for variant in range(6)] if is_road_post
                else [f'facing={facing}'])
        for key in keys:
            variant = state[key]
            assert variant.get('y', 0) == rotation
            model_name = variant['model'].split('/')[-1]
            model = load(ASSETS / 'models/block' / (model_name + '.json'))
            invisible_upper = is_curtain and 'half=upper' in key
            assert model.get('elements') or model.get('parent') in ('minecraft:block/cube_bottom_top',
                    'snowyrails:block/third_station_car_wheel') or invisible_upper, model_name
            for tex in model.get('textures', {}).values():
                if tex.startswith('snowyrails:'):
                    assert (ASSETS / 'textures' / (tex.split(':', 1)[1] + '.png')).exists(), tex
            if is_shop:
                uv = model['elements'][0]['faces']['north']['uv']
                assert uv == ([8, 0, 16, 16] if key.endswith('right=true') else [0, 0, 8, 16]), model_name
    item = load(ASSETS / 'models/item' / (name + '.json'))
    assert (ASSETS / 'models' / (item['parent'].split(':', 1)[1] + '.json')).exists(), name
    loot = load(ROOT / 'data/snowyrails/loot_tables/blocks' / (name + '.json'))
    assert any(entry.get('name') == 'snowyrails:' + name
               for pool in loot['pools'] for entry in pool['entries']), name

# The road fixtures are actual metal models, not plaques on vanilla walls/bars.
# Verify every state, including old saved plates and both directions of a bent
# post, and check that the damaged sheet has no detached floating fragments.
road_models = ASSETS / 'models/block'
road_textures = ASSETS / 'textures/block'

def touches(a, b):
    return all(a['from'][axis] <= b['to'][axis] and b['from'][axis] <= a['to'][axis]
               for axis in range(3))

def is_connected(parts):
    seen, todo = {0}, [0]
    while todo:
        i = todo.pop()
        for j, part in enumerate(parts):
            if j not in seen and touches(parts[i], part):
                seen.add(j); todo.append(j)
    return len(seen) == len(parts)

for name in ('pedestrian_sign', 'stop_sign', 'main_road_sign'):
    images = {broken: png(road_textures / f'third_station_{name}{"_broken" if broken else ""}.png')
              for broken in (False, True)}
    normal, broken = images[False][2], images[True][2]
    assert normal != broken, f'{name}: damage must be visible'
    assert len({p for p in broken if p[3]}) >= 25, f'{name}: missing weathered paint/rust'
    for pixels in (normal, broken):
        opaque = {(i % 64, i // 64) for i, pixel in enumerate(pixels) if pixel[3]}
        remaining = set(opaque)
        todo = [remaining.pop()]
        while todo:
            x, y = todo.pop()
            for neighbour in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if neighbour in remaining:
                    remaining.remove(neighbour)
                    todo.append(neighbour)
        assert not remaining, f'{name}: opaque artwork contains a detached island'
    states = load(ASSETS / 'blockstates' / f'third_station_{name}.json')['variants']
    for direction, angle in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        for variant in range(6):
            for mirrored in ('false', 'true'):
                state = states[f'facing={direction},mirror={mirrored},variant={variant}']
                assert state.get('y', 0) == angle and not state.get('uvlock', False), state
                model = load(road_models / (state['model'].split('/')[-1] + '.json'))
                assert model['render_type'] == 'minecraft:cutout'
                assert all(t.startswith('snowyrails:') for t in model['textures'].values()), name
                offset = -3.5 if variant == 3 else 3.5 if variant == 4 else 0
                center = 8 + offset
                depth = 14.8 if variant == 0 else 5.7
                face = [e for e in model['elements'] if e['faces'].get('north', {}).get('texture') == '#face']
                assert len(face) == 1, f'{name} v{variant}: artwork must be a single unbroken quad'
                face = face[0]
                assert face['from'] == [center - 7, 1.5, round(depth - .02, 3)]
                assert face['to'] == [center + 7, 15.5, depth]
                assert set(face['faces']) == {'north'} and face['faces']['north']['uv'] == [0, 0, 16, 16]
                assert not face['faces']['north'].get('rotation', 0)
                # Minecraft FaceInfo.NORTH visits maxX/top, maxX/bottom,
                # minX/bottom, minX/top. BlockFaceUV assigns minU to the
                # first two vertices. Verify the whole image is not mirrored.
                vertices = [(face['to'][0], face['to'][1]), (face['to'][0], face['from'][1]),
                            (face['from'][0], face['from'][1]), (face['from'][0], face['to'][1])]
                uv = [(0, 0), (0, 16), (16, 16), (16, 0)]
                for (x, y), (u, v) in zip(vertices, uv):
                    assert abs(u - (center + 7 - x) * 16 / 14) < 0.001
                    assert abs(v - (15.5 - y) * 16 / 14) < 0.001
                backing = [e for e in model['elements']
                           if e['faces'].get('south', {}).get('texture') == '#metal'
                           and 'north' not in e['faces']
                           and e['from'][2] == depth and e['to'][2] == round(depth + .8, 3)]
                assert backing and is_connected(backing), f'{name} v{variant}: detached metal fragment'
                assert all(e.get('rotation') == face.get('rotation') for e in backing), name
                if variant in (3, 4):
                    assert face['rotation']['angle'] == (22.5 if variant == 3 else -22.5), name
                else:
                    assert 'rotation' not in face
                if variant:
                    assert any(e['faces'].get('north', {}).get('texture') == '#metal' and e['from'][1] == 0
                               for e in model['elements']), f'{name}: head must connect to its post'
                is_broken = variant in (2, 4)
                assert model['textures']['face'].endswith('_broken' if is_broken else name)
                # Every opaque texel must lie over physical backing. In
                # particular, a chipped edge cannot appear on the opposite
                # side or leave a floating painted strip as in the regression.
                for v in range(64):
                    y = 15.5 - (v + .5) * 14 / 64
                    for u in range(64):
                        if not images[is_broken][2][v * 64 + u][3]: continue
                        x = center + 7 - (u + .5) * 14 / 64
                        assert any(e['from'][0] - .001 <= x <= e['to'][0] + .001
                                   and e['from'][1] - .001 <= y <= e['to'][1] + .001 for e in backing), \
                               f'{name} v{variant} {direction}: face texel ({u},{v}) has no metal behind it'

for variant in range(1, 5):
    base = load(road_models / f'third_station_road_post_base_v{variant}.json')
    shaft = load(road_models / f'third_station_road_post_shaft_v{variant}.json')
    assert len(base['elements']) >= 7 and len(shaft['elements']) >= 2, 'separate footing/anchors and shaft are required'
    pole_uv = shaft['elements'][0]['faces']['north']['uv']
    assert 2 <= pole_uv[2] - pole_uv[0] <= 4 and pole_uv[3] - pole_uv[1] == 16, \
            'metal pixels must not be squeezed across the narrow post face'
    bend = [e for e in base['elements'] if 'rotation' in e]
    assert bool(bend) == (variant >= 3), 'post must actually bend, not just change texture'
    if bend:
        expected = -3.5 if variant == 3 else 3.5
        center = (shaft['elements'][0]['from'][0] + shaft['elements'][0]['to'][0]) / 2
        assert abs(center - (8 + expected)) < 0.01, 'upper shaft must meet the bent footing'
        assert bend[0]['rotation']['angle'] == (22.5 if variant == 3 else -22.5)

for variant in range(1, 5):
    for mirrored in ('', '_mirror'):
        model = load(road_models / f'third_station_traffic_light_v{variant}{mirrored}.json')
        assert all(t.startswith('snowyrails:') for t in model['textures'].values())
        lenses = [e for e in model['elements'] if e['faces']['north']['texture'] == '#lenses']
        assert len(lenses) == 3, 'a hanging traffic light needs three separately hooded lenses'
        assert [e['faces']['north']['uv'][0] for e in lenses] == \
                ([0, 4, 12] if variant in (2, 4) else [0, 4, 8]), 'broken lower lens is missing'
        assert len(model['elements']) >= 19, 'arm, housing, mounts and separate lens hoods are required'
        assert min(e['from'][1] for e in model['elements']) < 0, 'signal head must hang below the arm'
        assert min(e['from'][0] for e in model['elements']) < 0 if not mirrored else \
                max(e['to'][0] for e in model['elements']) > 16
for mirrored in ('', '_mirror'):
    fallen = load(road_models / f'third_station_traffic_light_v5{mirrored}.json')
    assert max(e['to'][1] for e in fallen['elements']) <= 6 and len(fallen['elements']) >= 6

# Every streetlight is a connected, unpowered assembly, with an actual bent
# bracket, dimensioned metal cowl and a lens. Check both arm directions and
# both bent shaft offsets, including the rotated coordinates, not just JSON.
def actual_bounds(element):
    rotation = element.get('rotation')
    corners = [(x, y, z) for x in (element['from'][0], element['to'][0])
               for y in (element['from'][1], element['to'][1])
               for z in (element['from'][2], element['to'][2])]
    if rotation:
        assert rotation['axis'] == 'z' and not rotation.get('rescale', False)
        ox, oy, _ = rotation['origin']
        a = math.radians(rotation['angle'])
        corners = [(ox + (x - ox) * math.cos(a) - (y - oy) * math.sin(a),
                    oy + (x - ox) * math.sin(a) + (y - oy) * math.cos(a), z) for x, y, z in corners]
    return {'from': [min(c[i] for c in corners) for i in range(3)],
            'to': [max(c[i] for c in corners) for i in range(3)]}

normal_lens = png(road_textures / 'third_station_street_lamp_glass.png')[2]
broken_lens = png(road_textures / 'third_station_street_lamp_glass_broken.png')[2]
assert all(p[3] == 255 for p in normal_lens) and any(p[3] == 0 for p in broken_lens)
for variant in range(1, 5):
    for mirror in (False, True):
        suffix = '_mirror' if mirror else ''
        lamp = load(road_models / f'third_station_street_lamp_v{variant}{suffix}.json')
        assert lamp['render_type'] == 'minecraft:cutout'
        assert lamp['textures']['glass'].endswith('_broken' if variant in (2, 4) else 'glass')
        assert len(lamp['elements']) >= 10
        assert len([e for e in lamp['elements'] if e['faces']['down']['texture'] == '#glass']) == 1
        arm = [e for e in lamp['elements'] if 'rotation' in e]
        assert len(arm) == 1 and arm[0]['rotation']['angle'] == (22.5 if mirror else -22.5)
        pole = lamp['elements'][0]
        expected_center = 8 + (-3.5 if variant == 3 else 3.5 if variant == 4 else 0)
        assert abs((pole['from'][0] + pole['to'][0]) / 2 - expected_center) < .001
        bounds = [actual_bounds(e) for e in lamp['elements']]
        assert is_connected(bounds), f'v{variant}{suffix}: lamp parts are detached after rotation'
        assert all(-16 <= e['from'][0] and e['to'][0] <= 32
                   and 0 <= e['from'][1] and e['to'][1] <= 16 for e in bounds), \
               f'v{variant}{suffix}: lamp extends beyond its checked overhead cells'
        assert max(e['to'][0] for e in bounds) > 16 if mirror else min(e['from'][0] for e in bounds) < 0

# Vanilla's JSON parser only accepts element coordinates in [-16, 32] and the
# specified rotation angles. UVs must remain inside the atlas on every face.
for stem in ('pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light', 'road_post', 'street_lamp'):
    for path in road_models.glob(f'third_station_{stem}*.json'):
        model = load(path)
        for e in model.get('elements', []):
            assert all(-16 <= n <= 32 for n in e['from'] + e['to']), path
            assert all(a <= b for a, b in zip(e['from'], e['to'])), path
            if 'rotation' in e:
                assert e['rotation']['angle'] in (-45, -22.5, 0, 22.5, 45), path
            for face in e['faces'].values():
                assert 'uv' in face and all(0 <= n <= 16 for n in face['uv']), path
wheel = load(ASSETS / 'models/block/third_station_car_wheel.json')
assert wheel['render_type'] == 'minecraft:cutout'
body = [e for e in wheel['elements'] if e['faces'].get('north', {}).get('texture') == '#body']
assert len(body) == 1 and body[0]['from'] == [0, 0, 0] and body[0]['to'] == [16, 16, 16]
assert all(pixel[3] == 0 for pixel in png(ASSETS / 'textures/block/third_station_car_wheel_clear.png')[2]),         'legacy wheels without saved paint must not guess a colour'
for i, colour in enumerate(('light_blue_terracotta', 'white_terracotta', 'red_terracotta',
                             'green_terracotta', 'yellow_terracotta', 'spruce_planks')):
    model = load(ASSETS / 'models/block' / f'third_station_car_wheel_paint_{i}.json')
    assert model['parent'] == 'snowyrails:block/third_station_car_wheel'
    assert model['textures']['body'] == 'minecraft:block/' + colour
rubber = [e for e in wheel['elements'] if e['faces'].get('north', {}).get('texture') == '#rubber']
assert len(rubber) == 7 and all(e['from'][2] <= -3 and e['to'][2] >= 2 for e in rubber),         'tyre must project out of the body and have an actual solid octagonal depth'
assert {e['from'][1] for e in rubber} == {0, 1, 2, 4, 11, 13, 14}
assert not any(face['texture'] == '#metal' for e in wheel['elements'] for face in e['faces'].values()),         'old white rectangular wheel hub returned'
hub = [e for e in wheel['elements'] if e['faces'].get('west', {}).get('texture') == '#hub']
assert len(hub) == 3 and all(e['to'][0] - e['from'][0] <= 4 and e['from'][2] < -3.1 for e in hub)
window = load(ASSETS / 'models/block/third_station_car_window.json')
assert window['render_type'] == 'minecraft:translucent'
assert window['elements'][0]['from'] == [0, 0, 0] and window['elements'][0]['to'] == [16, 16, 1.5],         'window must span a whole cell rather than a half-connected pane'
for corner, x0, x1 in ((1, 0, 1.5), (2, 14.5, 16)):
    wing = load(ASSETS / 'models/block' / f'third_station_car_window_corner_{corner}.json')['elements'][1]
    assert wing['from'] == [x0, 0, 0] and wing['to'] == [x1, 16, 16]
assert any(0 < p[3] < 255 for p in png(ASSETS / 'textures/block/third_station_car_window.png')[2]),         'vehicle glass must be transparent'
door = load(ASSETS / 'models/block/third_station_car_door_detail.json')
assert len(door['elements']) >= 5 and all(e['from'][2] >= 14.9 for e in door['elements'])
assert any(e['faces']['north']['texture'] == '#metal' and e['to'][2] - e['from'][2] >= .5
           and e['to'][0] - e['from'][0] <= 5 for e in door['elements']),         'a small raised handle should replace the flat, full-door decal'
register = load(ASSETS / 'models/block/third_station_cash_register.json')
assert len(register['elements']) >= 4, 'cash register needs a distinct body, keypad and price screen'
assert len({register['textures'][t] for t in ('front', 'case', 'keys', 'screen')}) == 4
assert max(element['to'][1] for element in register['elements']) <= 10, 'till is oversized'
assert any(e['faces'].get('up', {}).get('texture') == '#keys' for e in register['elements'])
assert any(e['faces'].get('north', {}).get('texture') == '#screen' for e in register['elements'])

assert set(STOCK_PLANS) == set((*SHELF_NAMES, *DISPLAY_NAMES)), 'every shelf must define a stock plan'
atlas = png(ASSETS / 'textures/block/third_station_stock_materials.png')
assert atlas[:2] == (64, 64) and all(p[3] == 255 for p in atlas[2]), 'solid products need an opaque material atlas'
back = png(ASSETS / 'textures/block/third_station_shelf_back.png')
assert back[:2] == (64, 64) and all(p[3] == 255 for p in back[2]), 'shelf backs must not be transparent'
for shelf in (*SHELF_NAMES, *DISPLAY_NAMES):
    model = load(ASSETS / 'models/block' / ('third_station_' + shelf + '.json'))
    assert model == stocked_shelf(shelf), f'{shelf}: checked-in model differs from its generator'
    assert model['textures']['face'].endswith('third_station_' + shelf)
    assert len(set(STOCK_PLANS[shelf])) >= 3, f'{shelf}: same merchandise repeated in every compartment'
    if shelf == 'display_toys':
        assert len(set(STOCK_PLANS[shelf])) >= 5, 'toy store needs more than two kinds of toy'
    backing = [e for e in model['elements'] if e['faces']['north']['texture'] == '#back']
    assert len(backing) == 1 and backing[0]['from'] == [0, 0, 10.5] and backing[0]['to'] == [16, 16, 16]
    boards = [e for e in model['elements'] if e['faces']['north']['texture'] == '#case'
              and e['from'][1] in (0, 8) and e['to'][1] - e['from'][1] == 1]
    assert {board['to'][1] for board in boards} == {1, 9} and all(board['from'][2] == 2 for board in boards)
    dividers = [e for e in model['elements'] if e['faces']['north']['texture'] == '#case'
                and e['from'][0] in (5.85, 10.15)]
    assert len(dividers) == 4 and all(e['to'][2] - e['from'][2] >= 4 for e in dividers),             f'{shelf}: partitions must have physical depth'
    goods = [e for e in model['elements'] if e['faces']['north']['texture'] == '#materials']
    assert len(goods) >= 15, f'{shelf}: actual products are missing'
    for element in goods:
        assert len(element['faces']) == 6
        assert all(a < b for a, b in zip(element['from'], element['to'])), (shelf, element)
        assert all(-16 <= n <= 32 for n in element['from'] + element['to']), (shelf, element)
        assert all(face['texture'] == '#materials' and all(0 <= n <= 16 for n in face['uv'])
                   for face in element['faces'].values())
    silhouettes = set()
    for i, kind in enumerate(STOCK_PLANS[shelf]):
        parts = []
        merchandise(parts, kind, (3.45, 8, 12.55)[i % 3], (9, 1)[i // 3], i)
        assert parts and all(part in goods for part in parts)
        assert any((e['to'][0] - e['from'][0]) * (e['to'][1] - e['from'][1]) *
                   (e['to'][2] - e['from'][2]) >= 1 for e in parts), (shelf, kind, 'flat')
        # Ignore colour and compartment position: shapes, not recolouring, must differ.
        origin_x, origin_y = (3.45, 8, 12.55)[i % 3], (9, 1)[i // 3]
        silhouettes.add(tuple((round(e['from'][0] - origin_x, 2), round(e['from'][1] - origin_y, 2),
                               e['from'][2], round(e['to'][0] - origin_x, 2),
                               round(e['to'][1] - origin_y, 2), e['to'][2]) for e in parts))
    assert len(silhouettes) >= 3, f'{shelf}: varied colours but not varied 3-D shapes'

closed = load(ASSETS / 'models/block/third_station_fitting_curtain.json')
opened = load(ASSETS / 'models/block/third_station_fitting_curtain_open.json')
assert closed['elements'][0]['to'] == [16, 30, 9]
assert opened['elements'][0]['to'] == [3, 30, 9], 'open curtain must actually gather to one side'
assert max(e['to'][1] for e in closed['elements']) == 32, 'curtain should reach its overhead rail'
for variant in (closed, opened):
    for element in variant['elements']:
        for face in element['faces'].values():
            assert all(0 <= n <= 16 for n in face.get('uv', [])) and 'uv' in face, \
                    'tall curtain faces must not sample outside the texture atlas'
curtain_loot = load(ROOT / 'data/snowyrails/loot_tables/blocks/third_station_fitting_curtain.json')
assert any(c.get('properties', {}).get('half') == 'lower' for c in curtain_loot['pools'][0]['conditions'])
for fixture in INTERIOR_NAMES:
    model = load(ASSETS / 'models/block' / ('third_station_' + fixture + '.json'))
    assert all(not texture.startswith('minecraft:') for texture in model['textures'].values()), fixture
city = (REPO / 'src/main/java/com/snowyrails/world/StationCityDistrict.java').read_text(encoding='utf-8')
assert not re.search(r'(?<!\w)Blocks\.[A-Z_]*SIGN\b', city), 'city must not place vanilla text signs'
assert 'SignBlockEntity' not in city, 'city lettering must come from illustrated signs'
interiors = city[city.index('    private static void furnish('):city.index('    private static void wallCarpet(')]
assert not re.search(r'(?<!\w)Blocks\.[A-Z_]+', interiors), 'interior furnishing must use custom mod props, not vanilla workstations'
print('Station 3 signage, purpose-built shop and school furnishings, models, loot and localisation passed.')
