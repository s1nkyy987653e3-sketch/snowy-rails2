"""Original fictional Dubles notes, not replicas of real banknotes. Requires Pillow."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import json,math
root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/snowyrails';font='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
for value,color in [(100,(90,119,91)),(500,(85,112,143)),(1000,(151,117,65)),(5000,(144,77,72))]:
 im=Image.new('RGBA',(128,128),(0,0,0,0));d=ImageDraw.Draw(im)
 d.rectangle((3,29,124,98),fill=(216,209,174),outline=color,width=2)
 d.rectangle((7,33,120,94),outline=color,width=1)
 for x in range(10,120,4):
  points=[(x+2*math.sin(y/5),y)for y in range(36,92)]
  d.line(points,fill=tuple(min(255,v+75)for v in color),width=1)
 d.rectangle((12,42,116,79),fill=(224,217,186))
 f=ImageFont.truetype(font,24);t=str(value);w=d.textbbox((0,0),t,font=f)[2];d.text(((128-w)/2,42),t,font=f,fill=color)
 d.text((64,73),'ДУБЛЕЙ',font=ImageFont.truetype(font,9),fill=color,anchor='mt')
 d.text((64,34),'СЕВЕРНАЯ ЖЕЛЕЗНАЯ ДОРОГА',font=ImageFont.truetype(font,5),fill=color,anchor='mt')
 d.text((12,85),'СР • '+str(value)+' • 019',font=ImageFont.truetype(font,6),fill=color)
 d.line((97,87,113,87),fill=color,width=2);d.line((100,83,110,83),fill=color,width=2)
 name='dubles_'+str(value);im.save(a/f'textures/item/{name}.png')
 (a/f'models/item/{name}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'snowyrails:item/'+name}},indent=2)+'\n')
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
