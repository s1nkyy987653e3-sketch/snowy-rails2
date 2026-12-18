"""Original clean contemporary furniture. Geometry, not recoloured rural assets."""
import json,random
from pathlib import Path
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
def save(folder,name,obj):
 p=R/folder/(name+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
for name,color in {'oak':(144,108,68),'white':(224,222,210),'metal':(60,65,65),'cloth':(145,155,148),'ceramic':(232,236,230),'black':(22,26,27),'gold':(202,153,47),'red':(155,38,32),'green':(54,86,56),'screen':(30,46,51)}.items():
 im=Image.new('RGB',(64,64),color);d=ImageDraw.Draw(im);rng=random.Random(name)
 for n in range(450):
  x=rng.randrange(64);y=rng.randrange(64);delta=rng.randrange(-5,6);c=tuple(max(0,min(255,v+delta))for v in color)
  d.line((x,y,min(63,x+(rng.randrange(9) if name=='oak' else 1)),y),fill=c)
 if name=='screen':
  for i in range(4):d.line((0,15+i*9,63,10+i*9),fill=(34+i*4,55+i*4,61+i*4),width=2)
 im.save(R/f'textures/block/mansion_{name}.png')
im=Image.new('RGBA',(32,32),(181,211,219,22));d=ImageDraw.Draw(im);d.rectangle((0,0,31,31),outline=(221,235,237,110));im.save(R/'textures/block/mansion_glass.png')
textures={n:'snowyrails:block/mansion_'+n for n in ['oak','white','metal','cloth','ceramic','black','gold','red','green','screen','glass']};textures['particle']=textures['oak']
def b(a,z,t='oak'):return {'from':a,'to':z,'faces':{s:{'texture':'#'+t,'uv':[0,0,16,16]}for s in ['north','south','east','west','up','down']}}
def legs(h=11):return [b([x,0,z],[x+1,h,z+1],'metal')for x in [1,14]for z in [2,13]]
models={}
def m(n,e,trans=False):
 models[n]=e;save('models/block','mansion_'+n,{'parent':'minecraft:block/block','render_type':'minecraft:translucent' if trans else 'minecraft:cutout','textures':textures,'elements':e})
 save('blockstates','mansion_'+n,{'variants':{'facing='+d:{'model':'snowyrails:block/mansion_'+n,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 save('models/item','mansion_'+n,{'parent':'snowyrails:block/mansion_'+n})
 for_loot={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:mansion_'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
 p=R.parents[1]/'data/snowyrails/loot_tables/blocks'/('mansion_'+n+'.json');p.write_text(json.dumps(for_loot,indent=2)+'\n')
# Upholstery has separate padded seats, seam piping and feet.
m('sofa',legs(3)+[b([0,3,1],[16,5,15],'oak'),b([.3,5,1],[7.8,8,13],'cloth'),b([8.2,5,1],[15.7,8,13],'cloth'),b([0,8,12],[16,17,15],'cloth'),b([1,15,11.7],[15,15.3,12],'white')])
m('armchair',legs(3)+[b([2,3,2],[14,8,14],'cloth'),b([1,8,12],[15,20,15],'cloth'),b([0,6,2],[2,13,14],'oak'),b([14,6,2],[16,13,14],'oak'),b([3,8,3],[13,9,12],'cloth')])
m('dining_chair',legs(9)+[b([1,9,1],[15,11,15],'cloth'),b([1,11,13],[15,22,15],'oak'),b([2,12,12.7],[14,20,13],'cloth')])
m('coffee_table',legs(6)+[b([0,6,0],[16,8,16],'oak'),b([1,2,3],[15,3,13],'oak'),b([3,8,3],[9,8.3,10],'white'),b([4,8.3,4],[8,8.5,9],'green'),b([11,8,9],[13,11,11],'ceramic'),b([13,9,9.5],[14,10.5,10.5],'ceramic')])
m('dining_table',legs(13)+[b([0,13,0],[16,15,16],'oak'),b([4,15,4],[12,15.3,12],'ceramic'),b([2,15,5],[2.3,15.3,11],'metal'),b([13,15,5],[13.3,15.3,11],'metal'),b([10,15,1],[12,18,3],'glass')],True)
m('cabinet',[b([0,0,1],[16,1,16],'black'),b([0,1,2],[16,14,16],'white'),b([.5,2,1],[7.8,13,2],'oak'),b([8.2,2,1],[15.5,13,2],'oak'),b([0,14,0],[16,16,16],'ceramic'),b([6,6,.5],[6.5,10,1],'metal'),b([9.5,6,.5],[10,10,1],'metal')])
m('console',legs(9)+[b([0,9,1],[16,14,15],'oak'),b([1,10,0],[7.5,13,1],'white'),b([8.5,10,0],[15,13,1],'white'),b([6,11,-.5],[10,11.4,0],'metal'),b([0,14,0],[16,15,16],'oak')])
m('mirror',[b([0,0,14.5],[16,22,16],'oak'),b([.7,.7,14],[15.3,21.3,14.5],'glass'),b([1,1,13.9],[15,21,14],'white'),b([1,18,13.8],[4,20,13.9],'glass')],True)
m('wardrobe',[b([0,0,2],[16,30,16],'white')]+[b([x,1,1],[x+7.2,29,2],'oak')for x in [.5,8.3]]+[b([6.5,12,.5],[7,20,1],'metal'),b([9,12,.5],[9.5,20,1],'metal'),b([0,30,1],[16,31,16],'oak')])
m('desk',legs(12)+[b([0,12,0],[16,14,16],'oak'),b([11,3,3],[15,12,15],'white'),b([5,14,11],[7,19,13],'metal'),b([1,18,11],[11,25,12],'black'),b([1.4,18.4,10.8],[10.6,24.6,11],'screen'),b([3,14,4],[12,14.4,8],'black'),b([13,14,5],[14,14.5,7],'black')])
m('television',[b([-8,0,14],[24,19,16],'black'),b([-7.5,.5,13.8],[23.5,18.5,14],'screen'),b([6,-1,14],[10,0,16],'metal'),b([7,1,13.7],[8,1.3,13.8],'red')])
m('bookcase',[b([0,0,14],[16,30,16],'oak'),b([0,0,2],[1,30,14],'oak'),b([15,0,2],[16,30,14],'oak')]+[b([1,y,2],[15,y+1,15],'oak')for y in [0,10,20,29]]+[b([x,y,8],[x+1.5,y+6+(x%3),14],['white','green','red'][x%3])for y in [1,11,21]for x in [2,5,8,11]])
# Sanitary fittings: recessed bowl rim, cistern, lever, hinges, shower controls.
m('toilet',[b([4,0,5],[12,3,13],'ceramic'),b([5,3,6],[11,7,12],'ceramic'),b([2,7,2],[14,9,14],'ceramic'),b([2,9,2],[4,10,13],'white'),b([12,9,2],[14,10,13],'white'),b([4,9,2],[12,10,4],'white'),b([4,9,11],[12,10,13],'white'),b([4,8.8,4],[12,9,11],'black'),b([2,0,13],[14,17,16],'ceramic'),b([1.5,17,12.5],[14.5,18,16],'ceramic'),b([10,15,12.7],[12,15.5,13],'metal'),b([4,10,12],[6,11,13],'metal'),b([10,10,12],[12,11,13],'metal')])
m('sink',[b([0,0,1],[16,1,15],'ceramic'),b([0,1,1],[2,4,15],'ceramic'),b([14,1,1],[16,4,15],'ceramic'),b([2,1,1],[14,4,3],'ceramic'),b([2,1,13],[14,4,15],'ceramic'),b([7,4,13],[9,9,15],'metal'),b([7,8,9],[9,9,14],'metal'),b([5,4,13],[6,6,14],'metal'),b([10,4,13],[11,6,14],'metal'),b([7,.9,7],[9,1.1,9],'metal')])
m('shower',[b([0,0,0],[16,2,16],'ceramic'),b([0,2,0],[1,31,16],'glass'),b([15,2,0],[16,31,16],'glass'),b([1,2,0],[15,31,.2],'glass'),b([0,2,15],[16,31,16],'white'),b([7,9,14],[9,26,15],'metal'),b([6,25,9],[10,26,15],'metal'),b([5,24.5,7],[11,25,11],'metal'),b([5,11,13.5],[11,12,14.5],'metal'),b([12,12,-.5],[12.6,20,0],'metal'),b([7,1.9,7],[9,2.1,9],'metal')],True)
m('paper_holder',[b([3,4,14],[4,9,16],'metal'),b([12,4,14],[13,9,16],'metal'),b([4,5,11],[12,9,15],'white'),b([4,4,11],[12,5,12],'white')])
m('towels',[b([1,3,13],[15,4,15],'metal'),b([3,4,12.5],[13,14,13.5],'cloth'),b([4,5,12],[12,13,12.5],'white'),b([1,2,14],[2,6,16],'metal'),b([14,2,14],[15,6,16],'metal')])
m('hob',[b([0,0,0],[16,1,16],'black')]+[b([x,.9,z],[x+4,1.2,z+4],'metal')for x in [2,10]for z in [2,10]]+[b([x,1,14.5],[x+1,1.5,15.5],'metal')for x in [4,6,8,10]])
m('oven',[b([0,0,1],[16,16,16],'metal'),b([1,2,0],[15,12,1],'black'),b([2,3,-.1],[14,10.5,0],'glass'),b([2,11,-.5],[14,11.6,0],'metal')]+[b([x,13,-.4],[x+1,14,0],'black')for x in [3,6,9,12]],True)
m('hood',[b([0,0,4],[16,2,16],'metal'),b([3,2,7],[13,4,16],'metal'),b([5,4,10],[11,12,16],'metal'),b([1,-.2,5],[15,0,7],'white')])
m('fridge',[b([0,0,0],[16,30,16],'metal'),b([.5,1,-.5],[15.5,10,0],'white'),b([.5,10.5,-.5],[15.5,29.5,0],'white'),b([12,13,-1.2],[12.7,24,-.5],'metal'),b([12,3,-1.2],[12.7,8,-.5],'metal'),b([2,25,-.7],[7,28,-.5],'black'),b([2.5,26,-.8],[6.5,27,-.7],'screen')])
m('kettle',[b([3,0,4],[13,1,13],'black'),b([5,1,5],[11,7,11],'metal'),b([5,7,5],[11,8,11],'black'),b([4,3,3],[6,6,6],'metal'),b([11,2,6],[14,3,10],'black'),b([13,3,6],[14,7,10],'black'),b([11,6,6],[14,7,10],'black')])
for name,h in [('table_lamp',10),('floor_lamp',27)]:
 m(name,[b([3,0,3],[13,1,13],'metal'),b([7,1,7],[9,h-5,9],'gold'),b([2,h-5,2],[14,h,14],'white'),b([3,h,3],[13,h+.5,13],'cloth')])
m('planter',[b([3,0,3],[13,10,13],'white'),b([4,9.5,4],[12,10,12],'black'),b([7,10,7],[9,24,9],'oak')]+[b([x,y,z],[x+5,y+2,z+5],'green')for x,y,z in [(2,14,4),(8,18,8),(3,22,3),(7,26,5)]])
for name,t in [('ornament_red','red'),('ornament_gold','gold')]:
 m(name,[b([7.7,9,7.7],[8.3,16,8.3],'gold'),b([5,4,5],[11,9,11],t),b([6,3,6],[10,10,10],t),b([6,8,4.8],[8,9,5],'white')])
m('star',[b([7,-9,7],[9,12,9],'gold'),b([2,4,7],[14,6,9],'gold'),b([4,2,7],[12,8,9],'gold'),b([6,8,7],[10,10,9],'gold')])
m('gift',[b([1,0,1],[15,10,15],'red'),b([.5,10,.5],[15.5,12,15.5],'red'),b([7,0,.4],[9,12,15.6],'gold'),b([.4,0,7],[15.6,12,9],'gold'),b([4,12,6],[8,14,10],'gold'),b([8,12,6],[12,14,10],'gold')])
ru={'sofa':'диван','armchair':'кресло','coffee_table':'журнальный столик','bookcase':'книжный стеллаж','television':'телевизор','cabinet':'тумба с хранением','console':'консоль прихожей','mirror':'зеркало','planter':'растение в кашпо','floor_lamp':'торшер','sink':'раковина со смесителем','hob':'варочная панель','hood':'вытяжка','fridge':'холодильник','oven':'духовой шкаф','kettle':'чайник','dining_table':'обеденный стол','dining_chair':'обеденный стул','table_lamp':'настольная лампа','wardrobe':'платяной шкаф','desk':'письменный стол','toilet':'унитаз','paper_holder':'держатель бумаги','shower':'душевая кабина','towels':'полотенца','ornament_red':'красная ёлочная игрушка','ornament_gold':'золотая ёлочная игрушка','star':'ёлочная звезда','gift':'подарок'}
for lang in ['ru_ru','en_us']:
 p=R/f'lang/{lang}.json';data=json.loads(p.read_text())
 for n in models:data['block.snowyrails.mansion_'+n]=('Особняк: '+ru[n] if lang=='ru_ru' else 'Mansion: '+n.replace('_',' '))
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Mansion:',len(models),'original furniture models generated')
