from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import json
R=Path('src/main/resources/assets/snowyrails')
rows=[('berry_mors','Ягодный морс','Berry mors','#993e60','МОРС'),('village_kvass','Деревенский квас','Village kvass','#97602f','КВАС'),('lemonade','Лимонад «Снежок»','Snowball lemonade','#b8ac43','СНЕГ'),('apple_juice','Яблочный сок','Apple juice','#889846','СОК'),('black_tea','Чёрный чай в термосе','Black tea flask','#546e6b','ЧАЙ'),('milk_coffee','Кофе с молоком','Milk coffee','#a88b6e','КОФЕ')]
for i,(name,ru,en,c,label)in enumerate(rows):
 im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
 if i<4:
  d.rounded_rectangle((17,20,47,60),radius=6,fill=c,outline='#243632',width=2);d.rectangle((24,7,40,22),fill=c);d.rectangle((23,5,41,10),fill='#b6ac87');d.rectangle((19,31,45,49),fill='#e3d8b6');d.line((20,23,20,29),fill='#dbe7d3',width=2)
 else:
  d.rounded_rectangle((17,13,45,60),radius=3,fill=c,outline='#243632',width=2);d.rectangle((16,6,46,15),fill='#b0b2a0');d.rectangle((21,29,41,49),fill='#e3d8b6');d.arc((41,19,55,44),270,90,fill='#b2bbad',width=4)
 f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',7);w=d.textbbox((0,0),label,font=f)[2];d.text(((64-w)/2,36),label,font=f,fill='#354138')
 im.save(R/f'textures/item/{name}.png');(R/f'models/item/{name}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'snowyrails:item/'+name}},indent=2)+'\n')
 for lang,title in [('ru_ru',ru),('en_us',en)]:
  p=R/f'lang/{lang}.json';v=json.loads(p.read_text());v['item.snowyrails.'+name]=title;p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
 # Matching bottle colour on display shelves/fridge.
 Image.new('RGBA',(32,32),c).save(R/f'textures/block/rural_drink_{i}.png')
for p in (R/'models/block').glob('rural_*drink*.json'):
 m=json.loads(p.read_text());j=0
 for i in range(6):m['textures']['drink'+str(i)]='snowyrails:block/rural_drink_'+str(i)
 for e in m['elements']:
  if all(f['texture']in ['#green','#red','#gold']for f in e['faces'].values()):
   for f in e['faces'].values():f['texture']='#drink'+str((j//3)%6)
   j+=1
 p.write_text(json.dumps(m,indent=2)+'\n')
print('Six village beverages, item artwork and six display bottle colours generated')
