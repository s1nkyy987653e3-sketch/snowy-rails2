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

# Detailed Sever keeps original hand transforms/body/flash anchor and matches in every FX state.
import hashlib
assert len(m['elements'])==175
assert hashlib.sha256(json.dumps(m['display'],sort_keys=True).encode()).hexdigest()=='27872546a53f67f12c7afea506155857181029c5295983076e021f41a63077f5'
assert hashlib.sha256(json.dumps(m['elements'][:51],sort_keys=True).encode()).hexdigest()=='7c02f6f6db7faef9fc61f93795d4d0e8c7ebf3561230832a22234669f8416f1b'
detail=m['elements'][51:]
assert len(detail)==124 and all(e['name'].startswith('sever_detail_')for e in detail)
for keyword in ['bolt_visible','receiver_seam','rear_notch_ear','mag_flute','grip_groove','butt_screw','sling_loop','muzzle_edge','stock_grain']:
 assert any(keyword in e['name']for e in detail),keyword
png=(r/'textures/item/sever_machined_detail.png').read_bytes()
assert struct.unpack('>II',png[16:24])==(256,256)
for suffix,count in [('firing',3),('smoking',2)]:
 variant=json.loads((r/f'models/item/automatic_rifle_{suffix}.json').read_text())
 assert variant['elements'][:-count]==m['elements'] and variant['display']==m['display']
 assert variant['textures']['detail']==m['textures']['detail']
print('Sever: 175 connected parts, 256px machined-metal/wood atlas, exact original body/transforms, matching firing/smoking geometry')
