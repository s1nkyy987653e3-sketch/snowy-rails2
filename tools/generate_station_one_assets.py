#!/usr/bin/env python3
"""Regenerate the small, static Station 1 block textures/models (requires Pillow).

The shipped PNG/JSON files are source assets; this script is not needed to build the mod.
All randomness is seeded so regenerating does not change unrelated assets.
"""
from pathlib import Path
import json
import random
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT / 'assets/snowyrails'
TEX = A / 'textures/block'
MODEL = A / 'models/block'
STATE = A / 'blockstates'
ITEM = A / 'models/item'
LOOT = ROOT / 'data/snowyrails/loot_tables/blocks'
for path in (TEX, MODEL, STATE, ITEM, LOOT):
    path.mkdir(parents=True, exist_ok=True)

rng = random.Random(9182001)
def save_json(path, obj):
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

def pixels(name, base, size=32, variation=9):
    im = Image.new('RGBA', (size, size))
    p = im.load()
    for y in range(size):
        for x in range(size):
            d = rng.randint(-variation, variation)
            p[x, y] = tuple(max(0, min(255, c + d)) for c in base) + (255,)
    return im

def save(im, name):
    im.save(TEX / (name + '.png'))

def cracks(draw, n, size=32, color=(58, 60, 59, 255)):
    for _ in range(n):
        x, y = rng.randrange(size), rng.randrange(size)
        pts = [(x, y)]
        for _ in range(rng.randrange(2, 5)):
            x += rng.randrange(-4, 5); y += rng.randrange(2, 7)
            pts.append((x, y))
        draw.line(pts, fill=color, width=1)

# Concrete panels: seams, cracks, chipped aggregate and streaks.
for name, crack_count in [('district_panel', 2), ('district_panel_cracked', 7)]:
    im = pixels(name, (127, 133, 130))
    d = ImageDraw.Draw(im)
    d.line((0, 0, 31, 0), fill=(73, 80, 78, 255), width=2)
    d.line((0, 0, 0, 31), fill=(76, 82, 80, 255), width=2)
    d.line((2, 2, 29, 2), fill=(160, 166, 161, 255))
    for x in (4, 19, 28):
        d.line((x, 3, x, rng.randrange(8, 19)), fill=(108, 117, 113, 255))
    cracks(d, crack_count, color=(78, 82, 80, 255))
    for _ in range(28):
        x, y = rng.randrange(2, 31), rng.randrange(3, 32)
        d.point((x, y), fill=(168, 168, 156, 255))
    save(im, name)

im = pixels('plaster', (128, 151, 145))
d = ImageDraw.Draw(im)
d.rectangle((0, 0, 31, 8), fill=(174, 175, 161, 255))
d.line((0, 9, 31, 9), fill=(86, 102, 95, 255))
for _ in range(60):
    x, y = rng.randrange(32), rng.randrange(32)
    d.point((x, y), fill=rng.choice([(105, 111, 100, 255), (185, 181, 160, 255), (72, 90, 82, 255)]))
cracks(d, 4, color=(77, 90, 83, 255))
save(im, 'district_plaster')

im = pixels('asphalt', (61, 64, 64), variation=11)
d = ImageDraw.Draw(im)
for _ in range(95):
    x, y = rng.randrange(32), rng.randrange(32)
    d.point((x, y), fill=rng.choice([(84, 84, 81, 255), (39, 41, 42, 255), (110, 109, 99, 255)]))
cracks(d, 6, color=(28, 32, 33, 255))
save(im, 'district_asphalt')
line = im.copy(); d = ImageDraw.Draw(line)
# A narrow, worn stripe across the top face, rather than an entire white block.
for x in range(32):
    for y in range(13, 18):
        if rng.random() < (0.82 if y in (14, 15, 16) else 0.40):
            v = rng.randrange(158, 207)
            d.point((x, y), fill=(v, v, max(0, v - 10), 255))
for x in range(5, 12):
    if rng.random() < .8: d.point((x, 14), fill=(177, 186, 186, 255))
save(line, 'district_parking_line_top')

im = pixels('rust', (83, 74, 65), variation=13); d = ImageDraw.Draw(im)
for _ in range(110):
    x, y = rng.randrange(32), rng.randrange(32)
    d.point((x, y), fill=rng.choice([(120, 70, 45, 255), (145, 87, 56, 255), (58, 60, 57, 255)]))
save(im, 'district_rust')
im = pixels('wood', (92, 78, 63), variation=11); d = ImageDraw.Draw(im)
for y in (1, 8, 17, 25): d.line((0, y, 31, y), fill=(49, 48, 42, 255))
for _ in range(24):
    x, y = rng.randrange(32), rng.randrange(32)
    d.line((x, y, min(31, x + rng.randrange(1, 7)), y), fill=(137, 123, 101, 255))
save(im, 'district_bench_wood')
im = pixels('sofa', (112, 92, 79), variation=10); d = ImageDraw.Draw(im)
for x in range(4, 32, 8): d.line((x, 0, x, 31), fill=(85, 74, 67, 255))
for _ in range(5):
    x, y = rng.randrange(3, 29), rng.randrange(3, 29)
    d.line((x, y, x + 3, y + 2, x + 6, y + 2), fill=(57, 55, 51, 255), width=1)
for _ in range(20):
    d.point((rng.randrange(32), rng.randrange(32)), fill=(179, 184, 179, 255))
save(im, 'district_sofa_fabric')
im = pixels('blanket', (105, 119, 119), variation=10); d = ImageDraw.Draw(im)
for x in range(2, 32, 8): d.line((x, 0, x, 31), fill=(74, 88, 88, 255), width=2)
for y in range(4, 32, 8): d.line((0, y, 31, y), fill=(130, 136, 126, 255))
cracks(d, 3, color=(70, 79, 77, 255)); save(im, 'district_bed_blanket')

# Two independently usable enamel refrigerator compartments, rusty and lightly frosted.
side = pixels('fridge-side', (146, 155, 149), variation=8); d = ImageDraw.Draw(side)
for _ in range(55):
    x, y = rng.randrange(32), rng.randrange(32)
    d.point((x, y), fill=rng.choice([(119, 88, 65, 255), (185, 194, 187, 255)]))
save(side, 'district_fridge_side')
for upper in (False, True):
    im = side.copy(); d = ImageDraw.Draw(im)
    d.rectangle((2, 1, 29, 30), outline=(81, 92, 88, 255), width=1)
    d.rectangle((5, 4, 26, 27), outline=(176, 185, 177, 255), width=1)
    d.line((23, 8, 23, 20 if not upper else 16), fill=(63, 69, 65, 255), width=2)
    for i in range(5):
        x = rng.randrange(2, 30); y = rng.choice([1, 2, 27, 29])
        d.line((x, y, x, min(31, y + rng.randrange(2, 6))), fill=(131, 83, 55, 255))
    d.line((3, 3, 13, 3), fill=(211, 221, 217, 255))
    save(im, 'district_fridge_upper_front' if upper else 'district_fridge_lower_front')

# Whole lift facade, then four quadrant textures so the assembled 2x2 doors form a single image.
im = Image.new('RGBA', (64, 64), (103, 107, 101, 255)); d = ImageDraw.Draw(im)
for y in range(64):
    for x in range(64):
        if rng.random() < .38:
            shade = rng.randrange(-19, 20)
            im.putpixel((x, y), (max(0, 103 + shade), max(0, 107 + shade), max(0, 101 + shade), 255))
d.rectangle((1, 1, 62, 62), outline=(50, 53, 50, 255), width=2)
d.line((31, 2, 31, 61), fill=(39, 43, 41, 255), width=2)
d.line((33, 2, 33, 61), fill=(148, 152, 142, 255))
for x in (4, 27, 36, 59): d.line((x, 4, x, 59), fill=(128, 132, 122, 255))
for _ in range(120):
    x, y = rng.randrange(3, 61), rng.randrange(3, 61)
    if rng.random() < .45: d.line((x, y, x, min(60, y + rng.randrange(1, 8))), fill=(126, 75, 53, 255))
d.line((5, 5, 20, 5), fill=(192, 205, 201, 255), width=2)
d.line((39, 4, 57, 4), fill=(185, 200, 196, 255), width=2)
for upper, y in ((True, 0), (False, 32)):
    for right, x in ((False, 0), (True, 32)):
        save(im.crop((x, y, x + 32, y + 32)), f'district_elevator_{"upper" if upper else "lower"}_{"right" if right else "left"}')

font_path = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def font(n): return ImageFont.truetype(font_path, n)
def plaque(name, lines, numbers=False):
    im = pixels(name, (53, 74, 84), size=64, variation=5); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 62, 62), outline=(41, 47, 47, 255), width=2)
    d.rectangle((4, 4, 59, 59), outline=(115, 126, 120, 255), width=1)
    # Rust along the edges, leaving the text readable.
    for _ in range(64):
        x = rng.choice([rng.randrange(1, 6), rng.randrange(58, 63)])
        y = rng.randrange(2, 62)
        d.point((x, y), fill=rng.choice([(136, 90, 62, 255), (170, 177, 168, 255)]))
    if numbers:
        f1, f2 = font(10), font(28)
        d.text((32, 13), lines[0], font=f1, anchor='mm', fill=(213, 215, 197, 255), stroke_width=0)
        d.text((32, 40), lines[1], font=f2, anchor='mm', fill=(220, 217, 197, 255), stroke_width=0)
    else:
        # Fit Cyrillic text inside the frame; long phrases must never be clipped.
        size = 13
        while size > 6 and any(d.textbbox((0, 0), text, font=font(size))[2] > 51 for text in lines):
            size -= 1
        f = font(size)
        for i, text in enumerate(lines):
            d.text((32, 24 + i * 16), text, font=f, anchor='mm', fill=(218, 218, 198, 255))
    # Tiny chips and pale frost scratches on the enamel lettering itself.  Keep
    # the overwhelming majority of each glyph intact so floor numbers stay legible.
    for y in range(17, 49):
        for x in range(7, 57):
            r, g, b, a = im.getpixel((x, y))
            if r > 200 and g > 200 and b > 180 and rng.random() < 0.045:
                im.putpixel((x, y), rng.choice([(104, 122, 121, 255), (151, 165, 160, 255)]))
    if name == 'district_elevator_panel':
        # Three dark, chipped call buttons: no emissive texture or working control.
        for x in (20, 32, 44):
            d.ellipse((x - 3, 50, x + 3, 56), fill=(63, 65, 61, 255), outline=(139, 136, 119, 255))
        d.line((30, 50, 34, 56), fill=(166, 155, 131, 255))
    # Frost at upper corners: keep it off the lettering.
    d.line((5, 6, 18, 6), fill=(194, 210, 207, 255), width=2)
    d.line((46, 7, 58, 7), fill=(184, 203, 202, 255), width=2)
    for x in (6, 10, 52, 57): d.line((x, 7, x, 11 + (x % 3)), fill=(180, 203, 203, 255))
    save(im, name)

for floor in range(1, 15): plaque(f'district_floor_{floor}', ['ЭТАЖ', str(floor)], numbers=True)
plaque('district_station_sign', ['СТАНЦИЯ', '1'])
plaque('district_entry_sign', ['ПОДЪЕЗД', '№ 1'])
plaque('district_exit_sign', ['К ПЛАТФОРМЕ', '←'])
plaque('district_elevator_panel', ['ЛИФТ', 'НЕ РАБОТАЕТ'])

# Resource definitions.
rotations = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
def directional(name, model=None):
    v = {}
    for facing, y in rotations.items():
        v[f'facing={facing}'] = {'model': f'snowyrails:block/{model or name}', 'y': y}
    save_json(STATE / f'{name}.json', {'variants': v})

def cube(name):
    save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube_all',
                                     'textures': {'all': f'snowyrails:block/{name}'}})
    save_json(STATE / f'{name}.json', {'variants': {'': {'model': f'snowyrails:block/{name}'}}})
for name in ('district_panel', 'district_panel_cracked', 'district_plaster', 'district_asphalt'): cube(name)
save_json(MODEL / 'district_parking_line.json', {'parent': 'minecraft:block/cube_bottom_top',
    'textures': {'side': 'snowyrails:block/district_asphalt', 'bottom': 'snowyrails:block/district_asphalt',
                 'top': 'snowyrails:block/district_parking_line_top'}})
save_json(STATE / 'district_parking_line.json', {'variants': {'': {'model': 'snowyrails:block/district_parking_line'}}})

def faces(tex): return {face: {'texture': f'#{tex}'} for face in ('down', 'up', 'north', 'south', 'east', 'west')}
def element(a, b, tex): return {'from': a, 'to': b, 'faces': faces(tex)}
save_json(MODEL / 'district_bench.json', {'textures': {'particle': 'snowyrails:block/district_bench_wood',
    'wood': 'snowyrails:block/district_bench_wood', 'metal': 'snowyrails:block/district_rust'}, 'elements': [
    element([0, 0, 2], [2, 7, 14], 'metal'), element([14, 0, 2], [16, 7, 14], 'metal'),
    element([0, 6, 2], [16, 8, 6], 'wood'), element([0, 6, 7], [16, 8, 11], 'wood'),
    element([0, 6, 12], [16, 8, 15], 'wood'), element([1, 7, 13], [3, 16, 15], 'metal'),
    element([13, 7, 13], [15, 16, 15], 'metal'), element([0, 10, 13], [16, 12, 15], 'wood'),
    element([0, 14, 13], [16, 16, 15], 'wood')]})
directional('district_bench')

for part in ('single', 'left', 'middle', 'right'):
    save_json(MODEL / f'district_sofa_{part}.json', {'parent': f'snowyrails:block/train_sofa_{part}',
        'textures': {'particle': 'snowyrails:block/district_sofa_fabric', 'velvet': 'snowyrails:block/district_sofa_fabric',
                     'wood': 'snowyrails:block/district_bench_wood', 'brass': 'snowyrails:block/district_rust'}})
sofa = json.loads((STATE / 'train_sofa.json').read_text())
save_json(STATE / 'district_sofa.json', json.loads(json.dumps(sofa).replace('train_sofa_', 'district_sofa_')))
for part in ('head', 'foot'):
    save_json(MODEL / f'district_bed_{part}.json', {'parent': f'snowyrails:block/train_bed_blue_{part}',
        'textures': {'particle': 'snowyrails:block/district_bed_blanket', 'blanket': 'snowyrails:block/district_bed_blanket',
                     'wood': 'snowyrails:block/district_bench_wood', 'plank': 'snowyrails:block/district_bench_wood',
                     'brass': 'snowyrails:block/district_rust'}})
bed = json.loads((STATE / 'train_bed_blue.json').read_text())
save_json(STATE / 'district_bed.json', json.loads(json.dumps(bed).replace('train_bed_blue_', 'district_bed_')))

for part in ('lower', 'upper'):
    name = f'district_fridge_{part}'
    side, front = 'snowyrails:block/district_fridge_side', f'snowyrails:block/{name}_front'
    save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube', 'textures': {
        'north': front, 'south': side, 'east': side, 'west': side, 'up': side, 'down': side, 'particle': side}})
    directional(name)

variants = {}
for upper in (False, True):
    for right in (False, True):
        part = f'{"upper" if upper else "lower"}_{"right" if right else "left"}'
        name = f'district_elevator_{part}'
        side, front = 'snowyrails:block/district_rust', f'snowyrails:block/{name}'
        save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube', 'textures': {
            'north': front, 'south': side, 'east': side, 'west': side, 'up': side, 'down': side, 'particle': side}})
        for facing, y in rotations.items():
            variants[f'facing={facing},right={str(right).lower()},upper={str(upper).lower()}'] = {'model': f'snowyrails:block/{name}', 'y': y}
save_json(STATE / 'district_elevator.json', {'variants': variants})

plaque_element = {'from': [1, 3, 15], 'to': [15, 13, 16],
    'faces': {**faces('frame'), 'north': {'texture': '#face', 'uv': [0, 0, 16, 16]}}}
def plaque_model(name, texture):
    save_json(MODEL / f'{name}.json', {'textures': {'particle': f'snowyrails:block/{texture}',
        'face': f'snowyrails:block/{texture}', 'frame': 'snowyrails:block/district_rust'}, 'elements': [plaque_element]})
for name in ('district_station_sign', 'district_entry_sign', 'district_exit_sign', 'district_elevator_panel'):
    plaque_model(name, name); directional(name)
variants = {}
for floor in range(1, 15):
    name = f'district_floor_{floor}'
    plaque_model(name, name)
    for facing, y in rotations.items():
        variants[f'facing={facing},floor={floor}'] = {'model': f'snowyrails:block/{name}', 'y': y}
save_json(STATE / 'district_floor_sign.json', {'variants': variants})

for item, model in (('district_bench', 'district_bench'), ('district_sofa', 'district_sofa_single')):
    save_json(ITEM / f'{item}.json', {'parent': f'snowyrails:block/{model}'})
    save_json(LOOT / f'{item}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'entries': [{'type': 'minecraft:item', 'name': f'snowyrails:{item}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
# Additional concrete/plaster variations are generated after the original assets,
# keeping all existing textures deterministic and unchanged across regeneration.
for name, base in (
    ('district_panel_plain', (132, 138, 135)),
    ('district_panel_stained', (118, 124, 121)),
    ('district_panel_spalled', (133, 132, 123)),
    ('district_panel_ribbed', (121, 130, 129)),
):
    im = pixels(name, base, variation=10); d = ImageDraw.Draw(im)
    if name.endswith('plain'):
        for _ in range(40):
            x, y = rng.randrange(32), rng.randrange(32)
            d.point((x, y), fill=(162, 166, 157, 255))
        cracks(d, 1, color=(99, 103, 99, 255))
    elif name.endswith('stained'):
        for _ in range(9):
            x, y = rng.randrange(32), rng.randrange(4, 21)
            d.line((x, 0, x + rng.randrange(-1, 2), y), fill=(91, 101, 97, 255), width=rng.choice((1, 1, 2)))
        cracks(d, 1, color=(78, 85, 81, 255))
    elif name.endswith('spalled'):
        d.polygon([(0, 8), (4, 6), (8, 11), (12, 10), (16, 15), (14, 22), (8, 24), (4, 20), (0, 22)],
                  fill=(103, 107, 101, 255))
        for _ in range(45):
            x, y = rng.randrange(1, 16), rng.randrange(8, 24)
            d.point((x, y), fill=rng.choice([(82, 87, 83, 255), (171, 167, 149, 255)]))
        cracks(d, 2, color=(84, 87, 82, 255))
    else:
        for y in (6, 14, 22, 30):
            d.line((0, y, 31, y), fill=(99, 109, 106, 255))
            d.line((0, y + 1, 31, y + 1), fill=(148, 155, 150, 255))
        cracks(d, 1, color=(91, 95, 92, 255))
    save(im, name); cube(name)

for name, base in (('district_plaster_plain', (136, 155, 146)),
                   ('district_plaster_peeling', (132, 151, 141))):
    im = pixels(name, base, variation=7); d = ImageDraw.Draw(im)
    if name.endswith('peeling'):
        d.polygon([(0, 16), (5, 13), (9, 15), (13, 12), (18, 18), (15, 25), (9, 27), (3, 24), (0, 25)],
                  fill=(166, 164, 147, 255))
        cracks(d, 3, color=(96, 108, 98, 255))
    else:
        cracks(d, 1, color=(113, 128, 119, 255))
    save(im, name); cube(name)

# Faded fabric and plaid provide visibly different apartments while retaining
# the functional chair/sofa and two-part bed blockstate geometry.
im = pixels('district_sofa_fabric_green', (93, 116, 105), variation=9); d = ImageDraw.Draw(im)
for x in range(4, 32, 8): d.line((x, 0, x, 31), fill=(70, 90, 81, 255))
for _ in range(18): d.point((rng.randrange(32), rng.randrange(32)), fill=(155, 164, 149, 255))
cracks(d, 2, color=(68, 79, 70, 255)); save(im, 'district_sofa_fabric_green')
im = pixels('district_bed_blanket_red', (123, 87, 79), variation=9); d = ImageDraw.Draw(im)
for x in range(3, 32, 8): d.line((x, 0, x, 31), fill=(92, 61, 57, 255), width=2)
for y in range(4, 32, 8): d.line((0, y, 31, y), fill=(160, 128, 107, 255))
cracks(d, 2, color=(76, 64, 58, 255)); save(im, 'district_bed_blanket_red')
for part in ('single', 'left', 'middle', 'right'):
    save_json(MODEL / f'district_sofa_green_{part}.json', {'parent': f'snowyrails:block/train_sofa_{part}',
        'textures': {'particle': 'snowyrails:block/district_sofa_fabric_green',
                     'velvet': 'snowyrails:block/district_sofa_fabric_green',
                     'wood': 'snowyrails:block/district_bench_wood', 'brass': 'snowyrails:block/district_rust'}})
save_json(STATE / 'district_sofa_green.json', json.loads(json.dumps(sofa).replace('train_sofa_', 'district_sofa_green_')))
for part in ('head', 'foot'):
    save_json(MODEL / f'district_bed_red_{part}.json', {'parent': f'snowyrails:block/train_bed_blue_{part}',
        'textures': {'particle': 'snowyrails:block/district_bed_blanket_red',
                     'blanket': 'snowyrails:block/district_bed_blanket_red',
                     'wood': 'snowyrails:block/district_bench_wood', 'plank': 'snowyrails:block/district_bench_wood',
                     'brass': 'snowyrails:block/district_rust'}})
save_json(STATE / 'district_bed_red.json', json.loads(json.dumps(bed).replace('train_bed_blue_', 'district_bed_red_')))
save_json(MODEL / 'district_armchair.json', {'parent': 'snowyrails:block/train_chair',
    'textures': {'particle': 'snowyrails:block/district_sofa_fabric_green',
                 'velvet': 'snowyrails:block/district_sofa_fabric_green',
                 'wood': 'snowyrails:block/district_bench_wood', 'brass': 'snowyrails:block/district_rust'}})
directional('district_armchair')
save_json(MODEL / 'district_table.json', {'textures': {'particle': 'snowyrails:block/district_bench_wood',
    'wood': 'snowyrails:block/district_bench_wood'}, 'elements': [
    element([1, 13, 1], [15, 16, 15], 'wood'), element([2, 0, 2], [4, 13, 4], 'wood'),
    element([12, 0, 2], [14, 13, 4], 'wood'), element([2, 0, 12], [4, 13, 14], 'wood'),
    element([12, 0, 12], [14, 13, 14], 'wood')]})
save_json(STATE / 'district_table.json', {'variants': {'': {'model': 'snowyrails:block/district_table'}}})

# Matte, worn kitchen furniture: restrained wood/enamel rather than train livery.
for name, base in (('district_kitchen_side', (147, 151, 138)),
                   ('district_kitchen_top', (112, 104, 91)),
                   ('district_residential_wood', (91, 75, 61))):
    im = pixels(name, base, variation=7); d = ImageDraw.Draw(im)
    for y in (7, 16, 25):
        d.line((0, y, 31, y), fill=tuple(max(0, c - 20) for c in base) + (255,))
    for _ in range(24):
        x, y = rng.randrange(32), rng.randrange(32)
        d.line((x, y, min(31, x + rng.randrange(1, 5)), y),
               fill=tuple(min(255, c + 15) for c in base) + (255,))
    save(im, name)
for name, base, cabinet in (('district_kitchen_drawer_front', (152, 158, 145), False),
                             ('district_kitchen_cabinet_front', (125, 145, 135), True),
                             ('district_dresser_front', (104, 83, 67), False),
                             ('district_cabinet_front', (98, 86, 71), True)):
    im = pixels(name, base, variation=8); d = ImageDraw.Draw(im)
    border = tuple(max(0, c - 37) for c in base) + (255,)
    highlight = tuple(min(255, c + 23) for c in base) + (255,)
    d.rectangle((1, 1, 30, 30), outline=border, width=2)
    if cabinet:
        for a, b in ((3, 15), (16, 28)):
            d.rectangle((a, 3, b, 28), outline=border)
            d.line((a + 2, 5, b - 2, 5), fill=highlight)
        d.rectangle((13, 13, 14, 18), fill=(65, 67, 61, 255))
        d.rectangle((17, 13, 18, 18), fill=(65, 67, 61, 255))
    else:
        for y in (3, 12, 21):
            d.rectangle((3, y, 28, y + 7), outline=border)
            d.line((5, y + 1, 26, y + 1), fill=highlight)
            d.rectangle((12, y + 3, 19, y + 4), fill=(61, 65, 59, 255))
    for _ in range(18):
        x, y = rng.randrange(2, 30), rng.randrange(2, 30)
        d.point((x, y), fill=highlight if rng.random() < .55 else border)
    save(im, name)
im = pixels('district_sink_top', (150, 155, 145), variation=6); d = ImageDraw.Draw(im)
d.rectangle((3, 3, 28, 26), fill=(99, 110, 105, 255), outline=(191, 195, 180, 255), width=2)
d.rectangle((7, 7, 24, 22), fill=(120, 135, 128, 255), outline=(72, 84, 80, 255))
d.ellipse((14, 14, 17, 17), fill=(63, 70, 67, 255)); save(im, 'district_sink_top')

def storage_model(name, front, side, top):
    save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube', 'textures': {
        'north': f'snowyrails:block/{front}', 'south': f'snowyrails:block/{side}',
        'east': f'snowyrails:block/{side}', 'west': f'snowyrails:block/{side}',
        'up': f'snowyrails:block/{top}', 'down': f'snowyrails:block/{side}',
        'particle': f'snowyrails:block/{side}'}})
    directional(name)
for name in ('district_kitchen_drawer', 'district_kitchen_cabinet'):
    storage_model(name, name + '_front', 'district_kitchen_side', 'district_kitchen_top')
for name in ('district_dresser', 'district_cabinet'):
    storage_model(name, name + '_front', 'district_residential_wood', 'district_residential_wood')
save_json(MODEL / 'district_sink.json', {'parent': 'snowyrails:block/train_sink', 'textures': {
    'particle': 'snowyrails:block/district_sink_top', 'front': 'snowyrails:block/district_kitchen_cabinet_front',
    'top': 'snowyrails:block/district_sink_top', 'enamel': 'snowyrails:block/district_kitchen_side',
    'brass': 'snowyrails:block/district_rust'}})
directional('district_sink')

save_json(MODEL / 'district_beacon_post.json', {'textures': {'particle': 'snowyrails:block/district_rust',
    'metal': 'snowyrails:block/district_rust'}, 'elements': [
    element([4, 0, 4], [12, 16, 12], 'metal')]})
save_json(STATE / 'district_beacon_post.json', {'variants': {'': {'model': 'snowyrails:block/district_beacon_post'}}})

# New usable district blocks have matching item models and normal self-drops.
for item, model in (
    ('district_sofa_green', 'district_sofa_green_single'), ('district_armchair', 'district_armchair'),
    ('district_table', 'district_table'), ('district_bed', 'district_bed_foot'),
    ('district_bed_red', 'district_bed_red_foot'), ('district_fridge_lower', 'district_fridge_lower'),
    ('district_fridge_upper', 'district_fridge_upper'), ('district_kitchen_drawer', 'district_kitchen_drawer'),
    ('district_kitchen_cabinet', 'district_kitchen_cabinet'), ('district_sink', 'district_sink'),
    ('district_dresser', 'district_dresser'), ('district_cabinet', 'district_cabinet'),
    ('district_beacon_post', 'district_beacon_post'), ('district_panel_plain', 'district_panel_plain'),
    ('district_panel_stained', 'district_panel_stained'), ('district_panel_spalled', 'district_panel_spalled'),
    ('district_panel_ribbed', 'district_panel_ribbed'), ('district_plaster_plain', 'district_plaster_plain'),
    ('district_plaster_peeling', 'district_plaster_peeling'),
):
    save_json(ITEM / f'{item}.json', {'parent': f'snowyrails:block/{model}'})
    save_json(LOOT / f'{item}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
        'entries': [{'type': 'minecraft:item', 'name': f'snowyrails:{item}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# 0.12.2 texture pass: leave the original seeded pass above in place so that
# regenerating does not change unrelated signs, furniture or loot. A separate
# random source creates independently weathered cube faces in one palette.
art = random.Random(0x12A1F00D)
face_names = ('north', 'south', 'east', 'west', 'up', 'down')
def grain(size, base, jitter=6):
    image = Image.new('RGBA', size)
    px = image.load()
    for yy in range(size[1]):
        for xx in range(size[0]):
            n = art.randint(-jitter, jitter)
            px[xx, yy] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    return image

def hairline(draw, count, color, max_y=31):
    for _ in range(count):
        x, y = art.randrange(3, 28), art.randrange(2, max_y - 5)
        points = [(x, y)]
        for _ in range(art.randrange(2, 5)):
            x = max(1, min(30, x + art.choice((-2, -1, 0, 1, 2))))
            y = min(max_y, y + art.randrange(2, 5))
            points.append((x, y))
        draw.line(points, fill=color, width=1)

def chipped_patch(image, base, x, y, width, height):
    # Soft, irregular areas of worn paint rather than one repeated light polygon.
    mask = Image.new('1', image.size, 0); md = ImageDraw.Draw(mask)
    md.polygon([(x, y + height // 3), (x + 2, y + 1), (x + width // 2, y + 2),
                (x + width - 2, y), (x + width, y + height // 2),
                (x + width - 3, y + height - 1), (x + width // 3, y + height),
                (x + 1, y + height - 2)], fill=1)
    pix, m = image.load(), mask.load()
    for py in range(max(0, y), min(image.height, y + height + 1)):
        for px in range(max(0, x), min(image.width, x + width + 1)):
            if m[px, py]:
                delta = art.randint(-4, 4)
                pix[px, py] = tuple(max(0, min(255, c + delta)) for c in base) + (255,)

def distinct_cube(name, kind):
    textures = {}
    for face in face_names:
        tex_name = name if face == 'north' else f'{name}_{face}'
        if kind.startswith('plaster'):
            im = grain((32, 32), (130, 149, 141), 5)
            draw = ImageDraw.Draw(im)
            if kind == 'plaster_peeling' and face not in ('up', 'down'):
                # Keep most of the painted surface intact and the chip close in
                # colour to the surrounding paint, with a different shape per face.
                for _ in range(1 + art.randrange(2)):
                    x, y = art.randrange(3, 20), art.randrange(4, 22)
                    chipped_patch(im, (145, 150, 139), x, y, art.randrange(5, 10), art.randrange(4, 8))
                hairline(draw, 1, (103, 122, 113, 255))
            elif kind == 'plaster_old' and face not in ('up', 'down'):
                chipped_patch(im, (139, 148, 138), art.randrange(3, 19), art.randrange(4, 22), 6, 5)
                hairline(draw, 1, (110, 128, 120, 255))
            elif face not in ('up', 'down') and art.random() < 0.55:
                hairline(draw, 1, (118, 136, 127, 255))
        else:
            im = grain((32, 32), (128, 134, 130), 7); draw = ImageDraw.Draw(im)
            if kind in ('panel', 'panel_cracked'):
                draw.line((0, 0, 31, 0), fill=(88, 98, 93, 255), width=1)
                draw.line((0, 0, 0, 31), fill=(89, 98, 93, 255), width=1)
                hairline(draw, 2 if kind == 'panel_cracked' else 1, (91, 99, 94, 255))
            elif kind == 'panel_stained':
                for _ in range(4):
                    x = art.randrange(2, 30)
                    draw.line((x, 0, x + art.choice((-1, 0, 1)), art.randrange(8, 25)),
                              fill=(109, 119, 113, 255), width=1)
                hairline(draw, 1, (96, 104, 99, 255))
            elif kind == 'panel_spalled':
                chipped_patch(im, (112, 120, 113), art.randrange(3, 18), art.randrange(5, 19), 9, 7)
                hairline(draw, 1, (94, 103, 97, 255))
            elif kind == 'panel_ribbed':
                for yy in (7, 15, 23, 31):
                    draw.line((0, yy, 31, yy), fill=(110, 121, 115, 255))
                hairline(draw, 1, (102, 111, 105, 255))
            elif face not in ('up', 'down') and art.random() < 0.6:
                hairline(draw, 1, (106, 114, 108, 255))
        save(im, tex_name)
        textures[face] = f'snowyrails:block/{tex_name}'
    textures['particle'] = textures['north']
    save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube', 'textures': textures})
    # Position-seeded rotations vary neighbouring tiles without changing block IDs.
    save_json(STATE / f'{name}.json', {'variants': {'': [
        {'model': f'snowyrails:block/{name}', 'y': angle} for angle in (0, 90, 180, 270)]}})

for block_name, kind in (
    ('district_plaster', 'plaster_old'), ('district_plaster_plain', 'plaster_plain'),
    ('district_plaster_peeling', 'plaster_peeling'), ('district_panel', 'panel'),
    ('district_panel_cracked', 'panel_cracked'), ('district_panel_plain', 'panel_plain'),
    ('district_panel_stained', 'panel_stained'), ('district_panel_spalled', 'panel_spalled'),
    ('district_panel_ribbed', 'panel_ribbed'),
):
    distinct_cube(block_name, kind)

# Draw ONE 32x64 refrigerator, then crop its upper/lower blocks. A continuous
# outer case replaces the two nested cupboard frames. The subtle door seam is
# exactly at the block boundary: clicking either visible door opens its own
# compartment, without changing storage behaviour or existing block entities.
fridge_front = grain((32, 64), (158, 164, 150), 4)
p = fridge_front.load()
for y in range(3, 61):
    if y in (31, 32):
        continue
    base = (170, 177, 162) if y < 31 else (164, 171, 156)
    for x in range(3, 29):
        noise = art.randint(-2, 2)
        p[x, y] = tuple(c + noise for c in base) + (255,)
d = ImageDraw.Draw(fridge_front)
d.rectangle((0, 0, 31, 63), outline=(92, 104, 97, 255), width=1)
d.line((2, 1, 2, 61), fill=(181, 187, 172, 255))
d.line((29, 1, 29, 61), fill=(117, 129, 119, 255))
d.line((4, 4, 27, 4), fill=(190, 195, 180, 255))
d.line((4, 5, 4, 29), fill=(180, 186, 171, 255))
d.line((28, 4, 28, 30), fill=(120, 130, 120, 255))
d.line((3, 31, 28, 31), fill=(91, 104, 96, 255))
d.line((3, 32, 28, 32), fill=(181, 188, 173, 255))
d.line((4, 34, 27, 34), fill=(186, 193, 178, 255))
d.line((4, 35, 4, 59), fill=(178, 186, 170, 255))
d.line((28, 34, 28, 59), fill=(120, 130, 120, 255))
# A small horizontal freezer pull and a longer vertical main-door handle make
# the doors visually different, while each remains entirely within its block.
d.rounded_rectangle((16, 24, 25, 26), radius=1, fill=(80, 88, 82, 255))
d.line((17, 24, 24, 24), fill=(178, 186, 173, 255))
d.rounded_rectangle((21, 38, 24, 52), radius=1, fill=(76, 84, 79, 255))
d.line((22, 39, 22, 51), fill=(186, 191, 174, 255))
d.line((8, 62, 24, 62), fill=(96, 108, 100, 255))
# A few small chips, avoiding handles and the join.
for _ in range(32):
    x, y = art.randrange(1, 31), art.randrange(1, 63)
    if 23 <= y <= 33 or (20 <= x <= 25 and 37 <= y <= 53):
        continue
    d.point((x, y), fill=art.choice(((128, 115, 95, 255), (190, 195, 181, 255), (136, 148, 136, 255))))

# Left, right and back use different, continuous 32x64 images. Cooling coils
# are on the back only; side grain and rust stains are in different places.
fridge_left = grain((32, 64), (146, 155, 145), 5); d = ImageDraw.Draw(fridge_left)
d.line((1, 0, 1, 63), fill=(181, 187, 173, 255)); d.line((30, 0, 30, 63), fill=(111, 123, 114, 255))
for x, y, length in ((6, 8, 7), (21, 19, 9), (9, 45, 6)):
    d.line((x, y, x, y + length), fill=(125, 133, 122, 255))
fridge_right = grain((32, 64), (148, 156, 145), 5); d = ImageDraw.Draw(fridge_right)
d.line((1, 0, 1, 63), fill=(174, 184, 169, 255)); d.line((30, 0, 30, 63), fill=(110, 121, 113, 255))
for x, y, length in ((24, 7, 6), (8, 24, 7), (19, 46, 8)):
    d.line((x, y, x, y + length), fill=(123, 133, 123, 255))
fridge_back = grain((32, 64), (119, 129, 121), 6); d = ImageDraw.Draw(fridge_back)
d.rectangle((3, 5, 28, 56), outline=(83, 95, 88, 255), width=1)
for y in range(10, 51, 5):
    d.line((7, y, 24, y), fill=(65, 75, 70, 255), width=1)
    if y < 50: d.line((24 if (y // 5) % 2 == 0 else 7, y,
                       24 if (y // 5) % 2 == 0 else 7, y + 5), fill=(65, 75, 70, 255))
d.rectangle((10, 53, 22, 60), fill=(75, 84, 79, 255), outline=(97, 106, 98, 255))
fridge_top = grain((32, 32), (151, 160, 147), 5); d = ImageDraw.Draw(fridge_top)
d.rectangle((1, 1, 30, 30), outline=(111, 122, 112, 255))
d.line((3, 3, 26, 3), fill=(185, 191, 176, 255))
fridge_bottom = grain((32, 32), (105, 115, 108), 5); d = ImageDraw.Draw(fridge_bottom)
d.rectangle((2, 2, 29, 29), outline=(76, 86, 80, 255))
for x in (6, 11, 16, 21, 26): d.line((x, 8, x, 23), fill=(82, 92, 85, 255))
fridge_joint = grain((32, 32), (139, 148, 137), 4)
save(fridge_top, 'district_fridge_top'); save(fridge_bottom, 'district_fridge_bottom')
save(fridge_joint, 'district_fridge_joint')
for part, y in (('upper', 0), ('lower', 32)):
    for side_name, image in (('front', fridge_front), ('left', fridge_left),
                             ('right', fridge_right), ('back', fridge_back)):
        save(image.crop((0, y, 32, y + 32)), f'district_fridge_{part}_{side_name}')
    name = f'district_fridge_{part}'
    mapping = {'north': f'{name}_front', 'south': f'{name}_back',
               'west': f'{name}_left', 'east': f'{name}_right',
               'up': 'district_fridge_top' if part == 'upper' else 'district_fridge_joint',
               'down': 'district_fridge_joint' if part == 'upper' else 'district_fridge_bottom',
               'particle': f'{name}_front'}
    save_json(MODEL / f'{name}.json', {'parent': 'minecraft:block/cube',
        'textures': {face: f'snowyrails:block/{tex}' for face, tex in mapping.items()}})
    directional(name)

# 0.12.3 interior wear pass. Use an independent seed and only overwrite the
# wall assets: refrigerators, exteriors and signs retain their previous pixels.
# Every face is still drawn independently, including the graffiti variants.
wear = random.Random(0xC01D0123)
plaster_blocks = ('district_plaster', 'district_plaster_plain', 'district_plaster_peeling')
wall_faces = ('north', 'south', 'east', 'west')

def old_paint_patch(image, x, y, width, height):
    """One irregular missing-paint patch, with a broken edge and bare plaster."""
    mask = Image.new('1', image.size, 0)
    d = ImageDraw.Draw(mask)
    d.polygon([
        (x, y + height // 3), (x + 1, y + 1), (x + width // 3, y + 2),
        (x + width // 2, y), (x + width - 2, y + 1),
        (x + width - 1, y + height // 3), (x + width, y + height // 2),
        (x + width - 2, y + height - 1), (x + width // 2, y + height - 2),
        (x + width // 3, y + height), (x + 1, y + height - 1),
    ], fill=1)
    m, pixels = mask.load(), image.load()
    for py in range(max(1, y), min(31, y + height + 1)):
        for px in range(max(1, x), min(31, x + width + 1)):
            if not m[px, py]:
                continue
            edge = not (m[px - 1, py] and m[px + 1, py] and m[px, py - 1] and m[px, py + 1])
            base = (109, 127, 116) if edge else (176, 172, 155)
            noise = wear.randint(-5, 5)
            pixels[px, py] = tuple(c + noise for c in base) + (255,)
    # Small chips around the main edge make it less like a flat sticker.
    d = ImageDraw.Draw(image)
    for _ in range(5):
        px = max(1, min(30, x + wear.randint(-2, width + 2)))
        py = max(1, min(30, y + wear.randint(-2, height + 2)))
        d.point((px, py), fill=wear.choice(((158, 158, 144, 255), (112, 128, 116, 255))))


def old_plaster(name, face):
    tex = name if face == 'north' else f'{name}_{face}'
    im = Image.open(TEX / f'{tex}.png').convert('RGBA')
    d = ImageDraw.Draw(im)
    # Irregular damp/grime streaks and fractured paint, not a repeated border.
    for _ in range(3 if name != 'district_plaster_plain' else 2):
        x = wear.randrange(2, 30)
        y = wear.randrange(1, 19)
        length = wear.randrange(3, 10)
        tone = wear.choice(((104, 125, 115, 255), (111, 130, 119, 255), (117, 132, 121, 255)))
        d.line((x, y, x + wear.choice((-1, 0, 0, 1)), min(30, y + length)), fill=tone)
        if wear.random() < 0.5:
            d.point((x + 1, min(30, y + length + 1)), fill=tone)
    count = 2 if name in ('district_plaster_plain', 'district_plaster') else 3
    for _ in range(count):
        width = wear.randrange(6, 10) if name == 'district_plaster_plain' else wear.randrange(7, 12)
        height = wear.randrange(4, 7) if name == 'district_plaster_plain' else wear.randrange(5, 9)
        x, y = wear.randrange(2, 30 - width), wear.randrange(2, 30 - height)
        old_paint_patch(im, x, y, width, height)
    d = ImageDraw.Draw(im)
    cracks = 1 if name == 'district_plaster_plain' else 2
    for _ in range(cracks):
        x, y = wear.randrange(2, 27), wear.randrange(2, 19)
        points = [(x, y)]
        for _ in range(wear.randrange(3, 6)):
            x = max(1, min(30, x + wear.choice((-2, -1, 0, 1, 2))))
            y = min(30, y + wear.randrange(1, 4))
            points.append((x, y))
        d.line(points, fill=(80, 101, 92, 255))
        px, py = points[len(points) // 2]
        d.line((px, py, max(1, px - 2), min(30, py + 3)), fill=(91, 111, 101, 255))
    save(im, tex)


for block in plaster_blocks:
    for face in wall_faces:
        old_plaster(block, face)

# One glyph or inscription occupies just ONE face of a model. Position-seeded
# weighted variants make graffiti sparse and stable, while the other five faces
# remain ordinary independently weathered plaster. No new block IDs or world edits.
graffiti_designs = (
    ('vasya', ('ВАСЯ', 'ЛОХ'), (161, 66, 53)),
    ('here', ('ЗДЕСЬ', 'БЫЛИ'), (68, 79, 73)),
    ('forgotten', ('НАС', 'ЗАБЫЛИ'), (205, 198, 169)),
    ('alive', ('КТО', 'ЖИВ?'), (189, 133, 65)),
    ('heart', (), (153, 67, 58)),
    ('signal', ('СЛУШАЙ', 'РАДИО'), (77, 80, 65)),
    ('spring', ('БУДЕТ', 'ВЕСНА'), (184, 124, 66)),
    ('home', ('МЫ', 'ДОМА'), (178, 69, 57)),
    ('north', ('НА', 'СЕВЕР'), (71, 79, 73)),
    ('arrow', (), (191, 137, 74)),
    ('star', (), (164, 70, 55)),
    ('sun', (), (195, 180, 143)),
)


def sprayed_wall(block, design, lines, ink, seed):
    spray = random.Random(seed)
    background = Image.open(TEX / f'{block}.png').convert('RGBA').resize((64, 64), Image.Resampling.NEAREST)
    mask = Image.new('L', (64, 64), 0)
    d = ImageDraw.Draw(mask)
    if lines:
        size = 15
        while size > 8 and any(d.textbbox((0, 0), text, font=font(size))[2] > 53 for text in lines):
            size -= 1
        face_font = font(size)
        for line_no, text in enumerate(lines):
            d.text((32 + spray.randrange(-2, 3), 23 + 17 * line_no), text,
                   font=face_font, fill=255, anchor='mm', stroke_width=0)
        mask = mask.rotate(spray.choice((-4, -2, 2, 4)), resample=Image.Resampling.NEAREST)
    elif design == 'heart':
        # Small rough pictograms break up the written inscriptions.
        d.line([(32, 48), (12, 30), (12, 20), (17, 15), (23, 16), (31, 23),
                (38, 16), (45, 15), (51, 20), (51, 30), (35, 46)], fill=255, width=3)
        d.line([(29, 23), (34, 31), (29, 36), (33, 43)], fill=255, width=2)
        d.line([(11, 52), (53, 10)], fill=255, width=2)
    elif design == 'arrow':
        d.line([(10, 34), (48, 34), (37, 22), (49, 34), (37, 46)], fill=255, width=4)
        d.line((14, 39, 32, 39), fill=255, width=2)
    elif design == 'star':
        d.line([(32, 12), (37, 26), (53, 27), (41, 37), (45, 52),
                (32, 43), (19, 52), (23, 37), (11, 27), (27, 26), (32, 12)], fill=255, width=3)
    else:  # sun, partially obscured by the weathering
        d.ellipse((22, 22, 42, 42), outline=255, width=4)
        for x0, y0, x1, y1 in ((32, 9, 32, 18), (32, 46, 32, 55), (9, 32, 18, 32),
                               (46, 32, 55, 32), (16, 16, 21, 21), (43, 43, 49, 49),
                               (43, 21, 49, 15), (15, 49, 21, 43)):
            d.line((x0, y0, x1, y1), fill=255, width=3)
    pixels, marks = background.load(), mask.load()
    ink_points = []
    for y in range(4, 60):
        for x in range(4, 60):
            if marks[x, y] < 110 or spray.random() < 0.06:
                continue
            shift = spray.randint(-12, 12)
            pixels[x, y] = tuple(max(0, min(255, c + shift)) for c in ink) + (255,)
            ink_points.append((x, y))
    # Sparse overspray and drips imply paint applied to the wall, not a clean sign.
    for _ in range(25):
        if not ink_points:
            break
        x, y = spray.choice(ink_points)
        x, y = max(1, min(62, x + spray.randrange(-3, 4))), max(1, min(62, y + spray.randrange(-3, 4)))
        pixels[x, y] = tuple(max(0, min(255, c + spray.randint(-18, 18))) for c in ink) + (255,)
    d = ImageDraw.Draw(background)
    for _ in range(3):
        if not ink_points:
            break
        x, y = spray.choice(ink_points)
        d.line((x, y, x, min(62, y + spray.randrange(2, 5))), fill=ink + (255,))
    save(background, f'{block}_graffiti_{design}')


for block_index, block in enumerate(plaster_blocks):
    variants = [{'model': f'snowyrails:block/{block}', 'y': angle, 'weight': 180}
                for angle in (0, 90, 180, 270)]
    for index, (design, lines, ink) in enumerate(graffiti_designs):
        model = f'{block}_graffiti_{design}'
        sprayed_wall(block, design, lines, ink, 0x123F00D + block_index * 100 + index)
        save_json(MODEL / f'{model}.json', {'parent': f'snowyrails:block/{block}',
            'textures': {'north': f'snowyrails:block/{model}'}})
        variants.extend({'model': f'snowyrails:block/{model}', 'y': angle, 'weight': 1}
                        for angle in (0, 90, 180, 270))
    save_json(STATE / f'{block}.json', {'variants': {'': variants}})

print('Generated Station 1 textures, models, state variants and loot.')
