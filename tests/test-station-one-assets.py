#!/usr/bin/env python3
"""Check Station 1 resources without needing Minecraft or Pillow."""
from pathlib import Path
import hashlib
import itertools
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
BLOCKS = [
    'district_panel', 'district_panel_cracked', 'district_plaster', 'district_asphalt',
    'district_parking_line', 'district_bench', 'district_sofa', 'district_bed',
    'district_fridge_lower', 'district_fridge_upper', 'district_elevator',
    'district_floor_sign', 'district_station_sign', 'district_entry_sign',
    'district_elevator_panel', 'district_exit_sign',
    'district_panel_plain', 'district_panel_stained', 'district_panel_spalled', 'district_panel_ribbed',
    'district_plaster_plain', 'district_plaster_peeling', 'district_sofa_green', 'district_bed_red',
    'district_armchair', 'district_table', 'district_kitchen_drawer', 'district_kitchen_cabinet',
    'district_sink', 'district_dresser', 'district_cabinet', 'district_beacon_post',
]


def load(path):
    with path.open(encoding='utf-8') as f:
        return json.load(f)


def png_pixels(path):
    data = path.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    pos, compressed, width, height = 8, bytearray(), None, None
    while pos < len(data):
        length = struct.unpack('>I', data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        payload = data[pos + 8:pos + 8 + length]
        crc = struct.unpack('>I', data[pos + 8 + length:pos + 12 + length])[0]
        assert zlib.crc32(kind + payload) & 0xffffffff == crc, path
        if kind == b'IHDR':
            width, height, depth, color, comp, filt, interlace = struct.unpack('>IIBBBBB', payload)
            assert (depth, color, comp, filt, interlace) == (8, 6, 0, 0, 0), path
        elif kind == b'IDAT':
            compressed.extend(payload)
        elif kind == b'IEND':
            break
        pos += 12 + length
    assert width and height and compressed, path
    raw, stride, rows = zlib.decompress(compressed), width * 4, []
    assert len(raw) == height * (stride + 1), path
    previous = [0] * stride
    for y in range(height):
        offset = y * (stride + 1)
        filter_type = raw[offset]
        row = list(raw[offset + 1:offset + 1 + stride])
        for x in range(stride):
            left = row[x - 4] if x >= 4 else 0
            up = previous[x]
            upper_left = previous[x - 4] if x >= 4 else 0
            if filter_type == 1:
                row[x] = (row[x] + left) & 255
            elif filter_type == 2:
                row[x] = (row[x] + up) & 255
            elif filter_type == 3:
                row[x] = (row[x] + (left + up) // 2) & 255
            elif filter_type == 4:
                p = left + up - upper_left
                a, b, c = abs(p - left), abs(p - up), abs(p - upper_left)
                row[x] = (row[x] + (left if a <= b and a <= c else up if b <= c else upper_left)) & 255
            else:
                assert filter_type == 0, (path, filter_type)
        rows.append([tuple(row[x:x + 4]) for x in range(0, stride, 4)])
        previous = row
    return width, height, rows


def check_model(name, visited):
    if name.startswith('minecraft:') or name in visited:
        return
    assert name.startswith('snowyrails:block/'), name
    visited.add(name)
    model = load(ASSETS / 'models' / (name.split(':', 1)[1] + '.json'))
    parent = model.get('parent')
    if parent:
        check_model(parent, visited)
    for tex in model.get('textures', {}).values():
        if tex.startswith('snowyrails:block/'):
            path = ASSETS / 'textures' / (tex.split(':', 1)[1] + '.png')
            assert path.exists(), path
            png_pixels(path)


visited = set()
for block in BLOCKS:
    states = load(ASSETS / 'blockstates' / f'{block}.json')['variants']
    assert states, block
    for variant in states.values():
        for alternative in variant if isinstance(variant, list) else [variant]:
            check_model(alternative['model'], visited)
    for lang in ('ru_ru', 'en_us'):
        assert f'block.snowyrails.{block}' in load(ASSETS / 'lang' / f'{lang}.json'), (block, lang)

floor_states = load(ASSETS / 'blockstates/district_floor_sign.json')['variants']
assert len(floor_states) == 4 * 14
for direction, floor in itertools.product(('north', 'east', 'south', 'west'), range(1, 15)):
    state = floor_states[f'facing={direction},floor={floor}']
    assert state['model'] == f'snowyrails:block/district_floor_{floor}'

lift_states = load(ASSETS / 'blockstates/district_elevator.json')['variants']
assert len(lift_states) == 16
for direction, right, upper in itertools.product(('north', 'east', 'south', 'west'), ('false', 'true'), ('false', 'true')):
    assert f'facing={direction},right={right},upper={upper}' in lift_states

signs = [f'district_floor_{floor}' for floor in range(1, 15)] + [
    'district_station_sign', 'district_entry_sign', 'district_exit_sign', 'district_elevator_panel']
floor_hashes = set()
for name in signs:
    path = ASSETS / 'textures/block' / f'{name}.png'
    width, height, rows = png_pixels(path)
    assert (width, height) == (64, 64), name
    bright = sum(1 for row in rows[15:50] for r, g, b, a in row[6:58] if r > 185 and g > 185 and b > 170 and a == 255)
    assert bright >= 30, f'no readable lettering on {name}'
    if name.startswith('district_floor_'):
        floor_hashes.add(hashlib.sha256(path.read_bytes()).hexdigest())
assert len(floor_hashes) == 14, 'floor signs must not all show the same number'

w, h, pixels = png_pixels(ASSETS / 'textures/block/district_parking_line_top.png')
assert (w, h) == (32, 32)
light = sum(1 for row in pixels for r, g, b, a in row if r > 145 and g > 145 and b > 135 and a == 255)
assert 30 <= light <= 250, f'parking stripe should be narrow and worn, not a solid white square: {light}'
items = ('district_bench', 'district_sofa', 'district_sofa_green', 'district_armchair', 'district_table',
         'district_bed', 'district_bed_red', 'district_fridge_lower', 'district_fridge_upper',
         'district_kitchen_drawer', 'district_kitchen_cabinet', 'district_sink', 'district_dresser',
         'district_cabinet', 'district_beacon_post', 'district_panel_plain', 'district_panel_stained',
         'district_panel_spalled', 'district_panel_ribbed', 'district_plaster_plain', 'district_plaster_peeling')
for item in items:
    model = load(ASSETS / 'models/item' / f'{item}.json')
    check_model(model['parent'], visited)
    loot = load(ROOT / 'data/snowyrails/loot_tables/blocks' / f'{item}.json')
    assert loot['pools'][0]['entries'][0]['name'] == f'snowyrails:{item}'

for block in ('district_fridge_lower', 'district_fridge_upper', 'district_kitchen_drawer',
              'district_kitchen_cabinet', 'district_sink', 'district_dresser', 'district_cabinet'):
    states = load(ASSETS / 'blockstates' / f'{block}.json')['variants']
    for direction, rotation in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        assert states[f'facing={direction}'].get('y', 0) == rotation, (block, direction)
    # The visible front is the north face in the unrotated model; blockstates
    # must turn that same face toward the interior for all kitchen layouts.
    model = load(ASSETS / 'models/block' / f'{block}.json')
    if block != 'district_sink':
        assert model['textures']['north'].endswith('_front'), block

facades = ('district_panel', 'district_panel_cracked', 'district_panel_plain', 'district_panel_stained',
           'district_panel_spalled', 'district_panel_ribbed')
plasters = ('district_plaster', 'district_plaster_plain', 'district_plaster_peeling')
assert len({hashlib.sha256((ASSETS / 'textures/block' / f'{name}.png').read_bytes()).digest()
            for name in facades}) == len(facades), 'facade textures must be visually distinct'

faces = ('north', 'south', 'east', 'west', 'up', 'down')
plaster_averages = []
for block in facades + plasters:
    model = load(ASSETS / 'models/block' / f'{block}.json')
    assert model['parent'] == 'minecraft:block/cube', f'{block} must use separate face textures'
    refs = [model['textures'][face] for face in faces]
    assert len(set(refs)) == 6, f'{block} reuses an image on multiple faces'
    images = [png_pixels(ASSETS / 'textures' / (ref.split(':', 1)[1] + '.png')) for ref in refs]
    pixel_hashes = {hashlib.sha256(bytes(channel for row in rows for pixel in row for channel in pixel)).digest()
                    for _, _, rows in images}
    assert len(pixel_hashes) == 6, f'{block} face images are identical despite distinct filenames'
    states = load(ASSETS / 'blockstates' / f'{block}.json')['variants']['']
    assert isinstance(states, list) and {s.get('y', 0) for s in states} == {0, 90, 180, 270}
    assert all(s['model'] == f'snowyrails:block/{block}' for s in states)
    for width, height, rows in images:
        assert (width, height) == (32, 32)
        assert all(pixel[3] == 255 for row in rows for pixel in row)
        if block in plasters:
            # The old wall texture had an unrelated bright stripe across its top.
            top = sum(sum(p[:3]) for row in rows[:8] for p in row) / (8 * width * 3)
            bottom = sum(sum(p[:3]) for row in rows[8:] for p in row) / (24 * width * 3)
            assert abs(top - bottom) < 12, f'{block} has a conspicuous horizontal stripe'
            plaster_averages.append(tuple(sum(p[c] for row in rows for p in row) / (width * height) for c in range(3)))
    if block == 'district_plaster_peeling':
        # Different noise alone is not enough: the damaged shapes themselves must
        # be different on the four visible sides of a single block.
        shapes = []
        for _, _, rows in images[:4]:
            shape = frozenset((x, y) for y, row in enumerate(rows) for x, (r, g, b, a) in enumerate(row)
                              if r >= 140 or r <= 110)
            assert 8 <= len(shape) <= 150, 'peeling should be noticeable without covering the entire face'
            shapes.append(shape)
        assert len(set(shapes)) == 4, 'peeling repeats on multiple sides'
for channel in range(3):
    vals = [average[channel] for average in plaster_averages]
    assert max(vals) - min(vals) < 12, 'plaster colours are visibly mismatched'

# The refrigerator is composed as a single 32x64 body. The door seam coincides
# with the boundary between independently usable upper and lower block entities.
fridge = {part: load(ASSETS / 'models/block' / f'district_fridge_{part}.json')['textures']
          for part in ('upper', 'lower')}
for part in fridge:
    assert len({fridge[part][face] for face in faces}) == 6, f'{part} fridge sides repeat'
assert fridge['upper']['down'] == fridge['lower']['up'], 'fridge joint is inconsistent'

def fridge_rows(part, face):
    ref = fridge[part][face]
    width, height, rows = png_pixels(ASSETS / 'textures' / (ref.split(':', 1)[1] + '.png'))
    assert (width, height) == (32, 32)
    return rows

upper_front, lower_front = fridge_rows('upper', 'north'), fridge_rows('lower', 'north')
for x in (0, 2, 29, 31):
    assert upper_front[31][x] == lower_front[0][x], 'outer refrigerator case breaks at the joint'
# Different handles belong to their respective block, rather than two cupboard frames.
assert sum(1 for row in upper_front[23:28] for r, g, b, a in row[15:27] if r < 95) >= 10
assert sum(1 for row in lower_front[5:22] for r, g, b, a in row[20:26] if r < 95) >= 20
for face in ('south', 'east', 'west'):
    upper, lower = fridge_rows('upper', face), fridge_rows('lower', face)
    seam_diff = sum(abs(upper[31][x][c] - lower[0][x][c]) for x in range(32) for c in range(3)) / 96
    assert seam_diff < 12, f'refrigerator {face} face has a broken seam'

assert (ASSETS / 'textures/block/district_sofa_fabric_green.png').read_bytes() != \
       (ASSETS / 'textures/block/district_sofa_fabric.png').read_bytes()
print(f'Station 1 assets OK: {len(BLOCKS)} blockstates, {len(items)} items, 14 floor numbers, {len(visited)} models; distinct wall faces and continuous fridge')
