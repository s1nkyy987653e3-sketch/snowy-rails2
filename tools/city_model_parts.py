"""Shared geometry for Station 3 stock displays.

All measurements are Minecraft model pixels.  The merchandise faces sit just
behind the leading edge of each shelf instead of on its distant back panel.
"""


def cube(start, end, texture):
    return {'from': start, 'to': end,
            'faces': {face: {'texture': texture}
                      for face in ('north', 'south', 'east', 'west', 'up', 'down')}}


def stocked_shelf(name):
    """Two roomy shelves with six independently modelled pieces of merchandise.

    Each picture has its own UV crop in the transparent 64x64 goods atlas.
    The bottoms of the goods sit exactly on the shelf boards; their fronts are
    only one model pixel behind the boards' leading edges, so they remain
    visible when the player views them from above or from either side.
    """
    prefix = 'snowyrails:block/third_station_'
    elements = [
        cube([0, 0, 14], [16, 16, 16], '#case'),
        cube([0, 0, 2], [1.5, 16, 16], '#case'),
        cube([14.5, 0, 2], [16, 16, 16], '#case'),
        *[cube([1.5, y, 2], [14.5, y + 1, 16], '#case') for y in (0, 8, 15)],
    ]
    for row, bottom in enumerate((9, 1)):
        for col in range(3):
            # Atlas goods are drawn at x=7,25,43 and y=5,35, 14x15 pixels.
            u, v = 7 + 18 * col, 5 + 30 * row
            uv = [u / 4, (v + 1) / 4, (u + 14) / 4, (v + 15) / 4]
            x = 1.8 + col * 4.2
            faces = {face: {'texture': '#side'} for face in ('east', 'west', 'up', 'down')}
            faces['north'] = {'texture': '#goods', 'uv': uv}
            faces['south'] = {'texture': '#goods', 'uv': uv}
            elements.append({'from': [x, bottom, 3], 'to': [x + 3.8, bottom + 6, 7], 'faces': faces})
    return {
        'parent': 'minecraft:block/block',
        'render_type': 'minecraft:cutout',
        'textures': {'particle': prefix + name, 'face': prefix + name,
                     'goods': prefix + name + '_goods', 'case': prefix + 'shelf_wood',
                     'side': prefix + 'stock_side'},
        'elements': elements,
    }
