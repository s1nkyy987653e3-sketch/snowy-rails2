import json,struct
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
states=list((r/'blockstates').glob('reference_*.json'));assert len(states)==15
for p in states:
 data=json.loads(p.read_text())
 if p.stem.endswith('_stairs'):assert len(data['variants'])==40
 for v in data['variants'].values():
  model=json.loads((r/'models/block'/(v['model'].split('/')[-1]+'.json')).read_text())
  for t in model['textures'].values():
   if t.startswith('#'):continue
   assert (r/'textures'/(t.split(':')[1]+'.png')).exists(),t
  for e in model.get('elements',[]):
   assert all(-16<=n<=32 for n in e['from']+e['to'])
   assert all(a<b for a,b in zip(e['from'],e['to']))
   for face in e['faces'].values():assert all(0<=uv<=16 for uv in face['uv'])
 assert (r/'models/item'/p.name).exists()
 assert (Path('src/main/resources/data/snowyrails/loot_tables/blocks')/p.name).exists()
 for lang in ['ru_ru','en_us']:assert 'block.snowyrails.'+p.stem in json.loads((r/f'lang/{lang}.json').read_text())
src=Path('src/main/java/com/snowyrails/world/StartingMansion.java').read_text()
assert 'furnish(' not in src and 'christmasTree' not in src
assert 'ReferenceVersion' in src and 'replaceConfirmed' in src
assert 'MIN_X=-69' in src
print('Reference exterior: 15 architectural assets, two complete stair state sets, empty interior and confirmed-replacement guards OK')
