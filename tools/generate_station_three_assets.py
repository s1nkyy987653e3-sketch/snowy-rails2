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
from city_model_parts import make_stock_textures, stocked_shelf

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT / 'assets/snowyrails'
TEX, MODEL, STATE, ITEM = (A / 'textures/block', A / 'models/block', A / 'blockstates', A / 'models/item')
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for folder in (TEX, MODEL, STATE, ITEM, LOOT):
    folder.mkdir(parents=True, exist_ok=True)
PREFIX = 'third_station_'
make_stock_textures(TEX)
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

# Whole window faces rather than connected panes: these survive neighbour
# updates without shrinking to half a window. Lightly smoked but transparent.
im = Image.new('RGBA', (64, 64), (133, 165, 170, 75)); d = ImageDraw.Draw(im)
d.rectangle((0, 0, 63, 63), outline=(70, 85, 87, 215), width=2)
d.rectangle((3, 3, 60, 60), outline=(166, 189, 189, 125), width=1)
d.line((8, 48, 30, 26), fill=(194, 212, 211, 100), width=2)
d.line((11, 52, 36, 27), fill=(180, 201, 202, 75), width=1)
d.line((45, 7, 56, 18), fill=(172, 191, 190, 95), width=1)
for x, y in ((9, 12), (22, 50), (44, 35), (52, 48)):
    d.point((x, y), fill=(195, 209, 205, 110))
save(im, 'car_window')
# Old saved tyres have no recorded body colour. Their legacy model deliberately
# leaves the back transparent; generated cars select a matching painted panel.
Image.new('RGBA', (64, 64), (0, 0, 0, 0)).save(TEX / (PREFIX + 'car_wheel_clear.png'))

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

# Each shop and public building gets its own full-size illustrated board rather
# than a tiny vanilla sign. The words are baked into the art and remain visible
# to every client without a sign block entity.
SIGN_DESIGNS = {
    # name: (main line, smaller line, background, accent, lettering)
    'pharmacy_sign': ('АПТЕКА', 'ЛЕКАРСТВА', (37, 100, 70), (204, 222, 201), (244, 244, 225)),
    'grocer_sign': ('ГАСТРОНОМ', 'ПРОДУКТЫ', (112, 47, 40), (212, 181, 121), (242, 230, 204)),
    'bread_sign': ('ХЛЕБ', 'ВЫПЕЧКА', (137, 82, 39), (221, 181, 107), (247, 228, 180)),
    'hardware_sign': ('ХОЗТОВАРЫ', 'ДЛЯ ДОМА', (48, 71, 86), (203, 163, 72), (235, 228, 201)),
    'news_sign': ('ПРЕССА', 'ГАЗЕТЫ И ЖУРНАЛЫ', (43, 73, 108), (179, 199, 204), (242, 238, 216)),
    'vegetables_sign': ('ОВОЩИ', 'ФРУКТЫ', (65, 102, 54), (201, 168, 67), (244, 237, 205)),
    'books_sign': ('КНИГИ', 'КНИЖНЫЙ МАГАЗИН', (67, 59, 104), (190, 164, 118), (237, 226, 204)),
    'cafe_sign': ('КАФЕ', 'ЧАЙ И ОБЕДЫ', (101, 52, 47), (198, 159, 110), (243, 225, 190)),
    'post_sign': ('ПОЧТА', 'ПИСЬМА И ПОСЫЛКИ', (37, 68, 119), (187, 190, 182), (244, 240, 218)),
    'flowers_sign': ('ЦВЕТЫ', 'БУКЕТЫ', (76, 95, 68), (195, 120, 119), (245, 231, 209)),
    'clothes_sign': ('ОДЕЖДА', 'АТЕЛЬЕ', (80, 67, 98), (201, 174, 150), (242, 228, 207)),
    'toys_sign': ('ИГРУШКИ', 'ДЕТСКИЙ МИР', (56, 103, 122), (220, 173, 67), (246, 232, 202)),
    'radio_sign': ('РАДИО', 'ТЕХНИКА И ЗВУК', (54, 66, 64), (182, 153, 94), (238, 229, 203)),
    'butcher_sign': ('МЯСО', 'МЯСНАЯ ЛАВКА', (115, 53, 48), (203, 166, 139), (244, 228, 210)),
    'fish_sign': ('РЫБА', 'РЫБНАЯ ЛАВКА', (43, 90, 104), (163, 195, 185), (233, 237, 216)),
    'watches_sign': ('ЧАСЫ', 'РЕМОНТ ЧАСОВ', (93, 72, 47), (204, 171, 102), (242, 231, 197)),
    'wild_berries_sign': ('ДИКИЕ ЯГОДЫ', 'ПУНКТ ВЫДАЧИ', (101, 37, 111), (230, 142, 204), (249, 231, 241)),
    'school_sign': ('ШКОЛА № 3', 'УЧЕНИЕ И ЗНАНИЯ', (49, 83, 117), (191, 196, 176), (245, 239, 214)),
    'hospital_sign': ('БОЛЬНИЦА', 'ПРИЁМНЫЙ ПОКОЙ', (229, 230, 214), (144, 48, 43), (106, 39, 35)),
    'entry_sign': ('ПОДЪЕЗД', 'ВОКЗАЛЬНАЯ', (58, 77, 95), (157, 174, 177), (239, 235, 211)),
    'delivery_sign': ('СКЛАД', 'ПРИЁМ ТОВАРА', (61, 83, 62), (157, 173, 137), (237, 236, 209)),
    'garage_sign': ('ГАРАЖИ', 'ГСК', (79, 78, 70), (174, 153, 105), (237, 224, 194)),
    'station_sign': ('СТАНЦИЯ 3', 'МЁРТВЫЙ ГОРОД', (52, 76, 91), (170, 184, 183), (241, 235, 212)),
}


def fit_font(draw, text, width, size):
    while size > 7 and draw.textlength(text, font=ImageFont.truetype(FONT, size)) > width:
        size -= 1
    return ImageFont.truetype(FONT, size)


for name, (title, subtitle, base, accent, ink) in SIGN_DESIGNS.items():
    im = Image.new('RGBA', (128, 64), base + (255,)); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 126, 62), fill=base + (255,), outline=accent + (255,), width=2)
    d.rectangle((4, 4, 123, 7), fill=accent + (255,))
    d.rectangle((4, 56, 123, 59), fill=accent + (255,))
    d.line((5, 34, 122, 34), fill=accent + (255,))
    text_center(d, (64, 21), title, fit_font(d, title, 112, 18), ink + (255,))
    text_center(d, (64, 45), subtitle, fit_font(d, subtitle, 112, 10), ink + (255,))
    for x, y in ((6, 10), (121, 10), (6, 53), (121, 53)):
        d.ellipse((x - 1, y - 1, x + 1, y + 1), fill=accent + (255,))
    if name == 'wild_berries_sign':
        # Fictional berry mark rather than a real-world trademark.
        for x, y in ((10, 43), (15, 43), (12, 47), (117, 43), (112, 43), (115, 47)):
            d.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(221, 108, 172, 255))
    save(im, name)

# A few new real furniture props: each stocked shelf has different drawn goods,
# and the small till has a screen, keys and a drawer. These are not containers;
# the nearby loot crates remain independently usable.
for name, kind in (('food_shelf', 'food'), ('medicine_shelf', 'medicine'), ('bottle_shelf', 'bottle')):
    im = Image.new('RGBA', (64, 64), (95, 73, 53, 255)); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 62, 62), fill=(61, 55, 47, 255), outline=(137, 113, 78, 255), width=3)
    for shelf, bottom in enumerate((19, 38, 57)):
        d.rectangle((4, bottom, 59, bottom + 3), fill=(130, 104, 71, 255), outline=(48, 43, 37, 255))
        for i, x in enumerate((7, 18, 29, 40, 51)):
            if kind == 'food':
                color = ((170, 70, 47), (181, 154, 78), (87, 121, 75), (174, 143, 102), (121, 80, 58))[(i + shelf) % 5]
                d.rectangle((x, bottom - 11, x + 7, bottom - 1), fill=color + (255,), outline=(42, 43, 37, 255))
                d.rectangle((x + 1, bottom - 7, x + 6, bottom - 4), fill=(218, 211, 181, 255))
            elif kind == 'medicine':
                d.rectangle((x, bottom - 10, x + 8, bottom - 1), fill=(220, 226, 211, 255), outline=(75, 94, 83, 255))
                d.line((x + 4, bottom - 9, x + 4, bottom - 2), fill=(133, 55, 49, 255), width=2)
                d.line((x + 1, bottom - 6, x + 7, bottom - 6), fill=(133, 55, 49, 255), width=2)
            else:
                color = ((77, 101, 68), (109, 79, 49), (62, 96, 84), (121, 98, 64), (74, 81, 63))[(i + shelf) % 5]
                d.rectangle((x + 1, bottom - 10, x + 7, bottom - 1), fill=color + (255,), outline=(28, 35, 31, 255))
                d.rectangle((x + 3, bottom - 14, x + 5, bottom - 10), fill=color + (255,))
                d.rectangle((x + 2, bottom - 6, x + 6, bottom - 3), fill=(201, 189, 150, 255))
    wear(d, 64, 64, 12, (71, 60, 46, 255)); save(im, name)

# Larger, individually textured packages on the two physical shelves.
for name, kind in (('food_shelf', 'food'), ('medicine_shelf', 'medicine'), ('bottle_shelf', 'bottle')):
    goods = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(goods)
    for row in range(2):
        for col in range(3):
            x, y = 7 + 18 * col, 5 + 30 * row
            if kind == 'food':
                colour = ((188, 83, 61), (205, 169, 85), (105, 154, 93), (191, 139, 88), (104, 134, 174), (188, 104, 93))[(row * 3 + col)]
                d.rectangle((x + 1, y + 3, x + 13, y + 14), fill=colour + (255,), outline=(58, 48, 38, 255))
                d.rectangle((x + 3, y + 6, x + 11, y + 10), fill=(239, 224, 184, 255))
                d.line((x + 4, y + 7, x + 10, y + 7), fill=(115, 91, 69, 255))
            elif kind == 'medicine':
                d.rectangle((x + 1, y + 3, x + 13, y + 14), fill=(230, 236, 224, 255), outline=(75, 112, 90, 255))
                d.rectangle((x + 6, y + 4, x + 8, y + 12), fill=(178, 57, 51, 255))
                d.rectangle((x + 3, y + 7, x + 11, y + 9), fill=(178, 57, 51, 255))
            else:
                colour = ((92, 143, 97), (158, 113, 67), (72, 129, 131), (144, 112, 67), (95, 124, 82), (128, 83, 63))[(row * 3 + col)]
                d.rectangle((x + 4, y + 1, x + 10, y + 5), fill=colour + (255,), outline=(47, 55, 42, 255))
                d.rounded_rectangle((x + 2, y + 4, x + 12, y + 14), radius=2, fill=colour + (255,), outline=(47, 55, 42, 255))
                d.rectangle((x + 4, y + 8, x + 10, y + 11), fill=(221, 210, 169, 255))
    save(goods, name + '_goods')

# Compact till: separate front, keyed top and customer-facing price display.
# Using the same screen/keyboard texture on all six faces made the old one look
# like a white block from the side; the case is now a quiet dark metal.
im = Image.new('RGBA', (64, 64), (76, 83, 78, 255)); d = ImageDraw.Draw(im)
d.rectangle((1, 2, 62, 61), fill=(81, 88, 82, 255), outline=(38, 43, 41, 255), width=3)
d.rectangle((5, 31, 58, 54), fill=(52, 58, 53, 255), outline=(136, 143, 128, 255), width=2)
d.rectangle((24, 38, 39, 43), fill=(183, 184, 162, 255), outline=(40, 46, 42, 255))
d.line((6, 13, 57, 13), fill=(127, 137, 126, 255), width=2)
save(im, 'cash_register')
im = Image.new('RGBA', (64, 64), (79, 87, 80, 255)); d = ImageDraw.Draw(im)
d.rectangle((2, 2, 61, 61), outline=(37, 44, 41, 255), width=3)
d.line((6, 7, 56, 7), fill=(134, 145, 134, 255), width=2)
for y in (21, 39, 55): d.line((7, y, 55, y), fill=(71, 78, 71, 255))
save(im, 'cash_register_case')
im = Image.new('RGBA', (64, 64), (61, 69, 64, 255)); d = ImageDraw.Draw(im)
d.rectangle((1, 1, 62, 62), outline=(37, 43, 40, 255), width=3)
for row in range(4):
    for col in range(4):
        x, y = 6 + col * 14, 6 + row * 14
        colour = (214, 209, 188, 255) if (row, col) != (3, 3) else (194, 158, 74, 255)
        d.rectangle((x, y, x + 10, y + 10), fill=colour, outline=(31, 38, 34, 255), width=1)
        d.line((x + 2, y + 2, x + 8, y + 2), fill=(235, 231, 213, 255))
save(im, 'cash_register_keys')
im = Image.new('RGBA', (64, 64), (36, 45, 40, 255)); d = ImageDraw.Draw(im)
d.rectangle((2, 5, 61, 58), fill=(40, 61, 49, 255), outline=(149, 158, 142, 255), width=3)
text_center(d, (32, 30), '00.00', ImageFont.truetype(FONT, 16), (188, 216, 173, 255))
save(im, 'cash_register_screen')

# Wall art: distinct worn paper posters for rooms and businesses.
POSTER_DESIGNS = {
    'poster_cinema': ('КИНО', 'СЕАНС', (120, 51, 48), (235, 211, 173), 'film'),
    'poster_concert': ('КОНЦЕРТ', 'МУЗЫКА', (73, 67, 103), (231, 211, 171), 'music'),
    'poster_medical': ('ЗДОРОВЬЕ', 'БЕРЕГИ СЕБЯ', (221, 223, 203), (145, 52, 48), 'cross'),
    'poster_food': ('ПРОДУКТЫ', 'СВЕЖИЕ', (91, 111, 66), (234, 219, 165), 'food'),
    'poster_post': ('ПОЧТА', 'ПИШИТЕ ПИСЬМА', (65, 94, 123), (235, 228, 201), 'mail'),
    'poster_rail': ('СЕВЕРНЫЙ', 'ЭКСПРЕСС', (63, 83, 80), (232, 219, 184), 'rail'),
    'poster_school': ('УЧИСЬ', 'ЧИТАЙ', (81, 103, 122), (237, 225, 189), 'book'),
    'poster_tools': ('РЕМОНТ', 'МАСТЕРСКАЯ', (103, 77, 56), (233, 216, 173), 'tool'),
    'poster_flowers': ('ЦВЕТЫ', 'БУКЕТЫ', (91, 114, 79), (241, 219, 189), 'flower'),
    'poster_clothes': ('ОДЕЖДА', 'АТЕЛЬЕ', (103, 76, 111), (239, 221, 201), 'shirt'),
    'poster_toys': ('ИГРУШКИ', 'ДЕТСКИЙ МИР', (74, 109, 127), (241, 224, 182), 'toy'),
    'poster_bottles': ('НАПИТКИ', 'МАГАЗИН', (106, 81, 54), (234, 212, 169), 'bottle'),
    'poster_parcels': ('ДИКИЕ ЯГОДЫ', 'ПУНКТ ВЫДАЧИ', (109, 53, 124), (244, 221, 238), 'parcel'),
    'poster_watches': ('ЧАСЫ', 'РЕМОНТ', (99, 82, 60), (233, 216, 174), 'watch'),
    'poster_bread': ('ХЛЕБ', 'ИЗ ПЕКАРНИ', (139, 95, 52), (244, 222, 170), 'food'),
    'poster_vegetables': ('УРОЖАЙ', 'ОВОЩИ И ФРУКТЫ', (73, 110, 66), (237, 210, 143), 'produce'),
    'poster_cafe': ('КАФЕ', 'ГОРЯЧИЙ ЧАЙ', (124, 68, 59), (244, 220, 180), 'cup'),
    'poster_meat': ('МЯСНАЯ', 'ЛАВКА', (128, 65, 56), (238, 205, 176), 'meat'),
    'poster_fish': ('РЫБА', 'СЕВЕРНЫЙ УЛОВ', (53, 100, 116), (215, 233, 215), 'fish'),
}
for name, (title, subtitle, base, ink, icon) in POSTER_DESIGNS.items():
    im = Image.new('RGBA', (64, 64), base + (255,)); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 62, 62), outline=ink + (255,), width=2)
    text_center(d, (32, 11), title, fit_font(d, title, 56, 11), ink + (255,))
    text_center(d, (32, 55), subtitle, fit_font(d, subtitle, 57, 7), ink + (255,))
    color = ink + (255,)
    if icon == 'cross':
        d.rectangle((27, 22, 37, 45), fill=color); d.rectangle((21, 28, 43, 38), fill=color)
    elif icon == 'film':
        d.rectangle((19, 22, 45, 45), outline=color, width=3)
        for y in (25, 32, 39):
            d.rectangle((21, y, 23, y + 2), fill=color); d.rectangle((41, y, 43, y + 2), fill=color)
        d.polygon([(28, 27), (28, 40), (38, 33)], fill=color)
    elif icon == 'music':
        d.line((30, 23, 30, 40), fill=color, width=3); d.line((30, 23, 41, 20, 41, 36), fill=color, width=3)
        d.ellipse((23, 37, 31, 43), fill=color); d.ellipse((34, 33, 42, 39), fill=color)
    elif icon == 'food':
        d.ellipse((19, 25, 45, 43), fill=color); d.line((23, 29, 41, 29), fill=base + (255,), width=2)
        d.line((25, 33, 39, 33), fill=base + (255,), width=2)
    elif icon == 'produce':
        d.ellipse((17, 25, 31, 42), fill=color); d.ellipse((32, 24, 46, 42), outline=color, width=3)
        d.line((24, 25, 28, 20, 31, 19), fill=color, width=2)
        d.line((39, 24, 42, 19), fill=color, width=2)
    elif icon == 'cup':
        d.rectangle((20, 26, 39, 41), outline=color, width=3)
        d.arc((34, 26, 47, 39), 270, 90, fill=color, width=3)
        d.line((18, 44, 43, 44), fill=color, width=2)
        d.line((25, 23, 24, 19), fill=color, width=2); d.line((33, 23, 32, 19), fill=color, width=2)
    elif icon == 'meat':
        d.ellipse((18, 23, 45, 43), outline=color, width=3)
        d.ellipse((23, 27, 37, 39), outline=color, width=2)
        d.ellipse((38, 30, 41, 33), fill=color)
    elif icon == 'fish':
        d.polygon([(17, 33), (25, 24), (38, 26), (46, 21), (44, 33), (46, 44),
                   (38, 40), (25, 42)], outline=color, width=2)
        d.ellipse((23, 30, 26, 33), fill=color); d.line((29, 27, 33, 39), fill=color, width=2)
    elif icon == 'mail':
        d.rectangle((17, 24, 47, 43), outline=color, width=2); d.line((18, 25, 32, 35, 46, 25), fill=color, width=2)
    elif icon == 'rail':
        d.polygon([(20, 44), (26, 22), (38, 22), (44, 44)], outline=color, width=2)
        for y in (27, 33, 40): d.line((24, y, 40, y), fill=color, width=2)
    elif icon == 'book':
        d.polygon([(17, 23), (30, 26), (32, 42), (19, 39)], outline=color, width=2)
        d.polygon([(47, 23), (34, 26), (32, 42), (45, 39)], outline=color, width=2)
    elif icon == 'flower':
        d.line((32, 30, 32, 45), fill=color, width=2)
        for x, y in ((26, 25), (32, 22), (38, 25), (28, 31), (36, 31)):
            d.ellipse((x-3, y-3, x+3, y+3), fill=color)
        d.line((32, 39, 25, 35), fill=color, width=2)
    elif icon == 'shirt':
        d.polygon([(19, 26), (25, 20), (29, 23), (35, 23), (39, 20), (45, 26),
                   (41, 30), (39, 28), (39, 44), (25, 44), (25, 28), (23, 30)], outline=color, width=2)
    elif icon == 'toy':
        d.rectangle((18, 30, 46, 39), outline=color, width=2)
        d.polygon([(24, 30), (28, 25), (38, 25), (41, 30)], outline=color, width=2)
        d.ellipse((21, 37, 27, 43), fill=color); d.ellipse((37, 37, 43, 43), fill=color)
    elif icon == 'bottle':
        d.rectangle((28, 20, 36, 27), outline=color, width=2)
        d.polygon([(28, 26), (24, 30), (24, 44), (40, 44), (40, 30), (36, 26)], outline=color, width=2)
        d.line((26, 35, 38, 35), fill=color, width=2)
    elif icon == 'parcel':
        d.rectangle((20, 23, 44, 43), outline=color, width=2)
        d.line((32, 23, 32, 43), fill=color, width=2); d.rectangle((22, 27, 28, 33), outline=color)
    elif icon == 'watch':
        d.ellipse((21, 22, 43, 44), outline=color, width=2)
        d.line((32, 26, 32, 33, 39, 37), fill=color, width=2)
    else:
        d.line((21, 42, 42, 21), fill=color, width=4); d.ellipse((18, 39, 25, 46), outline=color, width=2)
        d.line((36, 22, 42, 28), fill=color, width=3)
    wear(d, 64, 64, 5, (140, 130, 109, 255), inset=3); save(im, name)

WIDE_NAMES = ('six_sign', 'yellow_brown_sign', *SIGN_DESIGNS.keys())
POSTER_NAMES = tuple(POSTER_DESIGNS)
SHELF_NAMES = ('food_shelf', 'medicine_shelf', 'bottle_shelf')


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


names = ('road_line', 'road_zebra', 'car_wheel', 'car_window', 'car_grille', 'car_headlight', 'car_taillight', 'car_rear',
         'car_door_detail', 'ambulance_cross', 'pedestrian_sign', 'stop_sign', 'main_road_sign', 'traffic_light',
         *WIDE_NAMES, *POSTER_NAMES, *SHELF_NAMES, 'cash_register')
for name in names:
    id = PREFIX + name
    if name in ('road_line', 'road_zebra'):
        model = {'parent': 'minecraft:block/cube_bottom_top',
                 'textures': {'side': 'snowyrails:block/district_asphalt',
                              'bottom': 'snowyrails:block/district_asphalt',
                              'top': 'snowyrails:block/' + id}}
        save_json(MODEL / (id + '.json'), model)
    elif name == 'car_wheel':
        # A body panel makes the colour continuous around a wheel. The tyre
        # projects 3/16 of a block OUTSIDE that panel and is a solid octagonal
        # volume, not a cutout stuck at the centre of the body cell.
        body_faces = {face: {'texture': '#body', 'cullface': face}
                      for face in ('north', 'south', 'east', 'west', 'up', 'down')}
        elements = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': body_faces}]
        for y0, y1, left, right in ((0, 1, 5, 11), (1, 2, 3, 13), (2, 4, 2, 14),
                                     (4, 11, 1, 15), (11, 13, 2, 14), (13, 14, 3, 13), (14, 15, 5, 11)):
            elements.append(cube([left, y0, -3], [right, y1, 2], '#rubber'))
        # Round cut-out artwork lies on the outside; it cannot create a solid
        # rectangular hub. Three small dark, textured pieces give the centre
        # physical depth without the old bright rectangular plate.
        elements.append({'from': [0, 0, -3.1], 'to': [16, 16, -3.05], 'faces': {
            'north': {'texture': '#wheel', 'uv': [0, 0, 16, 16]}}})
        elements.append({'from': [0, 0, 2], 'to': [16, 16, 2.05], 'faces': {
            'south': {'texture': '#wheel', 'uv': [0, 0, 16, 16]}}})
        for y0, y1, left, right in ((6, 7, 7, 9), (7, 9, 6, 10), (9, 10, 7, 9)):
            f = faces('#hub')
            f['north'] = {'texture': '#wheel', 'uv': [left, 16-y1, right, 16-y0]}
            elements.append({'from': [left, y0, -3.7], 'to': [right, y1, -3.1], 'faces': f})
        model = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                 'textures': {'particle': 'snowyrails:block/' + id, 'wheel': 'snowyrails:block/' + id,
                              'rubber': 'minecraft:block/black_concrete', 'hub': 'minecraft:block/gray_concrete',
                              'body': 'snowyrails:block/' + id + '_clear'}, 'elements': elements}
        save_json(MODEL / (id + '.json'), model)
        for index, body_texture in enumerate(('light_blue_terracotta', 'white_terracotta', 'red_terracotta',
                                               'green_terracotta', 'yellow_terracotta', 'spruce_planks')):
            # Child models inherit every element and replace only the body paint.
            save_json(MODEL / (id + '_paint_' + str(index) + '.json'),
                      {'parent': 'snowyrails:block/' + id, 'render_type': 'minecraft:cutout',
                       'textures': {'body': 'minecraft:block/' + body_texture}})
    elif name == 'car_window':
        glass_faces = faces('#glass')
        for face in ('north', 'south'):
            glass_faces[face] = {'texture': '#glass', 'uv': [0, 0, 16, 16]}
        base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent',
                'textures': {'particle': 'snowyrails:block/' + id, 'glass': 'snowyrails:block/' + id},
                'elements': [{'from': [0, 0, 0], 'to': [16, 16, 1.5], 'faces': glass_faces}]}
        for corner in range(3):
            model = json.loads(json.dumps(base))
            if corner:
                left, right = (0, 1.5) if corner == 1 else (14.5, 16)
                wing_faces = faces('#glass')
                for face in ('west', 'east'):
                    wing_faces[face] = {'texture': '#glass', 'uv': [0, 0, 16, 16]}
                model['elements'].append({'from': [left, 0, 0], 'to': [right, 16, 16], 'faces': wing_faces})
            save_json(MODEL / (id + ('' if corner == 0 else '_corner_' + str(corner)) + '.json'), model)
    elif name == 'car_door_detail':
        # Fine seams sit against the existing painted body. A small raised
        # handle has a dark recess and a narrow metal grip, no picture-frame
        # rectangle or freestanding painted door panel.
        model = {'parent': 'minecraft:block/block',
                 'textures': {'particle': 'snowyrails:block/' + id,
                              'seam': 'minecraft:block/black_concrete',
                              'metal': 'snowyrails:block/prop_silver'},
                 'elements': [cube([1.2, 1, 15.75], [1.4, 14.5, 16], '#seam'),
                              cube([14.6, 1, 15.75], [14.8, 14.5, 16], '#seam'),
                              cube([1.4, 1, 15.75], [14.6, 1.2, 16], '#seam'),
                              cube([4.5, 10, 15.5], [10.5, 11.7, 16], '#seam'),
                              cube([5, 10.45, 14.9], [10, 11.15, 15.5], '#metal')]}
        save_json(MODEL / (id + '.json'), model)
    elif name == 'traffic_light':
        fs = faces('#frame'); fs['north'] = {'texture': '#face', 'uv': [0, 0, 16, 16]}
        model = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                 'textures': {'particle': 'snowyrails:block/district_rust', 'face': 'snowyrails:block/' + id,
                              'frame': 'minecraft:block/black_concrete'},
                 'elements': [{'from': [3, 0, 11], 'to': [13, 16, 16], 'faces': fs}]}
        for y in (2, 7, 12): model['elements'].append(cube([3, y + 1, 9], [13, y + 2, 11], '#frame'))
        save_json(MODEL / (id + '.json'), model)
    elif name in WIDE_NAMES:
        for right in (False, True):
            side = 'right' if right else 'left'
            start, end = (8, 16) if right else (0, 8)
            fs = faces('#frame'); fs['north'] = {'texture': '#face', 'uv': [start, 0, end, 16]}
            model = {'parent': 'minecraft:block/block',
                     'textures': {'particle': 'snowyrails:block/' + id, 'face': 'snowyrails:block/' + id,
                                  'frame': 'snowyrails:block/district_rust'},
                     'elements': [{'from': [0, 1, 15], 'to': [16, 15, 16], 'faces': fs}]}
            save_json(MODEL / (id + '_' + side + '.json'), model)
    elif name in SHELF_NAMES:
        save_json(MODEL / (id + '.json'), stocked_shelf(name))
    elif name == 'cash_register':
        case = faces('#case')
        front = faces('#case'); front['north'] = {'texture': '#front', 'uv': [0, 0, 16, 16]}
        keys = {'up': {'texture': '#keys', 'uv': [0, 0, 16, 16]}}
        screen = faces('#case'); screen['north'] = {'texture': '#screen', 'uv': [0, 0, 16, 16]}
        model = {'parent': 'minecraft:block/block',
                 'textures': {'particle': 'snowyrails:block/' + id, 'front': 'snowyrails:block/' + id,
                              'case': 'snowyrails:block/' + id + '_case', 'keys': 'snowyrails:block/' + id + '_keys',
                              'screen': 'snowyrails:block/' + id + '_screen'},
                 'elements': [{'from': [2, 0, 3], 'to': [14, 3, 13], 'faces': front},
                              {'from': [3, 3, 4], 'to': [13, 6, 12], 'faces': case},
                              {'from': [4, 6, 4], 'to': [12, 6.1, 8.5], 'faces': keys},
                              {'from': [5, 6, 9], 'to': [11, 10, 11], 'faces': screen}]}
        save_json(MODEL / (id + '.json'), model)
    else:
        save_json(MODEL / (id + '.json'), plate_model(name, name in ('car_door_detail', 'ambulance_cross', 'stop_sign', 'main_road_sign')))

    variants = {}
    for direction, rotation in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        if name in WIDE_NAMES:
            for right in (False, True):
                key = f'facing={direction},right={str(right).lower()}'
                variants[key] = {'model': 'snowyrails:block/' + id + ('_right' if right else '_left'), 'y': rotation}
        elif name == 'car_wheel':
            for paint in range(7):
                suffix = '' if paint == 6 else '_paint_' + str(paint)
                variants[f'facing={direction},paint={paint}'] = {'model': 'snowyrails:block/' + id + suffix, 'y': rotation}
        elif name == 'car_window':
            for corner in range(3):
                suffix = '' if corner == 0 else '_corner_' + str(corner)
                variants[f'corner={corner},facing={direction}'] = {'model': 'snowyrails:block/' + id + suffix, 'y': rotation}
        else:
            variants['facing=' + direction] = {'model': 'snowyrails:block/' + id, 'y': rotation}
    save_json(STATE / (id + '.json'), {'variants': variants})
    item_model = id + '_left' if name in WIDE_NAMES else id
    save_json(ITEM / (id + '.json'), {'parent': 'snowyrails:block/' + item_model})
    save_json(LOOT / (id + '.json'), {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + id}],
         'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# Road fixtures use custom modelled posts, connected sign sheets and hanging
# signal heads. Run last so the legacy generic plate assets are replaced too.
from city_road_assets import build_road_assets
build_road_assets(TEX, MODEL, STATE, ITEM, LOOT)
