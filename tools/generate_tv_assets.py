#!/usr/bin/env python3
"""Generate the original textures of the dining-car TV ("Электроника 402").

The PNG files are shipped source assets; this script is not needed to build.
Regeneration requires Pillow.  Everything is procedural pixel art: walnut veneer
with Soviet horizontal fluting, a warm convex tube (glass + dark bezel), the two
iconic knurled knobs ("КАНАЛ" and "ГРОМКОСТЬ"), the speaker grille slots, the
brass "ЭЛЕКТРОНИКА 402" nameplate and the two-tone power switch.

No external artwork or brand asset is embedded — the reference photo is only
matched by shape and colour palette.
"""
from pathlib import Path
import random

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/snowyrails/textures/block'
rng = random.Random(402_1970)


def walnut(size, base=(110, 66, 38), seed=0):
    """Vertical walnut veneer: fine streaks plus a soft warm sheen."""
    r = random.Random(seed)
    im = Image.new('RGBA', (size, size), base + (255,))
    px = im.load()
    for y in range(size):
        for x in range(size):
            grain = ((x * 7 + y * 3) % 11) - 5
            streak = r.randint(-7, 7)
            v = grain + streak
            px[x, y] = (
                max(0, min(255, base[0] + v)),
                max(0, min(255, base[1] + v // 2 + r.randint(-2, 2))),
                max(0, min(255, base[2] + v // 3)),
                255,
            )
    return im


def save(im, name):
    im.save(ROOT / (name + '.png'))


# ------------------------------------------------------------------ side faces
# Fluted walnut: three lit grooves per texture, the way the real cabinet front
# is milled; the grain runs vertically so the veneer reads as real wood.
for name, seed, base in (
    ('tv_side', 11, (104, 62, 36)),
    ('tv_top', 23, (120, 74, 42)),
):
    im = walnut(16, base, seed)
    d = ImageDraw.Draw(im)
    for y in (3, 8, 13):
        d.line((0, y, 15, y), fill=(base[0] - 30, base[1] - 20, base[2] - 12, 255))
        d.line((0, y + 1, 15, y + 1), fill=(base[0] + 32, base[1] + 22, base[2] + 12, 255))
    if name == 'tv_top':
        d.line((0, 0, 15, 0), fill=(base[0] + 26, base[1] + 18, base[2] + 10, 255))
    save(im, name)

# ------------------------------------------------------------------- back shell
back = walnut(16, (78, 47, 28), 31)
d = ImageDraw.Draw(back)
for y in range(2, 15, 3):
    d.line((2, y, 13, y), fill=(58, 35, 21, 255))
    d.line((2, y + 1, 13, y + 1), fill=(94, 57, 34, 255))
for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
    d.point((x, y), fill=(150, 146, 138, 255))
save(back, 'tv_back')

# ----------------------------------------------------------------- tube + glass
# 32x32 used by the BE renderer for the convex screen itself.
tube = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
d = ImageDraw.Draw(tube)
d.rounded_rectangle((0, 0, 31, 31), radius=9, fill=(22, 24, 22, 255))
d.rounded_rectangle((1, 1, 30, 30), radius=8, outline=(48, 50, 46, 255))
d.rounded_rectangle((2, 2, 29, 29), radius=7, fill=(108, 106, 92, 255))
# pale phosphor face with a soft corner falloff, reads as a switched-off CRT
for y in range(3, 29):
    for x in range(3, 29):
        dx, dy = (x - 15.5) / 13.0, (y - 15.5) / 13.0
        r = (dx * dx + dy * dy) ** 0.5
        if r > 1.02:
            continue
        fade = max(0.0, 1.0 - r * 0.85)
        v = int(120 + 96 * fade)
        tube.putpixel((x, y), (v, v - 6, v - 22, 255))
# horizontal scanlines and the wet-glass highlight in the upper left
for y in range(4, 29, 2):
    for x in range(4, 28):
        p = tube.getpixel((x, y))
        if p[3] and p[0] > 90:
            tube.putpixel((x, y), (max(0, p[0] - 16), max(0, p[1] - 15), max(0, p[2] - 14), 255))
d = ImageDraw.Draw(tube)
d.arc((4, 3, 20, 15), 195, 260, fill=(232, 236, 226, 190))
d.arc((6, 4, 18, 14), 200, 250, fill=(248, 250, 244, 120))
save(tube, 'tv_tube')

# Worn painted bezel ring around the tube (16x16, repeated on the frame model).
bezel = Image.new('RGBA', (16, 16), (46, 44, 40, 255))
d = ImageDraw.Draw(bezel)
d.rounded_rectangle((0, 0, 15, 15), radius=5, outline=(28, 27, 24, 255))
d.rounded_rectangle((1, 1, 14, 14), radius=4, outline=(74, 70, 62, 255))
for i in range(6):
    x, y = rng.randint(3, 12), rng.randint(3, 12)
    bezel.putpixel((x, y), (96, 90, 78, 255))
save(bezel, 'tv_bezel')

# ---------------------------------------------------------------- nameplate
plate = Image.new('RGBA', (64, 16), (176, 132, 60, 255))
d = ImageDraw.Draw(plate)
d.rectangle((0, 0, 63, 1), fill=(206, 166, 92, 255))
d.rectangle((0, 14, 63, 15), fill=(132, 94, 38, 255))
for x in range(0, 64, 4):
    d.line((x, 3, x, 12), fill=(160, 118, 52, 255))
# blocky carved letters: ЭЛЕКТРОНИКА 402, drawn as pixel strokes so no font is needed
glyphs = {
    'E': [(0, 0, 3, 0), (0, 0, 0, 6), (0, 3, 2, 3), (0, 6, 3, 6)],
    'L': [(0, 0, 0, 6), (0, 6, 3, 6)],
    'K': [(0, 0, 0, 6), (0, 3, 3, 0), (0, 3, 3, 6)],
    'T': [(0, 0, 3, 0), (1, 0, 1, 6)],
    'R': [(0, 0, 0, 6), (0, 0, 3, 0), (3, 0, 3, 3), (0, 3, 3, 3), (2, 3, 3, 6)],
    'O': [(0, 0, 3, 0), (0, 0, 0, 6), (3, 0, 3, 6), (0, 6, 3, 6)],
    'N': [(0, 0, 0, 6), (3, 0, 3, 6), (0, 0, 3, 6)],
    'I': [(1, 0, 1, 6)],
    'A': [(0, 0, 0, 6), (3, 0, 3, 6), (0, 0, 3, 0), (0, 3, 3, 3)],
}
word = 'ELEKTRONIKA'
x = 2
for ch in word:
    for (x0, y0, x1, y1) in glyphs[ch]:
        d.rectangle((x + min(x0, x1), 4 + min(y0, y1), x + max(x0, x1), 4 + max(y0, y1)),
                    fill=(62, 40, 16, 255))
    x += 4
# "402" on the right side of the plate
x += 2
for stroke in ((0, 0, 3, 0), (0, 1, 0, 5), (0, 5, 3, 5), (2, 3, 3, 5), (0, 3, 3, 3)):
    a, b, c, e = stroke
    d.rectangle((x + min(a, c), 4 + min(b, e), x + max(a, c), 4 + max(b, e)), fill=(62, 40, 16, 255))
x += 5
for stroke in ((0, 0, 2, 0), (2, 0, 2, 3), (0, 3, 2, 3), (0, 3, 0, 6), (0, 6, 2, 6)):
    a, b, c, e = stroke
    d.rectangle((x + min(a, c), 4 + min(b, e), x + max(a, c), 4 + max(b, e)), fill=(62, 40, 16, 255))
save(plate, 'tv_nameplate')

# ---------------------------------------------------------------- front panel
# 64x64: the wooden face around the tube, the speaker slots and the knob plate.
# The dark niche is exactly where the convex glass is drawn by the block entity
# renderer (x 2.56..13.25, y 4.75..12.44 in block pixels).
front = walnut(64, (112, 68, 40), 47)
d = ImageDraw.Draw(front)
for y in range(0, 64, 4):
    d.line((0, y, 63, y), fill=(92, 54, 30, 255))
    d.line((0, y + 1, 63, y + 1), fill=(134, 86, 52, 255))
d.rounded_rectangle((3, 3, 60, 44), radius=7, fill=(30, 30, 28, 255))
d.rounded_rectangle((4, 4, 59, 43), radius=6, outline=(62, 60, 54, 255))
d.rounded_rectangle((5, 5, 58, 42), radius=5, outline=(24, 24, 22, 255))
# speaker grille: three rows of milled slots under the tube (left side).
# Texture pixels are 1/4 of a block pixel, so each row is four pixels tall and the
# slots themselves are six pixels long to survive Minecraft's mipmapping.
for row in range(3):
    y = 46 + row * 5
    for x in range(5, 41, 8):
        d.rectangle((x, y, x + 6, y + 2), fill=(24, 17, 12, 255))
        d.line((x, y + 3, x + 6, y + 3), fill=(150, 98, 58, 255))
# knob plate: two knurled brass knobs (channel left, volume right) on the right
d.rectangle((41, 46, 62, 62), fill=(74, 46, 27, 255))
d.line((41, 46, 62, 46), fill=(132, 86, 50, 255))
d.line((41, 62, 62, 62), fill=(52, 32, 19, 255))
for cx, cy in ((47, 54), (57, 54)):
    d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=(176, 136, 64, 255),
              outline=(94, 68, 28, 255))
    d.ellipse((cx - 4, cy - 4, cx + 4, cy + 4), outline=(212, 176, 96, 255))
    d.line((cx, cy - 4, cx, cy - 1), fill=(66, 44, 18, 255))
    for a in range(-4, 5):
        d.point((cx + a, cy - 5), fill=(122, 88, 40, 255))
        d.point((cx + a, cy + 5), fill=(122, 88, 40, 255))
d.rectangle((43, 47, 45, 49), fill=(150, 44, 38, 255))
save(front, 'tv_front')

# ---------------------------------------------------------------- switches/trim
knob = Image.new('RGBA', (8, 8), (168, 128, 58, 255))
d = ImageDraw.Draw(knob)
d.ellipse((0, 0, 7, 7), outline=(92, 66, 28, 255))
d.line((4, 1, 4, 3), fill=(66, 44, 18, 255))
save(knob, 'tv_knob')

switch = Image.new('RGBA', (8, 4), (34, 32, 30, 255))
d = ImageDraw.Draw(switch)
d.rectangle((0, 0, 7, 3), fill=(52, 48, 42, 255))
d.rectangle((1, 1, 3, 2), fill=(146, 44, 38, 255))
save(switch, 'tv_switch')

print('tv textures written to', ROOT)
