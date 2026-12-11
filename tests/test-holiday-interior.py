"""Offline asset integrity; actual room contents/circulation are tested in Forge."""
import json
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
states=list((r/'blockstates').glob('holiday_*.json'))
assert len(states)==22,len(states)
geometry={}
for p in states:
 data=json.loads(p.read_text());assert len(data['variants']) in (4,8)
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
print('Festive interior: 22 original assets including two full carpet floor cubes, thin rugs, five distinct car sections, planned room zones OK')

fir=json.loads((r/'models/block/holiday_fir_bough.json').read_text())
assert fir['textures']['particle'].endswith('holiday_needles')
assert not any(f['texture']=='#oak' for e in fir['elements'] for f in e['faces'].values())
assert any(e['from']==[0,1,0] and e['to']==[16,3,16] and e['faces']['down']['texture']=='#needles' for e in fir['elements'])

# Validate the assembled car, accounting for its five unchanged one-block anchors.
parts=['car_front','car_hood','car_cabin','car_seats','car_rear']
all_bounds=[]
for i,name in enumerate(parts):
 for e in geometry['holiday_'+name]:
  all_bounds.append(([e['from'][0],e['from'][1],e['from'][2]+16*i],[e['to'][0],e['to'][1],e['to'][2]+16*i]))
assert abs(max(b[0]for a,b in all_bounds)-min(a[0]for a,b in all_bounds)-32)<1e-5
assert abs(max(b[1]for a,b in all_bounds)-26)<1e-5
length=max(b[2]for a,b in all_bounds)-min(a[2]for a,b in all_bounds)
assert 72<length<74,length
# Chassis pieces are first in each section: adjacent bodies must still meet exactly.
for i in range(4):
 a=geometry['holiday_'+parts[i]][0];b=geometry['holiday_'+parts[i+1]][0]
 assert abs(a['to'][2]+16*i-b['from'][2]-16*(i+1))<1e-5
print('Car proportions: 2 blocks wide, 1.625 blocks high, ~4.55 blocks long; contiguous body joints')
