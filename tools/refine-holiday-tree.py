"""Green underside/crown and more miniature baubles. Idempotent, also called by base generator."""
import json
from pathlib import Path
r=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
p=r/'models/block/holiday_fir_bough.json';m=json.loads(p.read_text())
def box(a,b,t):return {'from':a,'to':b,'faces':{f:{'texture':'#'+t,'uv':[0,0,16,16]}for f in ['up','down','north','south','east','west']}}
# Replace the complete element list so regeneration/repeated runs never accumulate decorations.
m['elements']=[box([0,1,0],[16,3,16],'needles'),box([2,.25,2],[14,1,14],'needles')]+[box([i,3+i/3,i],[16-i,5+i/3,16-i],'needles')for i in [0,2,4,6]]
m['elements'] += [box([1,5,2],[3,7,4],'gold'),box([12,4,10],[14,6,12],'red'),box([7,6,6],[8,7,7],'white'),
 box([3,-1.2,12],[5.4,1.2,14.4],'red'),box([4,1.2,13],[4.4,4,13.4],'gold'),box([3.2,.2,11.95],[3.9,.8,12.05],'white'),
 box([10,-1.5,1],[12.6,1.1,3.6],'gold'),box([11,1.1,2],[11.4,4.5,2.4],'gold'),box([10.2,-.1,.95],[10.9,.6,1.05],'white')]
m['textures']['particle']=m['textures']['needles'];p.write_text(json.dumps(m,indent=2)+'\n')
for color,ribbon in [('green','red'),('gold','white')]:
 name='holiday_gift_'+color
 g=json.loads((r/'models/block/mansion_gift.json').read_text())
 for element in g['elements']:
  for face in element['faces'].values():
   face['texture']={'#red':'#'+color,'#gold':'#'+ribbon}.get(face['texture'],face['texture'])
 g['textures']['particle']=g['textures'][color]
 def save(path,data):path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
 save(r/'models/block'/f'{name}.json',g)
 save(r/'models/item'/f'{name}.json',{'parent':'snowyrails:block/'+name})
 save(r/'blockstates'/f'{name}.json',{'variants':{'facing='+d:{'model':'snowyrails:block/'+name,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 save(r.parents[1]/'data/snowyrails/loot_tables/blocks'/f'{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 for lang in ['ru_ru','en_us']:
  p=r/f'lang/{lang}.json';data=json.loads(p.read_text());data['block.snowyrails.'+name]=('Зелёный' if color=='green' else 'Золотой')+' подарок под ёлку' if lang=='ru_ru' else color.title()+' wrapped Christmas gift';save(p,data)
print('Tree: fully green bough underside, four colored baubles per bough and two extra gift variants')
