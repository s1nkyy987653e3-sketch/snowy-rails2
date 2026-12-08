#!/usr/bin/env python3
"""Create station-two models and missing, replace-in-place art placeholders.

No build dependency is needed. Existing PNGs are deliberately never overwritten:
when the art owner replaces a placeholder, this script must not undo that work.
"""
from pathlib import Path
import json
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
TEX = ASSETS / 'textures/block'
MODEL = ASSETS / 'models/block'
ITEM = ASSETS / 'models/item'
STATE = ASSETS / 'blockstates'
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for folder in (TEX, MODEL, ITEM, STATE, LOOT):
    folder.mkdir(parents=True, exist_ok=True)


def write(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def placeholder(name, rgb, seed):
    """32x32 opaque RGBA, a single base colour plus deterministic ±6 noise."""
    path = TEX / name
    if path.exists():
        return  # The artist owns the contents once created.
    rng = random.Random(seed)
    pixels = bytearray()
    for _y in range(32):
        pixels.append(0)  # PNG filter: none
        for _x in range(32):
            n = rng.randint(-6, 6)
            pixels.extend(max(0, min(255, channel + n)) for channel in rgb)
            pixels.append(255)

    def chunk(kind, data):
        return (struct.pack('>I', len(data)) + kind + data
                + struct.pack('>I', zlib.crc32(kind + data) & 0xffffffff))

    png = b'\x89PNG\r\n\x1a\n'
    png += chunk(b'IHDR', struct.pack('>IIBBBBB', 32, 32, 8, 6, 0, 0, 0))
    png += chunk(b'IDAT', zlib.compress(pixels, 9)) + chunk(b'IEND', b'')
    path.write_bytes(png)


# Primary names follow the block-id contract. Additional faces have their own
# stable companion placeholder so an artist can change each one independently.
placeholder('second_station_log_wall_placeholder.png', (104, 76, 49), 2201)
placeholder('second_station_log_wall_end_placeholder.png', (151, 111, 71), 2202)
placeholder('second_station_billiard_table_placeholder.png', (40, 89, 63), 2203)
placeholder('second_station_billiard_table_wood_placeholder.png', (69, 42, 28), 2204)


def faces(texture):
    return {name: {'texture': texture} for name in ('down', 'up', 'north', 'south', 'west', 'east')}


def element(start, end, texture):
    return {'from': start, 'to': end, 'faces': faces(texture)}


# Four slender parallel timbers, aligned with the local Y axis. The pillar's
# blockstate rotation turns this into horizontal courses on X/Z-facing walls.
# The small grooves remain visible even while the two flat textures are pending.
logs = []
for course in range(4):
    fs = {}
    for face in ('down', 'up', 'north', 'south', 'west', 'east'):
        fs[face] = {'texture': '#end' if face in ('down', 'up') else '#side', 'uv': [0, 0, 16, 16]}
        if face in ('down', 'up', 'west', 'east'):
            fs[face]['cullface'] = face
    logs.append({'from': [0, 0, course * 4 + 0.15],
                 'to': [16, 16, (course + 1) * 4 - 0.15], 'faces': fs})
write(MODEL / 'second_station_log_wall.json', {
    'parent': 'minecraft:block/block',
    'textures': {'particle': 'snowyrails:block/second_station_log_wall_placeholder',
                 'side': 'snowyrails:block/second_station_log_wall_placeholder',
                 'end': 'snowyrails:block/second_station_log_wall_end_placeholder'},
    'elements': logs})
write(MODEL / 'second_station_log_wall_horizontal.json',
      {'parent': 'snowyrails:block/second_station_log_wall'})
write(STATE / 'second_station_log_wall.json', {'variants': {
    'axis=x': {'model': 'snowyrails:block/second_station_log_wall_horizontal', 'x': 90, 'y': 90},
    'axis=y': {'model': 'snowyrails:block/second_station_log_wall'},
    'axis=z': {'model': 'snowyrails:block/second_station_log_wall_horizontal', 'x': 90}}})
write(ITEM / 'second_station_log_wall.json', {'parent': 'snowyrails:block/second_station_log_wall'})

# Reuse the six existing carpet pieces. The thin village model omits the train
# backing; it does not create or modify any of the train's artwork.
carpet_variants = {}
for row in range(2):
    for col in range(3):
        model = f'second_station_wall_carpet_{col}_{row}'
        write(MODEL / (model + '.json'), {
            'parent': 'minecraft:block/block',
            'textures': {'carpet': f'snowyrails:block/wall_carpet_{col}_{row}',
                         'particle': f'snowyrails:block/wall_carpet_{col}_{row}'},
            'elements': [element([0, 0, 15], [16, 16, 16], '#carpet')]})
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            carpet_variants[f'col={col},facing={facing},row={row}'] = {
                'model': 'snowyrails:block/' + model, 'y': angle}
write(STATE / 'second_station_wall_carpet.json', {'variants': carpet_variants})
write(ITEM / 'second_station_wall_carpet.json', {'parent': 'snowyrails:block/second_station_wall_carpet_1_1'})

# Six tiles join into a 3x2 table. Only outside edges have rails and only the
# four corners have legs. Coloured vanilla blocks provide temporary balls.
table_variants = {}
table_textures = {'particle': 'snowyrails:block/second_station_billiard_table_wood_placeholder',
                  'wood': 'snowyrails:block/second_station_billiard_table_wood_placeholder',
                  'felt': 'snowyrails:block/second_station_billiard_table_placeholder',
                  'white': 'minecraft:block/white_concrete', 'red': 'minecraft:block/red_wool',
                  'yellow': 'minecraft:block/yellow_concrete', 'black': 'minecraft:block/black_concrete'}
for row in range(2):
    for col in range(3):
        model = f'second_station_billiard_table_{col}_{row}'
        parts = [element([0, 10, 0], [16, 11, 16], '#wood'),
                 element([0, 11, 0], [16, 13, 16], '#felt')]
        if col == 0:
            parts.append(element([0, 13, 0], [1.5, 15, 16], '#wood'))
        if col == 2:
            parts.append(element([14.5, 13, 0], [16, 15, 16], '#wood'))
        if row == 0:
            parts.append(element([0, 13, 0], [16, 15, 1.5], '#wood'))
        else:
            parts.append(element([0, 13, 14.5], [16, 15, 16], '#wood'))
        if col in (0, 2):
            lx, lz = (2 if col == 0 else 12), (2 if row == 0 else 12)
            parts.append(element([lx, 0, lz], [lx + 2, 10, lz + 2], '#wood'))
            px, pz = (1 if col == 0 else 13), (1 if row == 0 else 13)
            parts.append(element([px, 13, pz], [px + 2, 13.5, pz + 2], '#black'))
        if col == 1 and row == 0:
            parts.append(element([7, 13, 1], [9, 13.5, 3], '#black'))
            parts.append(element([5, 13, 7], [7, 15, 9], '#white'))
        if col == 1 and row == 1:
            parts.append(element([7, 13, 13], [9, 13.5, 15], '#black'))
        if col == 2 and row == 1:
            parts.append(element([6, 13, 5], [8, 15, 7], '#red'))
            parts.append(element([8, 13, 7], [10, 15, 9], '#yellow'))
            parts.append(element([4, 13, 7], [6, 15, 9], '#white'))
        write(MODEL / (model + '.json'), {'parent': 'minecraft:block/block',
                                          'textures': table_textures, 'elements': parts})
        table_variants[f'col={col},row={row}'] = {'model': 'snowyrails:block/' + model}
write(STATE / 'second_station_billiard_table.json', {'variants': table_variants})

# A small 3-D item uses those same textures, so no item artwork is created in
# the art owner's directory. It can be replaced by an icon by that owner later.
item_parts = [element([1, 7, 3], [15, 9, 13], '#felt'),
              element([1, 9, 3], [2, 10, 13], '#wood'),
              element([14, 9, 3], [15, 10, 13], '#wood'),
              element([2, 9, 3], [14, 10, 4], '#wood'),
              element([2, 9, 12], [14, 10, 13], '#wood')]
for x in (2, 12):
    for z in (4, 10):
        item_parts.append(element([x, 0, z], [x + 2, 7, z + 2], '#wood'))
item_parts.append(element([8, 9, 7], [9, 10, 8], '#white'))
write(ITEM / 'second_station_billiard_table.json', {'parent': 'minecraft:block/block',
                                                    'textures': table_textures, 'elements': item_parts})

for name in ('second_station_log_wall', 'second_station_wall_carpet', 'second_station_billiard_table'):
    write(LOOT / (name + '.json'), {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + name}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
print('Station 2 models and any missing placeholders generated (existing PNGs preserved).')
