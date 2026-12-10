"""Station-two-only worn village models and original rural artwork. Requires Pillow."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import json,random
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
F='/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf'
if not Path(F).exists():F='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def save(folder,n,obj):
 p=R/folder/(n+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
def texture(n,color,wood=True):
 rng=random.Random(n);im=Image.new('RGBA',(128,128),color);d=ImageDraw.Draw(im)
 for _ in range(1400):
  x=rng.randrange(128);y=rng.randrange(128);v=rng.randrange(-20,21);c=tuple(max(0,min(255,a+v))for a in color[:3])+(255,)
  d.line((x,y,min(127,x+rng.randrange(2,15)),y),fill=c)
 if wood:
  for y in range(0,128,24):
   d.line((0,y,127,y),fill='#242b29',width=2)
   for x in [6,119]:d.ellipse((x,y+4,x+2,y+6),fill='#33322d')
 for _ in range(25):
  x=rng.randrange(128);y=rng.randrange(128);d.rectangle((x,y,x+rng.randrange(1,8),y+2),fill='#555e4b')
 im.save(R/'textures/block'/(n+'.png'));return im
colors={'timber':(65,65,55,255),'plaster':(144,138,113,255),'boards':(80,94,90,255),'floor':(85,70,55,255),'roof':(62,69,70,255),'stone':(88,92,84,255),'road':(70,65,55,255),'fabric':(106,91,67,255),'metal':(91,104,98,255),'paper':(183,172,130,255),'food_red':(150,72,47,255),'food_gold':(174,150,69,255),'food_green':(73,105,77,255)}
for n,c in colors.items():texture('rural_'+n,c,n not in ['stone','road','fabric','metal','paper'])
# Solid, gap-free cube walls. Details belong to texture, not missing geometry.
for n in ['timber','plaster','boards','floor','roof','stone','road']:
 save('models/block','rural_'+n,{'parent':'minecraft:block/cube_all','textures':{'all':'snowyrails:block/rural_'+n}})
 save('blockstates','rural_'+n,{'variants':{'':{'model':'snowyrails:block/rural_'+n}}})
 save('models/item','rural_'+n,{'parent':'snowyrails:block/rural_'+n})
def text(im,lines,color='#d4d0ad',top=20,size=17):
 d=ImageDraw.Draw(im)
 for i,line in enumerate(lines):
  f=ImageFont.truetype(F,size);w=d.textbbox((0,0),line,font=f)[2];d.text(((128-w)/2,top+i*(size+4)),line,font=f,fill=color)
for n,words in [('well',['КОЛОДЕЦ','ЗАМЁРЗ']),('home',['МАМА, МЫ','У ТЁТИ ВЕРЫ']),('spring',['ДО ВЕСНЫ','НЕ ВЕРНЁМСЯ'])]:
 im=Image.open(R/'textures/block/rural_timber.png');text(im,words,'#c4bca0',38,14);im.save(R/f'textures/block/rural_graffiti_{n}.png')
 save('models/block','rural_graffiti_'+n,{'parent':'minecraft:block/cube_all','textures':{'all':'snowyrails:block/rural_graffiti_'+n}})
 save('blockstates','rural_graffiti_'+n,{'variants':{'':{'model':'snowyrails:block/rural_graffiti_'+n}}});save('models/item','rural_graffiti_'+n,{'parent':'snowyrails:block/rural_graffiti_'+n})
def box(a,b,tex='wood',front=None):
 faces={k:{'texture':'#'+(front if k=='north' and front else tex),'uv':[0,0,16,16]}for k in ['north','south','east','west','up','down']}
 return {'from':a,'to':b,'faces':faces}
def model(n,e,extra=None,trans=False):
 textures={'particle':'snowyrails:block/rural_timber','wood':'snowyrails:block/rural_boards','dark':'snowyrails:block/rural_timber','metal':'snowyrails:block/rural_metal','cloth':'snowyrails:block/rural_fabric','paper':'snowyrails:block/rural_paper','red':'snowyrails:block/rural_food_red','gold':'snowyrails:block/rural_food_gold','green':'snowyrails:block/rural_food_green','glass':'snowyrails:block/rural_wrap','snow':'minecraft:block/snow'}
 textures.update(extra or {})
 save('models/block','rural_'+n,{'parent':'minecraft:block/block','render_type':'minecraft:translucent' if trans else 'minecraft:cutout','textures':textures,'elements':e})
 save('blockstates','rural_'+n,{'variants':{'facing='+d:{'model':'snowyrails:block/rural_'+n,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 save('models/item','rural_'+n,{'parent':'snowyrails:block/rural_'+n})
def legs(height=12):return [box([x,0,z],[x+2,height,z+2],'dark')for x in [1,13]for z in [2,12]]
model('table',legs()+[box([0,12,1],[16,14,15]),box([3,7,6],[13,9,9],'dark')])
model('stool',[box([2,8,2],[14,10,14],'cloth')]+[box([x,0,z],[x+2,8,z+2],'dark')for x in [3,11]for z in [3,11]])
model('bench',legs(6)+[box([0,6,2],[16,8,14]),box([0,8,12],[16,15,14]),box([2,10,11],[4,14,12],'dark')])
model('cupboard',[box([1,0,3],[15,15,15],'dark'),box([2,2,2],[8,14,3]),box([9,2,2],[14,14,3]),box([6,7,1],[7,9,2],'metal'),box([10,7,1],[11,9,2],'metal')])
model('chest',[box([1,0,1],[15,11,15],'dark'),box([0,11,0],[16,13,16]),box([6,7,0],[10,12,1],'metal')])
model('stove',[box([1,2,2],[15,13,15],'metal'),box([2,4,1],[11,11,2],'dark'),box([2,3,0.5],[11,4,2],'metal'),box([10,7,0],[12,8,2],'metal'),box([3,13,4],[10,13.5,10],'dark'),box([9,13,10],[15,16,16],'metal')]+[box([x,0,z],[x+2,2,z+2],'dark')for x in [2,12]for z in [3,12]])
model('washstand',legs()+[box([0,10,1],[16,12,15]),box([3,12,3],[13,12.5,12],'metal'),box([3,12.5,3],[4,15,12],'metal'),box([12,12.5,3],[13,15,12],'metal'),box([4,12.5,3],[12,15,4],'metal'),box([4,12.5,11],[12,15,12],'metal'),box([6,12,13],[10,16,15],'metal'),box([7,14,11],[9,15,14],'metal')])
model('coat_pegs',[box([1,9,14],[15,12,16]),box([3,6,11],[5,10,15],'metal'),box([10,5,11],[12,10,15],'metal')])
model('sewing_desk',legs()+[box([0,12,1],[16,14,15]),box([3,14,5],[13,15,12],'metal'),box([10,15,7],[12,21,11],'metal'),box([4,19,7],[11,21,10],'metal'),box([4,16,7],[4.5,19,7.5],'metal'),box([12,17,7],[14,20,10],'dark'),box([10,21,8],[11,23,9],'paper'),box([2,2,4],[4,11,6],'metal')])
model('counter',[box([0,0,1],[16,13,15],'dark'),box([0,13,0],[16,16,16]),box([1,3,0],[15,10,1])])
model('till',[box([2,0,3],[14,3,14],'metal'),box([3,3,6],[13,8,13],'metal'),box([4,4,3],[12,5,6],'paper'),box([6,8,9],[11,11,12],'dark'),box([6,9,8.8],[11,10.5,9],'paper'),box([7,1,2.5],[9,2,3],'dark')]+[box([x,5,z],[x+1,5.7,z+0.7],'dark')for x in [4,6,8,10]for z in [3,5]])
# Real shelf gaps: no full-texture fake merchandise. Each rack holds a single product category.
def rack():return [box([0,0,13],[16,16,16],'dark'),box([0,0,1],[1,16,14]),box([15,0,1],[16,16,14])]+[box([1,y,1],[15,y+1,14])for y in [0,7,15]]
for n,tex in [('tins','red'),('grain','gold'),('bread','gold'),('drinks','green')]:
 e=rack()
 for x,y in [(2,1),(6,1),(10,8)]:
  e.append(box([x,y,5],[x+3,y+(5 if n=='drinks' else 4),10],tex))
  e.append(box([x,y+2,4.9],[x+3,y+3,5],'paper'))
  if n=='drinks':e.append(box([x+0.7,y+5,6],[x+2.3,y+6,9],'metal'))
  elif n=='tins':e.append(box([x,y+4,5],[x+3,y+4.3,10],'metal'))
  elif n=='bread':e.append(box([x+0.4,y+4,5.5],[x+2.6,y+4.8,9.5],'gold'))
  else:e.append(box([x+0.5,y+4,5.5],[x+2.5,y+4.5,9.5],'paper'))
 model('shelf_'+n,e)
# Transparent film: faint grey-blue surface with creases, products visible behind it.
im=Image.new('RGBA',(64,64),(178,193,185,35));d=ImageDraw.Draw(im)
d.rectangle((0,0,63,63),outline=(217,224,213,120),width=2)
for i in range(4,64,14):d.line((0,i,63,i+9),fill=(230,235,223,55))
im.save(R/'textures/block/rural_wrap.png')
for n,tex in [('chips','red'),('drinks','green'),('grain','gold')]:
 e=rack()+[box([1,0,1],[15,2,14],'dark')]
 for y,cols in [(2,[2,6]),(8,[8])]:
  for x in cols:e.append(box([x,y,5],[x+3,y+4,11],tex))
  # one kind per wrapped bundle, mostly empty shelving
  if cols:e.append(box([min(cols)-0.2,y,4.7],[max(cols)+3.2,y+4.3,11.3],'glass'))
 model('stock_'+n,e,trans=True)
model('drink_fridge',[box([0,0,14],[16,29,16],'metal'),box([0,0,1],[2,29,14],'metal'),box([14,0,1],[16,29,14],'metal'),box([2,28,1],[14,29,14],'metal')]+[box([3,y,2],[13,y+1,12],'metal')for y in [2,11,21]]+[box([4,3,1],[7,9,4],'green'),box([9,12,1],[12,18,4],'green'),box([1,1,0],[15,28,0.3],'glass'),box([13,12,-0.4],[14,18,0],'metal')],trans=True)
model('freezer',[box([0,0,1],[16,2,15],'metal'),box([0,2,1],[2,12,15],'metal'),box([14,2,1],[16,12,15],'metal'),box([2,2,1],[14,12,3],'metal'),box([2,2,13],[14,12,15],'metal'),box([1,12,2],[15,13,14],'glass'),box([3,3,3],[7,9,7],'gold'),box([9,3,8],[12,7,12],'red')],trans=True)
posters={'well':['ВОДУ БЕРЁМ','У НИЖНЕГО','КОЛОДЦА'],'harvest':['СЕМЕНА','ОСТАВЬ','НА ВЕСНУ'],'letters':['ПИСЬМА','ЖДУТ','НА ПОЧТЕ'],'shop':['СЕЛЬПО','ХЛЕБА НЕТ','ЗАВОЗА НЕ БУДЕТ']}
for n,words in posters.items():
 im=texture('rural_poster_'+n,(177,164,120,255),False);d=ImageDraw.Draw(im);d.rectangle((7,7,120,120),outline='#666548',width=2);text(im,words,'#444e48',30,15);im.save(R/f'textures/block/rural_poster_{n}.png')
 model('poster_'+n,[box([1,1,15],[15,15,16],'paper','print')],{'print':'snowyrails:block/rural_poster_'+n})
# Readable plank signage with explicit UVs: no out-of-atlas purple seams.
model('flue',[box([10,0,11],[14,16,15],'metal'),box([9,0,10],[15,2,16],'metal'),box([9.5,2,10.5],[14.5,3,15.5],'dark')])
im=texture('rural_shop_sign',(60,89,82,255));text(im,['С Е Л Ь П О','ПРОДУКТЫ'], '#d4c8a1',29,17);im.save(R/'textures/block/rural_shop_sign.png')
model('shop_sign',[box([-16,0,14],[32,14,16],'wood','print')],{'print':'snowyrails:block/rural_shop_sign'})
notices=[['ПОЧТАЛЬОН','БУДЕТ В ПЯТНИЦУ'],['ЗА ВОДОЙ','К НИЖНЕМУ КЛЮЧУ'],['СЕМЕНА НЕ ЕСТЬ','ЭТО НА ПОСЕВ'],['КЛЮЧ ОТ САРАЯ','У СОСЕДЕЙ'],['БИБЛИОТЕКА','КНИГИ ВЕРНИТЕ'],['ДРОВА','НЕ ТРОГАТЬ'],['ПРОПАЛ ПЁС','ЗОВУТ БУРАН'],['МОЛОКО','ПО УТРАМ'],['МОСТ РАЗМЫЛО','ИДИТЕ В ОБХОД'],['МАСТЕРСКАЯ','РЕМОНТ ВАЛЕНОК'],['ЗАКРОЙТЕ СЕНИ','ВЕТЕР С СЕВЕРА'],['В ДОМЕ НИКОГО','УШЛИ НА КОРДОН']]
for i,words in enumerate(notices):
 im=texture('rural_notice_'+str(i),(170+i%3*9,160+i%4*5,125+i%2*12,255),False)
 text(im,words,'#3d4c46',35,11);im.save(R/f'textures/block/rural_notice_{i}.png')
 model('notice_'+str(i),[box([1,1,15],[15,15,16],'paper','print')],{'print':f'snowyrails:block/rural_notice_{i}'})
for i,color in enumerate([(120,126,112,255),(108,85,65,255),(147,148,130,255)]):
 texture('rural_finish_'+str(i),color)
 save('models/block',f'rural_finish_{i}',{'parent':'minecraft:block/cube_all','textures':{'all':f'snowyrails:block/rural_finish_{i}'}})
 save('blockstates',f'rural_finish_{i}',{'variants':{'':{'model':f'snowyrails:block/rural_finish_{i}'}}});save('models/item',f'rural_finish_{i}',{'parent':f'snowyrails:block/rural_finish_{i}'})
messages=[['УШЛИ НА','КОРДОН'],['ВОДА В КОЛОДЦЕ','НЕ ПИТЬ'],['ЖДИ МЕНЯ','ДО ВЕСНЫ'],['ШУРА, КЛЮЧ','ПОД КРЫЛЬЦОМ'],['САНИ У РЕКИ'],['ПЕЧЬ ТРЕСНУЛА'],['ДОРОГУ','ЗАМЕЛО'],['МУКУ УБРАЛИ','В ПОГРЕБ'],['УЕХАЛИ','К СЕСТРЕ'],['ДРОВА СЫРЫЕ']]
for i,words in enumerate(messages):
 im=Image.open(R/'textures/block/rural_boards.png');text(im,words,'#b6b6a1',40,11);im.save(R/f'textures/block/rural_message_{i}.png')
 save('models/block',f'rural_message_{i}',{'parent':'minecraft:block/cube_all','textures':{'all':f'snowyrails:block/rural_message_{i}'}})
 save('blockstates',f'rural_message_{i}',{'variants':{'':{'model':f'snowyrails:block/rural_message_{i}'}}});save('models/item',f'rural_message_{i}',{'parent':f'snowyrails:block/rural_message_{i}'})
for number in range(1,36):
 im=Image.open(R/'textures/block/rural_boards.png');text(im,['ул. ЛЕСНАЯ' if number%2 else 'ул. ВОКЗАЛЬНАЯ'],'#d4d0b9',22,14);text(im,['ДОМ № '+str(number)],'#d4d0b9',86,16);im.save(R/f'textures/block/rural_address_{number}.png')
 e=[box([6,0,8],[10,30,12],'dark'),box([-5,14,4],[21,22,7],'wood','print'),box([-3,23,4],[23,30,7],'wood','print'),box([-5,30,4],[20,31,9],'snow'),box([-5,22,4],[9,23,9],'snow')]
 # Two boards with separate UV halves so the street and number are not duplicated.
 e[1]['faces']['north']['uv']=[0,8,16,16];e[2]['faces']['north']['uv']=[0,0,16,8]
 model('address_'+str(number),e,{'print':'snowyrails:block/rural_address_'+str(number)})
# Distinct rusted iron cot: fully custom bed geometry, keeps sleeping mechanics.
for part in ['head','foot']:
 e=[box([1,5,0],[15,8,16],'cloth'),box([1,3,0],[15,5,16],'metal')]+[box([x,0,1],[x+1,12 if part=='head' else 8,3],'metal')for x in [1,14]]
 if part=='head':e +=[box([1,8,0],[15,9,2],'metal'),box([1,11,0],[15,12,2],'metal'),box([2,8,2],[14,10,6],'paper')]
 model('bed_'+part,e)
 # bed model is referenced by state below, remove the unused directional state/item
 (R/f'blockstates/rural_bed_{part}.json').unlink();(R/f'models/item/rural_bed_{part}.json').unlink()
state=json.loads((R/'blockstates/district_bed.json').read_text())
for v in state['variants'].values():v['model']=v['model'].replace('district_bed','rural_bed')
save('blockstates','rural_bed',state);save('models/item','rural_bed',{'parent':'snowyrails:block/rural_bed_foot'})
for lang in ['ru_ru','en_us']:
 p=R/'lang'/(lang+'.json');data=json.loads(p.read_text())
 for file in (R/'blockstates').glob('rural_*.json'):
  name=file.stem;data['block.snowyrails.'+name]=('Заброшенная деревня: ' if lang=='ru_ru' else 'Abandoned village: ')+name.removeprefix('rural_').replace('_',' ')
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
loot=R.parents[1]/'data/snowyrails/loot_tables/blocks'
loot.mkdir(parents=True,exist_ok=True)
for file in (R/'blockstates').glob('rural_*.json'):
 n=file.stem
 conditions=[{'condition':'minecraft:survives_explosion'}]
 if n=='rural_bed':conditions.append({'condition':'minecraft:block_state_property','block':'snowyrails:rural_bed','properties':{'part':'head'}})
 (loot/(n+'.json')).write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+n}],'conditions':conditions}]},indent=2)+'\n')
