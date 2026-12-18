"""Original block-model automatic rifle with its own four-material atlas."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,random
r=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
im=Image.new('RGB',(64,64));d=ImageDraw.Draw(im);rng=random.Random(2000)
colors=[(53,62,58),(112,70,40),(28,31,29),(112,122,109)]
for n,color in enumerate(colors):
 x=(n%2)*32;y=(n//2)*32;d.rectangle((x,y,x+31,y+31),fill=color)
 for _ in range(150):
  px=x+rng.randrange(32);py=y+rng.randrange(32);delta=rng.randrange(-12,13)
  d.line((px,py,min(x+31,px+rng.randrange(1,5)),py),fill=tuple(max(0,min(255,v+delta))for v in color))
im.save(r/'textures/item/automatic_rifle_atlas.png')
uvs=[[0,0,8,8],[8,0,16,8],[0,8,8,16],[8,8,16,16]]
e=[]
def box(a,b,m=0):e.append({'from':a,'to':b,'faces':{side:{'texture':'#main','uv':uvs[m]}for side in ['north','south','east','west','up','down']}})
box([6.3,6,3],[9.7,10,16]);box([6.7,10,4],[9.3,10.6,15],2)
# Barrel, muzzle and front sight.
box([7.4,7,-7],[8.6,8.3,3],2);box([7,6.6,-8],[9,8.7,-6],0)
box([7.2,8,-4],[8.8,10,-2.8]);box([7.4,10,-3.5],[8.6,11,-3],3)
# Ribbed wooden handguard and gas tube.
box([6.6,5.7,-1],[9.4,7.5,5],1);box([7.5,8.4,-1],[8.5,9,4],0)
for z in [0,1.5,3]:box([6.4,6,z],[6.6,7.4,z+0.5],2);box([9.4,6,z],[9.6,7.4,z+0.5],2)
# Fixed wooden stock, butt plate, pistol grip.
box([7,6.5,16],[9,9.2,19]);box([6.7,5.2,19],[9.3,9.2,25],1);box([6.5,5.1,25],[9.5,9.3,25.7],2)
box([6.9,1.6,12.2],[9.1,6.1,14.6],1);box([6.8,1.2,13],[9.2,2.8,15],1)
# Segmented curved magazine with reinforcing ribs.
box([6.8,1,6.5],[9.2,6,10]);box([6.8,-2,7.5],[9.2,1,11]);box([6.8,-4,9],[9.2,-2,12.5])
for x in [6.6,9.2]:
 box([x,0,8],[x+0.2,5,8.5],3);box([x,-2,9],[x+0.2,0,9.5],3)
# Open trigger guard, trigger, charging handle and selector.
box([7,3.3,10],[9,3.8,12.5],2);box([7,3.5,10],[7.5,6,10.5],2);box([8,4.5,11],[8.4,6,11.7],2)
box([9.7,8,7],[11,8.7,8],3);box([9.7,7,12],[10,9,12.6],3)
box([7.1,10.6,12.5],[8.9,11.3,14],2)
# Receiver pins and rivets.
for z in [5,10,14]:
 box([6.1,7.2,z],[6.3,7.8,z+0.6],3);box([9.7,7.2,z],[9.9,7.8,z+0.6],3)
display=json.loads((r/'models/item/hunting_rifle.json').read_text())['display']
model={'parent':'minecraft:block/block','textures':{'main':'snowyrails:item/automatic_rifle_atlas','particle':'snowyrails:item/automatic_rifle_atlas'},'elements':e,'display':display}
(r/'models/item/automatic_rifle.json').write_text(json.dumps(model,indent=2)+'\n')
for lang in ['ru_ru','en_us']:
 p=r/f'lang/{lang}.json';data=json.loads(p.read_text())
 data['item.snowyrails.automatic_rifle']='Автомат «Север»' if lang=='ru_ru' else 'Sever automatic rifle'
 data['tooltip.snowyrails.weapon.automatic_rifle']='Быстрая очередь, умеренная отдача. Патроны подаются из инвентаря.' if lang=='ru_ru' else 'Rapid automatic fire, moderate recoil. Feeds ammunition from your inventory.'
 data['tooltip.snowyrails.gun.full_auto']='Удерживай ЛКМ: автоматический огонь · ПКМ: прицел' if lang=='ru_ru' else 'Hold attack: automatic fire · Hold use: aim'
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Automatic rifle:',len(e),'model parts')

# Keep selected original survival-weapon details after regeneration.
import runpy
runpy.run_path(str(Path(__file__).with_name("refine-survival-weapons.py")),run_name="__main__")

# Preserve the detailed Sever geometry after generating the legacy base and FX.
runpy.run_path(str(Path(__file__).with_name("detail-sever-rifle.py")),run_name="__main__")
