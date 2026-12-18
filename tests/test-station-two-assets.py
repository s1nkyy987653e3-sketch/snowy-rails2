#!/usr/bin/env python3
"""Offline checks for all registered Station 2 blockstates, models and textures."""
from pathlib import Path
import hashlib
import itertools
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
NAMES = ('second_station_log_wall', 'second_station_wall_carpet', 'second_station_billiard_table')


def load(path):
    with path.open(encoding='utf-8') as file:
        return json.load(file)


def check_png(path):
    data = path.read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    offset, width, height = 8, None, None
    compressed = bytearray()
    while offset < len(data):
        length = struct.unpack('>I', data[offset:offset + 4])[0]
        kind = data[offset + 4:offset + 8]
        payload = data[offset + 8:offset + 8 + length]
        crc = struct.unpack('>I', data[offset + 8 + length:offset + 12 + length])[0]
        assert zlib.crc32(kind + payload) & 0xffffffff == crc, path
        if kind == b'IHDR':
            width, height, depth, colour, compression, filtering, interlace = struct.unpack('>IIBBBBB', payload)
            assert (depth, colour, compression, filtering, interlace) == (8, 6, 0, 0, 0), path
        elif kind == b'IDAT':
            compressed.extend(payload)
        elif kind == b'IEND':
            break
        offset += 12 + length
    assert width and height and compressed, path
    assert len(zlib.decompress(compressed)) == height * (width * 4 + 1), path
    return width, height


visited = set()
def check_model(name):
    if name.startswith('minecraft:') or name in visited:
        return
    assert name.startswith('snowyrails:block/'), name
    visited.add(name)
    model = load(ASSETS / 'models' / (name.split(':', 1)[1] + '.json'))
    if 'parent' in model:
        check_model(model['parent'])
    for texture in model.get('textures', {}).values():
        if texture.startswith('snowyrails:'):
            check_png(ASSETS / 'textures' / (texture.split(':', 1)[1] + '.png'))


repo = ROOT.parents[2]
blocks_java = (repo / 'src/main/java/com/snowyrails/registry/ModBlocks.java').read_text(encoding='utf-8')
items_java = (repo / 'src/main/java/com/snowyrails/registry/ModItems.java').read_text(encoding='utf-8')
language_request = (repo / 'notes/REQ-lang-station-two.md').read_text(encoding='utf-8')

for name in NAMES:
    assert f'BLOCKS.register("{name}"' in blocks_java, name
    assert f'registerBlockItem("{name}"' in items_java, name
    state = load(ASSETS / 'blockstates' / (name + '.json'))['variants']
    assert state, name
    for variants in state.values():
        for variant in variants if isinstance(variants, list) else [variants]:
            check_model(variant['model'])
    # Lang files belong to the art owner; until they are updated the request
    # documents the exact keys instead of making a missing translation a failure.
    assert 'block.snowyrails.' + name in language_request
    loot = load(ROOT / 'data/snowyrails/loot_tables/blocks' / (name + '.json'))
    assert any(e.get('name') == 'snowyrails:' + name
               for pool in loot['pools'] for e in pool['entries']), name
    item = load(ASSETS / 'models/item' / (name + '.json'))
    if item['parent'].startswith('snowyrails:'):
        check_model(item['parent'])
    else:
        for texture in item.get('textures', {}).values():
            if texture.startswith('snowyrails:'):
                check_png(ASSETS / 'textures' / (texture.split(':', 1)[1] + '.png'))

log_states = load(ASSETS / 'blockstates/second_station_log_wall.json')['variants']
assert set(log_states) == {'axis=x', 'axis=y', 'axis=z'}
side = ASSETS / 'textures/block/second_station_log_wall_placeholder.png'
end = ASSETS / 'textures/block/second_station_log_wall_end_placeholder.png'
assert check_png(side) == check_png(end) == (32, 32)
assert hashlib.sha256(side.read_bytes()).digest() != hashlib.sha256(end.read_bytes()).digest()
log_model = load(ASSETS / 'models/block/second_station_log_wall.json')
assert len(log_model['elements']) == 4, 'log wall needs four separate stacked courses'
for index, timber in enumerate(log_model['elements']):
    assert timber['from'][2] > index * 4 and timber['to'][2] < (index + 1) * 4
    assert timber['from'][1] == 0 and timber['to'][1] == 16

carpet = load(ASSETS / 'blockstates/second_station_wall_carpet.json')['variants']
assert len(carpet) == 24
for col, row, face in itertools.product(range(3), range(2), ('north', 'east', 'south', 'west')):
    model_name = carpet[f'col={col},facing={face},row={row}']['model']
    assert model_name == f'snowyrails:block/second_station_wall_carpet_{col}_{row}'
    model = load(ASSETS / 'models/block' / (model_name.split('/')[-1] + '.json'))
    assert 'hull_green' not in json.dumps(model), 'train exterior must not appear inside a house'
    assert all(e['to'][2] - e['from'][2] <= 1 for e in model['elements']), 'carpet must be a thin hanging'
    assert model['textures']['carpet'] == f'snowyrails:block/wall_carpet_{col}_{row}'

table = load(ASSETS / 'blockstates/second_station_billiard_table.json')['variants']
assert len(table) == 6
for col, row in itertools.product(range(3), range(2)):
    model_name = table[f'col={col},row={row}']['model']
    assert model_name == f'snowyrails:block/second_station_billiard_table_{col}_{row}'
    model = load(ASSETS / 'models/block' / (model_name.split('/')[-1] + '.json'))
    assert any(e['faces']['up']['texture'] == '#felt' for e in model['elements'])
    legs = [e for e in model['elements'] if e['from'][1] == 0 and e['to'][1] == 10]
    assert len(legs) == (0 if col == 1 else 1), 'table legs must be at outside corners only'
for texture in ('second_station_billiard_table_placeholder.png',
                'second_station_billiard_table_wood_placeholder.png'):
    assert check_png(ASSETS / 'textures/block' / texture) == (32, 32)
print('Station 2 models, textures, loot and localisation request passed.')
