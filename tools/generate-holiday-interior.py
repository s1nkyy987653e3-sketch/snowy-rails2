"""Original festive interior accents and a five-section parked contemporary estate car."""
import json,random
from pathlib import Path
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
def save(folder,name,obj):
 p=R/folder/(name+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
for name,base in [('rug_red',(137,27,34)),('rug_green',(22,76,52)),('needles',(24,64,42)),('paint',(44,64,72)),('leather',(102,77,53)),('rubber',(24,25,27)),('alloy',(166,173,176))]:
 im=Image.new('RGB',(128,128),base);d=ImageDraw.Draw(im);rng=random.Random('holiday-'+name)
 for y in range(128):
  for x in range(128):
   delta=rng.randrange(-7,8)+(3 if (x+y)%2 else -3)
   d.point((x,y),fill=tuple(max(0,min(255,c+delta))for c in base))
 if name.startswith('rug_'):
  # Contemporary seasonal snow crystals, little firs, candy stripes; no traditional carpet motifs.
  for inset in (3,7):d.rectangle((inset,inset,127-inset,127-inset),outline=(219,200,150),width=1)
  for x,y in [(32,32),(96,32),(64,64),(32,96),(96,96)]:
   for dx,dy in [(1,0),(0,1),(1,1),(1,-1)]:
    d.line((x-dx*9,y-dy*9,x+dx*9,y+dy*9),fill=(237,225,194),width=2)
   d.ellipse((x-2,y-2,x+2,y+2),fill=(210,168,74))
  for x,y in [(64,24),(24,64),(104,64),(64,104)]:
   d.polygon([(x,y-7),(x-6,y+4),(x+6,y+4)],fill=(35,100,65) if name=='rug_red' else (174,44,43))
   d.rectangle((x-1,y+4,x+1,y+7),fill=(219,200,150))
 if name=='needles':
  for n in range(110):
   x=rng.randrange(128);y=rng.randrange(128);d.line((x,y,x+8,y-4),fill=(53,102,64),width=1)
 if name=='rubber':
  for y in range(0,128,8):d.line((0,y,127,y+15),fill=(52,53,55),width=2)
 if name=='alloy':
  d.ellipse((10,10,118,118),fill=(72,77,82),outline=(216,220,220),width=8)
  for a,b in [(64,12),(114,48),(96,108),(32,108),(14,48)]:d.line((64,64,a,b),fill=(204,209,211),width=9)
  d.ellipse((54,54,74,74),fill=(94,103,108))
 im.save(R/f'textures/block/holiday_{name}.png')
T={n:'snowyrails:block/mansion_'+n for n in ['oak','white','metal','cloth','ceramic','black','gold','red','green','glass']}
T.update({n:'snowyrails:block/holiday_'+n for n in ['rug_red','rug_green','needles','paint','leather','rubber','alloy']});T['particle']=T['oak']
def b(a,z,t):return {'from':a,'to':z,'faces':{s:{'texture':'#'+t,'uv':[0,0,16,16]}for s in ['north','south','east','west','up','down']}}
models={}
def m(n,e,trans=False):
 models[n]=e;name='holiday_'+n
 save('models/block',name,{'parent':'minecraft:block/block','render_type':'minecraft:translucent' if trans else 'minecraft:cutout','textures':T,'elements':e})
 save('blockstates',name,{'variants':{'facing='+d:{'model':'snowyrails:block/'+name,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 save('models/item',name,{'parent':'snowyrails:block/'+name})
 p=R.parents[1]/'data/snowyrails/loot_tables/blocks'/(name+'.json');p.write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},indent=2)+'\n')
for color in ['red','green']:m('rug_'+color,[b([0,0,0],[16,.5,16],'rug_'+color)])
m('fir_bough',[b([1,1,6],[15,3,10],'oak'),b([6,1,1],[10,3,15],'oak')]+[b([i,3+i/3,i],[16-i,5+i/3,16-i],'needles')for i in [0,2,4,6]]+[b([1,5,2],[3,7,4],'gold'),b([12,4,10],[14,6,12],'red'),b([7,6,6],[8,7,7],'white')])
m('garland',[b([0,6,14],[16,9,16],'needles')]+[b([x,4+(x%3),13],[x+2,6+(x%3),15],'red' if x%4 else 'gold')for x in range(1,15,3)]+[b([x,9,13.7],[x+1,10,14],'white')for x in [1,5,9,13]])
m('wreath',[b([2,3,14],[5,13,16],'needles'),b([11,3,14],[14,13,16],'needles'),b([4,1,14],[12,4,16],'needles'),b([4,12,14],[12,15,16],'needles'),b([4,1,13],[8,5,14],'red'),b([8,1,13],[12,5,14],'red')]+[b([x,y,13],[x+1.5,y+1.5,14],'gold')for x,y in [(3,6),(6,13),(12,9),(9,2)]])
m('stocking',[b([6,5,14],[12,15,16],'red'),b([2,2,14],[12,6,16],'red'),b([5,13,13.5],[13,16,16],'white'),b([7,7,13.8],[9,9,14],'gold')])
m('place_setting',[b([1,0,2],[15,.3,14],'rug_green'),b([4,.3,4],[12,.7,12],'ceramic'),b([5,.7,5],[11,1,11],'white'),b([2,.3,4],[2.4,.6,12],'metal'),b([13,.3,4],[13.5,.6,12],'metal'),b([11,.3,1],[13,4,3],'glass'),b([4,1,6],[10,1.4,9],'red'),b([6,1.4,6],[7,1.6,9],'gold')],True)
# Width 3 blocks, length 5. Every section has a one-block local Z footprint.
# Axles, machined wheels, brake hubs, mirrors, glasshouse, seats, rails and lights are geometry.
def chassis():return [b([-13,4,0],[29,9,16],'paint'),b([-12,2,0],[28,4,16],'black')]
def wheels():
 return [b([x,1,2],[x+4,10,14],'rubber')for x in [-16,28]]+[b([x,3,4],[x+.25,8,12],'alloy')for x in [-16,31.75]]
m('car_front',chassis()+[b([-12,9,3],[28,11,16],'paint'),b([-12,5,0],[28,8,1],'black'),b([-9,5,-.2],[25,5.5,0],'metal'),b([-11,8,-.3],[-2,9,0],'white'),b([18,8,-.3],[27,9,0],'white'),b([3,5,-.4],[13,7,-.2],'white'),b([-13,3,1],[29,4,2],'metal')])
m('car_hood',chassis()+wheels()+[b([-12,9,0],[28,11,16],'paint'),b([-10,11,2],[26,11.3,15],'metal'),b([-12,10,15],[28,12,16],'paint')])
m('car_cabin',chassis()+[b([-12,9,0],[28,11,16],'paint'),b([-10,11,1],[-9,21,16],'paint'),b([25,11,1],[26,21,16],'paint'),b([-9,20,1],[25,22,16],'paint'),b([-9,11,1],[25,20,1.4],'glass'),b([-10,11,2],[-9.7,20,15],'glass'),b([25.7,11,2],[26,20,15],'glass'),b([-9,11,3],[25,13,6],'black'),b([-6,13,5],[1,14,6],'metal'),b([-14,12,2],[-10,14,5],'paint'),b([26,12,2],[30,14,5],'paint'),b([-7,5,10],[5,11,15],'leather'),b([11,5,10],[23,11,15],'leather'),b([-7,11,14],[5,19,16],'leather'),b([11,11,14],[23,19,16],'leather')],True)
m('car_seats',chassis()+[b([-10,21,0],[26,23,16],'paint'),b([-11,11,0],[-10.5,20,14],'glass'),b([26.5,11,0],[27,20,14],'glass'),b([-11,10,14],[27,21,16],'paint'),b([-9,12,15],[25,20,15.5],'glass'),b([-7,6,2],[23,11,10],'leather'),b([-7,10,9],[23,18,11],'leather'),b([-12,9,0],[-11,20,1],'metal'),b([27,9,0],[28,20,1],'metal'),b([-11.5,10,3],[-11,11,7],'metal'),b([27,10,3],[27.5,11,7],'metal')],True)
m('car_rear',chassis()+wheels()+[b([-11,9,0],[27,12,16],'paint'),b([-10,10,14],[1,12,16.2],'red'),b([15,10,14],[26,12,16.2],'red'),b([-12,3,15],[28,4,16],'metal'),b([3,6,16],[13,8,16.3],'white'),b([-9,2,15],[-5,3,16.5],'metal')])
ru={'rug_red':'Красный новогодний ковёр — снежинки','rug_green':'Зелёный новогодний ковёр — снежинки','fir_bough':'Объёмная хвойная ветвь с огнями','garland':'Хвойная гирлянда с огнями','wreath':'Новогодний венок','stocking':'Праздничный носок','place_setting':'Сервировка с праздничной салфеткой'}
for lang in ['ru_ru','en_us']:
 p=R/f'lang/{lang}.json';data=json.loads(p.read_text())
 for n in models:data['block.snowyrails.holiday_'+n]=(ru.get(n,'Современный автомобиль: '+n.removeprefix('car_')) if lang=='ru_ru' else 'Holiday home: '+n.replace('_',' '))
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Holiday interior:',len(models),'original detail models generated')

# Keep selected tree underside and extra present variants on regeneration.
import runpy
runpy.run_path(str(Path(__file__).with_name("refine-holiday-tree.py")))

# Correct width/height and keep all five section seams aligned.
runpy.run_path(str(Path(__file__).with_name("resize-car-models.py")),run_name="__main__")

# Restore switchable lighting blockstates and off materials after base regeneration.
runpy.run_path(str(Path(__file__).with_name("generate-mansion-lighting.py")),run_name="__main__")

runpy.run_path(str(Path(__file__).with_name("generate-sized-gifts.py")),run_name="__main__")
