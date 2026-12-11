"""Original flash is actual barrel-local geometry, not a particle emitted at eye+look."""
from pathlib import Path
import json,copy,shutil
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/item'
shutil.copyfile(R.parents[1]/'textures/particle/weapon_flash.png',R.parents[1]/'textures/item/weapon_muzzle_flash.png')
def box(a,b,uv):return {'from':a,'to':b,'shade':False,'forge_data':{'block_light':15,'sky_light':15,'ambient_occlusion':False},'faces':{f:{'texture':'#muzzle','uv':uv}for f in ['up','down','north','south','east','west']}}
for name,y,z in [('scrap_pistol',9.95,-1),('hunting_rifle',9.3,-10.5),('automatic_rifle',7.65,-8)]:
 p=R/f'{name}.json';base=json.loads(p.read_text());base['overrides']=[{'predicate':{'snowyrails:muzzle_flash':1},'model':'snowyrails:item/'+name+'_firing'}]
 firing=copy.deepcopy(base);firing.pop('overrides',None)
 firing['textures']['muzzle']='snowyrails:item/weapon_muzzle_flash'
 # First segment overlaps the actual barrel by .04 pixels. Narrow, tapered flash,
 # total length only 4.5 pixels; its origin never moves away from the muzzle face.
 firing['elements'] += [box([7.1,y-.9,z-1.1],[8.9,y+.9,z+.04],[4,4,12,12]),
                        box([7.4,y-.6,z-2.6],[8.6,y+.6,z-1.05],[5,5,11,11]),
                        box([7.8,y-.2,z-4.5],[8.2,y+.2,z-2.55],[6,6,10,10])]
 p.write_text(json.dumps(base,indent=2)+'\n');(R/f'{name}_firing.json').write_text(json.dumps(firing,indent=2)+'\n')
print('Three barrel-local firing models: exact base displays, short attached tapered flash, no independent particle motion')
