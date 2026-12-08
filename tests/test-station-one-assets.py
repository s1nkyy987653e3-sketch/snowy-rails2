#!/usr/bin/env python3
"""Check Station 1 resources without needing Minecraft or Pillow."""
from pathlib import Path
import ast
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
# Keep the Cyrillic inscriptions explicit in the generator, not as unreadable
# placeholder noise or a random name in the model JSON.
source = Path(__file__).resolve().parents[1] / 'tools/generate_station_one_assets.py'
generator = ast.parse(source.read_text(encoding='utf-8'))
spec = next(ast.literal_eval(node.value) for node in generator.body if isinstance(node, ast.Assign)
            and any(isinstance(target, ast.Name) and target.id == 'graffiti_designs' for target in node.targets))
wording = {name: lines for name, lines, color in spec}
assert wording['vasya'] == ('ВАСЯ', 'ЛОХ') and wording['here'] == ('ЗДЕСЬ', 'БЫЛИ')
assert wording['forgotten'] == ('НАС', 'ЗАБЫЛИ') and wording['alive'] == ('КТО', 'ЖИВ?')
assert wording['heart'] == ()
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
    assert isinstance(states, list)
    normal = [s for s in states if s['model'] == f'snowyrails:block/{block}']
    assert len(normal) == 4 and {s.get('y', 0) for s in normal} == {0, 90, 180, 270}
    if block in facades:
        assert len(normal) == len(states), f'unexpected facade variant: {block}'
    else:
        # A sparse model variation puts a distinct drawing on one face only. The
        # existing block ID and per-face textures stay the same in saved worlds.
        designs = ('vasya', 'here', 'forgotten', 'alive', 'heart')
        graffiti = [s for s in states if s not in normal]
        assert len(graffiti) == 4 * len(designs), block
        chance = sum(s.get('weight', 1) for s in graffiti) / sum(s.get('weight', 1) for s in states)
        assert 0.07 <= chance <= 0.20, f'graffiti should be occasional, not on every block: {chance}'
        hashes = set()
        base_rows = images[0][2]
        for design in designs:
            name = f'{block}_graffiti_{design}'
            selected = [s for s in graffiti if s['model'] == f'snowyrails:block/{name}']
            assert len(selected) == 4 and {s.get('y', 0) for s in selected} == {0, 90, 180, 270}, name
            child = load(ASSETS / 'models/block' / f'{name}.json')
            assert child['parent'] == f'snowyrails:block/{block}'
            assert set(child['textures']) == {'north'}, f'{name} paints more than one face'
            combined = {**model['textures'], **child['textures']}
            assert len({combined[face] for face in faces}) == 6, f'{name} reuses a face image'
            ref = child['textures']['north']
            width, height, rows = png_pixels(ASSETS / 'textures' / (ref.split(':', 1)[1] + '.png'))
            assert (width, height) == (64, 64)
            assert all(pixel[3] == 255 for row in rows for pixel in row), f'{name} must remain an opaque wall'
            changed = sum(rows[y][x] != base_rows[y // 2][x // 2] for y in range(64) for x in range(64))
            contrast = sum(max(abs(rows[y][x][c] - base_rows[y // 2][x // 2][c]) for c in range(3)) >= 35
                           for y in range(64) for x in range(64))
            assert 180 <= changed <= 900, f'{name} is missing its drawing or covers the wall like a sign: {changed}'
            assert contrast >= 180, f'{name} is too faint to read on the wall'
            hashes.add(hashlib.sha256(bytes(c for row in rows for p in row for c in p)).digest())
        assert len(hashes) == len(designs), f'{block} graffiti variants repeat the same picture'
    for face_index, (width, height, rows) in enumerate(images):
        assert (width, height) == (32, 32)
        assert all(pixel[3] == 255 for row in rows for pixel in row)
        if block in plasters:
            # The old wall texture had an unrelated bright stripe across its top.
            top = sum(sum(p[:3]) for row in rows[:8] for p in row) / (8 * width * 3)
            bottom = sum(sum(p[:3]) for row in rows[8:] for p in row) / (24 * width * 3)
            assert abs(top - bottom) < 12, f'{block} has a conspicuous horizontal stripe'
            plaster_averages.append(tuple(sum(p[c] for row in rows for p in row) / (width * height) for c in range(3)))
            if face_index < 4:
                chips = sum(1 for row in rows for r, g, b, a in row if r >= 155)
                cracks = sum(1 for row in rows for r, g, b, a in row if r <= 105)
                assert chips >= 5 and cracks >= 8, f'{block}/{faces[face_index]} looks like clean new paint'
                if block == 'district_plaster_peeling':
                    assert chips >= 35 and cracks >= 25, f'{block}/{faces[face_index]} lacks visible peeling'
    if block in plasters:
        # Different noise alone is not enough: the damaged shapes themselves must
        # be different on the four visible sides of every plaster block.
        shapes = []
        for _, _, rows in images[:4]:
            shape = frozenset((x, y) for y, row in enumerate(rows) for x, (r, g, b, a) in enumerate(row)
                              if r >= 140 or r <= 110)
            minimum = 90 if block == 'district_plaster_peeling' else 18
            assert minimum <= len(shape) <= 300, f'{block} wear is either invisible or covers the whole face'
            shapes.append(shape)
        assert len(set(shapes)) == 4, f'{block} wear repeats on multiple sides'
for channel in range(3):
    vals = [average[channel] for average in plaster_averages]
    assert max(vals) - min(vals) < 12, 'plaster colours are visibly mismatched'

# Approximate Minecraft 1.20.1's position-seeded WeightedBakedModel selection
# on the real 14-storey corridor. This catches the subtle case where the models
# exist but no graffiti faces the corridor (or where every wall becomes text).
def signed(value, bits):
    value &= (1 << bits) - 1
    return value if value < (1 << (bits - 1)) else value - (1 << bits)


def select_variant(variants, x, y, z):
    seed = signed(x * 3129871, 32) ^ signed(z * 116129781, 64) ^ y
    seed = signed(seed * seed * 42317861 + seed * 11, 64) >> 16  # Mth.getSeed
    random = (seed ^ 0x5DEECE66D) & ((1 << 48) - 1)
    random = (random * 0x5DEECE66D + 11) & ((1 << 48) - 1)
    random = (random * 0x5DEECE66D + 11) & ((1 << 48) - 1)
    low = signed(random >> 16, 32)  # low 32 bits of LegacyRandomSource.nextLong()
    slot = abs(low) % sum(variant.get('weight', 1) for variant in variants)
    for variant in variants:
        slot -= variant.get('weight', 1)
        if slot < 0:
            return variant
    raise AssertionError('weighted model selection failed')


wall_states = {block: load(ASSETS / 'blockstates' / f'{block}.json')['variants'][''] for block in plasters}
visible_designs, visible_count, corridor_faces = set(), 0, 0
for floor in range(14):
    for z in range(-19, 20):
        for dy in (1, 2, 3):
            # The apartment doors and elevator replace these plaster blocks.
            if dy < 3 and z in (-15, -5, 5, 15, -2, -1):
                continue
            patch = (floor * 37 + 45 * 19 + z * 13 + dy * 31) % 17
            block = 'district_plaster_peeling' if patch < 3 else 'district_plaster' if patch == 3 else 'district_plaster_plain'
            chosen = select_variant(wall_states[block], 45, 63 + floor * 4 + dy, 5000 + z)
            corridor_faces += 1
            if '_graffiti_' in chosen['model'] and chosen.get('y', 0) == 270:
                visible_count += 1
                visible_designs.add(chosen['model'].rsplit('_', 1)[-1])
assert visible_designs == {'vasya', 'here', 'forgotten', 'alive', 'heart'}
assert 0.01 < visible_count / corridor_faces < 0.10, f'bad visible graffiti density: {visible_count}/{corridor_faces}'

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
print(f'Station 1 assets OK: {len(BLOCKS)} blockstates, {len(items)} items, 14 floor numbers, {len(visited)} models; aged unique faces, {visible_count} corridor graffiti samples, continuous fridge')
