import json
from pathlib import Path
R=Path('src/main/resources/assets/snowyrails')
for name in ['berry_mors','village_kvass','lemonade','apple_juice','black_tea','milk_coffee']:
 assert (R/f'textures/item/{name}.png').exists()
 assert json.loads((R/f'models/item/{name}.json').read_text())['textures']['layer0']=='snowyrails:item/'+name
 for lang in ['ru_ru','en_us']:assert 'item.snowyrails.'+name in json.loads((R/f'lang/{lang}.json').read_text())
for suffix in ['', '_v1','_v2']:
 foot=json.loads((R/f'models/block/rural_bed_foot{suffix}.json').read_text())
 # No footboard sticking up through the head/foot seam at z0.
 assert all(not(e['from'][2]<2 and e['to'][1]>9.1)for e in foot['elements'])
 basin=json.loads((R/f'models/block/rural_washstand{suffix}.json').read_text())
 assert not any(e['from'][0]<5 and e['to'][0]>11 and e['from'][1]>13 and e['to'][2]>10 for e in basin['elements'])
 assert basin['textures']['paper'].endswith('fine_enamel')
clock=json.loads((R/'models/block/rural_wall_clock.json').read_text())
assert clock['textures']['dial'].endswith('rural_clock_face')
for name in ['table','stool','bench','stove','till','writing_desk','washstand','wall_clock']:
 m=json.loads((R/f'models/block/rural_{name}.json').read_text())
 assert m['textures']['wood'].endswith('fine_joinery')
 assert m['textures']['metal'].endswith('fine_iron')
print('Photographed rural fixes: aligned bed halves, recessed wash basin, clean joinery/metal and numbered clock; six drink assets')
# Photo66: no separate metallic rails at block z0 while wooden trunk starts z1/2.
for suffix,front,back in [('',1,15),('_v1',2,14),('_v2',0,16)]:
 m=json.loads((R/f'models/block/rural_chest{suffix}.json').read_text())
 assert m['snowyrails_attached_hardware_v1']
 hardware=[e for e in m['elements']if all(f['texture']=='#metal'for f in e['faces'].values())]
 # Every piece must intersect the wooden trunk/lid or another attached metal piece.
 def overlaps(a,b):return all(a['from'][k]<=b['to'][k] and a['to'][k]>=b['from'][k]for k in range(3))
 connected=[e for e in m['elements']if all(f['texture']in ['#wood','#dark','#cloth']for f in e['faces'].values()) and e['from'][0]!=7.7]
 pending=hardware.copy()
 while pending:
  reached=[e for e in pending if any(overlaps(e,b)for b in connected)]
  assert reached,(suffix,'detached chest hardware',pending)
  connected+=reached
  pending=[e for e in pending if e not in reached]
 assert not any(all(f['texture']=='#detail_metal'for f in e['faces'].values())for e in m['elements'])
print('Photo66: all metal components connected to chest geometry across all three variants')
# Photo67: inherited front rails/generic handles were also detached on decorative cabinets.
for kind in ['cupboard','sideboard','counter','table','writing_desk','sewing_desk','freezer','till']:
 for path in (R/'models/block').glob('rural_'+kind+'*.json'):
  m=json.loads(path.read_text());assert m['snowyrails_cabinet_hardware_v1']
  assert not any(all(f['texture']=='#detail_metal'for f in e['faces'].values())for e in m['elements'])
  pending=[e for e in m['elements']if all(f['texture']=='#metal'for f in e['faces'].values())]
  connected=[e for e in m['elements']if e not in pending]
  while pending:
   attached=[e for e in pending if any(overlaps(e,b)for b in connected)]
   assert attached,(path,'detached cabinet fitting',pending)
   connected+=attached;pending=[e for e in pending if e not in attached]
print('Photo67: all cabinet/counter/desk/table/freezer/till metallic fittings attached in every model variant')
