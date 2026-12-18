"""Run after generate-rural-assets.py. Structural alternatives, not recolours."""
import json,copy,runpy
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
R=Path('src/main/resources/assets/snowyrails')
def read(n):return json.loads((R/f'models/block/rural_{n}.json').read_text())
def write(path,obj):path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
def b(a,z,t='wood'):
 return {'from':a,'to':z,'faces':{s:{'texture':'#'+t,'uv':[0,0,16,16]}for s in ['north','south','east','west','up','down']}}
def legs(h):return [b([x,0,z],[x+2,h,z+2],'dark')for x in [1,13]for z in [2,12]]
def model(n,e):
 m=read('table');m['elements']=e;write(R/f'models/block/rural_{n}.json',m)
 write(R/f'blockstates/rural_{n}.json',{'variants':{'facing='+d:{'model':'snowyrails:block/rural_'+n,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 write(R/f'models/item/rural_{n}.json',{'parent':'snowyrails:block/rural_'+n})
# Optional furniture with recognizable hardware, shelves, pedals and objects.
books=[b([x,5,9],[x+1.4,11+(x%3),14],['red','gold','green'][int(x)%3])for x in range(2,14,2)]
model('bookcase',[b([0,0,14],[16,27,16]),b([0,0,4],[2,27,14]),b([14,0,4],[16,27,14])]+[b([1,y,4],[15,y+1,15])for y in [0,4,15,26]]+books+[dict(e,**{'from':[e['from'][0],e['from'][1]+12,e['from'][2]],'to':[e['to'][0],e['to'][1]+12,e['to'][2]]})for e in books])
model('writing_desk',legs(12)+[b([0,12,1],[16,14,15]),b([10,3,3],[15,12,14]),b([10,7,2],[15,8,3],'metal'),b([2,14,4],[8,14.2,10],'paper'),b([9,14,11],[11,18,13],'metal')])
model('sideboard',[b([1,0,2],[15,12,15]),b([0,12,1],[16,14,16]),b([1,14,13],[15,26,15]),b([1,14,6],[2,26,14]),b([14,14,6],[15,26,14]),b([2,20,6],[14,21,14])]+[b([x,14,8],[x+2,18,10],'paper')for x in [3,7,11]])
model('rocking_chair',legs(6)+[b([2,6,2],[14,8,14],'cloth'),b([2,8,12],[14,22,14]),b([0,0,0],[2,2,16],'dark'),b([14,0,0],[16,2,16],'dark'),b([0,12,4],[2,14,14]),b([14,12,4],[16,14,14])])
model('wood_basket',[b([1,0,2],[15,2,14]),b([1,2,2],[3,9,14]),b([13,2,2],[15,9,14])]+[b([3,2+i*2,3],[13,4+i*2,6],'dark')for i in range(3)]+[b([3,2+i*2,9],[13,4+i*2,12],'wood')for i in range(3)])
model('wall_clock',[b([4,3,13],[12,15,16],'dark'),b([5,8,12.5],[11,14,13],'paper'),b([7.7,10,12],[8,13,12.5],'metal'),b([8,10,12],[10,10.4,12.5],'metal'),b([7,4,12.5],[9,6,13],'gold')])
# Two alternative constructions per major furniture category, all independently modelled.
alts={
 'table':[[b([6,0,6],[10,12,10]),b([2,0,2],[14,2,14]),b([0,12,0],[16,14,16])],legs(11)+[b([0,11,1],[16,13,15]),b([1,5,3],[15,6,13]),b([1,9,1],[15,11,3])]],
 'stool':[[b([6,0,6],[10,8,10]),b([1,0,1],[15,2,15]),b([1,8,1],[15,11,15],'wood')],legs(8)+[b([0,8,0],[16,10,16]),b([2,10,12],[14,18,14])]],
 'bench':[legs(6)+[b([0,6,1],[16,8,15])],legs(5)+[b([1,5,1],[15,8,15],'cloth'),b([1,8,12],[15,19,15],'cloth'),b([0,7,1],[2,13,13]),b([14,7,1],[16,13,13])]],
 'cupboard':[[b([1,0,5],[15,26,15],'dark')]+[b([2,y,4],[14,y+5,5])for y in [1,7,13,19]]+[b([7,y,3],[9,y+1,4],'metal')for y in [3,9,15,21]],read('sideboard')['elements']],
 'chest':[[b([2,1,2],[14,12,14]),b([1,12,1],[15,15,15],'cloth'),b([6,7,1],[10,11,2],'metal')],[b([0,0,0],[16,10,16],'dark')]+[b([0,y,0],[16,y+1,16],'metal')for y in [1,8]]+[b([7,8,-0.2],[9,12,0],'metal')]],
 'stove':[[b([0,0,1],[16,14,16],'paper'),b([2,3,0],[12,10,1],'dark'),b([3,10,0],[11,11,1],'metal'),b([0,14,1],[16,16,16],'metal')],legs(3)+[b([3,3,3],[13,14,14],'metal'),b([5,5,2],[11,11,3],'dark'),b([2,14,2],[14,16,15],'metal')]],
 'washstand':[[b([4,0,9],[12,15,15]),b([1,12,2],[15,14,15],'metal'),b([1,14,2],[3,16,15],'metal'),b([13,14,2],[15,16,15],'metal'),b([3,14,2],[13,16,4],'metal'),b([5,16,12],[11,24,15],'paper'),b([7,15,10],[9,17,13],'metal')],legs(10)+[b([0,10,1],[16,12,15]),b([3,12,3],[13,15,12],'paper'),b([6,15,11],[10,22,15],'metal')]],
 'coat_pegs':[[b([7,0,7],[9,25,9],'dark'),b([2,0,3],[14,2,13]),b([3,20,6],[13,22,10],'metal')],[b([1,9,13],[15,12,16]),b([1,14,9],[15,16,16])]+[b([x,6,10],[x+1,10,14],'metal')for x in [3,6,9,12]]],
 'sewing_desk':[read('writing_desk')['elements']+read('sewing_desk')['elements'][5:],legs(9)+[b([0,9,0],[16,11,16]),b([10,11,8],[13,20,12],'metal'),b([4,18,8],[13,20,11],'metal'),b([4,13,8],[4.5,18,8.5],'metal'),b([3,2,3],[13,3,12],'metal')]],
 'counter':[[b([0,0,1],[16,10,15]),b([0,10,0],[16,12,16]),b([0,12,14],[16,22,16]),b([0,21,9],[16,23,16])],legs(12)+[b([0,12,0],[16,15,16]),b([0,3,1],[16,11,3],'paper')]],
 'freezer':[[b([0,0,1],[16,18,15],'metal'),b([1,3,0],[15,17,1],'paper'),b([12,9,-0.5],[13,15,0],'metal')],legs(3)+[b([0,3,1],[16,11,15],'metal'),b([0,11,1],[16,13,15],'glass'),b([2,4,3],[7,9,9],'gold')]],
 'till':[[b([1,0,2],[15,3,15],'metal'),b([3,3,8],[13,11,14]),b([4,7,7],[12,10,8],'paper'),b([3,3,3],[13,5,7],'dark')], [b([1,0,2],[15,4,15]),b([4,4,6],[12,13,14],'metal'),b([5,8,5],[11,12,6],'paper')]+[b([x,4,2],[x+1,6,5],'dark')for x in [3,5,7,9,11]]],
}
for name,variations in alts.items():
 state=json.loads((R/f'blockstates/rural_{name}.json').read_text())
 for i,e in enumerate(variations,1):
  m=read(name);m['elements']=e;write(R/f'models/block/rural_{name}_v{i}.json',m)
 for key,value in state['variants'].items():
  state['variants'][key]=[value]+[dict(value,model=value['model']+'_v'+str(i))for i in [1,2]]
 write(R/f'blockstates/rural_{name}.json',state)
# Real bottles: recessed behind the glass, shoulders, necks, caps and printed labels.
def bottle(x,y,z):return [b([x,y,z],[x+2.2,y+4,z+2.2],'green'),b([x+.3,y+4,z+.3],[x+1.9,y+4.7,z+1.9],'green'),b([x+.7,y+4.7,z+.7],[x+1.5,y+6,z+1.5],'green'),b([x+.6,y+6,z+.6],[x+1.6,y+6.4,z+1.6],'metal'),b([x,y+1,z-.05],[x+2.2,y+2.6,z],'paper'),b([x+.7,y+1.4,z-.1],[x+1.5,y+2.2,z-.05],'red')]
fridge=read('drink_fridge');fridge['elements']=fridge['elements'][:7]
fridge['elements'] += [b([2,0,1],[14,2,14],'metal'),b([2,2,0],[14,27,.2],'glass'),b([0,0,0],[2,29,2],'metal'),b([14,0,0],[16,29,2],'metal'),b([2,27,0],[14,29,2],'metal'),b([12.5,12,-.5],[13.3,19,0],'metal')]
for y in [3,12,22]:
 for x in [3,7,11]:fridge['elements']+=bottle(x,y,5)
write(R/'models/block/rural_drink_fridge.json',fridge)
for name in ['shelf_drinks','stock_drinks']:
 m=read(name);m['elements']=m['elements'][:6]+bottle(3,1,5)+bottle(8,8,5)
 if name.startswith('stock'):m['elements']+=[b([2.8,1,4.7],[5.4,7.6,7.5],'glass')]
 write(R/f'models/block/rural_{name}.json',m)
for name in ['shelf_tins','shelf_grain','shelf_bread','stock_chips','stock_grain']:
 m=read(name)
 for x,y in [(2,1),(6,1),(10,8)]:
  if 'bread' in name:m['elements'] += [b([x+.5,y+2,5.5],[x+2.5,y+3,9.5],'paper'),b([x+1,y+3,6],[x+1.4,y+4,9],'paper')]
  elif 'tins' in name:m['elements'] += [b([x,y,4.8],[x+3,y+.3,10],'metal'),b([x+.5,y+1,4.7],[x+2.5,y+2.5,4.8],'paper'),b([x+1,y+4.3,7],[x+2,y+4.5,8],'dark')]
  else:m['elements'] += [b([x+.4,y+3,5],[x+2.6,y+4.6,6],'paper'),b([x+.6,y+.5,4.8],[x+2.4,y+2,5],'paper'),b([x+1,y+1,4.7],[x+2,y+1.5,4.8],'red')]
 write(R/f'models/block/rural_{name}.json',m)
# Sleeves keep the complete floor/roof cube visible and solid around the thin pipe.
for name,base in [('flue_floor','floor'),('flue_roof','roof')]:
 model(name,[b([0,0,0],[16,16,16],'surface')]+[b([10,16,11],[14,28,15],'metal')])
 m=read(name);m['textures']['surface']='snowyrails:block/rural_'+base;write(R/f'models/block/rural_{name}.json',m)
# Notice is an original weathered board, not a vanilla sign.
im=Image.open(R/'textures/block/rural_boards.png');d=ImageDraw.Draw(im);font='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
for i,line in enumerate(['ПРОДАВЕЦ УШЁЛ','В ШЕСТЁРОЧКУ']):
 f=ImageFont.truetype(font,11);w=d.textbbox((0,0),line,font=f)[2];d.text(((128-w)/2,43+i*19),line,font=f,fill='#d8c99b')
im.save(R/'textures/block/city_trader_notice.png')
m=read('shop_sign');m['textures']['print']='snowyrails:block/city_trader_notice';write(R/'models/block/city_trader_notice.json',m)
write(R/'blockstates/city_trader_notice.json',{'variants':{'facing='+d:{'model':'snowyrails:block/city_trader_notice','y':i*90}for i,d in enumerate(['north','east','south','west'])}})
# Loot/item/localisation for newly registered fixtures only.
for name in ['bookcase','writing_desk','sideboard','rocking_chair','wood_basket','wall_clock','flue_floor','flue_roof']:
 n='rural_'+name
 write(Path('src/main/resources/data/snowyrails/loot_tables/blocks')/(n+'.json'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for lang in ['ru_ru','en_us']:
 p=R/f'lang/{lang}.json';data=json.loads(p.read_text())
 for name in ['bookcase','writing_desk','sideboard','rocking_chair','wood_basket','wall_clock','flue_floor','flue_roof']:data['block.snowyrails.rural_'+name]=('Деревня: ' if lang=='ru_ru' else 'Village: ')+name.replace('_',' ')
 data['block.snowyrails.city_trader_notice']='Продавец ушёл в Шестёрочку' if lang=='ru_ru' else 'Seller went to Shesterochka';write(p,data)
print('Structural furniture alternatives, detailed food, recessed fridge and notice generated')
# Every remaining furnishing gets geometric alternatives too (not material swaps).
for name in ['bed_head','bed_foot','drink_fridge','shelf_tins','shelf_grain','shelf_bread','shelf_drinks','stock_chips','stock_grain','stock_drinks','bookcase','writing_desk','sideboard','rocking_chair','wood_basket','wall_clock']:
 original=read(name)
 for i in [1,2]:
  m=copy.deepcopy(original)
  if name.startswith('bed_'):
   # Broad wooden sleigh end versus upholstered divan with a side bolster.
   m['elements']=[b([1,2,0],[15,5,16],'dark'),b([1,5,0],[15,9,16],'cloth')]
   m['elements'] += ([b([0,0,0],[16,15 if name.endswith('head') else 10,2]),b([0,1,1],[2,6,15]),b([14,1,1],[16,6,15])] if i==1 else [b([0,0,0],[16,4,16],'dark'),b([0,9,0],[2,13,16],'cloth'),b([1,9,0],[15,16 if name.endswith('head') else 11,2],'cloth')])
  elif 'shelf' in name or 'stock' in name:
   # Open iron rack versus low glass-fronted shop cabinet.
   m['elements']=m['elements'][6:]+([b([x,0,z],[x+1,20,z+1],'metal')for x in [0,15]for z in [1,14]]+[b([0,y,1],[16,y+1,15],'metal')for y in [0,7,15,19]] if i==1 else [b([0,0,13],[16,16,16]),b([0,0,0],[2,16,13]),b([14,0,0],[16,16,13]),b([2,0,0],[14,2,13]),b([2,7,0],[14,8,13]),b([2,15,0],[14,16,13]),b([2,2,0],[14,15,.2],'glass')])
   if i==2:m['render_type']='minecraft:translucent'
  elif name=='drink_fridge':
   m['elements'] += ([b([0,29,0],[16,32,16],'paper'),b([7,2,-.2],[8,27,0],'metal')] if i==1 else [b([2,2,-.4],[14,3,-.2],'metal'),b([0,0,-.3],[16,2,0],'dark'),b([0,27,-.3],[16,29,0],'dark'),b([0,29,5],[16,31,16],'metal')])
  else:
   # Alternate build: raised legs/open base or full plinth with overhead hutch.
   m['elements'] += (legs(4)+[b([1,3,1],[15,4,15],'metal')] if i==1 else [b([0,0,0],[16,3,16],'dark'),b([0,16,13],[2,25,16]),b([14,16,13],[16,25,16]),b([0,24,8],[16,26,16])])
  write(R/f'models/block/rural_{name}_v{i}.json',m)
 # Beds have shared states referencing two models; process below instead.
 if not name.startswith('bed_'):
  p=R/f'blockstates/rural_{name}.json';state=json.loads(p.read_text())
  for key,value in state['variants'].items():state['variants'][key]=[value]+[dict(value,model=value['model']+'_v'+str(i))for i in [1,2]]
  write(p,state)
p=R/'blockstates/rural_bed.json';state=json.loads(p.read_text())
for key,value in state['variants'].items():state['variants'][key]=[value]+[dict(value,model=value['model']+'_v'+str(i))for i in [1,2]]
write(p,state)
write(R/'models/item/city_trader_notice.json',{'parent':'snowyrails:block/city_trader_notice'})
write(Path('src/main/resources/data/snowyrails/loot_tables/blocks/city_trader_notice.json'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:city_trader_notice'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
ru={'bookcase':'книжный шкаф','writing_desk':'письменный стол','sideboard':'буфет с посудой','rocking_chair':'кресло на полозьях','wood_basket':'дровница','wall_clock':'настенные часы','flue_floor':'перекрытие с печной трубой','flue_roof':'кровля с печной трубой'}
p=R/'lang/ru_ru.json';data=json.loads(p.read_text())
for name,title in ru.items():data['block.snowyrails.rural_'+name]='Деревня: '+title
write(p,data)

# Latest photographed-furniture fixes, materials and shop beverage displays.
runpy.run_path('tools/refine-rural-029.py',run_name='__main__')
runpy.run_path('tools/generate-village-drinks.py',run_name='__main__')
