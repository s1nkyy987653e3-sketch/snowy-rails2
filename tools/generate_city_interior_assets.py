#!/usr/bin/env python3
"""Original Station 3 shop / school furnishings, authored as pixel art and 3D models.

The generated assets are committed; Pillow is needed only to regenerate them.
Models use Snowy Rails textures, not copied Minecraft workstations or shelves.
Every object is independently directional and has its own item and loot model.
"""
from pathlib import Path
import json
import random
from PIL import Image, ImageDraw, ImageFont
from city_model_parts import make_stock_textures, stocked_shelf

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = ROOT / 'assets/snowyrails'
TEX, MODEL, STATE, ITEM = (ASSETS / 'textures/block', ASSETS / 'models/block',
                           ASSETS / 'blockstates', ASSETS / 'models/item')
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for p in (TEX, MODEL, STATE, ITEM, LOOT): p.mkdir(parents=True, exist_ok=True)
P = 'third_station_'
make_stock_textures(TEX)
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'

# Each shop keeps its own item icon. The in-world shelves use separately
# modelled merchandise, deep partitions and a solid, light-coloured back.
DISPLAY_NAMES = (
    'display_bread', 'display_produce', 'display_tools', 'display_magazines',
    'display_books', 'display_flowers', 'display_clothes', 'display_toys',
    'display_electronics', 'display_meat', 'display_fish', 'display_watches',
    'display_post', 'display_cafe', 'display_medical', 'display_parcels',
    'display_kitchen',
)
COUNTERS = ('shop_counter', 'pharmacy_counter', 'pickup_counter')
SMALL = ('pickup_terminal', 'pickup_parcel', 'first_aid_kit', 'fitting_curtain', 'fitting_mirror', 'school_blackboard',
         'school_desk', 'school_chair', 'fluorescent_fixture', 'rug_red', 'rug_green', 'rug_blue')
SURFACES = ('pickup_wall', 'pickup_tile', 'pharmacy_tile')
NAMES = DISPLAY_NAMES + COUNTERS + SMALL + SURFACES


def save_image(image, name):
    image.save(TEX / (P + name + '.png'))


def jwrite(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def shade(color, n):
    return tuple(max(0, min(255, c + n)) for c in color) + (255,)


def grain(draw, seed, color, count=45):
    rng = random.Random(seed)
    for _ in range(count):
        x, y = rng.randrange(3, 61), rng.randrange(3, 61)
        draw.line((x, y, min(61, x + rng.randrange(1, 4)), y), fill=shade(color, rng.randint(-15, 15)))


def centered(draw, xy, text, size, color, max_width=56):
    while size > 6:
        font = ImageFont.truetype(FONT, size)
        if draw.textlength(text, font=font) <= max_width: break
        size -= 1
    draw.text(xy, text, font=font, fill=color, anchor='mm')


def draw_good(d, kind, x, y, i):
    """A 14 by 15 pixel object with hand-drawn highlights and silhouettes."""
    ink = (29, 32, 30, 255)
    if kind == 'bread':
        d.rounded_rectangle((x + 1, y + 4, x + 13, y + 12), radius=3,
                            fill=shade((188, 135, 75), (i % 3 - 1) * 13), outline=ink)
        for k in (4, 8): d.line((x + k, y + 5, x + k + 2, y + 7), fill=(236, 193, 130, 255))
    elif kind == 'produce':
        d.rectangle((x, y + 8, x + 13, y + 13), fill=(119, 78, 43, 255), outline=ink)
        for j in range(4):
            xx, yy = x + 2 + (j % 2) * 6, y + 4 + (j // 2) * 4
            col = [(183, 63, 44), (201, 158, 53), (80, 139, 61), (203, 105, 45)][(i + j) % 4]
            d.ellipse((xx, yy, xx + 5, yy + 5), fill=col + (255,), outline=ink)
            d.point((xx + 1, yy + 1), fill=(232, 222, 167, 255))
    elif kind == 'tools':
        col = (183, 184, 165, 255)
        d.line((x + 3, y + 12, x + 10, y + 4), fill=ink, width=4)
        d.line((x + 3, y + 12, x + 10, y + 4), fill=col, width=2)
        d.arc((x + 7, y + 1, x + 13, y + 7), 25, 290, fill=col, width=2)
        d.ellipse((x + 1, y + 10, x + 5, y + 14), outline=col)
    elif kind in ('magazines', 'books'):
        cols = ((142, 70, 55), (65, 101, 113), (165, 137, 78), (97, 109, 71), (123, 85, 110))
        for j in range(3):
            col = cols[(i + j) % len(cols)]
            d.rectangle((x + 1 + j * 4, y + 2 + (j & 1), x + 4 + j * 4, y + 13), fill=col + (255,), outline=ink)
            d.line((x + 2 + j * 4, y + 5, x + 3 + j * 4, y + 5), fill=(231, 215, 176, 255))
        if kind == 'magazines': d.line((x + 1, y + 9, x + 12, y + 9), fill=(220, 204, 170, 255))
    elif kind == 'flowers':
        d.polygon([(x + 4, y + 9), (x + 11, y + 9), (x + 10, y + 13), (x + 5, y + 13)],
                  fill=(165, 101, 72, 255), outline=ink)
        for k in (5, 8, 10): d.line((x + 7, y + 10, x + k, y + 4), fill=(87, 143, 79, 255))
        for j, k in enumerate((5, 8, 10)):
            col = ((211, 130, 129), (223, 201, 147), (177, 100, 155))[(i + j) % 3]
            d.ellipse((x + k - 2, y + 2, x + k + 2, y + 6), fill=col + (255,), outline=ink)
    elif kind == 'clothes':
        col = ((117, 82, 122), (85, 113, 139), (173, 122, 99), (146, 144, 118))[(i % 4)]
        d.polygon([(x + 1, y + 5), (x + 4, y + 2), (x + 6, y + 3), (x + 8, y + 3),
                   (x + 10, y + 2), (x + 13, y + 5), (x + 11, y + 7), (x + 11, y + 13),
                   (x + 3, y + 13), (x + 3, y + 7)], fill=col + (255,), outline=ink)
        d.line((x + 6, y + 3, x + 7, y + 5, x + 8, y + 3), fill=(216, 206, 186, 255))
    elif kind == 'toys':
        if i % 2:
            d.rounded_rectangle((x + 1, y + 6, x + 13, y + 11), radius=2,
                                fill=(185, 72, 56, 255), outline=ink)
            d.ellipse((x + 2, y + 10, x + 5, y + 13), fill=ink); d.ellipse((x + 9, y + 10, x + 12, y + 13), fill=ink)
            d.rectangle((x + 4, y + 4, x + 9, y + 7), fill=(89, 135, 151, 255), outline=ink)
        else:
            d.rectangle((x + 2, y + 4, x + 12, y + 13), fill=(203, 154, 67, 255), outline=ink)
            d.rectangle((x + 4, y + 6, x + 10, y + 11), fill=(92, 132, 151, 255))
            d.point((x + 6, y + 8), fill=(239, 222, 180, 255))
    elif kind == 'electronics':
        d.rectangle((x + 1, y + 3, x + 13, y + 12), fill=(72, 76, 70, 255), outline=ink)
        d.ellipse((x + 2, y + 5, x + 7, y + 10), fill=(38, 42, 41, 255), outline=(165, 169, 151, 255))
        d.rectangle((x + 8, y + 5, x + 12, y + 7), fill=(155, 167, 143, 255))
        d.point((x + 10, y + 10), fill=(215, 200, 150, 255))
    elif kind == 'meat':
        d.ellipse((x + 1, y + 4, x + 13, y + 12), fill=(155, 64, 59, 255), outline=(235, 195, 170, 255))
        d.line((x + 4, y + 7, x + 9, y + 9), fill=(229, 177, 156, 255), width=2)
    elif kind == 'fish':
        d.polygon([(x + 1, y + 8), (x + 5, y + 4), (x + 10, y + 5), (x + 13, y + 2),
                   (x + 12, y + 8), (x + 13, y + 12), (x + 9, y + 10), (x + 5, y + 12)],
                  fill=(147, 178, 179, 255), outline=ink)
        d.point((x + 4, y + 7), fill=(21, 28, 29, 255)); d.line((x + 6, y + 6, x + 9, y + 6), fill=(216, 224, 206, 255))
    elif kind == 'watches':
        d.ellipse((x + 3, y + 2, x + 11, y + 11), fill=(215, 199, 155, 255), outline=ink, width=1)
        d.line((x + 7, y + 4, x + 7, y + 7, x + 10, y + 8), fill=ink)
        d.line((x + 5, y + 12, x + 9, y + 12), fill=(180, 145, 83, 255))
    elif kind in ('post', 'parcels'):
        d.rectangle((x + 1, y + 3, x + 13, y + 12), fill=(173, 137, 93, 255), outline=ink)
        d.line((x + 7, y + 3, x + 7, y + 12), fill=(220, 199, 157, 255), width=2)
        d.rectangle((x + 2, y + 5, x + 5, y + 8), fill=(229, 220, 193, 255))
        if kind == 'post': d.line((x + 2, y + 5, x + 4, y + 7, x + 6, y + 5), fill=(88, 92, 86, 255))
    elif kind in ('cafe', 'kitchen'):
        if kind == 'kitchen' and i % 2:
            d.rectangle((x + 1, y + 3, x + 13, y + 12), fill=(103, 108, 96, 255), outline=ink)
            d.ellipse((x + 3, y + 5, x + 11, y + 11), outline=(192, 192, 170, 255), width=2)
        else:
            d.rectangle((x + 2, y + 6, x + 10, y + 12), fill=(222, 216, 189, 255), outline=ink)
            d.arc((x + 8, y + 6, x + 14, y + 11), 270, 90, fill=(222, 216, 189, 255), width=2)
            d.line((x + 1, y + 13, x + 12, y + 13), fill=(220, 205, 172, 255))
    elif kind == 'medical':
        d.rectangle((x + 1, y + 3, x + 13, y + 12), fill=(224, 231, 216, 255), outline=(73, 104, 88, 255))
        d.rectangle((x + 6, y + 4, x + 8, y + 11), fill=(159, 59, 52, 255))
        d.rectangle((x + 3, y + 6, x + 11, y + 8), fill=(159, 59, 52, 255))


def make_display(name, n):
    kind = name.removeprefix('display_')
    base = (64 + (n * 7) % 15, 55 + (n * 3) % 14, 48 + (n * 5) % 12)
    im = Image.new('RGBA', (64, 64), base + (255,)); d = ImageDraw.Draw(im)
    grain(d, 2200 + n, base)
    for row in range(3):
        top = 2 + row * 20
        d.rectangle((3, top, 60, top + 17), fill=shade(base, -15), outline=shade(base, 12))
        for col in range(3): draw_good(d, kind, 7 + 18 * col, top + 1, row * 3 + col)
        d.rectangle((2, top + 16, 61, top + 19), fill=shade(base, 40), outline=shade(base, -18))
    save_image(im, name)


for i, name in enumerate(DISPLAY_NAMES):
    make_display(name, i)
    # Legacy goods atlases are retained for compatibility with resource packs;
    # in-world products are now solid multi-part geometry.
    goods = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); gd = ImageDraw.Draw(goods)
    for row in range(2):
        for col in range(3):
            draw_good(gd, name.removeprefix('display_'), 7 + 18 * col, 5 + 30 * row, row * 3 + col)
    save_image(goods, name + '_goods')

# A lighter, deliberately neutral case makes the colourful goods legible in a
# dim room. Edge material provides a little physical depth to each object.
im = Image.new('RGBA', (64, 64), (133, 108, 78, 255)); d = ImageDraw.Draw(im)
for y in (0, 16, 32, 48):
    d.line((0, y, 63, y), fill=(88, 70, 53, 255), width=2)
    d.line((0, y + 2, 63, y + 2), fill=(166, 139, 102, 255))
grain(d, 1985, (133, 108, 78), 120); save_image(im, 'shelf_wood')
im = Image.new('RGBA', (64, 64), (143, 133, 110, 255)); d = ImageDraw.Draw(im)
grain(d, 1986, (143, 133, 110), 90)
d.rectangle((1, 1, 62, 62), outline=(111, 100, 80, 255), width=2)
save_image(im, 'stock_side')

for i, name in enumerate(COUNTERS):
    base = ((133, 111, 87), (205, 218, 201), (107, 43, 118))[i]
    im = Image.new('RGBA', (64, 64), base + (255,)); d = ImageDraw.Draw(im); grain(d, 331 + i, base, 75)
    d.rectangle((2, 2, 61, 61), outline=shade(base, -45), width=2)
    d.rectangle((5, 7, 58, 54), outline=shade(base, 35), width=2)
    d.rectangle((7, 8, 56, 12), fill=shade(base, 20))
    if name == 'pharmacy_counter':
        d.rectangle((29, 20, 35, 43), fill=(145, 53, 51, 255)); d.rectangle((20, 28, 44, 35), fill=(145, 53, 51, 255))
        centered(d, (32, 50), 'АПТЕКА', 7, (53, 100, 73, 255))
    elif name == 'pickup_counter':
        # Unlettered berry emblem: adjacent counter modules join without
        # repeating the same shop name on every face.
        d.rectangle((7, 16, 56, 48), outline=(183, 110, 171, 255), width=2)
        for x, y in ((25, 26), (33, 26), (29, 33), (37, 33), (33, 40)):
            d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(225, 145, 198, 255), outline=(66, 31, 77, 255))
        d.line((30, 21, 35, 16, 39, 18), fill=(146, 178, 122, 255), width=2)
    else:
        d.rectangle((9, 18, 54, 46), fill=(169, 151, 126, 255), outline=shade(base, -40), width=2)
        d.line((12, 22, 51, 22), fill=(208, 190, 162, 255))
    save_image(im, name)

# Parcel and terminal are objects, not textured full cubes. The parcel has an
# original shipping label; the terminal has a visible screen facing the aisle.
im = Image.new('RGBA', (64, 64), (179, 141, 94, 255)); d = ImageDraw.Draw(im); grain(d, 711, (179, 141, 94), 75)
d.rectangle((1, 1, 62, 62), outline=(104, 79, 55, 255), width=2)
d.rectangle((28, 2, 35, 61), fill=(220, 200, 155, 255)); d.rectangle((7, 16, 25, 36), fill=(230, 224, 200, 255), outline=(102, 92, 74, 255))
for x in (9, 11, 14, 16, 19, 21, 23): d.line((x, 26, x, 32), fill=(56, 55, 47, 255))
save_image(im, 'pickup_parcel')
im = Image.new('RGBA', (64, 64), (220, 224, 210, 255)); d = ImageDraw.Draw(im); grain(d, 713, (220, 224, 210), 70)
d.rectangle((2, 2, 61, 61), outline=(116, 136, 122, 255), width=3)
d.rectangle((27, 15, 37, 49), fill=(163, 53, 49, 255)); d.rectangle((15, 27, 49, 37), fill=(163, 53, 49, 255))
save_image(im, 'first_aid_kit')
im = Image.new('RGBA', (64, 64), (50, 54, 61, 255)); d = ImageDraw.Draw(im); grain(d, 912, (50, 54, 61), 55)
d.rounded_rectangle((3, 3, 60, 48), radius=3, fill=(27, 31, 37, 255), outline=(141, 148, 148, 255), width=2)
d.rectangle((8, 8, 55, 42), fill=(77, 54, 101, 255)); d.rectangle((12, 12, 51, 18), fill=(194, 132, 184, 255))
centered(d, (31, 28), 'ЯГОДЫ', 9, (238, 221, 230, 255)); d.rectangle((25, 50, 39, 60), fill=(94, 99, 99, 255))
save_image(im, 'pickup_terminal')
# Full-height folded fabric. The rail is geometry, not baked into every face.
im = Image.new('RGBA', (64, 64), (122, 67, 132, 255)); d = ImageDraw.Draw(im)
for x in range(0, 64, 8):
    d.rectangle((x, 0, x + 2, 63), fill=(87, 43, 103, 255))
    d.line((x + 4, 0, x + 4, 63), fill=(164, 99, 168, 255), width=2)
    d.line((x + 7, 0, x + 7, 63), fill=(109, 54, 122, 255))
for y in range(4, 64, 12):
    d.line((1, y, 62, y), fill=(128, 73, 138, 255), width=1)
for x, y in ((11, 17), (44, 29), (27, 49), (57, 53)):
    d.line((x, y, x + 1, y + 5), fill=(144, 83, 150, 255))
save_image(im, 'fitting_curtain')
# The changing room has an unlettered framed mirror mounted on an opaque wall.
im = Image.new('RGBA', (64, 64), (91, 78, 70, 255)); d = ImageDraw.Draw(im)
d.rectangle((4, 2, 59, 61), fill=(132, 120, 102, 255), outline=(62, 53, 49, 255), width=3)
d.rectangle((9, 7, 54, 56), fill=(139, 173, 176, 255), outline=(70, 91, 94, 255), width=2)
d.polygon([(11, 11), (35, 8), (14, 38), (11, 40)], fill=(183, 204, 200, 255))
d.line((16, 50, 41, 15), fill=(169, 194, 193, 255), width=2)
d.line((47, 11, 47, 49), fill=(110, 146, 151, 255))
save_image(im, 'fitting_mirror')
im = Image.new('RGBA', (64, 64), (42, 76, 62, 255)); d = ImageDraw.Draw(im); grain(d, 517, (42, 76, 62), 80)
d.rectangle((1, 1, 62, 62), outline=(163, 132, 91, 255), width=3)
centered(d, (32, 14), '2 + 2 = 4', 9, (222, 227, 209, 255)); centered(d, (32, 29), 'А Б В', 11, (220, 226, 206, 255))
d.line((14, 45, 50, 45), fill=(185, 204, 190, 255), width=1); d.line((19, 50, 46, 37), fill=(219, 227, 207, 255), width=1)
save_image(im, 'school_blackboard')
for i, name in enumerate(('school_desk', 'school_chair')):
    base = (157, 123, 83) if i == 0 else (129, 99, 70)
    im = Image.new('RGBA', (64, 64), base + (255,)); d = ImageDraw.Draw(im); grain(d, 415 + i, base, 200)
    for y in (10, 23, 36, 50): d.line((0, y, 63, y), fill=shade(base, -12))
    d.rectangle((1, 1, 62, 62), outline=shade(base, -28), width=2)
    save_image(im, name)
im = Image.new('RGBA', (64, 64), (177, 183, 169, 255)); d = ImageDraw.Draw(im); grain(d, 632, (177, 183, 169), 100)
d.rectangle((2, 8, 61, 55), fill=(192, 197, 182, 255), outline=(91, 102, 95, 255), width=2)
d.rounded_rectangle((5, 22, 58, 40), radius=6, fill=(224, 224, 207, 255), outline=(130, 140, 128, 255), width=2)
d.line((12, 26, 51, 26), fill=(236, 235, 218, 255), width=2)
save_image(im, 'fluorescent_fixture')
for i, (name, base) in enumerate((('rug_red', (123, 52, 52)), ('rug_green', (65, 104, 82)), ('rug_blue', (63, 82, 120)))):
    im = Image.new('RGBA', (64, 64), base + (255,)); d = ImageDraw.Draw(im); grain(d, 2020 + i, base, 200)
    d.rectangle((2, 2, 61, 61), outline=(198, 170, 121, 255), width=2)
    d.rectangle((6, 6, 57, 57), outline=shade(base, 38), width=2)
    d.polygon([(32, 12), (49, 32), (32, 52), (15, 32)], outline=(205, 182, 143, 255), width=2)
    d.polygon([(32, 20), (42, 32), (32, 44), (22, 32)], outline=shade(base, 55), width=2)
    for x in range(11, 56, 8): d.line((x, 2, x, 5), fill=(217, 200, 161, 255))
    save_image(im, name)

# Branded pickup partition and distinct shop floor tiles are real mod blocks,
# rather than vanilla wool/concrete pretending to be interior furniture.
im = Image.new('RGBA', (64, 64), (103, 48, 114, 255)); d = ImageDraw.Draw(im); grain(d, 221, (103, 48, 114), 150)
for x in (0, 16, 32, 48):
    d.line((x, 0, x, 63), fill=(70, 35, 78, 255), width=2)
    d.line((x + 2, 0, x + 2, 63), fill=(139, 68, 146, 255))
d.rectangle((0, 42, 63, 48), fill=(172, 76, 151, 255))
d.line((0, 43, 63, 43), fill=(209, 125, 184, 255))
save_image(im, 'pickup_wall')
for i, (name, light, dark) in enumerate((('pickup_tile', (186, 177, 190), (133, 116, 140)),
                                          ('pharmacy_tile', (214, 222, 212), (165, 190, 176)))):
    im = Image.new('RGBA', (64, 64), light + (255,)); d = ImageDraw.Draw(im)
    for y in range(0, 64, 16):
        for x in range(0, 64, 16):
            col = light if (x // 16 + y // 16) % 2 == 0 else dark
            d.rectangle((x, y, x + 15, y + 15), fill=col + (255,), outline=shade(dark, -20))
            d.line((x + 2, y + 2, x + 13, y + 2), fill=shade(col, 12))
    grain(d, 253 + i, dark, 75); save_image(im, name)


def faces(texture):
    return {face: {'texture': texture} for face in ('north', 'south', 'east', 'west', 'up', 'down')}


def cube(a, b, tex):
    return {'from': a, 'to': b, 'faces': faces(tex)}


def illustrated(a, b, texture='#face', body='#case'):
    f = faces(body); f['north'] = {'texture': texture, 'uv': [0, 0, 16, 16]}
    return {'from': a, 'to': b, 'faces': f}


def model(name):
    id = P + name
    tex = {'particle': 'snowyrails:block/' + id, 'face': 'snowyrails:block/' + id,
           'case': 'snowyrails:block/district_bench_wood', 'metal': 'snowyrails:block/prop_silver',
           'light': 'snowyrails:block/prop_enamel_white'}
    out = {'parent': 'minecraft:block/block', 'textures': tex}
    if name in DISPLAY_NAMES:
        return stocked_shelf(name)
    elif name in COUNTERS:
        out['elements'] = [illustrated([0, 0, 1], [16, 14, 15]),
                           cube([0, 14, 0], [16, 16, 16], '#case'),
                           cube([0, 0, 0], [16, 1, 16], '#metal')]
    elif name == 'pickup_terminal':
        out['elements'] = [cube([4, 0, 4], [12, 1, 12], '#metal'), cube([7, 1, 7], [9, 5, 9], '#metal'),
                           illustrated([2, 5, 5], [14, 15, 9])]
    elif name == 'pickup_parcel':
        out['elements'] = [illustrated([1, 0, 1], [15, 11, 15], '#face', '#face'),
                           cube([6, 11, 1], [10, 11.2, 15], '#light')]
    elif name == 'first_aid_kit':
        out['elements'] = [illustrated([2, 0, 4], [14, 8, 12], '#face', '#light'),
                           cube([5, 8, 6], [11, 10, 10], '#metal')]
    elif name == 'fitting_curtain':
        # One block renders and collides two blocks high. An old placed curtain
        # remains the same ID and becomes recognisable without rebuilding a save.
        # Full explicit UVs are essential for geometry above y=16: Minecraft's
        # automatic box UVs would otherwise sample outside the texture atlas.
        curtain_faces = {face: {'texture': '#face', 'uv': [0, 0, 16, 16]}
                         for face in ('north', 'south', 'east', 'west', 'up', 'down')}
        rail = cube([0, 30, 6], [16, 32, 10], '#metal')
        for face in rail['faces'].values(): face['uv'] = [0, 0, 16, 16]
        out['elements'] = [{'from': [0, 0, 7], 'to': [16, 30, 9], 'faces': curtain_faces}, rail]
    elif name == 'fitting_mirror':
        out['elements'] = [illustrated([1, 1, 14.5], [15, 15, 16], '#face', '#case')]
    elif name == 'school_blackboard':
        out['elements'] = [illustrated([0, 0, 14.5], [16, 16, 16], '#face', '#case')]
    elif name == 'school_desk':
        out['elements'] = [cube([0, 11, 1], [16, 13, 15], '#face'),
                           *[cube([x, 0, z], [x + 2, 11, z + 2], '#metal')
                             for x in (2, 12) for z in (3, 11)],
                           cube([1, 9, 1], [15, 10, 14], '#case')]
    elif name == 'school_chair':
        out['elements'] = [cube([2, 6, 2], [14, 8, 14], '#face'),
                           *[cube([x, 0, z], [x + 2, 6, z + 2], '#metal')
                             for x in (3, 11) for z in (3, 11)],
                           cube([2, 8, 12], [14, 15, 14], '#face')]
    elif name == 'fluorescent_fixture':
        out['elements'] = [cube([1, 15, 4], [15, 16, 12], '#metal'),
                           cube([2, 13, 6], [14, 15, 10], '#face')]
    elif name in SURFACES:
        out['elements'] = [cube([0, 0, 0], [16, 16, 16], '#face')]
    else:  # woven floor rugs, non-colliding
        out['elements'] = [cube([0, 0, 0], [16, 0.5, 16], '#face')]
    return out


for name in NAMES:
    id = P + name
    jwrite(MODEL / (id + '.json'), model(name))
    if name == 'fitting_curtain':
        opened = model(name)
        opened['elements'][0]['to'][0] = 3  # gathered to one side, opening the entrance
        jwrite(MODEL / (id + '_open.json'), opened)
        # The lower half supplies the full-height visual, so a legacy one-block
        # curtain still looks complete. The real upper half supplies interaction
        # and collision without rendering the same geometry twice.
        jwrite(MODEL / (id + '_upper.json'), {'parent': 'minecraft:block/block',
               'textures': {'particle': 'snowyrails:block/' + id}})
        variants = {f'facing={direction},half={half},open={str(open).lower()}':
                    {'model': 'snowyrails:block/' + id + ('_upper' if half == 'upper' else '_open' if open else ''),
                     'y': rotation}
                    for direction, rotation in (('north', 0), ('east', 90), ('south', 180), ('west', 270))
                    for half in ('lower', 'upper') for open in (False, True)}
    else:
        variants = {f'facing={direction}': {'model': 'snowyrails:block/' + id, 'y': rotation}
                    for direction, rotation in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}
    jwrite(STATE / (id + '.json'), {'variants': variants})
    jwrite(ITEM / (id + '.json'), {'parent': 'snowyrails:block/' + id})
    conditions = [{'condition': 'minecraft:survives_explosion'}]
    if name == 'fitting_curtain':
        conditions.append({'condition': 'minecraft:block_state_property', 'block': 'snowyrails:' + id,
                           'properties': {'half': 'lower'}})
    jwrite(LOOT / (id + '.json'), {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + id}],
         'conditions': conditions}]})

print(f'Generated {len(NAMES)} original Station 3 furniture assets.')
