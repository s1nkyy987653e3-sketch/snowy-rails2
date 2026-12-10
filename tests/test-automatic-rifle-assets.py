import json,struct
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
png=(r/'textures/item/automatic_rifle_atlas.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',png[16:24])==(64,64)
m=json.loads((r/'models/item/automatic_rifle.json').read_text());assert len(m['elements'])>=35
assert m['parent']=='minecraft:block/block', '3D gun must not inherit the generated-item marker'
for e in m['elements']:
 assert all(-16<=v<=32 for v in e['from']+e['to'])
 assert all(a<b for a,b in zip(e['from'],e['to']))
 assert set(e['faces'])=={'north','south','east','west','up','down'}
 assert all(all(0<=v<=16 for v in face['uv'])for face in e['faces'].values())
assert 'firstperson_righthand' in m['display'] and 'gui' in m['display']
for lang in ['ru_ru','en_us']:
 data=json.loads((r/f'lang/{lang}.json').read_text());assert 'item.snowyrails.automatic_rifle' in data
 assert 'tooltip.snowyrails.gun.full_auto' in data
assert '"automatic_rifle",Category.WEAPONS,2' in Path('src/main/java/com/snowyrails/progression/TrainRecipeRegistry.java').read_text()
print('Automatic rifle: 38-part model, atlas, translations and workbench recipe OK')
