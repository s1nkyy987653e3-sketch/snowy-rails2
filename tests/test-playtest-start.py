from pathlib import Path
import json,runpy
root=Path('src/main/java/com/snowyrails')
menu=(root/'client/screen/SnowyMainMenuScreen.java').read_text()
assert 'new SurvivalDifficultyScreen(this)' in menu and 'new SelectWorldScreen(this)' in menu
survival=(root/'client/screen/SurvivalWorldScreen.java').read_text()
for token in ['createFreshLevel','levelExists(folder)','SurvivalWorldSetup.settings','DeveloperWorldSetup::dimensions']:
 assert token in survival,token
warm=(root/'cold/WarmthDetector.java').read_text()
assert warm.index('StartingMansion.lightsOff(level)')<warm.index('StartingMansion.isSheltered(level')<warm.index('if (isNearHeatSource')
assert 'resumesAfterServerGap(dimId,shipId,System.nanoTime())' in (root/'train/vs/ValkyrienSkiesBridge.java').read_text()
# Verify spawn against the EXACT exported blocks, not a hand-written floor/roof fixture.
b=runpy.run_path('tests/test-player-house.py')['b']
def name(x,y,z):return b['Palette'][b['Blocks'][x+139+(z+18)*35+y*35*37]]['Name']
assert name(-123,2,0)=='minecraft:polished_diorite'
assert name(-123,4,0)=='minecraft:air' and name(-123,5,0)=='minecraft:air'
assert all(name(-107,y,-1)=='minecraft:air' for y in range(4,29))
assert any('roof' in name(-128,y,6) for y in range(16,29))
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for k in ['lights','supplies','leave','train','workbench','guide']:assert d['hud.snowyrails.start.'+k]
 assert d['menu.snowyrails.worlds'] and d['hud.snowyrails.hint.engineer_workbench']
print('Playtest startup: explicit survival preset, old saves retained, indoor authored arrival/tall hall, pause recovery and persistent contextual guidance')

loot=json.loads(Path("src/main/resources/data/snowyrails/loot_tables/chests/mansion_supplies.json").read_text())
assert not any(e.get("name", "").startswith("snowyrails:starter_") for pool in loot["pools"] for e in pool["entries"])
