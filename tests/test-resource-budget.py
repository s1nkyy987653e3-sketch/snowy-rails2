"""Audit current guaranteed clothing budget, NOT a sufficiency acceptance gate.

Known shortages are deliberately reported; do not turn them into a 'balance passes'
claim. Excludes RNG loot, enemies, trades, POIs and legacy unused station builders.
If production recipes/cache routing change, update this audit and its written plan.
"""
from collections import Counter
from pathlib import Path
import re
r=Path('src/main/java/com/snowyrails')
recipes=(r/'progression/TrainRecipeRegistry.java').read_text()
armor=recipes.split('// ==================== TAB 0: ARMOR PROGRESSION')[1].split('// ==================== TAB 1:')[0]
needs={}
for tier,prefix in [(2,'insulated_'),(3,'arctic_'),(4,'expedition_')]:
 matches=re.findall(r'new TrainRecipe\("('+prefix+r'[^"\n]+)"(.*?)\)\)\);',armor,re.S)
 assert len(matches)==4,(tier,len(matches))
 total=Counter()
 for name,body in matches:
  costs=re.findall(r'cost\(ModItems\.(\w+), (\d+)\)',body)
  assert costs,name
  total.update({item:int(n) for item,n in costs})
 needs[tier]=total
builder=(r/'world/StationBuilder.java').read_text()
bonus=builder.split('static ItemStack[] buildBonusCacheForTier')[1].split('// ==================== AUXILIARY')[0]
parts={2:bonus.split('default ->')[1],3:bonus.split('case 2 ->')[1].split('case 3, 4 ->')[0],4:bonus.split('case 3, 4 ->')[1].split('default ->')[0]}
one=(r/'world/StationOneDistrict.java').read_text()
two=(r/'world/StationTwoVillage.java').read_text()
three=(r/'world/StationCityDistrict.java').read_text()
assert 'case 1 -> StationOneDistrict.build' in builder
assert 'case 2 -> StationSetpieces.buildStation2AbandonedVillage' in builder
assert 'case 3 -> StationSetpieces.buildStation3DeadCity' in builder
assert 'floor == FLOORS - 1 && room == 3' in one and one.count('buildBonusCacheForTier(1, true)')==1
assert 'h.row() == 4 && h.column() == 2' in two and two.count('buildBonusCacheForTier(2, true)')==1
assert 'floor == b.floors() - 1 && b.number() % 9 == 0' in three and three.count('buildBonusCacheForTier(3, false)')==1
# The current 21-building layout has residential upper floors in buildings9and18.
# Shop ground floors, hospital and school never invoke furnishApartment.
city=(r/'world/CityLayout.java').read_text()
assert 'row < 7' in city and 'if (row == 3 && column == 2) continue' in city
assert 'if (row == 5 && column == 2)' in city and 'Kind.HOSPITAL' in city
assert 'else if (floor == 0)' in three and 'furnishApartment(c, b, floor, fy)' in three
# Stable IDs9and18 occur in row2col2 and row6col0; neither special civic plot.
plots=[(row,col) for row in range(7) for col in range(3) if (row,col)!=(3,2)]
assert [plots[n-1] for n in (9,18)]==[(2,2),(6,0)]
expected={2:{'WOLF_PELT':5,'THICK_FABRIC':5,'SCRAP_METAL':0},3:{'THERMAL_LINING':5,'REINFORCED_CLOTH':5,'COPPER_WIRING':3},4:{'POLAR_MEMBRANE':5,'HEATING_COIL':3,'CRYO_ALLOY':5}}
print('AUDIT ONLY — current guaranteed station caches do NOT cover a full team-unlock suit:')
for tier in (2,3,4):
 stacks={item:int(n) for item,n in re.findall(r'new ItemStack\(ModItems\.(\w+)\.get\(\), (\d+) \* mult\)',parts[tier])}
 # stations1/2: one city-scale cache (mult2); station3: two normal caches (mult1).
 supplies={item:stacks[item]*2 for item in needs[tier]}
 deficit={item:max(0,required-supplies[item]) for item,required in needs[tier].items()}
 assert deficit==expected[tier],(tier,deficit)
 print(f'  station {tier-1} -> Tier {tier}:')
 for item,required in needs[tier].items():
  print(f'    {item}: need={required}, guaranteed={supplies[item]}, shortage={deficit[item]}')
print('Known-deficit arithmetic regression OK; sufficiency acceptance remains OPEN.')

reserve=(r/'world/StationClothingReserve.java').read_text()
for station in (1,2,3):
 body=reserve.split(f'case {station} ->')[1].split(';')[0]
 extra={item:int(n) for item,n in re.findall(r'new ItemStack\(ModItems\.(\w+)\.get\(\),([0-9]+)\)',body)}
 assert extra=={item:n for item,n in expected[station+1].items() if n},(station,extra)
print('0.43.1 reserve exactly covers audited baseline deficits; physical cache accessibility/whole campaign not certified.')
