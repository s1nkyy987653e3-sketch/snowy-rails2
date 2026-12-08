#!/usr/bin/env python3
"""Regenerate the Station 2 log-wall, hanging carpet and billiard assets.

Requires Pillow only when editing the art; the generated PNG/JSON files are
committed and the mod build does not run this script. No train asset is changed.
"""
from pathlib import Path
import json
import random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
TEX = ASSETS / 'textures/block'
ITEM_TEX = ASSETS / 'textures/item'
MODEL = ASSETS / 'models/block'
ITEM = ASSETS / 'models/item'
STATE = ASSETS / 'blockstates'
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for p in (TEX, ITEM_TEX, MODEL, ITEM, STATE, LOOT):
    p.mkdir(parents=True, exist_ok=True)


def write(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def fill_noise(base, seed):
    rng = random.Random(seed)
    im = Image.new('RGBA', (32, 32))
    px = im.load()
    for y in range(32):
        for x in range(32):
            n = rng.randrange(-7, 8)
            px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    return im


# Four small horizontal logs form the exposed wall face. The end texture is
# sixteen circular end-grain rings, so corners read as a stack of small timbers.
wood = fill_noise((104, 76, 49), 2201)
d = ImageDraw.Draw(wood)
rng = random.Random(11)
for y in range(0, 32, 8):
    d.line((0, y, 31, y), fill=(55, 40, 29, 255), width=1)
    d.line((0, y + 1, 31, y + 1), fill=(140, 104, 67, 255), width=1)
    d.line((0, y + 6, 31, y + 6), fill=(79, 53, 36, 255), width=1)
    for _ in range(6):
        x, yy = rng.randrange(32), y + rng.randrange(2, 6)
        d.line((x, yy, min(31, x + rng.randrange(2, 9)), yy), fill=(79, 54, 38, 255))
    x = rng.randrange(3, 29)
    d.ellipse((x - 2, y + 2, x + 2, y + 5), outline=(68, 47, 32, 255))
# Pillar-model UVs are rotated when the axis is X/Z. Store vertical
# bands here so they become horizontal, stacked timbers on the house walls.
wood.transpose(Image.Transpose.ROTATE_90).save(TEX / 'village_log_wall_side.png')
end = fill_noise((72, 50, 33), 2202)
d = ImageDraw.Draw(end)
for y in range(0, 32, 8):
    for x in range(0, 32, 8):
        d.rectangle((x, y, x + 7, y + 7), fill=(65, 45, 29, 255))
        d.ellipse((x + 1, y + 1, x + 7, y + 7), fill=(151, 111, 71, 255), outline=(46, 32, 22, 255))
        d.ellipse((x + 2, y + 2, x + 5, y + 5), outline=(104, 71, 42, 255))
        d.point((x + 4, y + 4), fill=(65, 44, 30, 255))
end.save(TEX / 'village_log_wall_end.png')

felt = fill_noise((40, 89, 63), 2203)
d = ImageDraw.Draw(felt)
for x, y in ((5, 4), (22, 12), (14, 23), (28, 29)):
    d.line((x, y, min(31, x + 3), y), fill=(62, 106, 76, 255))
felt.save(TEX / 'village_billiard_felt.png')
frame = fill_noise((69, 42, 28), 2204)
d = ImageDraw.Draw(frame)
for y in (5, 15, 25):
    d.line((0, y, 31, y), fill=(94, 59, 36, 255))
frame.save(TEX / 'village_billiard_wood.png')

write(MODEL / 'village_log_wall.json', {'parent': 'minecraft:block/cube_column',
    'textures': {'end': 'snowyrails:block/village_log_wall_end', 'side': 'snowyrails:block/village_log_wall_side'}})
write(MODEL / 'village_log_wall_horizontal.json', {'parent': 'minecraft:block/cube_column_horizontal',
    'textures': {'end': 'snowyrails:block/village_log_wall_end', 'side': 'snowyrails:block/village_log_wall_side'}})
write(STATE / 'village_log_wall.json', {'variants': {
    'axis=x': {'model': 'snowyrails:block/village_log_wall_horizontal', 'x': 90, 'y': 90},
    'axis=y': {'model': 'snowyrails:block/village_log_wall'},
    'axis=z': {'model': 'snowyrails:block/village_log_wall_horizontal', 'x': 90}}})
write(ITEM / 'village_log_wall.json', {'parent': 'snowyrails:block/village_log_wall'})


def faces(texture):
    return {name: {'texture': texture} for name in ('down', 'up', 'north', 'south', 'west', 'east')}


def element(start, end, texture):
    return {'from': start, 'to': end, 'faces': faces(texture)}


# Artwork is reused from the existing train carpet; the village model has NO
# train steel/wood backing, leaving the real house wall visible around it.
carpet_variants = {}
for row in range(2):
    for col in range(3):
        model = f'village_wall_carpet_{col}_{row}'
        write(MODEL / (model + '.json'), {
            'parent': 'minecraft:block/block',
            'textures': {'carpet': f'snowyrails:block/wall_carpet_{col}_{row}',
                         'particle': f'snowyrails:block/wall_carpet_{col}_{row}'},
            'elements': [element([0, 0, 15], [16, 16, 16], '#carpet')]})
        for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            carpet_variants[f'col={col},facing={facing},row={row}'] = {
                'model': 'snowyrails:block/' + model, 'y': angle}
write(STATE / 'village_wall_carpet.json', {'variants': carpet_variants})
write(ITEM / 'village_wall_carpet.json', {'parent': 'snowyrails:block/village_wall_carpet_1_1'})

# A table consists of six independently rendered tiles. Only outside edges
# have rails and only the four corners have legs, so adjacent tiles join cleanly.
table_variants = {}
for row in range(2):
    for col in range(3):
        model = f'village_billiard_table_{col}_{row}'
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
            lx = 2 if col == 0 else 12
            lz = 2 if row == 0 else 12
            parts.append(element([lx, 0, lz], [lx + 2, 10, lz + 2], '#wood'))
            px = 1 if col == 0 else 13
            pz = 1 if row == 0 else 13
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
        write(MODEL / (model + '.json'), {
            'parent': 'minecraft:block/block',
            'textures': {'particle': 'snowyrails:block/village_billiard_wood',
                         'wood': 'snowyrails:block/village_billiard_wood',
                         'felt': 'snowyrails:block/village_billiard_felt',
                         'white': 'minecraft:block/white_concrete', 'red': 'minecraft:block/red_wool',
                         'yellow': 'minecraft:block/yellow_concrete', 'black': 'minecraft:block/black_concrete'},
            'elements': parts})
        table_variants[f'col={col},row={row}'] = {'model': 'snowyrails:block/' + model}
write(STATE / 'village_billiard_table.json', {'variants': table_variants})
icon = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
d = ImageDraw.Draw(icon)
d.rounded_rectangle((2, 6, 29, 25), radius=2, fill=(63, 40, 25, 255), outline=(131, 93, 55, 255), width=2)
d.rectangle((5, 9, 26, 22), fill=(39, 97, 61, 255))
for x, y, color in ((10, 13, (229, 224, 203, 255)), (21, 15, (172, 45, 40, 255)),
                    (19, 18, (208, 177, 70, 255)), (22, 18, (220, 218, 201, 255))):
    d.ellipse((x, y, x + 2, y + 2), fill=color)
icon.save(ITEM_TEX / 'village_billiard_table.png')
write(ITEM / 'village_billiard_table.json', {'parent': 'minecraft:item/generated',
    'textures': {'layer0': 'snowyrails:item/village_billiard_table'}})

for name in ('village_log_wall', 'village_wall_carpet', 'village_billiard_table'):
    write(LOOT / (name + '.json'), {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + name}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
print('Station 2 block assets generated.')
