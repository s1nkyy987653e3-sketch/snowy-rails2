#!/usr/bin/env python3
"""Offline validation of Station 3 artwork and every referenced Minecraft asset."""
from pathlib import Path
import hashlib
import json
import re
import struct
import zlib

REPO = Path(__file__).resolve().parents[1]
ROOT = REPO / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
WIDE_NAMES = ('six_sign', 'yellow_brown_sign', 'pharmacy_sign', 'grocer_sign', 'bread_sign', 'hardware_sign',
              'news_sign', 'vegetables_sign', 'books_sign', 'cafe_sign', 'post_sign', 'flowers_sign',
              'clothes_sign', 'toys_sign', 'radio_sign', 'butcher_sign', 'fish_sign', 'watches_sign',
              'wild_berries_sign', 'school_sign', 'hospital_sign', 'entry_sign', 'delivery_sign', 'garage_sign', 'station_sign')
POSTER_NAMES = ('poster_cinema', 'poster_concert', 'poster_medical', 'poster_food', 'poster_post',
                'poster_rail', 'poster_school', 'poster_tools', 'poster_flowers', 'poster_clothes',
                'poster_toys', 'poster_bottles', 'poster_parcels', 'poster_watches')
SHELF_NAMES = ('food_shelf', 'medicine_shelf', 'bottle_shelf')
DISPLAY_NAMES = ('display_bread', 'display_produce', 'display_tools', 'display_magazines', 'display_books',
                 'display_flowers', 'display_clothes', 'display_toys', 'display_electronics', 'display_meat',
                 'display_fish', 'display_watches', 'display_post', 'display_cafe', 'display_medical',
                 'display_parcels', 'display_kitchen')
INTERIOR_NAMES = (*DISPLAY_NAMES, 'shop_counter', 'pharmacy_counter', 'pickup_counter', 'pickup_terminal',
                  'pickup_parcel', 'first_aid_kit', 'fitting_curtain', 'school_blackboard', 'school_desk',
                  'school_chair', 'fluorescent_fixture', 'rug_red', 'rug_green', 'rug_blue',
                  'pickup_wall', 'pickup_tile', 'pharmacy_tile')
NAMES = ('road_line', 'road_zebra', 'car_wheel', 'car_grille', 'car_headlight', 'car_taillight', 'car_rear',
         'car_door_detail', 'ambulance_cross', 'pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light',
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
    assert f'registerBlockItem("{name}"' in items, f'item registration missing: {name}'
    item_line = next(line for line in items.splitlines() if f'registerBlockItem("{name}"' in line)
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
    assert len(state) == (8 if is_shop else 4), name
    for facing, rotation in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        for right in (('false', 'true') if is_shop else (None,)):
            key = f'facing={facing}' + (f',right={right}' if right is not None else '')
            variant = state[key]
            assert variant.get('y', 0) == rotation
            model_name = variant['model'].split('/')[-1]
            model = load(ASSETS / 'models/block' / (model_name + '.json'))
            assert model.get('elements') or model.get('parent') == 'minecraft:block/cube_bottom_top', model_name
            for tex in model.get('textures', {}).values():
                if tex.startswith('snowyrails:'):
                    assert (ASSETS / 'textures' / (tex.split(':', 1)[1] + '.png')).exists(), tex
            if is_shop:
                uv = model['elements'][0]['faces']['north']['uv']
                assert uv == ([8, 0, 16, 16] if right == 'true' else [0, 0, 8, 16]), model_name
    item = load(ASSETS / 'models/item' / (name + '.json'))
    assert (ASSETS / 'models' / (item['parent'].split(':', 1)[1] + '.json')).exists(), name
    loot = load(ROOT / 'data/snowyrails/loot_tables/blocks' / (name + '.json'))
    assert any(entry.get('name') == 'snowyrails:' + name
               for pool in loot['pools'] for entry in pool['entries']), name

traffic = load(ASSETS / 'models/block/third_station_traffic_light.json')
assert len(traffic['elements']) == 4, 'traffic signal needs three separate lens hoods'
wheel = load(ASSETS / 'models/block/third_station_car_wheel.json')
assert len(wheel['elements']) >= 2, 'car tyre needs a dimensional hub'
register = load(ASSETS / 'models/block/third_station_cash_register.json')
assert len(register['elements']) >= 2, 'cash register needs a dimensional display'
for shelf in SHELF_NAMES:
    model = load(ASSETS / 'models/block' / ('third_station_' + shelf + '.json'))
    assert model['textures']['face'].endswith('third_station_' + shelf)
    assert len(model['elements']) >= 6, 'shelf needs dimensional frame and shelves'
for display in DISPLAY_NAMES:
    model = load(ASSETS / 'models/block' / ('third_station_' + display + '.json'))
    assert len(model['elements']) >= 6, f'{display} must have dimensional shelves and uprights'
for fixture in INTERIOR_NAMES:
    model = load(ASSETS / 'models/block' / ('third_station_' + fixture + '.json'))
    assert all(not texture.startswith('minecraft:') for texture in model['textures'].values()), fixture
city = (REPO / 'src/main/java/com/snowyrails/world/StationCityDistrict.java').read_text(encoding='utf-8')
assert not re.search(r'(?<!\w)Blocks\.[A-Z_]*SIGN\b', city), 'city must not place vanilla text signs'
assert 'SignBlockEntity' not in city, 'city lettering must come from illustrated signs'
interiors = city[city.index('    private static void furnish('):city.index('    private static void wallCarpet(')]
assert not re.search(r'(?<!\w)Blocks\.[A-Z_]+', interiors), 'interior furnishing must use custom mod props, not vanilla workstations'
print('Station 3 signage, purpose-built shop and school furnishings, models, loot and localisation passed.')
