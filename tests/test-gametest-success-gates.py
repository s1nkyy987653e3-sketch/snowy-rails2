#!/usr/bin/env python3
"""Diagnostic failure markers must also be required on the successful CI path."""
from pathlib import Path
import re
workflow = Path('.github/workflows/build.yml').read_text()
loops = re.findall(r'for test in (.*?); do', workflow, re.S)
assert len(loops) == 2, 'Review the GameTest diagnostic and success gate loops'
def names(loop):
    return loop.replace('\\', '').split()
diagnostic, mandatory = map(names, loops)
assert len(mandatory) == len(set(mandatory)), 'Duplicate mandatory success gates'
missing = set(diagnostic) - set(mandatory)
assert not missing, f'Failure-only GameTest markers cannot gate success: {sorted(missing)}'
sources = '\n'.join(p.read_text() for p in Path('src/test/java').rglob('*.java'))
for name in mandatory:
    assert (re.search(r'void\s+' + re.escape(name) + r'\s*\(', sources)
            or f'SNOWYRAILS_GAME_TEST_PASS {name}\"' in sources), name
assert 'craftPacketRoundtripIncludesMenuSessionId' in mandatory
print(f'CI requires {len(mandatory)} unique success markers; diagnostic-only test list cannot hide missing tests')
