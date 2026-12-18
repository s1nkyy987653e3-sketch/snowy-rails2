import runpy,json
from pathlib import Path
b=runpy.run_path('tests/test-player-house.py')['b'];a=b['Blocks'];p=b['Palette']
def state(x,y,z):return p[a[x+35*z+35*37*y]]['Name']
assert state(0,28,0)=='minecraft:dirt'
for x,y,z,wallz in [(22,5,16,15),(26,5,20,21),(21,5,20,21)]:
 assert state(x,y,z)=='minecraft:air'
 assert state(x,y,wallz)=='snowyrails:reference_stucco'
gifts=[(x,3,z)for x in range(23,30)for z in range(25,32)if state(x,3,z)=='snowyrails:holiday_rug_red'and state(x,4,z)=='snowyrails:holiday_fir_bough']
assert len(gifts)>24,len(gifts)
assert sum('holiday_car_'in state(x,y,z)for x in range(35)for y in range(29)for z in range(37))==5
for color in ['red','green','gold']:
 for size,h in [('small',7),('medium',10)]:
  m=json.loads(Path(f'src/main/resources/assets/snowyrails/models/block/holiday_gift_{color}_{size}.json').read_text())
  assert max(e['to'][1]for e in m['elements'])==h
src=Path('src/main/java/com/snowyrails/registry/ModBlocks.java').read_text()
assert 'BlockStateProperties.LIT)?15:0' in src
print(f'House refresh: entrance supports verified, 5 car parts and floating dirt identified, {len(gifts)} sized gift spots plus 4 original large presents; switchable light15')
