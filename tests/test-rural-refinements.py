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
