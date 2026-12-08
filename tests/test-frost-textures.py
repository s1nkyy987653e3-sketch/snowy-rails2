#!/usr/bin/env python3
"""Check that both in-game frost textures leave the middle of the view transparent.

Uses only the standard library so the same check runs on a clean CI runner.
"""
from pathlib import Path
import struct
import zlib


ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/snowyrails/textures/gui"


def paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    return a if pa <= pb and pa <= pc else b if pb <= pc else c


def read_rgba(path):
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
    assert header == (256, 256, 8, 6, 0, 0, 0), f"{path}: expected 256x256 non-interlaced RGBA"
    raw = zlib.decompress(compressed)
    stride, bpp = 256 * 4, 4
    assert len(raw) == 256 * (stride + 1), f"{path}: incorrect decompressed length"
    previous = bytearray(stride)
    rows = []
    for y in range(256):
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


for name, edge_width, max_alpha_sum in (
    ("frost_vignette.png", 34, 1_700_000),
    ("frost_vignette_heavy.png", 38, 3_800_000),
):
    rows = read_rgba(TEXTURES / name)
    alpha = [row[x * 4 + 3] for row in rows for x in range(256)]
    assert max(alpha) > 60, f"{name}: edge effect disappeared"
    assert sum(alpha) < max_alpha_sum, f"{name}: frost is too dense"
    assert all(rows[y][x * 4 + 3] == 0
               for y in range(edge_width, 256 - edge_width)
               for x in range(edge_width, 256 - edge_width)), f"{name}: opaque interior"
    print(f"{name}: thin feathered border, clear centre, valid PNG")
