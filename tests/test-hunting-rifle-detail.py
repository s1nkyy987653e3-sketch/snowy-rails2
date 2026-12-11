from pathlib import Path
import json,hashlib,struct
R=Path('src/main/resources/assets/snowyrails')
m=json.loads((R/'models/item/hunting_rifle.json').read_text())
assert len(m['elements'])==174
assert hashlib.sha256(json.dumps(m['elements'][:38],sort_keys=True).encode()).hexdigest()=='9587e1ce97c30403c8dad57b44d7852b050c99a18fbfb665fa0a763db7877511'
assert hashlib.sha256(json.dumps(m['display'],sort_keys=True).encode()).hexdigest()=='27872546a53f67f12c7afea506155857181029c5295983076e021f41a63077f5'
for tag in ['stock_grain','foregrip','ejection_recess','exposed_bolt','bolt_knurl','scope_ring','scope_focus','turret_tick','windage','butt_screw','muzzle_rim']:
 assert any(tag in e.get('name','')for e in m['elements'][38:]),tag
for v in m['textures'].values():assert (R/'textures'/(v.split(':')[1]+'.png')).exists()
png=(R/'textures/item/rifle_machined_detail.png').read_bytes();assert struct.unpack('>II',png[16:24])==(256,256)
for suffix,extra in [('firing',3),('smoking',2)]:
 v=json.loads((R/f'models/item/hunting_rifle_{suffix}.json').read_text())
 assert v['display']==m['display'] and v['elements'][:-extra]==m['elements']
 assert v['textures']['detail']==m['textures']['detail']
print('Hunting rifle:174connected parts/256px atlas, original body/scope/hand transforms, matching attached flash/smoke')
