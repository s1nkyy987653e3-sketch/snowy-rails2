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

print('Generated Station 1 textures, models, state variants and loot.')
