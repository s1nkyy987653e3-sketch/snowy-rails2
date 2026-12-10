"""Build detailed fictional Dubles artwork, then retain currency IDs/localisation/loot."""
from pathlib import Path
import json,runpy
root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/snowyrails'
runpy.run_path(str(Path(__file__).with_name('redesign-dubles.py')))
for lang in ['ru_ru','en_us']:
 p=a/f'lang/{lang}.json';data=json.loads(p.read_text())
 for n in [100,500,1000,5000]:data[f'item.snowyrails.dubles_{n}']=f'{n} дублей' if lang=='ru_ru' else f'{n} Dubles'
 data['entity.snowyrails.survivor.station_trader']='Торговец' if lang=='ru_ru' else 'Station trader'
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
# Add independent money pools without changing existing progression loot.
for rel in ['entities/bandit','chests/station_1_loot','chests/station_2_loot','chests/station_3_loot','chests/ruined_house_loot','chests/khrushchyovka_rich_loot']:
 p=root/f'data/snowyrails/loot_tables/{rel}.json';data=json.loads(p.read_text())
 if 'snowyrails:dubles_100' not in json.dumps(data):
  data['pools'].append({'rolls':1,'conditions':[{'condition':'minecraft:random_chance','chance':0.65 if 'bandit' in rel else 0.35}],
    'entries':[{'type':'minecraft:item','name':'snowyrails:dubles_100','functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':3}}]}]})
  p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
