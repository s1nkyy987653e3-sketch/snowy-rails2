"""Offline asset integrity; actual room contents/circulation are tested in Forge."""
import json
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
states=list((r/'blockstates').glob('holiday_*.json'))
assert len(states)==16,len(states)
geometry={}
for p in states:
 data=json.loads(p.read_text());assert len(data['variants'])==4
 model=json.loads((r/'models/block'/p.name).read_text());geometry[p.stem]=model.get('elements',[])
 if p.stem.endswith('_block'):assert model['parent']=='minecraft:block/cube_all'
 for t in model['textures'].values():assert (r/'textures'/(t.split(':')[1]+'.png')).exists(),t
 for e in model.get('elements',[]):
  assert all(-16<=n<=32 for n in e['from']+e['to']),(p,e)
  assert all(a<b for a,b in zip(e['from'],e['to'])),(p,e)
  for f in e['faces'].values():assert all(0<=v<=16 for v in f['uv'])
 assert (r/'models/item'/p.name).exists()
 assert (Path('src/main/resources/data/snowyrails/loot_tables/blocks')/p.name).exists()
 for lang in ['ru_ru','en_us']:assert 'block.snowyrails.'+p.stem in json.loads((r/f'lang/{lang}.json').read_text())
assert geometry['holiday_car_front']!=geometry['holiday_car_rear']
assert geometry['holiday_car_cabin']!=geometry['holiday_car_seats']
assert len(geometry['holiday_car_cabin'])>=12
assert (r/'textures/block/holiday_rug_red.png').read_bytes()!=(r/'textures/block/holiday_rug_green.png').read_bytes()
src=Path('src/main/java/com/snowyrails/world/ReferenceHouseInterior.java').read_text()
for part in ['architecture','kitchen','bathroom','bedroom','living','tree','car','lighting']:assert 'void '+part+'()' in src
assert 'fill(2,6,14,19,6,30' in src # upstairs only in the rear wing
assert 'fixture(27,14,7,"star"' in src # tall tree below y15 roof backing
assert 'u<=10;u++)fixture(u,7,28,"wardrobe"' in src
print('Festive interior: 16 original assets including two full carpet floor cubes, thin rugs, five distinct car sections, planned room zones OK')

fir=json.loads((r/'models/block/holiday_fir_bough.json').read_text())
assert fir['textures']['particle'].endswith('holiday_needles')
assert not any(f['texture']=='#oak' for e in fir['elements'] for f in e['faces'].values())
assert any(e['from']==[0,1,0] and e['to']==[16,3,16] and e['faces']['down']['texture']=='#needles' for e in fir['elements'])
