"""Original cosmetic detail pass for the survival pistol; retain body, grips and FX anchors."""
from pathlib import Path
import json,copy,random,sys,math
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'.cache/pylibs'))
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
p=R/'models/item/scrap_pistol.json';m=json.loads(p.read_text())
m['elements']=[e for e in m['elements']if not e.get('name','').startswith('pistol_detail_')]
im=Image.new('RGB',(256,256));d=ImageDraw.Draw(im);rng=random.Random(3901)
colors=[(56,63,64),(28,33,34),(114,79,47),(145,151,145),
        (75,82,80),(17,21,21),(77,50,30),(185,170,119),
        (104,114,112),(42,47,47),(132,93,53),(213,211,181),
        (45,53,53),(65,68,60),(94,65,41),(165,142,96)]
for i,c in enumerate(colors):
 x=i%4*64;y=i//4*64
 for v in range(64):
  for u in range(64):
   delta=rng.randrange(-5,6)
   if i%4==2:delta+=int(8*math.sin(v*.45+math.sin(u*.08)))
   d.point((x+u,y+v),fill=tuple(max(0,min(255,k+delta))for k in c))
 for j in range(12):
  a=x+rng.randrange(4,57);b=y+rng.randrange(4,59)
  d.line((a,b,min(x+62,a+rng.randrange(2,8)),b),fill=tuple(min(255,k+17)for k in c))
im.save(R/'textures/item/pistol_machined_detail.png')
m['textures']['detail']='snowyrails:item/pistol_machined_detail';e=m['elements']
def box(name,a,b,mat=0):
 x=mat%4*4;y=mat//4*4
 e.append({'name':'pistol_detail_'+name,'from':a,'to':b,'faces':{f:{'texture':'#detail','uv':[x+.125,y+.125,x+3.875,y+3.875]}for f in ['north','south','east','west','up','down']}})
# Slide/frame junctions and front/rear machined serrations, on both visible sides.
for side,a,b in [('left',6.79,6.91),('right',9.09,9.21)]:
 box(side+'_slide_rail',[a,8.92,3.4],[b,9.06,11.15],1)
 box(side+'_slide_bevel',[a,10.78,3.4],[b,10.98,10.9],4)
 for z in [8.1,8.45,8.8,9.15,9.5,9.85,10.2,10.55]:
  box(side+'_rear_serration_'+str(z),[a-.04,9.35,z],[b+.04,10.75,z+.13],9)
 for z in [1.6,1.95,2.3,2.65]:box(side+'_front_serration_'+str(z),[a-.04,9.4,z],[b+.04,10.7,z+.12],1)
 # Narrow metal side frame and pins support controls independently of slide.
 box(side+'_frame_edge',[a,7.82,3.4],[b,8.02,11.4],4)
 for z in [4,8.25,10.8]:
  box(side+'_frame_pin_'+str(z),[a-.02,8.25,z],[b+.02,8.61,z+.33],3)
  box(side+'_pin_slot_'+str(z),[a-.03,8.39,z+.06],[b+.03,8.46,z+.27],5)
# Right-side ejection port with exposed chamber; no punched-through unbacked holes.
box('ejection_recess',[9.1,9.5,4.5],[9.22,10.65,6.8],5)
box('chamber',[9.22,9.7,4.65],[9.3,10.45,6.55],8)
box('chamber_seam',[9.3,10.05,4.7],[9.33,10.16,6.5],1)
box('extractor',[9.22,10.48,6.05],[9.34,10.65,7.1],4)
# Controls attached directly to left frame: slide catch, safety and magazine release.
box('slide_stop',[6.55,8.2,6.4],[7.02,8.52,8.8],4)
for z in [6.5,6.85,7.2]:box('stop_knurl_'+str(z),[6.48,8.25,z],[6.57,8.48,z+.14],1)
box('safety_pivot',[6.57,8.55,10.6],[6.96,9.1,11.13],3)
box('safety_lever',[6.47,8.62,9.55],[6.64,8.85,10.9],4)
box('mag_release',[6.83,7.15,8.6],[7.08,7.56,9.03],4)
# Separate wooden grip panels: grain visible between physical checkering rows.
for side,a,b in [('left',6.94,7.06),('right',8.94,9.06)]:
 box(side+'_grip_panel',[a,4.25,9.08],[b,7.62,11.32],2)
 for yy in [4.55,5,5.45,5.9,6.35,6.8,7.25]:
  aa=a-.025 if side=='left'else a
  bb=b if side=='left'else b+.025
  box(side+'_checkering_'+str(yy),[aa,yy,9.25],[bb,yy+.13,11.12],6)
 for yy in [4.4,7.15]:
  box(side+'_grip_screw_'+str(yy),[a-.04,yy,9.9],[b+.04,yy+.37,10.27],7)
  box(side+'_screw_slot_'+str(yy),[a-.05,yy+.16,9.96],[b+.05,yy+.22,10.21],5)
# Magazine heel/base pads and recessed witness marks, not a detached magazine.
box('mag_heel',[6.9,2.44,10.05],[9.1,2.56,12.87],4)
for z in [10.25,10.75,11.25,11.75,12.25]:box('heel_groove_'+str(z),[6.88,2.6,z],[9.12,2.78,z+.13],1)
# Trigger face ridges and guard corner reinforcement leave original open guard intact.
for yy in [6.5,6.8,7.1]:box('trigger_groove_'+str(yy),[7.73,yy,6.84],[8.27,yy+.1,6.94],1)
box('guard_corner',[7.4,5.64,5.35],[8.6,6.24,5.65],4)
# Barrel ring and dark bore retain original z=-1 muzzle anchor.
box('bore',[7.62,9.56,-1.025],[8.38,10.34,-.99],5)
for a,b in [([7.33,9.28,-1.02],[8.67,9.53,-.99]),([7.33,10.37,-1.02],[8.67,10.62,-.99]),([7.33,9.53,-1.02],[7.6,10.37,-.99]),([8.4,9.53,-1.02],[8.67,10.37,-.99])]:box('barrel_rim',a,b,8)
# Rear slide cap, hammer machining and visible front/rear sight inlays.
box('slide_cap',[7,9.05,11.4],[9,10.9,11.49],4)
for yy in [9.25,9.6,9.95,10.3,10.65]:box('cap_groove_'+str(yy),[7.3,yy,11.49],[8.7,yy+.1,11.53],1)
for yy in [9.65,10,10.35]:box('hammer_knurl_'+str(yy),[7.66,yy,12.3],[8.34,yy+.12,12.36],1)
box('front_sight_inlay',[7.86,11.57,2.1],[8.14,11.94,2.13],11)
for x in [7.28,8.48]:box('rear_sight_dot_'+str(x),[x,11.57,11.1],[x+.24,11.81,11.13],11)
# Ensure surface hardware physically touches; small support overlaps avoid hovering and z fighting.
connected=e[:26];pending=e[26:]
while pending:
 reached=[]
 for part in pending:
  for support in connected:
   gaps=[max(support['from'][k]-part['to'][k],part['from'][k]-support['to'][k],0)for k in range(3)]
   if sum(g>0 for g in gaps)<=1 and max(gaps)<=.12:
    for k,g in enumerate(gaps):
     if g>0:
      if part['to'][k]<support['from'][k]:part['to'][k]=support['from'][k]+.005
      else:part['from'][k]=support['to'][k]-.005
    reached.append(part);break
 assert reached,[p['name']for p in pending]
 connected+=reached;pending=[p for p in pending if p not in reached]
m['snowyrails_pistol_detail_v2']=True;p.write_text(json.dumps(m,indent=2)+'\n')
for suffix,extra in [('firing',3),('smoking',2)]:
 path=R/f'models/item/scrap_pistol_{suffix}.json';old=json.loads(path.read_text());variant=copy.deepcopy(m);variant.pop('overrides',None)
 variant['textures'].update({k:v for k,v in old['textures'].items()if k in ['muzzle','smoke']})
 variant['elements']+=old['elements'][-extra:];path.write_text(json.dumps(variant,indent=2)+'\n')
print('Detailed pistol:',len(e),'connected parts; original26body parts/displays and exact flash/smoke retained')
