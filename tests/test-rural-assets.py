"""Validate independent rural assets, actual model geometry and translucent wrapping."""
import json
from pathlib import Path
import importlib.util
spec=importlib.util.spec_from_file_location("png",Path(__file__).with_name("test-frost-textures.py"))
png=importlib.util.module_from_spec(spec);spec.loader.exec_module(png)
r=Path('src/main/resources/assets/snowyrails')
states=list((r/'blockstates').glob('rural_*.json'))
assert len(states)==105,len(states)
assert len(list((r/'blockstates').glob('rural_address_*.json')))==35
for f in states:
 state=json.loads(f.read_text())
 for v in [entry for value in state['variants'].values() for entry in (value if isinstance(value,list) else [value])]:
  m=json.loads((r/'models/block'/(v['model'].split('/')[-1]+'.json')).read_text())
  for key,t in m.get('textures',{}).items():
   if t.startswith('snowyrails:'):
    assert t.startswith('snowyrails:block/rural_'),(f,t)
    assert (r/'textures'/ (t.split(':')[1]+'.png')).exists(),t
  for e in m.get('elements',[]):
   for face in e['faces'].values():
    assert 'uv' in face and all(0<=uv<=16 for uv in face['uv']),(f,face)
   assert all(a<b for a,b in zip(e['from'],e['to'])),(f,e)
 assert (r/'models/item'/f.name).exists()
 assert (Path('src/main/resources/data/snowyrails/loot_tables/blocks')/f.name).exists()
for n in ['timber','boards','plaster']:
 m=json.loads((r/f'models/block/rural_{n}.json').read_text())
 assert m['parent']=='minecraft:block/cube_all','wall must be a gap-free full cube'
for n in ['chips','drinks','grain']:
 m=json.loads((r/f'models/block/rural_stock_{n}.json').read_text())
 assert m['render_type']=='minecraft:translucent'
 assert any(e['faces']['north']['texture']=='#glass' for e in m['elements'])
rows=png.read_rgba(r/'textures/block/rural_wrap.png',64)
alpha=[row[i] for row in rows for i in range(3,len(row),4)]
assert 0<min(alpha)<max(alpha)<255
src=Path('src/main/java/com/snowyrails/world/StationTwoVillage.java').read_text()
assert 'c.roofBeacon(' not in src and 'deadStreetLamp(' not in src
assert 'ModBlocks.DISTRICT_' not in src and 'ModBlocks.CITY_' not in src
assert 'wallSign(' not in src and 'ГАСИТЬ ОГОНЬ' not in src
print('105 independent rural assets; 35 addresses; solid walls and translucent stock validated')

for n in range(1,36):
 rows=png.read_rgba(r/f'textures/block/rural_address_{n}.png',128)
 for top in [0,64]:
  bright=sum(row[i]>160 and row[i+1]>150 for row in rows[top:top+64] for i in range(0,len(row),4))
  assert bright>60,(n,top,"street and number must occupy separate UV halves")
# Structural variation, product geometry and the bug shown in image-51.
for name in ['table','stool','bench','cupboard','chest','stove','washstand','coat_pegs','sewing_desk','counter','till','freezer','drink_fridge','shelf_tins','shelf_drinks','bed']:
 state=json.loads((r/f'blockstates/rural_{name}.json').read_text())
 for entries in state['variants'].values():
  assert isinstance(entries,list) and len(entries)==3,name
  models=[json.loads((r/'models/block'/(entry['model'].split('/')[-1]+'.json')).read_text())for entry in entries]
  assert len({json.dumps(m['elements'],sort_keys=True)for m in models})==3,name
fridge=json.loads((r/'models/block/rural_drink_fridge.json').read_text())
assert len(fridge['elements'])>=60
for e in fridge['elements']:
 if e['faces']['north']['texture']=='#green':assert e['from'][2]>=5,'bottles must sit behind glass, not inside door'
for kind in ['floor','roof']:
 m=json.loads((r/f'models/block/rural_flue_{kind}.json').read_text());assert m['elements'][0]['from']==[0,0,0] and m['elements'][0]['to']==[16,16,16]
print('Furniture structure variants, full pipe sleeves and recessed detailed fridge bottles OK')
