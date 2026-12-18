import json,struct
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
for n in [100,500,1000,5000]:
 name='dubles_'+str(n);png=(r/f'textures/item/{name}.png').read_bytes()
 assert png[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',png[16:24])==(1024,1024)
 m=json.loads((r/f'models/item/{name}.json').read_text());assert m['textures']['layer0']=='snowyrails:item/'+name
 for lang in ['ru_ru','en_us']:assert f'item.snowyrails.{name}' in json.loads((r/f'lang/{lang}.json').read_text())
for n in ['entities/bandit','chests/station_1_loot','chests/station_2_loot','chests/station_3_loot']:
 p=Path(f'src/main/resources/data/snowyrails/loot_tables/{n}.json');assert 'snowyrails:dubles_100' in p.read_text()
print('Four Dubles notes, models, localisation and money loot validated')
