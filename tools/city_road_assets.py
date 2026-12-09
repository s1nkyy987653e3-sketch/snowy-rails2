"""Custom, weathered roadside fixtures for the abandoned city.

The shipped assets are generated deterministically. Signs are thin metal sheets
with actual missing edge geometry, attached to a separately modelled post. A
broken sheet remains one connected object. Hanging signals have a separate
arm, housing, three lenses, hoods and mounting hardware; none emits light.
"""
from pathlib import Path
import json
import math
import random

PREFIX = 'third_station_'
NAMESPACE = 'snowyrails:block/' + PREFIX
SIGN_NAMES = ('pedestrian_sign', 'stop_sign', 'main_road_sign')
FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def _json(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def _faces(texture):
    return {face: {'texture': texture, 'uv': [0, 0, 16, 16]} for face in FACES}


def _cube(start, end, texture, *, rotation=None, faces=None):
    if faces is None:
        # Do not squeeze an entire 64-pixel metal sheet onto a two-pixel-wide
        # pole or bolt. Keep texel size roughly constant across the model.
        dx, dy, dz = (min(16, max(.25, end[i] - start[i])) for i in range(3))
        sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy),
                 'up': (dx, dz), 'down': (dx, dz)}
        faces = {face: {'texture': texture, 'uv': [0, 0, round(u, 3), round(v, 3)]}
                 for face, (u, v) in sizes.items()}
    part = {'from': [round(v, 3) for v in start], 'to': [round(v, 3) for v in end], 'faces': faces}
    if rotation is not None:
        part['rotation'] = rotation
    return part


def _rotate(variant, center, y=8.5, z=6.5):
    if variant not in (3, 4):
        return None
    return {'origin': [center, y, z], 'axis': 'z', 'angle': 22.5 if variant == 3 else -22.5}


def _offset(variant):
    return -3.5 if variant == 3 else 3.5 if variant == 4 else 0


def _weather(image, seed, heavy=False):
    """Pitted, faded paint with concentrated rust on edges and a legible centre."""
    from PIL import ImageDraw
    rng = random.Random(seed)
    px = image.load()
    # Uneven pigment, sampled from the existing paint, preserves recognisable symbols.
    for y in range(64):
        for x in range(64):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            delta = rng.choice((-11, -7, -4, 0, 0, 2, 5, 8))
            px[x, y] = (max(0, min(255, r + delta)), max(0, min(255, g + delta)),
                         max(0, min(255, b + delta)), a)
    draw = ImageDraw.Draw(image)
    rusts = ((89, 58, 42, 255), (119, 73, 44, 255), (148, 94, 55, 255),
             (77, 70, 61, 255), (179, 141, 91, 255))
    for _ in range(220 if heavy else 120):
        if rng.random() < .78:
            edge = rng.randrange(4)
            along, inset = rng.randrange(3, 61), rng.randrange(0, 8 if heavy else 5)
            x, y = ((inset, along), (63 - inset, along), (along, inset), (along, 63 - inset))[edge]
        else:
            x, y = rng.randrange(5, 59), rng.randrange(5, 59)
        if px[x, y][3] == 0:
            continue
        colour = rng.choice(rusts)
        draw.point((x, y), fill=colour)
        if rng.random() < .30 and x < 62 and px[x + 1, y][3]: draw.point((x + 1, y), fill=colour)
        if rng.random() < .16 and y < 62 and px[x, y + 1][3]: draw.point((x, y + 1), fill=colour)
    for _ in range(12 if heavy else 7):
        x, y = rng.randrange(5, 57), rng.randrange(5, 59)
        if px[x, y][3]:
            draw.line((x, y, min(62, x + rng.randrange(2, 6)), y), fill=(158, 146, 120, 255))


def _sign_texture(name, broken):
    from PIL import Image, ImageDraw, ImageFont
    image = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    if name == 'pedestrian_sign':
        d.rectangle((1, 1, 62, 62), fill=(98, 105, 101, 255))
        d.rectangle((3, 3, 60, 60), fill=(35, 75, 122, 255))
        d.rectangle((5, 5, 58, 58), outline=(68, 103, 141, 255), width=1)
        d.polygon([(32, 9), (56, 53), (8, 53)], fill=(203, 207, 195, 255))
        # A recognisable walker and separate black crossing stripes.
        d.rectangle((29, 18, 35, 23), fill=(24, 27, 27, 255))
        d.polygon([(28, 25), (33, 24), (37, 32), (34, 39), (29, 38), (26, 31)], fill=(25, 28, 27, 255))
        d.line((28, 27, 21, 32), fill=(25, 28, 27, 255), width=3)
        d.line((33, 27, 40, 32), fill=(25, 28, 27, 255), width=3)
        d.line((29, 36, 23, 43), fill=(25, 28, 27, 255), width=4)
        d.line((34, 37, 40, 43), fill=(25, 28, 27, 255), width=4)
        for x in (15, 24, 33, 42):
            d.polygon([(x, 47), (x + 5, 47), (x + 2, 51), (x - 3, 51)], fill=(24, 27, 26, 255))
    elif name == 'stop_sign':
        d.polygon([(19, 1), (45, 1), (62, 18), (62, 46), (45, 62), (19, 62), (1, 46), (1, 18)],
                  fill=(199, 203, 192, 255))
        d.polygon([(21, 5), (43, 5), (58, 20), (58, 44), (43, 58), (21, 58), (5, 44), (5, 20)],
                  fill=(142, 41, 34, 255))
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
        d.text((32, 32), 'STOP', fill=(219, 219, 201, 255), font=font, anchor='mm')
    else:
        d.polygon([(32, 1), (62, 32), (32, 62), (1, 32)], fill=(59, 61, 55, 255))
        d.polygon([(32, 4), (59, 32), (32, 59), (4, 32)], fill=(205, 209, 195, 255))
        d.polygon([(32, 11), (53, 32), (32, 53), (11, 32)], fill=(177, 143, 40, 255))
    _weather(image, {'pedestrian_sign': 312, 'stop_sign': 321, 'main_road_sign': 330}[name], broken)
    if broken:
        d = ImageDraw.Draw(image)
        # A crack stops inside the plate. In the pedestrian model a real notch
        # opens at the right edge; both sides stay attached to the main sheet.
        d.line([(62, 38), (55, 36), (50, 32), (43, 35), (37, 39), (31, 40)],
               fill=(45, 40, 35, 255), width=2)
        d.line([(54, 37), (49, 33), (43, 36), (38, 40)], fill=(159, 113, 73, 255), width=1)
        if name == 'pedestrian_sign':
            d.rectangle((56, 21, 63, 44), fill=(0, 0, 0, 0))
    return image


def _metal_texture(seed, dark=False):
    from PIL import Image, ImageDraw
    rng = random.Random(seed)
    image = Image.new('RGBA', (64, 64)); px = image.load()
    base = (48, 53, 52) if dark else (96, 103, 100)
    for y in range(64):
        for x in range(64):
            n = rng.randint(-10, 9) + (5 if x % 16 in (2, 3) else -4 if x % 16 == 15 else 0)
            px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    d = ImageDraw.Draw(image)
    for _ in range(95):
        x, y = rng.randrange(64), rng.randrange(64)
        c = rng.choice(((102, 65, 44, 255), (126, 76, 45, 255), (79, 57, 45, 255)))
        d.line((x, y, min(63, x + rng.randrange(1, 4)), min(63, y + rng.randrange(1, 4))), fill=c)
    return image


def _lens_atlas():
    from PIL import Image, ImageDraw
    image = Image.new('RGBA', (64, 64), (22, 26, 25, 255)); d = ImageDraw.Draw(image)
    colours = ((119, 38, 31), (147, 103, 31), (39, 94, 54))
    for i, c in enumerate(colours):
        x = i * 16
        d.rectangle((x, 0, x + 15, 15), fill=(23, 27, 26, 255))
        d.ellipse((x + 1, 1, x + 14, 14), fill=(8, 10, 10, 255), outline=(85, 86, 76, 255))
        d.ellipse((x + 3, 3, x + 12, 12), fill=c + (255,), outline=(42, 37, 32, 255))
        d.line((x + 4, 5, x + 6, 3), fill=tuple(min(255, v + 32) for v in c) + (255,))
        d.point((x + 10, 10), fill=(43, 39, 33, 255))
    d.rectangle((48, 0, 63, 15), fill=(20, 22, 21, 255))
    d.ellipse((49, 1, 62, 14), fill=(5, 7, 7, 255), outline=(100, 98, 85, 255))
    for line in (((50, 3), (53, 5), (54, 2)), ((60, 3), (58, 6), (62, 7)),
                 ((50, 12), (54, 10), (55, 14)), ((59, 13), (57, 10), (61, 9))):
        d.line(line, fill=(147, 150, 140, 255), width=1)
    d.line((53, 5, 58, 10), fill=(91, 79, 64, 255), width=1)
    return image


def _legacy_signal_texture(atlas):
    from PIL import Image
    image = Image.new('RGBA', (64, 64), (24, 28, 27, 255))
    for i, y in enumerate((1, 22, 43)):
        part = atlas.crop((i * 16, 0, i * 16 + 16, 16)).resize((18, 18), Image.Resampling.NEAREST)
        image.paste(part, (23, y))
    return image


def make_textures(folder):
    from PIL import Image
    folder.mkdir(parents=True, exist_ok=True)
    for name in SIGN_NAMES:
        for broken in (False, True):
            suffix = '_broken' if broken else ''
            _sign_texture(name, broken).save(folder / (PREFIX + name + suffix + '.png'))
    metal = _metal_texture(341)
    metal.save(folder / (PREFIX + 'road_post.png'))
    _metal_texture(351, True).save(folder / (PREFIX + 'signal_housing.png'))
    atlas = _lens_atlas()
    atlas.save(folder / (PREFIX + 'signal_lenses.png'))
    _legacy_signal_texture(atlas).save(folder / (PREFIX + 'traffic_light.png'))


def _sheet_boxes(kind, broken):
    # Bounding rectangle is x=1..15, y=1.5..15.5. Adjacent pieces share edges.
    if kind == 'pedestrian_sign':
        return ([(1, 1.5, 12, 15.5), (12, 1.5, 15, 5.7),
                 (12, 5.7, 13, 11), (12, 11, 15, 15.5)] if broken
                else [(1, 1.5, 15, 15.5)])
    if kind == 'stop_sign':
        bands = [(1.5, 3.5, 5, 11), (3.5, 5.5, 3, 13), (5.5, 11.5, 1, 15),
                 (11.5, 13.5, 3, 13), (13.5, 15.5, 5, 11)]
    else:
        bands = [(1.5, 3.5, 7, 9), (3.5, 5.5, 5, 11), (5.5, 7.5, 3, 13),
                 (7.5, 9.5, 1, 15), (9.5, 11.5, 3, 13),
                 (11.5, 13.5, 5, 11), (13.5, 15.5, 7, 9)]
    result = []
    for i, (y1, y2, x1, x2) in enumerate(bands):
        # A chipped right edge still meets both neighbouring bands and the post.
        if broken and i == len(bands) // 2: x2 -= 1.5
        result.append((x1, y1, x2, y2))
    return result


def _sheet_piece(box, center, depth, rotation):
    x1, y1, x2, y2 = box
    u0, u1 = (x1 - 1) * 16 / 14, (x2 - 1) * 16 / 14
    v0, v1 = (15.5 - y2) * 16 / 14, (15.5 - y1) * 16 / 14
    fs = _faces('#metal')
    fs['north'] = {'texture': '#face', 'uv': [round(u0, 3), round(v0, 3), round(u1, 3), round(v1, 3)]}
    return _cube([x1 + center - 8, y1, depth], [x2 + center - 8, y2, depth + .8],
                 '#metal', rotation=rotation, faces=fs)


def sign_model(name, variant):
    legacy = variant == 0
    variant = variant if variant in (0, 1, 2, 3, 4) else 1
    broken = variant in (2, 4)
    center = 8 + _offset(variant)
    depth = 14.8 if legacy else 5.7
    rotation = None if legacy else _rotate(variant, center, z=6.1)
    elements = [_sheet_piece(b, center, depth, rotation) for b in _sheet_boxes(name, broken)]
    if not legacy:
        # Post end, two straps and physical rivet heads are visibly connected.
        elements.append(_cube([center - 1.3, 0, 6.7], [center + 1.3, 8.8, 9.3], '#metal'))
        for y in (5, 11):
            elements.append(_cube([center - 2.2, y, 6.4], [center + 2.2, y + .7, 7.2],
                                  '#metal', rotation=rotation))
            elements.append(_cube([center - .4, y + .1, 5.3], [center + .4, y + .7, 5.7],
                                  '#metal', rotation=rotation))
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': {'particle': NAMESPACE + name,
                         'face': NAMESPACE + name + ('_broken' if broken else ''),
                         'metal': NAMESPACE + 'road_post'}, 'elements': elements}


def post_model(variant, segment):
    shift = _offset(variant)
    elements = []
    if segment == 0:
        # Metal shoe and four anchors replace the old full cobblestone pedestal.
        elements += [_cube([4, 0, 4], [12, 1.1, 12], '#metal'),
                     _cube([6, 1.1, 6], [10, 2.2, 10], '#metal')]
        for x in (4.8, 10.3):
            for z in (4.8, 10.3):
                elements.append(_cube([x, 1.1, z], [x + .9, 1.6, z + .9], '#metal'))
        if shift:
            elements.append(_cube([6.7, 2, 6.7], [9.3, 8, 9.3], '#metal'))
            rot = {'origin': [8, 7.8, 8], 'axis': 'z', 'angle': 22.5 if shift < 0 else -22.5}
            elements.append(_cube([6.7, 7.8, 6.7], [9.3, 17, 9.3], '#metal', rotation=rot))
            elements.append(_cube([6.3, 7.4, 6.3], [9.7, 8.4, 9.7], '#metal'))
        else:
            elements.append(_cube([6.7, 2, 6.7], [9.3, 16, 9.3], '#metal'))
    else:
        elements.append(_cube([6.7 + shift, 0, 6.7], [9.3 + shift, 16, 9.3], '#metal'))
        elements.append(_cube([6.3 + shift, 0, 6.3], [9.7 + shift, 1, 9.7], '#metal'))
    return {'parent': 'minecraft:block/block', 'textures': {'particle': NAMESPACE + 'road_post',
            'metal': NAMESPACE + 'road_post'}, 'elements': elements}


def _lens_faces(index, side='north'):
    faces = _faces('#housing')
    faces[side] = {'texture': '#lenses', 'uv': [4 * index, 0, 4 * (index + 1), 4]}
    return faces


def traffic_model(variant, mirror=False):
    textures = {'particle': NAMESPACE + 'traffic_light', 'metal': NAMESPACE + 'road_post',
                'housing': NAMESPACE + 'signal_housing', 'lenses': NAMESPACE + 'signal_lenses'}
    if variant == 0:
        # Old saves have a separately mounted signal in front of black concrete.
        faces = _faces('#housing')
        faces['north'] = {'texture': '#face', 'uv': [0, 0, 16, 16]}
        textures['face'] = NAMESPACE + 'traffic_light'
        elements = [_cube([3, 0, 13.3], [13, 16, 15.6], '#housing', faces=faces)]
        for y in (1, 6, 11):
            elements.append(_cube([3, y + 3, 12.2], [13, y + 4, 13.3], '#housing'))
        return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                'textures': textures, 'elements': elements}
    if variant == 5:
        # One continuous fallen assembly, low to the ground and away from zebras.
        elements = [_cube([-14, 1, 4], [2, 5, 12], '#housing'),
                    _cube([2, 1.8, 7], [28, 3.6, 9], '#metal'),
                    _cube([26, 0, 4], [30, 2, 12], '#metal')]
        for i, x in enumerate((-13.6, -8.5, -3.4)):
            elements.append(_cube([x, 5, 4.8], [x + 4.7, 5.2, 11.2], '#housing',
                                  faces=_lens_faces(3 if i == 2 else i, 'up')))
        elements += [_cube([-12, 0, 12.2], [-10, .6, 14], '#housing'),
                     _cube([3, 0, 3], [4.5, .6, 4.2], '#metal')]
        if mirror:
            for e in elements:
                x1, x2 = e['from'][0], e['to'][0]
                e['from'][0], e['to'][0] = 16 - x2, 16 - x1
        return {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements}

    center = 8 + _offset(variant)
    sign = 1 if mirror else -1
    head = center + 14 * sign
    x1, x2 = sorted((center, head))
    elements = [
        _cube([center - 1.3, 0, 6.7], [center + 1.3, 14, 9.3], '#metal'),
        _cube([center - 2, 11.5, 6], [center + 2, 14.5, 10], '#metal'),
        _cube([x1, 12, 6.8], [x2, 14.5, 9.2], '#metal'),
        _cube([head - 1, 10, 6.7], [head + 1, 12.3, 9.3], '#metal'),
        _cube([head - 4.5, -13, 4.7], [head + 4.5, 10.5, 10.5], '#housing'),
    ]
    # Each lens has its own dark recess and a projecting top and side hood.
    broken = variant in (2, 4)
    for i, bottom in enumerate((3, -4.5, -12)):
        top = bottom + 7
        elements.append(_cube([head - 3.7, bottom, 4.25], [head + 3.7, top, 4.7], '#housing',
                              faces=_lens_faces(3 if broken and i == 2 else i)))
        elements.append(_cube([head - 4.4, top, 2.7], [head + 4.4, top + .8, 4.9], '#housing'))
        for side in (-1, 1):
            a, b = (head - 4.5, head - 3.7) if side < 0 else (head + 3.7, head + 4.5)
            elements.append(_cube([a, bottom + .6, 3.5], [b, top, 4.9], '#housing'))
    # Riveted brackets and an exposed damaged wire, all joined to the housing.
    for x in (center, head):
        elements.append(_cube([x - .6, 12.6, 6.2], [x + .6, 13.7, 6.8], '#housing'))
    if broken:
        elements.append(_cube([head + 3.7, -13, 6.2], [head + 4.1, -8, 6.7], '#metal'))
        elements.append(_cube([head + 3.7, -13, 6.2], [head + 6, -12.6, 6.7], '#metal'))
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': textures, 'elements': elements}


def build_road_assets(textures, models, states, items, loot):
    for folder in (textures, models, states, items, loot): Path(folder).mkdir(parents=True, exist_ok=True)
    make_textures(textures)
    directions = (('north', 0), ('east', 90), ('south', 180), ('west', 270))
    for name in (*SIGN_NAMES, 'traffic_light'):
        id = PREFIX + name
        variants = {}
        for variant in range(6):
            for mirror in (False, True):
                if name == 'traffic_light':
                    suffix = '' if variant == 0 else f'_v{variant}' + ('_mirror' if mirror else '')
                    model = traffic_model(variant, mirror)
                else:
                    suffix = '' if variant == 0 else f'_v{min(variant, 4) if variant != 5 else 1}'
                    model = sign_model(name, variant)
                _json(models / (id + suffix + '.json'), model)
                for facing, angle in directions:
                    key = f'facing={facing},mirror={str(mirror).lower()},variant={variant}'
                    variants[key] = {'model': 'snowyrails:block/' + id + suffix, 'y': angle}
        _json(states / (id + '.json'), {'variants': variants})
        _json(items / (id + '.json'), {'parent': 'snowyrails:block/' + id + '_v1'})
        _json(loot / (id + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
              'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + id}],
              'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    id = PREFIX + 'road_post'
    variants = {}
    for variant in range(6):
        effective = variant if variant in (1, 2, 3, 4) else 1
        for segment in (0, 1):
            suffix = ('_base_v' if segment == 0 else '_shaft_v') + str(effective)
            _json(models / (id + suffix + '.json'), post_model(effective, segment))
            for facing, angle in directions:
                key = f'facing={facing},segment={segment},variant={variant}'
                variants[key] = {'model': 'snowyrails:block/' + id + suffix, 'y': angle}
    _json(states / (id + '.json'), {'variants': variants})
    _json(items / (id + '.json'), {'parent': 'snowyrails:block/' + id + '_base_v1'})
    _json(loot / (id + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
          'entries': [{'type': 'minecraft:item', 'name': 'snowyrails:' + id}],
          'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
