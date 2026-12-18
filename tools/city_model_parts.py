"""Original 3-D merchandise and shelving for the Station 3 interiors.

Coordinates are Minecraft model pixels. Goods are made from individual solid
cuboids rather than an image of goods pasted onto a flat box. The models share
one small material atlas and a visibly separate, solid shelf backing.
"""

MATERIALS = (
    'black', 'steel', 'cream', 'wood',
    'red', 'blue', 'green', 'yellow',
    'purple', 'pale_blue', 'brown', 'orange',
    'pink', 'white', 'tan', 'leaf',
)
MATERIAL_RGB = (
    (45, 48, 46), (151, 157, 151), (225, 215, 188), (143, 105, 72),
    (177, 70, 58), (73, 118, 145), (89, 138, 91), (213, 177, 81),
    (143, 100, 151), (159, 195, 194), (110, 77, 57), (203, 123, 65),
    (210, 147, 151), (229, 232, 218), (192, 156, 112), (65, 119, 72),
)

# Six different silhouettes in each display. Colours alternate within types;
# for example a hardware shelf has actual hammer, wrench, saw and screwdriver
# shapes rather than six copies of a wrench picture.
STOCK_PLANS = {
    'food_shelf':        ('can', 'packet', 'bottle', 'jar', 'box', 'can'),
    'medicine_shelf':    ('medical_box', 'bottle', 'bandage', 'jar', 'medical_box', 'packet'),
    'bottle_shelf':      ('bottle', 'bottle_tall', 'jar', 'bottle_short', 'bottle', 'bottle_tall'),
    'display_bread':     ('loaf', 'buns', 'packet', 'loaf', 'buns', 'box'),
    'display_produce':   ('fruit_crate', 'root_crate', 'cabbage', 'fruit_crate', 'root_crate', 'cabbage'),
    'display_tools':     ('wrench', 'hammer', 'screwdriver', 'toolbox', 'saw', 'pliers'),
    'display_magazines': ('books', 'stack', 'packet', 'books', 'stack', 'books'),
    'display_books':     ('books', 'stack', 'books', 'book_single', 'books', 'stack'),
    'display_flowers':   ('flower', 'bouquet', 'plant', 'flower_tall', 'vase', 'bouquet'),
    'display_clothes':   ('folded', 'folded_stack', 'boot', 'folded', 'hat', 'folded_stack'),
    'display_toys':      ('toy_car', 'toy_blocks', 'toy_doll', 'toy_train', 'toy_blocks', 'toy_boat'),
    'display_electronics': ('radio', 'screen', 'speaker', 'radio', 'box', 'screen'),
    'display_meat':      ('meat', 'sausages', 'box', 'meat', 'sausages', 'packet'),
    'display_fish':      ('fish', 'fish_tall', 'can', 'fish', 'box', 'fish_tall'),
    'display_watches':   ('clock', 'watch_band', 'alarm_clock', 'clock_small', 'pocket_watch', 'watch_band'),
    'display_post':      ('parcel', 'envelope', 'mail_tube', 'parcel', 'envelope', 'stack'),
    'display_cafe':      ('cup', 'kettle', 'jar', 'cup', 'plate', 'kettle'),
    'display_medical':   ('medical_box', 'bottle', 'bandage', 'jar', 'medical_box', 'bottle_short'),
    'display_parcels':   ('parcel', 'parcel_small', 'envelope', 'mail_tube', 'box', 'parcel_small'),
    'display_kitchen':   ('kettle', 'cup', 'plate', 'jar', 'pot', 'cup'),
}


def make_stock_textures(folder):
    """Shared physical materials; deterministic and safe to call from either generator."""
    from PIL import Image, ImageDraw
    import random
    folder.mkdir(parents=True, exist_ok=True)
    atlas = Image.new('RGBA', (64, 64))
    draw = ImageDraw.Draw(atlas)
    for i, colour in enumerate(MATERIAL_RGB):
        x, y = (i % 4) * 16, (i // 4) * 16
        draw.rectangle((x, y, x + 15, y + 15), fill=colour + (255,))
        rng = random.Random(3300 + i)
        for _ in range(20):
            px, py, delta = x + rng.randrange(16), y + rng.randrange(16), rng.randint(-9, 9)
            draw.point((px, py), fill=tuple(max(0, min(255, c + delta)) for c in colour) + (255,))
    atlas.save(folder / 'third_station_stock_materials.png')
    # A solid, lighter back is close to the goods rather than a dark void.
    back = Image.new('RGBA', (64, 64), (128, 109, 83, 255))
    d = ImageDraw.Draw(back)
    for x in (0, 16, 32, 48):
        d.line((x, 0, x, 63), fill=(104, 87, 66, 255), width=1)
        d.line((x + 2, 0, x + 2, 63), fill=(146, 125, 96, 255), width=1)
    rng = random.Random(3312)
    for _ in range(80):
        x, y = rng.randrange(64), rng.randrange(64)
        d.point((x, y), fill=(rng.randrange(112, 139), rng.randrange(94, 118), rng.randrange(72, 91), 255))
    back.save(folder / 'third_station_shelf_back.png')


def cube(start, end, texture):
    return {'from': start, 'to': end,
            'faces': {face: {'texture': texture}
                      for face in ('north', 'south', 'east', 'west', 'up', 'down')}}


def material_box(elements, start, end, material):
    """A true 3-D coloured part; crop a single material swatch on every face."""
    n = MATERIALS.index(material)
    u, v = (n % 4) * 4, (n // 4) * 4
    uv = [u + .3, v + .3, u + 3.7, v + 3.7]
    elements.append({'from': start, 'to': end,
                     'faces': {face: {'texture': '#materials', 'uv': uv}
                               for face in ('north', 'south', 'east', 'west', 'up', 'down')}})


def merchandise(elements, kind, center, bottom, variation):
    """Make one piece or group in a 4-by-6-by-7 pixel shelf compartment."""
    x, y = center, bottom
    colours = ('red', 'blue', 'green', 'yellow', 'purple', 'orange')
    colour = colours[variation % len(colours)]

    def box(x1, y1, z1, x2, y2, z2, material):
        material_box(elements, [round(x + x1, 2), round(y + y1, 2), round(z1 - .5, 2)],
                     [round(x + x2, 2), round(y + y2, 2), round(z2 - .5, 2)], material)

    if kind in ('box', 'packet', 'medical_box', 'bandage', 'parcel', 'parcel_small', 'envelope'):
        w = 1.05 if kind == 'parcel_small' else 1.45
        h = 2.3 if kind in ('envelope', 'parcel_small') else 3.9 if kind in ('packet', 'medical_box') else 3.2
        back = 5.8 if kind == 'envelope' else 8.5
        material = 'white' if kind in ('medical_box', 'bandage', 'envelope') else 'tan' if 'parcel' in kind else colour
        box(-w, 0, 4, w, h, back, material)
        if 'parcel' in kind:
            box(-.22, .05, 3.85, .22, h - .05, 4, 'cream')
            box(-.9, h * .44, 3.78, -.35, h * .75, 3.85, 'white')
        elif kind in ('medical_box', 'bandage'):
            box(-.2, .75, 3.8, .2, min(h - .3, 2.9), 4, 'red')
            box(-.8, 1.35, 3.75, .8, 1.75, 3.8, 'red')
        else:
            box(-.8, .9, 3.8, .8, 2.3, 4, 'cream')
            box(-.55, 1.65, 3.7, .55, 1.85, 3.8, 'black')
    elif kind in ('can', 'jar', 'bottle', 'bottle_tall', 'bottle_short'):
        if kind in ('can', 'jar'):
            h = 2.8 if kind == 'can' else 3.4
            box(-1.05, 0, 4.5, 1.05, h, 7.4, colour if kind == 'can' else 'green')
            box(-1.12, h - .25, 4.4, 1.12, h, 7.5, 'steel')
            box(-.85, .8, 4.3, .85, 1.8, 4.5, 'cream')
        else:
            h = 3.4 if kind == 'bottle' else 4 if kind == 'bottle_tall' else 2.7
            bottle_colour = ('green', 'brown', 'pale_blue', 'orange', 'blue', 'green')[variation % 6]
            box(-.9, 0, 4.7, .9, h, 7, bottle_colour)
            box(-.43, h, 5.05, .43, h + .85, 6.65, bottle_colour)
            box(-.48, h + .85, 5, .48, h + 1.1, 6.7, 'steel')
            box(-.7, .9, 4.52, .7, 1.9, 4.7, 'cream')
    elif kind in ('books', 'book_single', 'stack'):
        if kind == 'stack':
            for i, c in enumerate((colour, 'cream', 'blue')):
                box(-1.35 + i * .1, i * .85, 4.6, 1.35 - i * .12, i * .85 + .7, 8.6, c)
        else:
            n = 1 if kind == 'book_single' else 3
            for i in range(n):
                left = -1.35 + i * .88 if n == 3 else -.85
                width = .72 if n == 3 else 1.7
                h = (4.1, 5.3, 4.6)[(i + variation) % 3]
                c = colours[(variation + i) % len(colours)]
                box(left, 0, 4.3, left + width, h, 8.7, c)
                box(left + .08, h * .67, 4.12, left + width - .08, h * .73, 4.3, 'cream')
    elif kind in ('flower', 'flower_tall', 'vase', 'bouquet', 'plant'):
        if kind == 'bouquet':
            box(-.75, 0, 5, .75, 1.7, 6.8, 'cream')
            for dx, h, blossom in ((-.8, 4.0, 'red'), (0, 5.1, 'pink'), (.8, 4.5, 'yellow')):
                box(dx - .12, 1.5, 5.6, dx + .12, h, 6.0, 'leaf')
                box(dx - .35, h - .4, 5.2, dx + .35, h + .4, 6.4, blossom)
        elif kind == 'plant':
            box(-1, 0, 4.7, 1, 2.1, 7, 'brown')
            box(-1.1, 1.9, 4.6, 1.1, 2.2, 7.1, 'tan')
            box(-.2, 2.2, 5.5, .2, 5.0, 6.0, 'leaf')
            box(-1.2, 2.8, 5.1, -.1, 3.5, 6.4, 'green')
            box(.1, 3.6, 5.1, 1.2, 4.4, 6.4, 'leaf')
        else:
            pot = 'blue' if kind == 'vase' else 'brown'
            box(-1, 0, 4.5, 1, 2.1, 7, pot)
            box(-1.15, 1.8, 4.4, 1.15, 2.2, 7.1, 'tan' if pot == 'brown' else 'cream')
            height = 5.0 if kind == 'flower_tall' else 4.3
            box(-.18, 2.2, 5.3, .18, height, 6.0, 'leaf')
            box(-.85, 3.0, 5.1, -.18, 3.5, 6.2, 'green')
            bloom = ('pink', 'yellow', 'red', 'purple', 'white', 'orange')[variation % 6]
            box(-.75, height - .3, 4.9, .75, height + .7, 6.4, bloom)
            box(-.3, height, 4.75, .3, height + .4, 4.9, 'yellow')
    elif kind in ('wrench', 'hammer', 'screwdriver', 'toolbox', 'saw', 'pliers'):
        if kind == 'wrench':
            box(-.35, .1, 4.5, .35, 4.1, 5.8, 'steel')
            box(-1.15, 3.7, 4.3, 1.15, 4.2, 6, 'steel')
            box(-1.15, 4.1, 4.3, -.65, 5.5, 6, 'steel')
            box(.65, 4.1, 4.3, 1.15, 5.5, 6, 'steel')
        elif kind == 'hammer':
            box(-.38, 0, 4.6, .38, 4.1, 5.7, 'wood')
            box(-1.45, 3.75, 4.1, 1.45, 5.0, 6.2, 'steel')
        elif kind == 'screwdriver':
            box(-.65, 0, 4.45, .65, 2.15, 5.9, 'red')
            box(-.25, 2.15, 4.8, .25, 5.25, 5.55, 'steel')
        elif kind == 'toolbox':
            box(-1.5, 0, 4.2, 1.5, 2.7, 7.5, 'red')
            box(-1.2, 2.7, 4.4, 1.2, 3.0, 7.3, 'black')
            box(-.75, 3, 5.1, .75, 3.4, 6.2, 'steel')
        elif kind == 'saw':
            box(-1.3, 1.0, 4.4, 1.25, 3.6, 5.6, 'steel')
            box(-1.45, .5, 4.2, -.8, 4, 5.8, 'wood')
            for offset in (-.6, 0, .6): box(offset, .7, 4.4, offset + .25, 1, 5.6, 'steel')
        else:
            for sign in (-1, 1):
                box(sign * .55 - .3, 0, 4.6, sign * .55 + .3, 2.8, 5.9, 'red')
                box(sign * .55 - .22, 2.8, 4.7, sign * .55 + .22, 5.1, 5.8, 'steel')
            box(-.75, 2.5, 4.3, .75, 3.1, 6, 'steel')
    elif kind in ('loaf', 'buns'):
        pieces = ((-1.4, 1.4),) if kind == 'loaf' else ((-1.45, -.15), (.15, 1.45))
        for a, b in pieces:
            box(a, 0, 4.4, b, 2.5, 8.5, 'tan')
            box(a + .15, 2.5, 4.6, b - .15, 3.15, 8.3, 'orange')
        if kind == 'loaf':
            for xx in (-.8, 0, .8): box(xx, 2.4, 4.25, xx + .2, 3, 4.4, 'cream')
    elif kind in ('fruit_crate', 'root_crate', 'cabbage'):
        box(-1.5, 0, 4.4, 1.5, .9, 8.6, 'wood')
        box(-1.5, .9, 4.4, -1.25, 1.6, 8.6, 'wood')
        box(1.25, .9, 4.4, 1.5, 1.6, 8.6, 'wood')
        if kind == 'cabbage':
            box(-1, .9, 4.7, 1, 2.9, 7.6, 'green')
            box(-.6, 2.9, 5.2, .6, 3.3, 7.1, 'leaf')
            box(-.9, 1.4, 4.55, .9, 1.7, 4.7, 'leaf')
        elif kind == 'root_crate':
            for dx in (-.8, 0, .8):
                box(dx - .25, .9, 4.7, dx + .25, 2.6, 7.5, 'orange')
                box(dx - .18, 2.6, 5.5, dx + .18, 3.3, 6.1, 'leaf')
        else:
            for i, dx in enumerate((-.85, .25)):
                box(dx, .9, 4.6, dx + .85, 2.6, 6.3, colours[(variation + i + 2) % 6])
                box(dx + .35, 2.6, 5.2, dx + .5, 3.1, 5.5, 'leaf')
    elif kind in ('folded', 'folded_stack'):
        count = 3 if kind == 'folded_stack' else 2
        for i in range(count):
            box(-1.45 + i * .1, i * 1.05, 4.4, 1.45 - i * .1, i * 1.05 + .9, 8.5,
                colours[(variation + i) % 6])
    elif kind in ('boot', 'hat'):
        if kind == 'boot':
            box(-.85, 0, 4.5, 1.3, .65, 8, 'black')
            box(-.7, .65, 4.6, 1.2, 1.8, 7.8, 'brown')
            box(-.7, 1.8, 6.2, .7, 4.0, 7.8, 'brown')
            box(-.7, 3.7, 6.1, .7, 4.05, 7.9, 'tan')
        else:
            box(-1.4, 0, 4.4, 1.4, .5, 8, 'black')
            box(-1, .5, 4.8, 1, 2.6, 7.6, colour)
            box(-1.05, .7, 4.7, 1.05, 1.2, 7.7, 'cream')
    elif kind == 'mail_tube':
        box(-1.45, 0, 4.9, 1.45, 1.3, 7.0, 'cream')
        box(-1.48, .15, 5.0, -1.25, 1.15, 6.9, 'brown')
        box(1.25, .15, 5.0, 1.48, 1.15, 6.9, 'brown')
        box(-.25, .1, 4.7, .25, 1.15, 4.9, 'red')
    elif kind.startswith('toy_'):
        if kind in ('toy_car', 'toy_train'):
            box(-1.45, .6, 4.4, 1.45, 2.1, 7.6, colour)
            box(-.8, 2.1, 4.8, .8, 3.25, 7.2, 'pale_blue')
            for xx in (-1.2, .65): box(xx, 0, 4.2, xx + .55, 1.1, 7.8, 'black')
            if kind == 'toy_train': box(.5, 3.2, 5.3, 1.0, 4, 6.4, 'black')
        elif kind == 'toy_blocks':
            box(-1.45, 0, 4.4, -.05, 1.7, 6.3, 'red')
            box(.05, 0, 5.2, 1.45, 1.7, 7.3, 'blue')
            box(-.7, 1.7, 4.7, .7, 3.4, 6.9, 'yellow')
        elif kind == 'toy_boat':
            box(-1.4, 0, 4.4, 1.4, 1.1, 8.0, 'blue')
            box(-.15, 1.1, 5.3, .15, 4.7, 5.8, 'wood')
            box(.15, 1.5, 5.35, 1.15, 4.1, 5.65, 'white')
        else:
            box(-.8, 0, 4.8, .8, 2.6, 6.6, 'pink')
            box(-.65, 2.6, 4.9, .65, 4.0, 6.5, 'tan')
            box(-.7, 3.75, 4.8, .7, 4.25, 6.6, 'brown')
            box(-.45, 3.1, 4.7, -.25, 3.35, 4.9, 'black')
            box(.25, 3.1, 4.7, .45, 3.35, 4.9, 'black')
            box(-.22, 2.85, 4.65, .22, 2.95, 4.9, 'red')
            box(-1.3, 1, 4.9, -.8, 2.4, 6.4, 'pink')
            box(.8, 1, 4.9, 1.3, 2.4, 6.4, 'pink')
    elif kind in ('radio', 'screen', 'speaker'):
        box(-1.4, 0, 4.4, 1.4, 3.4, 7.6, 'wood' if kind == 'radio' else 'black')
        if kind == 'screen': box(-1.1, .5, 4.2, 1.1, 2.9, 4.4, 'pale_blue')
        elif kind == 'radio':
            box(-1.15, 1.75, 4.2, .6, 2.8, 4.4, 'cream')
            box(.85, .7, 4.15, 1.15, 1.0, 4.4, 'steel')
        else:
            box(-.85, .65, 4.15, .85, 2.4, 4.4, 'steel')
            box(-.45, 1, 4.0, .45, 2, 4.15, 'black')
    elif kind in ('meat', 'sausages', 'fish', 'fish_tall'):
        box(-1.5, 0, 4.4, 1.5, .5, 8.4, 'cream')
        if kind == 'meat':
            box(-1.2, .5, 4.7, 1.2, 2.1, 7.8, 'red')
            box(-.8, 1.1, 4.5, .5, 1.4, 4.7, 'pink')
        elif kind == 'sausages':
            for dx in (-.9, 0, .9): box(dx - .3, .5, 4.7, dx + .3, 1.8, 7.5, 'brown')
        else:
            box(-1.0, .6, 5.0, 1.0, 2.4, 7.6, 'pale_blue')
            box(1.0, 1.0, 5.3, 1.45, 2.1, 7.2, 'steel')
            box(-.85, 1.7, 4.8, -.55, 2, 5.0, 'black')
            if kind == 'fish_tall': box(-.2, 2.4, 5.8, .5, 3.3, 6.8, 'steel')
    elif kind in ('clock', 'clock_small', 'watch_band', 'alarm_clock', 'pocket_watch'):
        if kind == 'watch_band':
            box(-.42, 0, 4.8, .42, 4.7, 6.5, 'brown')
            box(-1, 1.4, 4.4, 1, 3.3, 6.9, 'steel')
            box(-.7, 1.7, 4.2, .7, 3.0, 4.4, 'cream')
            box(-.1, 2.05, 4.1, .1, 2.75, 4.2, 'black')
        elif kind == 'alarm_clock':
            box(-1.2, .5, 4.5, 1.2, 3.4, 7.1, 'red')
            box(-.85, .9, 4.3, .85, 3.0, 4.5, 'cream')
            for dx in (-1.0, .5): box(dx, 3.4, 4.6, dx + .5, 4.0, 7, 'steel')
            box(-.1, 1.6, 4.1, .1, 2.6, 4.3, 'black')
        elif kind == 'pocket_watch':
            box(-1, .2, 4.7, 1, 2.6, 6.8, 'yellow')
            box(-.7, .5, 4.5, .7, 2.3, 4.7, 'cream')
            box(-.15, 2.6, 5.3, .15, 3.4, 6.2, 'yellow')
            box(-.1, 1.1, 4.3, .1, 1.9, 4.5, 'black')
        else:
            w, h = (1.2, 4.1) if kind == 'clock' else (.9, 3.2)
            box(-w, 0, 4.4, w, h, 7, 'brown')
            box(-w + .2, .5, 4.2, w - .2, h - .35, 4.4, 'cream')
            box(-.1, 1.2, 4.05, .1, h - .8, 4.2, 'black')
            box(0, 1.8, 4, .65, 2.05, 4.2, 'black')
    elif kind in ('cup', 'kettle', 'pot', 'plate'):
        if kind == 'plate':
            for i, col in enumerate(('white', 'cream', 'pale_blue')):
                box(-1.4, i * .48, 4.5, 1.4, i * .48 + .35, 8.2, col)
        else:
            h = 2.3 if kind == 'cup' else 3.0
            box(-1, 0, 4.5, 1, h, 7, 'white' if kind == 'cup' else 'steel')
            box(-1.05, h - .2, 4.4, 1.05, h, 7.1, 'black')
            box(1, .75, 5, 1.45, h - .35, 6.5, 'steel')
            if kind == 'kettle':
                box(-1.4, 1.3, 5.2, -1, 2.0, 6.2, 'steel')
                box(-.5, h, 5.3, .5, h + .4, 6.3, 'black')
    else:
        raise ValueError('unknown merchandise shape: ' + kind)


def stocked_shelf(name):
    """Visible back and deep boards, with six varied multi-part 3-D products."""
    prefix = 'snowyrails:block/third_station_'
    elements = [
        cube([0, 0, 10.5], [16, 16, 16], '#back'),
        cube([0, 0, 2], [1.2, 16, 16], '#case'),
        cube([14.8, 0, 2], [16, 16, 16], '#case'),
        *[cube([1.2, y, 2], [14.8, y + 1, 16], '#case') for y in (0, 8, 15)],
        # Deep dividers start behind the goods' fronts, not flat sprites.
        *[cube([x, y, 6], [x + .35, y + h, 10.5], '#case')
          for x in (5.85, 10.15) for y, h in ((1, 7), (9, 6))],
    ]
    for i, kind in enumerate(STOCK_PLANS[name]):
        merchandise(elements, kind, (3.45, 8, 12.55)[i % 3], (9, 1)[i // 3], i)
    return {
        'parent': 'minecraft:block/block',
        'textures': {'particle': prefix + name, 'face': prefix + name,
                     'case': prefix + 'shelf_wood', 'back': prefix + 'shelf_back',
                     'materials': prefix + 'stock_materials'},
        'elements': elements,
    }
