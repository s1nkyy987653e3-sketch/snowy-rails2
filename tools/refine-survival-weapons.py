"""Original worn survival weapons; no third-party game assets."""
from pathlib import Path
import json,random,sys
sys.path.insert(0,str(Path('.cache/pylibs')))
from PIL import Image,ImageDraw
R=Path('src/main/resources/assets/snowyrails')
im=Image.new('RGB',(128,128));d=ImageDraw.Draw(im);rng=random.Random(2033)
for i,c in enumerate([(62,70,68),(101,65,39),(38,42,37),(152,131,80)]):
 x=(i%2)*64;y=(i//2)*64;d.rectangle((x,y,x+63,y+63),fill=c)
 for _ in range(350):
  px=x+rng.randrange(64);py=y+rng.randrange(64);v=rng.randrange(-10,11)
  d.line((px,py,min(x+63,px+rng.randrange(1,6)),py),fill=tuple(max(0,min(255,z+v))for z in c))
 for z in range(0,64,16):d.line((x+z,y,x+z+5,y+2),fill=tuple(min(255,v+35)for v in c))
im.save(R/'textures/item/survival_weapon_detail.png')
def box(a,b,mat=0):return {'from':a,'to':b,'faces':{f:{'texture':'#survival','uv':[[0,0,8,8],[8,0,16,8],[0,8,8,16],[8,8,16,16]][mat]}for f in ['north','south','east','west','up','down']}}
for name in ['scrap_pistol','hunting_rifle','automatic_rifle']:
 p=R/f'models/item/{name}.json';m=json.loads(p.read_text())
 if m.get('snowyrails_survival_v1'):continue
 m['textures']['survival']='snowyrails:item/survival_weapon_detail';e=[]
 if name=='scrap_pistol':
  e += [box([6.7,9.1,z],[9.3,10.8,z+.35])for z in [1.1,3,7,10]]
  e += [box([7.4,11,1.6],[8.6,11.5,2.2],2),box([6.9,11,9],[7.4,11.6,9.8],2),box([8.6,11,9],[9.1,11.6,9.8],2)]
  e += [box([6.7,3.8,z],[9.3,4.2,z+.45],2)for z in [9,10,11]]
  e += [box([6.65,9.7,5],[6.9,10.1,5.6],3),box([9.1,9.7,5],[9.35,10.1,5.6],3)]
 elif name=='hunting_rifle':
  e += [box([6.6,7,z],[9.4,9.3,z+.55])for z in [0,3.5]]
  e += [box([7.45,10.4,1],[8.55,11,1.6],2),box([6.9,10.2,10],[7.4,11,10.8],2),box([8.6,10.2,10],[9.1,11,10.8],2)]
  e += [box([8.8,8.5,11],[11,9.1,11.6]),box([10.4,7.8,10.8],[11.3,9.4,11.8],1)]
  e += [box([6.65,6.1,z],[9.35,6.5,z+.5],2)for z in [15,16,17]]
 else:
  e += [box([6.55,5.8,z],[9.45,7.6,z+.35],2)for z in [0,1.2,2.4,3.6]]
  e += [box([6.6,5.1,z],[9.4,9.3,z+.4],2)for z in [20,21.2]]
  e += [box([6.7,-3.4,10],[6.9,.5,10.5]),box([9.1,-3.4,10],[9.3,.5,10.5])]
  e += [box([7.2,11.3,13],[7.6,11.8,13.8],2),box([8.4,11.3,13],[8.8,11.8,13.8],2)]
  e += [box([9.75,7.4,z],[10,8,z+.5],3)for z in [5,10,14]]
 m['elements']+=e
 for hand in ['right','left']:
  m['display']['firstperson_'+hand+'hand']['rotation']=[2,5 if hand=='right'else -5,0]
  m['display']['firstperson_'+hand+'hand']['scale']=[.78 if name=='scrap_pistol'else .73]*3
 m['snowyrails_survival_v1']=True;p.write_text(json.dumps(m,indent=2)+'\n')
 print(name,len(m['elements']),'parts')

# Firing variant must inherit the latest weapon geometry/display transforms.
import runpy
runpy.run_path(str(Path(__file__).with_name('attach-weapon-muzzle.py')),run_name='__main__')

# Retain the selected detailed pistol finish after base survival/FX regeneration.
runpy.run_path(str(Path(__file__).with_name("detail-scrap-pistol.py")),run_name="__main__")

# Reapply the selected hunting-rifle detail finish after base/FX regeneration.
runpy.run_path(str(Path(__file__).with_name("detail-hunting-rifle.py")),run_name="__main__")
