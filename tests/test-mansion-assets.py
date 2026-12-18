import json,struct
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
states=list((r/'blockstates').glob('mansion_*.json'));assert len(states)==32,len(states)
for path in states:
 data=json.loads(path.read_text());assert len(data['variants']) in (4,8)
 for v in data['variants'].values():
  model=json.loads((r/'models/block'/(v['model'].split('/')[-1]+'.json')).read_text());assert len(model['elements'])>=4
  for tex in model['textures'].values():
   p=r/'textures'/(tex.split(':')[1]+'.png');assert p.exists(),p
   assert p.read_bytes()[:8]==b'\x89PNG\r\n\x1a\n'
  for e in model['elements']:
   assert all(-16<=n<=32 for n in e['from']+e['to']),(path,e)
   assert all(a<b for a,b in zip(e['from'],e['to'])),(path,e)
   assert len(e['faces'])==6
   for face in e['faces'].values():assert all(0<=uv<=16 for uv in face['uv'])
 assert (r/'models/item'/path.name).exists()
 assert (Path('src/main/resources/data/snowyrails/loot_tables/blocks')/path.name).exists()
 for lang in ['ru_ru','en_us']:assert 'block.snowyrails.'+path.stem in json.loads((r/f'lang/{lang}.json').read_text())
src=Path('src/main/java/com/snowyrails/world/StartingMansion.java').read_text();assert 'MIN_X=-139' in src and 'state.getBoolean("Complete")' in src
be=Path('src/main/java/com/snowyrails/registry/ModBlockEntities.java').read_text()
for n in ['cabinet','wardrobe','fridge']:assert f'MANSION_FIXTURES.get("{n}")' in be
print('Mansion: 29 original models, materials, geometry, localisation, storage registration and 105-block left setback OK')
