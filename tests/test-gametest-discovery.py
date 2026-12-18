#!/usr/bin/env python3
"""Fail-closed automatic GameTest log gate and actual repository discovery."""
import importlib.util
from pathlib import Path
import re
import tempfile

path = Path('tools/verify-gametest-log.py')
spec = importlib.util.spec_from_file_location('gametest_log_gate', path)
gate = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gate)


def rejects(action, reason):
    try:
        action()
    except ValueError:
        return
    raise AssertionError(reason)


expected = {'alpha', 'beta'}
assert gate.verify('[Server] SNOWYRAILS_GAME_TEST_PASS alpha\nSNOWYRAILS_GAME_TEST_PASS beta\n', expected) == 2
rejects(lambda: gate.verify('SNOWYRAILS_GAME_TEST_PASS alpha\n', expected), 'Missing beta accepted')
rejects(lambda: gate.verify('SNOWYRAILS_GAME_TEST_PASS alphaSuffix\nSNOWYRAILS_GAME_TEST_PASS beta\n', expected), 'Prefix marker accepted')
rejects(lambda: gate.verify('SNOWYRAILS_GAME_TEST_PASS alpha FAILED\nSNOWYRAILS_GAME_TEST_PASS beta\n', expected), 'Nonterminal marker accepted')
rejects(lambda: gate.verify('SNOWYRAILS_GAME_TEST_PASS alpha\n' * 5, expected), 'Duplicate marker substituted missing test')
with tempfile.TemporaryDirectory() as temp:
    root = Path(temp)
    rejects(lambda: gate.discover(root), 'Empty discovery accepted')
    source = root / 'Example.java'
    text = '@GameTestHolder("snowyrails") class Example { @GameTest(template="empty") @SuppressWarnings("unchecked") public static void alpha(GameTestHelper h) {} }'
    source.write_text(text)
    assert gate.discover(root) == {'alpha'}
    source.write_text(text.replace('snowyrails', 'other'))
    rejects(lambda: gate.discover(root), 'Wrong namespace accepted')
    source.write_text(text.replace('public static void alpha', 'private void alpha'))
    rejects(lambda: gate.discover(root), 'Unparsed annotated method silently omitted')
    source.write_text(text)
    (root / 'Duplicate.java').write_text(text)
    rejects(lambda: gate.discover(root), 'Ambiguous duplicate marker name accepted')

names = gate.discover(Path('src/test/java'))
assert {'cargoPartialShiftDepositAndReloadKeepExactCounts', 'everyLeverDirectionChangesThrottleByAtMostOneStep',
        'serverShutdownDropsMediaAcrossDimensionsWithoutTouchingBlocks'} <= names
workflow = Path('.github/workflows/build.yml').read_text()
assert 'python3 tools/verify-gametest-log.py "$LOG"' in workflow
assert workflow.index('python3 tools/verify-gametest-log.py "$LOG"') < workflow.index('- name: Verify built JAR')
# All presently registered tests expose the expected marker name in source.
# Runtime proof is separately checked against the actual server log in CI.
sources = '\n'.join(p.read_text() for p in Path('src/test/java').rglob('*.java'))
for name in names:
    assert f'"{name}"' in sources or f'SNOWYRAILS_GAME_TEST_PASS {name}' in sources, name
print(f'Automatic log gate discovers {len(names)} GameTests, including extra annotations; missing, ambiguous and nonterminal markers rejected')
