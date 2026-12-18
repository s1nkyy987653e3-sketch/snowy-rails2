import json
from pathlib import Path
r=Path('src/main/resources/data/snowyrails/loot_tables/chests/mansion_supplies.json')
d=json.loads(r.read_text());assert d['type']=='minecraft:chest'
names={e['name']for p in d['pools']for e in p['entries']}
for n in ['scrap_pistol','hunting_rifle','ammo_bullet','dubles_100','dubles_500']:assert 'snowyrails:'+n in names
s=Path('src/main/java/com/snowyrails/world/StartingMansion.java').read_text()
assert 'level.getGameTime()+600' in s
assert '!on&&!state.getBoolean("LightsOff")' in s # repeated off cannot extend grace
s=Path('src/main/java/com/snowyrails/world/MansionSupplies.java').read_text()
for t in ['MansionSuppliesV1','box.isEmpty()','contains("LootTable")','equals(original)']:assert t in s
s=Path('src/main/java/com/snowyrails/cold/WarmthDetector.java').read_text()
assert s.index('CozyZoneRegistry.isInsideCozyZone')<s.index('StartingMansion.lightsOff')<s.index('if (isNearHeatSource')
assert not any(n.startswith('snowyrails:starter_') for n in names) # already equipped on first login
print('Mansion supplies: no duplicate starter clothes; currency/weapons/ammo/utilities, one-time non-destructive fill; 600 tick non-renewing grace, train refuge priority')

s=Path("src/main/java/com/snowyrails/cold/ColdEventHandler.java").read_text()
assert "warmingUp || data.getCozyReason()==CozyReason.MANSION_COOLING" in s # sync countdown even with a full cold gauge
