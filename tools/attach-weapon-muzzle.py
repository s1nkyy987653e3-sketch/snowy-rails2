"""Original flash is actual barrel-local geometry, not a particle emitted at eye+look."""
from pathlib import Path
import json,copy
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/item'
def box(a,b,uv):return {'from':a,'to':b,'shade':False,'faces':{f:{'texture':'#muzzle','uv':uv}for f in ['up','down','north','south','east','west']}}
for name,y,z in [('scrap_pistol',9.95,-1),('hunting_rifle',9.3,-10.5),('automatic_rifle',7.65,-8)]:
 p=R/f'{name}.json';base=json.loads(p.read_text());base['overrides']=[{'predicate':{'snowyrails:muzzle_flash':1},'model':'snowyrails:item/'+name+'_firing'}]
 firing=copy.deepcopy(base);firing.pop('overrides',None)
 firing['textures']['muzzle']='snowyrails:particle/weapon_flash'
 # First segment overlaps the actual barrel by .04 pixels. Narrow, tapered flash,
 # total length only 2.4 pixels; its origin never moves away from the muzzle face.
 firing['elements'] += [box([7.5,y-.5,z-.65],[8.5,y+.5,z+.04],[4,4,12,12]),
                        box([7.65,y-.35,z-1.5],[8.35,y+.35,z-.6],[5,5,11,11]),
                        box([7.85,y-.15,z-2.4],[8.15,y+.15,z-1.45],[6,6,10,10])]
 p.write_text(json.dumps(base,indent=2)+'\n');(R/f'{name}_firing.json').write_text(json.dumps(firing,indent=2)+'\n')
print('Three barrel-local firing models: exact base displays, short attached tapered flash, no independent particle motion')
