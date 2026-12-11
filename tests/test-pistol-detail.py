from pathlib import Path
import json,hashlib,struct
R=Path('src/main/resources/assets/snowyrails')
m=json.loads((R/'models/item/scrap_pistol.json').read_text())
assert len(m['elements'])==130
assert hashlib.sha256(json.dumps(m['elements'][:26],sort_keys=True).encode()).hexdigest()=='3afb90b6c7c7cb7554022d47edfe46363b6dfdea94d3ea72041e1ed9546b8b36'
assert hashlib.sha256(json.dumps(m['display'],sort_keys=True).encode()).hexdigest()=='b982d2a69133fb38083707541e945cd5fa7887509e1bdb9f1be3715537a4c4db'
for tag in ['ejection_recess','chamber','extractor','serration','safety_lever','slide_stop','grip_panel','checkering','grip_screw','barrel_rim','sight_inlay','mag_heel']:
 assert any(tag in e.get('name','')for e in m['elements'][26:]),tag
for v in m['textures'].values():assert (R/'textures'/(v.split(':')[1]+'.png')).exists()
png=(R/'textures/item/pistol_machined_detail.png').read_bytes();assert struct.unpack('>II',png[16:24])==(256,256)
for suffix,extra in [('firing',3),('smoking',2)]:
 v=json.loads((R/f'models/item/scrap_pistol_{suffix}.json').read_text())
 assert v['display']==m['display'] and v['elements'][:-extra]==m['elements']
 assert v['textures']['detail']==m['textures']['detail']
print('Pistol: 130parts/256px atlas, original body and hand transforms, matching barrel-local firing/smoking geometry')
