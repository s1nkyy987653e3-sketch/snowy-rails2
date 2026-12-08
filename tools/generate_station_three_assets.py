#!/usr/bin/env python3
"""Generate original Station 3 pixel-art textures, models, blockstates and loot.

The PNG/JSON files are shipped source assets; this script is not needed to build.
Regeneration requires Pillow and the DejaVu Sans fonts (including Cyrillic glyphs).
All noise is seeded. No external brand artwork or web assets are used.
"""
from pathlib import Path
import json
import math
import random
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT / 'assets/snowyrails'
TEX, MODEL, STATE, ITEM = (A / 'textures/block', A / 'models/block', A / 'blockstates', A / 'models/item')
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for folder in (TEX, MODEL, STATE, ITEM, LOOT):
    folder.mkdir(parents=True, exist_ok=True)
PREFIX = 'third_station_'
rng = random.Random(330031)
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'


def save(image, name):
    image.save(TEX / (PREFIX + name + '.png'))


def text_center(draw, xy, text, font, fill, anchor='mm'):
    draw.text(xy, text, font=font, fill=fill, anchor=anchor, stroke_width=0)


def wear(draw, width, height, count, color=(80, 68, 54, 120), inset=2):
    for _ in range(count):
        x = rng.randrange(inset, width - inset)
        y = rng.randrange(inset, height - inset)
        draw.line((x, y, min(width - inset, x + rng.randint(1, 3)), y), fill=color, width=1)


# Worn line paint is part of the asphalt top, so roads remain walkable and flat.
for name in ('road_line', 'road_zebra'):
    im = Image.new('RGBA', (64, 64)); pixels = im.load()
    for y in range(64):
        for x in range(64):
            n = rng.randint(-9, 9)
            pixels[x, y] = (47 + n, 52 + n, 52 + n, 255)
    d = ImageDraw.Draw(im)
    if name == 'road_line':
        d.rectangle((28, 0, 35, 63), fill=(194, 198, 184, 255))
        d.line((28, 0, 28, 63), fill=(137, 146, 137, 255))
        d.line((35, 0, 35, 63), fill=(151, 156, 145, 255))
        for _ in range(35):
            x, y = rng.randint(28, 35), rng.randrange(64)
            d.point((x, y), fill=(99, 105, 98, 255))
    else:
        for y in (7, 28, 49):
            d.rectangle((0, y, 63, y + 9), fill=(196, 200, 188, 255))
            d.line((0, y, 63, y), fill=(144, 151, 144, 255))
            for _ in range(26):
                x, yy = rng.randrange(64), y + rng.randrange(10)
                d.point((x, yy), fill=(105, 110, 103, 255))
    save(im, name)

# A rubber tyre with separate tread, pressed-steel rim, bolt holes and hub.
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
d.ellipse((2, 2, 61, 61), fill=(22, 26, 28, 255), outline=(5, 7, 8, 255), width=2)
d.ellipse((5, 5, 58, 58), outline=(45, 49, 49, 255), width=2)
d.ellipse((8, 8, 55, 55), fill=(31, 35, 36, 255), outline=(13, 17, 18, 255), width=2)
for a in range(0, 360, 15):
    t = math.radians(a)
    d.line((32 + 25 * math.cos(t), 32 + 25 * math.sin(t),
            32 + 29 * math.cos(t), 32 + 29 * math.sin(t)), fill=(54, 57, 56, 255), width=1)
d.ellipse((14, 14, 49, 49), fill=(112, 116, 113, 255), outline=(64, 70, 69, 255), width=2)
d.ellipse((18, 18, 45, 45), fill=(83, 90, 89, 255), outline=(164, 165, 150, 255), width=1)
for a in range(0, 360, 45):
    t = math.radians(a)
    x, y = round(32 + 10 * math.cos(t)), round(32 + 10 * math.sin(t))
    d.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(41, 47, 47, 255))
    d.point((x - 1, y - 1), fill=(155, 160, 151, 255))
d.ellipse((25, 25, 38, 38), fill=(144, 149, 143, 255), outline=(62, 68, 67, 255), width=2)
d.ellipse((28, 28, 35, 35), fill=(91, 96, 92, 255), outline=(190, 190, 173, 255))
for x, y in [(16, 21), (42, 40), (25, 47), (48, 25)]: d.point((x, y), fill=(140, 85, 55, 255))
save(im, 'car_wheel')

# Grille and number plate, designed for the middle block of a three-wide front.
im = Image.new('RGBA', (64, 64), (55, 60, 58, 255)); d = ImageDraw.Draw(im)
d.rectangle((2, 4, 61, 60), fill=(44, 48, 47, 255), outline=(115, 119, 112, 255), width=2)
d.rectangle((5, 7, 58, 35), fill=(17, 22, 23, 255), outline=(161, 163, 151, 255), width=2)
for y in (12, 17, 22, 27, 32): d.line((8, y, 56, y), fill=(126, 133, 126, 255), width=2)
for x in (9, 25, 41, 55): d.line((x, 8, x, 34), fill=(60, 67, 65, 255), width=1)
d.rectangle((9, 40, 55, 55), fill=(211, 211, 193, 255), outline=(39, 43, 42, 255), width=1)
text_center(d, (32, 47), 'А 047 КМ', ImageFont.truetype(FONT, 8), (22, 25, 23, 255))
d.rectangle((2, 57, 61, 62), fill=(129, 133, 125, 255)); d.line((2, 58, 61, 58), fill=(194, 193, 178, 255))
wear(d, 64, 64, 13, (101, 69, 48, 255))
save(im, 'car_grille')

# Round headlight and amber indicator (unlit), with a scuffed metal surround.
im = Image.new('RGBA', (64, 64), (64, 68, 65, 255)); d = ImageDraw.Draw(im)
d.rectangle((2, 3, 61, 59), fill=(79, 83, 78, 255), outline=(145, 148, 139, 255), width=2)
d.ellipse((7, 10, 49, 52), fill=(36, 42, 42, 255), outline=(178, 181, 168, 255), width=3)
d.ellipse((12, 15, 44, 47), fill=(181, 190, 183, 255), outline=(103, 113, 110, 255), width=2)
for x in range(16, 43, 5): d.line((x, 18, x, 44), fill=(141, 154, 151, 255))
d.arc((15, 17, 40, 42), 175, 270, fill=(239, 238, 215, 255), width=2)
d.rectangle((51, 20, 58, 42), fill=(153, 94, 38, 255), outline=(67, 58, 45, 255))
d.line((52, 24, 57, 24), fill=(217, 163, 75, 255)); d.rectangle((2, 56, 61, 62), fill=(129, 132, 125, 255))
wear(d, 64, 64, 8, (97, 67, 47, 255)); save(im, 'car_headlight')

# Tail lens: red / amber / reverse light in a dark metal surround.
im = Image.new('RGBA', (64, 64), (69, 71, 65, 255)); d = ImageDraw.Draw(im)
d.rectangle((3, 7, 60, 52), fill=(38, 42, 40, 255), outline=(161, 162, 149, 255), width=2)
for top, bottom, color in [(11, 27, (111, 36, 31, 255)), (29, 38, (157, 91, 35, 255)), (40, 48, (155, 163, 154, 255))]:
    d.rectangle((7, top, 56, bottom), fill=color, outline=(28, 31, 29, 255))
    d.line((9, top + 2, 54, top + 2), fill=tuple(min(255, c + 35) for c in color[:3]) + (255,))
d.rectangle((2, 56, 61, 62), fill=(130, 133, 125, 255)); wear(d, 64, 64, 8, (98, 68, 48, 255))
save(im, 'car_taillight')

im = Image.new('RGBA', (64, 64), (74, 78, 73, 255)); d = ImageDraw.Draw(im)
d.rectangle((3, 4, 60, 54), fill=(69, 75, 71, 255), outline=(125, 132, 123, 255), width=2)
d.line((7, 12, 56, 12), fill=(138, 143, 131, 255), width=2)
d.rectangle((10, 32, 54, 49), fill=(210, 211, 194, 255), outline=(35, 40, 37, 255))
text_center(d, (32, 40), 'А 047 КМ', ImageFont.truetype(FONT, 8), (22, 25, 23, 255))
d.rectangle((2, 56, 61, 62), fill=(134, 137, 128, 255)); d.line((2, 57, 61, 57), fill=(198, 199, 183, 255))
wear(d, 64, 64, 10, (108, 69, 49, 255)); save(im, 'car_rear')

# Transparent decal: door seams and chrome handle overlay any body colour.
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
d.line((4, 3, 4, 61), fill=(29, 32, 30, 170), width=2)
d.line((59, 3, 59, 61), fill=(29, 32, 30, 170), width=2)
d.line((4, 58, 59, 58), fill=(37, 40, 37, 150), width=1)
d.rounded_rectangle((30, 14, 49, 20), radius=2, fill=(44, 47, 44, 235), outline=(192, 193, 181, 255), width=1)
d.line((33, 15, 46, 15), fill=(236, 235, 218, 255), width=1)
d.line((10, 46, 20, 45, 24, 47), fill=(140, 99, 70, 180), width=1)
d.line((42, 54, 49, 53), fill=(181, 160, 137, 200), width=1)
save(im, 'car_door_detail')

# Faded medical-van insignia on a transparent panel, not a luminous lamp.
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
d.rectangle((25, 9, 38, 54), fill=(150, 40, 35, 255))
d.rectangle((9, 25, 54, 38), fill=(150, 40, 35, 255))
d.line((26, 10, 37, 10), fill=(200, 82, 69, 255))
for x, y in [(27, 18), (35, 47), (14, 29), (49, 36), (31, 33)]:
    d.point((x, y), fill=(107, 47, 41, 255))
save(im, 'ambulance_cross')

# Russian pedestrian-crossing sign (blue square, white triangle, black walker/zebra).
im = Image.new('RGBA', (64, 64), (238, 239, 231, 255)); d = ImageDraw.Draw(im)
d.rectangle((2, 2, 61, 61), fill=(26, 77, 145, 255), outline=(181, 191, 190, 255), width=1)
d.polygon([(32, 8), (57, 54), (7, 54)], fill=(235, 237, 231, 255), outline=(205, 210, 201, 255))
d.ellipse((29, 17, 35, 23), fill=(21, 24, 23, 255))
d.line((31, 24, 27, 34, 33, 38), fill=(21, 24, 23, 255), width=4)
d.line((29, 27, 22, 30), fill=(21, 24, 23, 255), width=3)
d.line((32, 27, 39, 32), fill=(21, 24, 23, 255), width=3)
d.line((28, 33, 23, 42), fill=(21, 24, 23, 255), width=3)
d.line((33, 37, 39, 43), fill=(21, 24, 23, 255), width=3)
for x in (15, 24, 33, 42): d.polygon([(x, 47), (x + 5, 47), (x + 2, 51), (x - 3, 51)], fill=(23, 27, 26, 255))
save(im, 'pedestrian_sign')

# Octagonal STOP and the white/yellow diamond of the priority-road sign.
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
octagon = [(19, 2), (45, 2), (61, 19), (61, 45), (45, 61), (19, 61), (2, 45), (2, 19)]
d.polygon(octagon, fill=(229, 232, 224, 255))
d.polygon([(21, 6), (43, 6), (57, 21), (57, 43), (43, 57), (21, 57), (6, 43), (6, 21)], fill=(166, 38, 33, 255))
text_center(d, (32, 32), 'STOP', ImageFont.truetype(FONT, 17), (241, 240, 226, 255))
save(im, 'stop_sign')
im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
d.polygon([(32, 1), (63, 32), (32, 63), (1, 32)], fill=(34, 39, 37, 255))
d.polygon([(32, 4), (60, 32), (32, 60), (4, 32)], fill=(235, 237, 228, 255))
d.polygon([(32, 10), (54, 32), (32, 54), (10, 32)], fill=(214, 171, 45, 255))
d.polygon([(32, 14), (50, 32), (32, 50), (14, 32)], outline=(233, 200, 91, 255), width=1)
save(im, 'main_road_sign')

# Three visibly coloured, explicitly unlit signal lenses with individual hoods.
im = Image.new('RGBA', (64, 64), (28, 33, 32, 255)); d = ImageDraw.Draw(im)
d.rectangle((3, 1, 60, 62), fill=(23, 27, 27, 255), outline=(87, 92, 88, 255), width=2)
for cy, colour in [(12, (138, 38, 32)), (32, (164, 112, 32)), (52, (39, 103, 61))]:
    d.ellipse((20, cy - 9, 44, cy + 9), fill=(7, 9, 9, 255), outline=(65, 68, 62, 255), width=1)
    d.ellipse((24, cy - 7, 40, cy + 7), fill=colour + (255,), outline=(13, 16, 15, 255))
    d.arc((26, cy - 5, 38, cy + 5), 190, 270, fill=tuple(min(255, c + 52) for c in colour) + (255,), width=2)
    d.line((18, cy - 9, 46, cy - 9), fill=(7, 9, 9, 255), width=2)
save(im, 'traffic_light')

# Two-block fictional storefronts; lettering is part of the art and also exists
# as actual synchronised sign text below the board in the generated city.
im = Image.new('RGBA', (128, 64), (34, 70, 47, 255)); d = ImageDraw.Draw(im)
d.rectangle((1, 1, 126, 62), fill=(38, 78, 52, 255), outline=(177, 184, 158, 255), width=2)
d.rectangle((4, 5, 123, 9), fill=(150, 49, 38, 255))
d.rectangle((4, 54, 123, 59), fill=(150, 49, 38, 255))
text_center(d, (64, 25), 'ШЕСТЁРОЧКА', ImageFont.truetype(FONT, 14), (237, 236, 216, 255))
text_center(d, (64, 44), 'ПРОДУКТЫ', ImageFont.truetype(FONT, 11), (208, 220, 197, 255))
for x, y in [(7, 12), (120, 12), (8, 50), (119, 50)]: d.point((x, y), fill=(196, 171, 122, 255))
save(im, 'six_sign')
im = Image.new('RGBA', (128, 64), (83, 61, 43, 255)); d = ImageDraw.Draw(im)
d.rectangle((1, 1, 126, 62), fill=(84, 60, 42, 255), outline=(184, 172, 142, 255), width=2)
d.rectangle((4, 4, 123, 31), fill=(216, 177, 69, 255))
text_center(d, (64, 18), 'ЖЁЛТОЕ', ImageFont.truetype(FONT, 17), (73, 51, 34, 255))
text_center(d, (64, 46), 'КОРИЧНЕВОЕ', ImageFont.truetype(FONT, 15), (235, 215, 167, 255))
for x, y in [(6, 8), (120, 8), (7, 57), (120, 57)]: d.point((x, y), fill=(120, 91, 65, 255))
save(im, 'yellow_brown_sign')


def save_json(path, obj):
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def faces(texture):
    return {name: {'texture': texture} for name in ('north', 'south', 'east', 'west', 'up', 'down')}


def cube(a, b, texture):
    return {'from': a, 'to': b, 'faces': faces(texture)}


def plate_model(name, transparent=False):
    f = {'north': {'texture': '#face', 'uv': [0, 0, 16, 16]}}
    if not transparent:
        for side in ('south', 'east', 'west', 'up', 'down'): f[side] = {'texture': '#frame'}
    else:
        # A double-sided face with transparent corners; no solid backing rectangle.
        f['south'] = {'texture': '#face', 'uv': [0, 0, 16, 16]}
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': {'particle': 'snowyrails:block/district_rust', 'face': 'snowyrails:block/' + PREFIX + name,
                         'frame': 'snowyrails:block/district_rust'},
            'elements': [{'from': [1, 1, 14.5], 'to': [15, 15, 16], 'faces': f}]}


names = ('road_line', 'road_zebra', 'car_wheel', 'car_grille', 'car_headlight', 'car_taillight', 'car_rear',
         'car_door_detail', 'ambulance_cross', 'pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light', 'six_sign', 'yellow_brown_sign')
for name in names:
    id = PREFIX + name
    if name in ('road_line', 'road_zebra'):
        model = {'parent': 'minecraft:block/cube_bottom_top',
                 'textures': {'side': 'snowyrails:block/district_asphalt',
                              'bottom': 'snowyrails:block/district_asphalt',
                              'top': 'snowyrails:block/' + id}}
        save_json(MODEL / (id + '.json'), model)
    elif name == 'car_wheel':
        wheel_faces = faces('#rubber')
        for face in ('north', 'south'): wheel_faces[face] = {'texture': '#wheel', 'uv': [0, 0, 16, 16]}
        model = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                 'textures': {'particle': 'snowyrails:block/' + id, 'wheel': 'snowyrails:block/' + id,
                              'rubber': 'minecraft:block/black_concrete', 'metal': 'snowyrails:block/prop_silver'},
                 'elements': [{'from': [1, 0, 4], 'to': [15, 15, 12], 'faces': wheel_faces},
                              cube([7, 6, 3.5], [9, 9, 4], '#metal')]}
        save_json(MODEL / (id + '.json'), model)
    elif name == 'traffic_light':
        fs = faces('#frame'); fs['north'] = {'texture': '#face', 'uv': [0, 0, 16, 16]}
        model = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                 'textures': {'particle': 'snowyrails:block/district_rust', 'face': 'snowyrails:block/' + id,
                              'frame': 'minecraft:block/black_concrete'},
                 'elements': [{'from': [3, 0, 11], 'to': [13, 16, 16], 'faces': fs}]}
        for y in (2, 7, 12): model['elements'].append(cube([3, y + 1, 9], [13, y + 2, 11], '#frame'))
        save_json(MODEL / (id + '.json'), model)
    elif name in ('six_sign', 'yellow_brown_sign'):
        for right in (False, True):
            side = 'right' if right else 'left'
            start, end = (8, 16) if right else (0, 8)
            fs = faces('#frame'); fs['north'] = {'texture': '#face', 'uv': [start, 0, end, 16]}
            model = {'parent': 'minecraft:block/block',
                     'textures': {'particle': 'snowyrails:block/' + id, 'face': 'snowyrails:block/' + id,
                                  'frame': 'snowyrails:block/district_rust'},
                     'elements': [{'from': [0, 1, 15], 'to': [16, 15, 16], 'faces': fs}]}
            save_json(MODEL / (id + '_' + side + '.json'), model)
    else:
        save_json(MODEL / (id + '.json'), plate_model(name, name in ('car_door_detail', 'ambulance_cross', 'stop_sign', 'main_road_sign')))

    variants = {}
    for direction, rotation in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        if name in ('six_sign', 'yellow_brown_sign'):
            for right in (False, True):
                key = f'facing={direction},right={str(right).lower()}'
                variants[key] = {'model': 'snowyrails:block/' + id + ('_right' if right else '_left'), 'y': rotation}
        else:
            variants['facing=' + direction] = {'model': 'snowyrails:block/' + id, 'y': rotation}
    save_json(STATE / (id + '.json'), {'variants': variants})
    item_model = id + '_left' if name in ('six_sign', 'yellow_brown_sign') else id
    save_json(ITEM / (id + '.json'), {'parent': 'snowyrails:block/' + item_model})
    save_json(LOOT / (id + '.json'), {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + id}],
         'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
