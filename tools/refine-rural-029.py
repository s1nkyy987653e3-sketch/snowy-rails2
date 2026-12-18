"""Photo55–65 corrections. Run after base+upgrade rural generators; idempotent."""
import json,random,sys
from pathlib import Path
sys.path.insert(0,str(Path('.cache/pylibs')))
from PIL import Image,ImageDraw,ImageFont
R=Path('src/main/resources/assets/snowyrails');B=R/'models/block';T=R/'textures/block'
def save(p,d):p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n')
def box(a,b,t='wood'):
 return {'from':a,'to':b,'faces':{f:{'texture':'#'+t,'uv':[0,0,16,16]}for f in ['up','down','north','south','east','west']}}
def legs(h):return[box([x,0,z],[x+1.5,h,z+1.5],'dark')for x in [1,13.5]for z in [1.5,13]]
# Furniture-specific surfaces: no masonry/plank seams or giant nail patterns on tiny objects.
for n,c in {'joinery':(99,75,51),'walnut':(57,44,33),'iron':(87,94,91),'linen':(166,155,127),'enamel':(207,207,181),'upholstery':(104,112,85),'label':(227,211,166)}.items():
 im=Image.new('RGBA',(64,64));px=im.load();rng=random.Random(n)
 for y in range(64):
  for x in range(64):
   v=rng.randrange(-3,4)+(2 if n in ['joinery','walnut'] and y%9==0 else 0)
   if n in ['linen','upholstery']:v+=(x%2)*2-(y%2)*2
   px[x,y]=tuple(max(0,min(255,a+v))for a in c)+(255,)
 im.save(T/f'rural_fine_{n}.png')
# Printed food packaging has no wall-plank joints/nails either.
for n,c in [('red',(151,76,51)),('gold',(178,153,83)),('green',(76,111,78))]:
 im=Image.new('RGBA',(64,64),c+(255,));d=ImageDraw.Draw(im)
 d.rectangle((2,2,61,61),outline=tuple(max(0,v-18)for v in c)+(255,))
 d.rectangle((8,21,55,42),fill=(218,204,157,255))
 for y in [26,31,36]:d.line((15,y,48,y),fill=(93,93,66,255),width=1)
 im.save(T/f'rural_food_{n}.png')
# Wrapping remains translucent but no longer resembles freestanding glass cages.
im=Image.new('RGBA',(64,64),(216,231,221,5));d=ImageDraw.Draw(im)
for i in range(8,64,20):d.line((i,0,i+16,63),fill=(236,244,239,13),width=1)
im.save(T/'rural_wrap.png')
# Original clock face and correctly proportioned shop sign, legible numerals/lettering.
f='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
im=Image.new('RGBA',(128,128),(213,201,165,255));d=ImageDraw.Draw(im);d.ellipse((5,5,122,122),outline='#6d6247',width=3)
for s,x,y in [('12',52,10),('3',104,54),('6',58,100),('9',13,54)]:d.text((x,y),s,font=ImageFont.truetype(f,16),fill='#403c31')
d.line((64,64,64,32),fill='#303a38',width=5);d.line((64,64,87,73),fill='#303a38',width=5);d.ellipse((59,59,69,69),fill='#9a7c3d');im.save(T/'rural_clock_face.png')
im=Image.new('RGBA',(384,112),(44,70,61,255));d=ImageDraw.Draw(im);d.rectangle((4,4,379,107),outline='#a89665',width=3)
for text,y,size in [('СЕЛЬПО',12,38),('ПРОДУКТЫ • НАПИТКИ',64,20)]:
 ft=ImageFont.truetype(f,size);w=d.textbbox((0,0),text,font=ft)[2];d.text(((384-w)/2,y),text,font=ft,fill='#e1d3a4')
im.save(T/'rural_shop_sign.png')
# Rebuild photographed fixtures, including every random construction variant.
for p in sorted(B.glob('rural_*.json')):
 m=json.loads(p.read_text());
 if m.get('snowyrails_refined_v1'):continue
 name=p.stem.removeprefix('rural_');base=name.split('_v')[0];variant=int(name[-1])if '_v'in name else 0
 if not m.get('elements')or base.startswith(('address','notice','poster','graffiti','message','finish'))or base in ['shop_sign','flue','flue_floor','flue_roof']:continue
 # Only furniture: architecture cube models are untouched.
 remap={'wood':'joinery','dark':'walnut','metal':'iron','cloth':'upholstery','paper':'enamel','detail_metal':'iron','detail_paper':'label'}
 for key,value in remap.items():
  if key in m['textures']:m['textures'][key]='snowyrails:block/rural_fine_'+value
 m['textures']['particle']=m['textures'].get('wood',m['textures']['particle'])
 e=None
 if base.startswith('bed_'):
  head=base=='bed_head';e=[box([1,2,0],[15,4.5,16],'dark'),box([1,4.5,0],[15,8,16],'paper'),box([1,8,0],[15,9,16],'cloth')]
  e += [box([x,0,0],[x+1.5,5,16],'dark')for x in [0,14.5]]
  if head:e += [box([0,0,0],[2,16,2],'dark'),box([14,0,0],[16,16,2],'dark'),box([2,10,0],[14,14,1.5]),box([2,9.2,2.5],[14,10.5,7],'paper')]
  else:e += [box([0,0,14],[2,11,16],'dark'),box([14,0,14],[16,11,16],'dark'),box([2,6,14.5],[14,9,16])]
  # Tiny frame joinery varies, but mattress/end alignment is identical across random halves.
  e += [box([2,3+variant*.3,7],[14,3.3+variant*.3,8],'dark')]
 if base in ['stool','bench','rocking_chair']:
  e=legs(7)+[box([1,7,1],[15,8.5,15]),box([2,8.5,2],[14,9.5,13],'cloth'),box([2,3,3],[14,4,4],'dark')]
  if base in ['stool','bench','rocking_chair']:e += [box([1,8,13],[2.5,22,14.5],'dark'),box([13.5,8,13],[15,22,14.5],'dark')]+[box([2.5,y,13.5],[13.5,y+2,14.5])for y in [12,16,20]]
  if base=='rocking_chair':e += [box([0,0,0],[2,1.5,16],'dark'),box([14,0,0],[16,1.5,16],'dark')]
  e += [box([3,5+variant*.2,12],[13,5.5+variant*.2,13],'dark')]
 if base=='washstand':
  e=legs(11)+[box([0,11,1],[16,12.5,15]),box([3,12.5,3],[13,13,12],'paper')]+[box(a,b,'paper')for a,b in [([2,13,2],[4,15,13]),([12,13,2],[14,15,13]),([4,13,2],[12,15,4]),([4,13,11],[12,15,13])]]
  e += [box([7,12,13],[8,18,14],'metal'),box([7,17,10],[8,18,14],'metal'),box([6,15,13],[9,15.5,14],'metal'),box([4,5,4],[12,6,12]),box([6,13.02,7],[8,13.1,9],'dark'),box([2,8+variant*.2,2],[3,9+variant*.2,3],'metal')]
 if base=='wall_clock':
  e=[box([3,1,13],[13,16,16],'dark'),box([3,15,12.5],[13,16.5,16]),box([4,6,12.8],[12,14,13],'dial'),box([6,2,12.5],[10,5,13],'metal'),box([7.5,2.5,12.3],[8.5,4.5,12.5],'gold'),box([3,1+variant*.2,12.8],[13,1.5+variant*.2,13])];m['textures']['dial']='snowyrails:block/rural_clock_face'
 if base=='stove':
  e=legs(3)+[box([1,3,2],[15,13,15],'metal'),box([0,13,1],[16,14,16],'metal'),box([3,5,1],[12,11,2],'dark'),box([3,4.5,.7],[12,5,1],'metal'),box([10,7,0],[11,9,1],'metal'),box([9,14,11],[13,16,15],'metal')]
  e += [box([x,14,z],[x+3,14.3,z+3],'dark')for x,z in [(2,3),(9,3),(2,10)]]+[box([4,3.5+variant*.2,1],[9,4+variant*.2,2])]
 if e is not None:m['elements']=e
 # Real hardware details on desks, cabinets, cash registers and tables, not painted plank facades.
 if base in ['table','writing_desk','counter','cupboard','chest','sideboard','till','freezer','sewing_desk']:
  m['elements']=[a for a in m['elements']if not all(f['texture']=='#glass'for f in a['faces'].values())]
  h=8 if base in ['cupboard','chest','sideboard','freezer']else 10
  m['elements'] += [box([5,h,1],[6,h+1,2],'metal'),box([10,h,1],[11,h+1,2],'metal'),box([5,h+.3,.5],[11,h+.8,1],'metal')]
  if base=='till':m['elements'] += [box([x,5,z],[x+.8,5.5,z+.8],'paper')for x in [4,6,8,10]for z in [3,5]]
 # Six coloured beverage labels/bodies, instead of identical green bottles.
 if 'drink' in base:
  colors=['red','gold','green'];j=0
  for a in m['elements']:
   if all(v['texture']=='#green'for v in a['faces'].values()):
    for face in a['faces'].values():face['texture']='#'+colors[(j//3)%3]
    j+=1
 # Proportional face UVs avoid stretching a complete wood plank across a one-pixel handle.
 for a in m['elements']:
  dx,dy,dz=[b-c for c,b in zip(a['from'],a['to'])]
  for face,v in a['faces'].items():
   if v['texture']in ['#dial','#print']:continue
   u,h=(dx,dz)if face in ['up','down']else(dz,dy)if face in ['east','west']else(dx,dy)
   v['uv']=[0,0,round(min(16,max(.25,u)),3),round(min(16,max(.25,h)),3)]
 m["snowyrails_refined_v1"]=True
 save(p,m)
print('Rural furniture refined: paired beds, open basin, slatted chairs, clock dial, hardware, clean materials and subtle wrapping')

# Chest constructions have different front offsets: attach their hardware individually.
import runpy
runpy.run_path(str(Path(__file__).with_name("fix-rural-chest-hardware.py")),run_name="__main__")
runpy.run_path(str(Path(__file__).with_name("fix-rural-cabinet-hardware.py")),run_name="__main__")
