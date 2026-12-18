from pathlib import Path
import json
root=Path('src/main/java/com/snowyrails')
s=(root/'progression/ProgressionSavedData.java').read_text()
assert s.index('data.recomputeStageUnlock();')<s.index('return data;')
assert 'if (slotBit < 0 || slotBit > 3) return false;' in s
assert 'slotBit & 3' not in s
for tier in [2,3,4]:assert f'tier{tier}Mask == FULL_SET_MASK' in s
m=(root/'progression/ProgressionManager.java').read_text()
assert 'player.getItemBySlot(slot)' in m and 'onItemCrafted' in m
assert 'syncAllBuiltGates(overworld, cur, true)' in m
r=(root/'world/RouteSavedData.java').read_text()
assert 'tag.getBoolean("YetiDefeated")' in r and 'tag.putBoolean("YetiDefeated", yetiDefeated)' in r
y=(root/'world/YetiEncounter.java').read_text()
assert 'EncounterDeathHandled' in y and 'route.markYetiDefeated()' in y
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for stage in range(3):assert str(stage+2) in d[f'progression.snowyrails.goal.{stage}']
 assert 'guide.snowyrails.page.3' in d
print('Progression: recover stale stage on load, reject invalid slot, preserve shared crafting/equipment semantics and persisted guardian victory')
