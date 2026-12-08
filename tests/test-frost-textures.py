#!/usr/bin/env python3
"""Check the frost PNGs and their HUD blits without third-party dependencies.

Visual acceptance still belongs in the game: these checks guard the transparent
centre, edge density, solid patches, and the code/texture size contract.
"""
from array import array
from pathlib import Path
import re
import struct
import zlib


ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/snowyrails/textures/gui"
HUD = ROOT / "src/main/java/com/snowyrails/client/hud/SnowyHudOverlay.java"


def paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    return a if pa <= pb and pa <= pc else b if pb <= pc else c


def read_rgba(path, size):
    data = path.read_bytes()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", f"{path}: invalid PNG signature"
    pos = 8
    compressed = bytearray()
    header = None
    while pos < len(data):
        length = struct.unpack_from(">I", data, pos)[0]
        kind = data[pos + 4:pos + 8]
        payload = data[pos + 8:pos + 8 + length]
        expected_crc = struct.unpack_from(">I", data, pos + 8 + length)[0]
        assert zlib.crc32(kind + payload) & 0xFFFFFFFF == expected_crc, f"{path}: bad {kind!r} CRC"
        pos += 12 + length
        if kind == b"IHDR":
            header = struct.unpack(">IIBBBBB", payload)
        elif kind == b"IDAT":
            compressed.extend(payload)
        elif kind == b"IEND":
            break
    assert header == (size, size, 8, 6, 0, 0, 0), (
        f"{path}: expected {size}x{size} non-interlaced RGBA"
    )
    raw = zlib.decompress(compressed)
    stride, bpp = size * 4, 4
    assert len(raw) == size * (stride + 1), f"{path}: incorrect decompressed length"
    previous = bytearray(stride)
    rows = []
    for y in range(size):
        offset = y * (stride + 1)
        filter_type = raw[offset]
        encoded = raw[offset + 1:offset + 1 + stride]
        row = bytearray(stride)
        for i, value in enumerate(encoded):
            left = row[i - bpp] if i >= bpp else 0
            up = previous[i]
            upper_left = previous[i - bpp] if i >= bpp else 0
            if filter_type == 0:
                predictor = 0
            elif filter_type == 1:
                predictor = left
            elif filter_type == 2:
                predictor = up
            elif filter_type == 3:
                predictor = (left + up) // 2
            elif filter_type == 4:
                predictor = paeth(left, up, upper_left)
            else:
                raise AssertionError(f"{path}: unknown PNG filter {filter_type}")
            row[i] = (value + predictor) & 0xFF
        rows.append(row)
        previous = row
    return rows


def coverage(rows, x0, y0, width, height):
    # Ignore antialias fringes when measuring the visible ice needles.
    count = sum(rows[y][x * 4 + 3] >= 48
                for y in range(y0, y0 + height)
                for x in range(x0, x0 + width))
    return count / (width * height)


def max_solid_patch(rows, size):
    """Find the densest 16x16 patch in 512px coordinates, including corners.

    A summed-area table lets us examine overlapping windows rather than only a
    fixed grid, so a solid patch cannot hide across two grid cells.
    """
    scale = size // 512
    width = 16 * scale
    stride = size + 1
    integral = array("I", [0]) * (stride * stride)
    for y, row in enumerate(rows):
        running = 0
        above = y * stride
        current = (y + 1) * stride
        for x in range(size):
            running += row[x * 4 + 3] >= 128
            integral[current + x + 1] = integral[above + x + 1] + running

    largest = 0
    for y in range(0, size - width + 1, scale):
        top, bottom = y * stride, (y + width) * stride
        for x in range(0, size - width + 1, scale):
            count = (integral[bottom + x + width] - integral[bottom + x]
                     - integral[top + x + width] + integral[top + x])
            largest = max(largest, count)
    return largest / (width * width)


def check_texture(name, size):
    rows = read_rgba(TEXTURES / name, size)
    alpha = [row[x * 4 + 3] for row in rows for x in range(size)]
    assert max(alpha) > 180, f"{name}: edge needles disappeared"
    assert sum(alpha) < size * size * 255 * 0.24, f"{name}: frost is too dense overall"
    assert sum(0 < a < 48 for a in alpha) < size * size * 0.15, f"{name}: faint fog instead of needles"

    # The whole 28%–72% square must remain completely transparent, not just
    # its centre pixel. Antialiasing at the perimeter cannot leak into it.
    inner_start = (size * 28 + 99) // 100
    inner_end = size * 72 // 100
    assert all(rows[y][x * 4 + 3] == 0
               for y in range(inner_start, inner_end)
               for x in range(inner_start, inner_end)), f"{name}: opaque central view"

    # Sample one-eighth-size squares in the corners and at each side midpoint.
    # The tolerances accommodate antialiasing at both resolutions; the denser
    # corners should still be composed of separated needles, not filled plates.
    region = size // 8
    middle = (size - region) // 2
    corners = [coverage(rows, x, y, region, region)
               for x in (0, size - region) for y in (0, size - region)]
    sides = [coverage(rows, x, y, region, region) for x, y in
             ((middle, 0), (middle, size - region), (0, middle), (size - region, middle))]
    assert all(0.50 <= value <= 0.78 for value in corners), f"{name}: corner coverage {corners}"
    assert all(0.18 <= value <= 0.42 for value in sides), f"{name}: side coverage {sides}"
    assert sum(corners) > 1.5 * sum(sides), f"{name}: corners do not grow denser than sides"
    solid_patch = max_solid_patch(rows, size)
    assert solid_patch < 0.92, f"{name}: continuous opaque patch ({solid_patch:.0%})"
    print(f"{name}: {size}x{size}, clear centre, "
          f"corner coverage {min(corners):.0%}–{max(corners):.0%}, "
          f"side coverage {min(sides):.0%}–{max(sides):.0%}, "
          f"largest dense patch {solid_patch:.0%}")


def check_hud():
    source = HUD.read_text(encoding="utf-8")
    method = source.split("private static void renderAtmosphere(", 1)[1].split(
        "private static void renderHotbarAndVitals(", 1
    )[0]
    for texture, size in (("FROST_VIGNETTE", 512), ("FROST_VIGNETTE_HEAVY", 1024)):
        pattern = (rf"gg\.blit\(\s*HudTheme\.{texture}\s*,[^;]*?"
                   rf"\b{size}\s*,\s*{size}\s*,\s*{size}\s*,\s*{size}\s*\)")
        assert re.search(pattern, method), f"{texture}: blit dimensions do not match PNG"
    assert "fillGradient(" not in method, "frost atmosphere has a screen-edge wash"
    alpha = re.search(r"float\s+baseFrostAlpha\s*=\s*([^;]+);", method)
    assert alpha and re.fullmatch(
        r"\s*cold\s*\*\s*\(\s*0\.10F\s*\+\s*0\.20F\s*\*\s*\(float\)\s*"
        r"Math\.pow\(\s*freezeProgress\s*,\s*1\.8(?:[dD])?\s*\)\s*\)\s*", alpha.group(1)
    ), "base frost alpha should grow from 10% to 30% with the 1.8 power curve"
    heavy = re.search(
        r"float\s+heavyAlpha\s*=\s*cold\s*\*\s*heavyFactor\s*\*\s*"
        r"([0-9.]+)F\s*\*\s*criticalPulse\s*;", method
    )
    assert heavy and 0.0 < float(heavy.group(1)) <= 0.06, "heavy overlay can whiten overlapping ice"
    print("HUD: matching blit sizes, 10%–30% alpha, limited heavy overlap, no gradient wash")


if __name__ == "__main__":
    check_texture("frost_vignette.png", 512)
    check_texture("frost_vignette_heavy.png", 1024)
    check_hud()
