"""Switchable states and off materials, plus three original vanilla-light replacements."""
from pathlib import Path
import json,sys
sys.path.insert(0,str(Path('.cache/pylibs')))
from PIL import Image,ImageEnhance
R=Path('src/main/resources/assets/snowyrails')
def save(p,d):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n')
def box(a,b,t):return {'from':a,'to':b,'faces':{f:{'texture':'#'+t,'uv':[0,0,16,16]}for f in ['north','south','east','west','up','down']}}
for lit in [True,False]:
 im=Image.new('RGB',(32,32));pix=im.load()
 for y in range(32):
  for x in range(32):
   v=((x//4+y//4)%2)*8
   pix[x,y]=(245-v,213-v,157-v)if lit else(64+v,65+v,63+v)
 im.save(R/f'textures/block/mansion_lens_{"on"if lit else"off"}.png')
textures={'frame':'snowyrails:block/mansion_metal','wood':'snowyrails:block/mansion_oak','black':'snowyrails:block/mansion_black','lens':'snowyrails:block/mansion_lens_on','gold':'snowyrails:block/mansion_gold','particle':'snowyrails:block/mansion_metal'}
models={
 'panel':[box([0,0,0],[16,16,16],'frame'),box([1,-.02,1],[15,.25,15],'lens'),box([1,15.75,1],[15,16.02,15],'lens'),box([-.02,1,1],[.25,15,15],'lens'),box([15.75,1,1],[16.02,15,15],'lens'),box([1,1,-.02],[15,15,.25],'lens'),box([1,1,15.75],[15,15,16.02],'lens')],
 'pendant':[box([6,13,6],[10,16,10],'frame'),box([3,11,3],[13,13,13],'frame'),box([4,2,4],[12,10,12],'lens'),box([3,0,3],[13,2,13],'frame')]+[box([x,2,z],[x+1,11,z+1],'frame')for x in [3,12]for z in [3,12]],
 'hearth':[box([0,0,0],[16,1,16],'black'),box([1,1,2],[15,4,5],'wood'),box([1,1,11],[15,4,14],'wood'),box([3,3,0],[6,6,16],'wood'),box([10,3,0],[13,6,16],'wood'),box([5,4,5],[11,5,11],'lens'),box([6,5,6],[10,9,10],'lens'),box([7,9,7],[9,12,9],'lens')]
}
for kind,e in models.items():
 name='mansion_light_'+kind
 save(R/f'models/block/{name}.json',{'parent':'minecraft:block/block','textures':textures,'elements':e})
 save(R/f'models/item/{name}.json',{'parent':'snowyrails:block/'+name})
 save(Path('src/main/resources/data/snowyrails/loot_tables/blocks')/f'{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 for lang in ['ru_ru','en_us']:
  p=R/f'lang/{lang}.json';d=json.loads(p.read_text());d['block.snowyrails.'+name]=({'panel':'Световая панель особняка','pendant':'Подвесной фонарь особняка','hearth':'Управляемый очаг особняка'}if lang=='ru_ru'else{'panel':'Mansion light panel','pendant':'Mansion pendant lantern','hearth':'Switchable mansion hearth'})[kind];save(p,d)
names=['mansion_light_'+k for k in models]+['mansion_floor_lamp','mansion_table_lamp','mansion_star','holiday_garland','holiday_fir_bough','reference_wall_light']
for name in names:
 p=R/f'models/block/{name}.json';m=json.loads(p.read_text());off=json.loads(p.read_text())
 if name=='mansion_light_hearth':off['elements']=off['elements'][:5]+[box([5,4,5],[11,5,11],'black')]
 for k,t in off['textures'].copy().items():
  if t.endswith('mansion_lens_on'):off['textures'][k]='snowyrails:block/mansion_lens_off'
  elif k in ['white','gold','red']:
   dest=t+'_unlit';src=R/('textures/'+t.split(':')[1]+'.png');target=R/('textures/'+dest.split(':')[1]+'.png')
   ImageEnhance.Brightness(Image.open(src)).enhance(.30).save(target);off['textures'][k]=dest
 save(R/f'models/block/{name}_off.json',off)
 # Keep original per-facing model rotations (some reference models use nontrivial geometry).
 p=R/f'blockstates/{name}.json'
 old=json.loads(p.read_text())['variants']if p.exists()else{'facing='+d:{'model':'snowyrails:block/'+name,'y':i*90}for i,d in enumerate(['north','east','south','west'])}
 old={key.split(',lit=')[0]:val for key,val in old.items()if 'lit=false'not in key}
 variants={}
 for k,v in old.items():
  for lit in ['true','false']:
   val=dict(v)
   if lit=='false':val['model']='snowyrails:block/'+name+'_off'
   variants[k+',lit='+lit]=val
 save(p,{'variants':variants})
print('9 switchable fixture types, original panel/pendant/hearth, separate unlit materials')
