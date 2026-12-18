#!/usr/bin/env python3
"""Require a successful marker for EVERY registered source GameTest, not a hand-picked list.

This checks server fixture execution only. It is not client, VS2 or coop acceptance.
Keep legacy explicit milestone gates too: some check phases inside a larger test.
"""
import argparse
from pathlib import Path
import re
import sys

ANNOTATION = re.compile(r'@GameTest\s*\(')
METHOD = re.compile(
    r'@GameTest\s*\([^)]*\)\s*'
    r'(?:@\w+(?:\([^)]*\))?\s*)*'
    r'public\s+(?:static\s+)?void\s+(\w+)\s*\('
)
MARKER = re.compile(r'(?:^|\s)SNOWYRAILS_GAME_TEST_PASS ([A-Za-z_]\w*)\s*$', re.M)


def discover(source_root):
    names = {}
    for path in sorted(source_root.rglob('*.java')):
        text = path.read_text(encoding='utf-8')
        count = len(ANNOTATION.findall(text))
        if not count:
            continue
        if not re.search(r'@GameTestHolder\s*\(\s*"snowyrails"\s*\)', text):
            raise ValueError(f'{path}: GameTest namespace not explicitly snowyrails')
        methods = METHOD.findall(text)
        if len(methods) != count:
            raise ValueError(f'{path}: could parse {len(methods)} of {count} @GameTest methods; review parser')
        for name in methods:
            if name in names:
                raise ValueError(f'Duplicate GameTest marker name {name}: {names[name]} and {path}')
            names[name] = path
    if not names:
        raise ValueError(f'No source GameTests discovered in {source_root}')
    return set(names)


def verify(log, expected):
    passed = set(MARKER.findall(log))
    missing = expected - passed
    if missing:
        raise ValueError('Missing successful source GameTests: ' + ', '.join(sorted(missing)))
    return len(expected)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('log', type=Path)
    parser.add_argument('--sources', type=Path, default=Path('src/test/java'))
    args = parser.parse_args()
    try:
        count = verify(args.log.read_text(encoding='utf-8', errors='replace'), discover(args.sources))
    except (OSError, ValueError) as exc:
        print(f'GameTest discovery gate FAILED: {exc}', file=sys.stderr)
        return 1
    print(f'GameTest discovery gate: all {count} source methods emitted successful markers')
    return 0


if __name__ == '__main__':
    sys.exit(main())
