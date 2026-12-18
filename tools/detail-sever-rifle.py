"""Sever detail pass. Preserve original silhouette, hand transforms and exact muzzle anchor."""
from pathlib import Path
import json,copy,random,sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'.cache/pylibs'))
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
p=R/'models/item/automatic_rifle.json';m=json.loads(p.read_text())
# Deterministic re-run: only remove geometry from this detail pass.
m['elements']=[e for e in m['elements'] if not e.get('name','').startswith('sever_detail_')]
im=Image.new('RGB',(256,256));d=ImageDraw.Draw(im);rng=random.Random(38204)
colors=[(58,67,65),(116,65,32),(26,30,29),(143,139,119),
        (78,84,78),(84,47,25),(16,19,18),(183,158,94),
        (96,105,99),(136,83,40),(42,48,45),(193,189,165),
        (51,59,55),(104,58,29),(32,35,30),(226,208,158)]
for i,c in enumerate(colors):
 x=(i%4)*64;y=(i//4)*64;d.rectangle((x,y,x+63,y+63),fill=c)
 for v in range(64):
  for u in range(64):
   delta=rng.randrange(-6,7)
   if i%4==1:delta+=int(10*__import__('math').sin(v*.42+__import__('math').sin(u*.05)*1.6))
   d.point((x+u,y+v),fill=tuple(max(0,min(255,k+delta))for k in c))
 if i%4!=1:
  for j in range(18):
   a=x+rng.randrange(4,59);b=y+rng.randrange(4,59)
   d.line((a,b,min(x+62,a+rng.randrange(2,9)),b),fill=tuple(min(255,k+18)for k in c))
 else:
  for j in range(8):
   yy=y+rng.randrange(64);d.line((x+3,yy,x+60,yy+rng.randrange(-2,3)),fill=tuple(max(0,k-16)for k in c))
im.save(R/'textures/item/sever_machined_detail.png')
m['textures']['detail']='snowyrails:item/sever_machined_detail'
e=m['elements'];count=0
def box(name,a,b,mat=0):
 global count
 x=mat%4*4;y=mat//4*4;uv=[x+.125,y+.125,x+3.875,y+3.875]
 e.append({'name':'sever_detail_'+name,'from':a,'to':b,'faces':{f:{'texture':'#detail','uv':uv}for f in ['north','south','east','west','up','down']}});count+=1
# Stamped receiver seams, trunnions, exposed fasteners and relief panels.
for side in ['left','right']:
 a,b=(6.19,6.29) if side=='left' else (9.71,9.81)
 box(side+'_receiver_seam',[a,6.35,4.2],[b,6.55,15.4],6)
 box(side+'_cover_lip',[a,9.72,4.3],[b,9.93,15.3],8)
 box(side+'_trunnion',[a,6.75,4.1],[b,9.4,5.1],4)
 for z in [4.5,6,10.5,14.7]:
  box(side+'_rivet_'+str(z),[a-.035,8.8,z],[b+.035,9.16,z+.34],3)
  box(side+'_rivet_slot_'+str(z),[a-.045,8.94,z+.06],[b+.045,9,z+.28],6)
 # Wooden handguard has recessed slots and individually framed fastening screws.
 a,b=(6.44,6.54) if side=='left' else (9.46,9.56)
 for z in [-.45,.75,1.95,3.15]:
  box(side+'_vent_'+str(z),[a,7.05,z],[b,7.38,z+.63],6)
  box(side+'_vent_lip_'+str(z),[a-.02,7.38,z],[b+.02,7.48,z+.63],9)
 # Recessed buttstock panels expose the grain, with metal screwheads.
 a,b=(6.58,6.69) if side=='left' else (9.31,9.42)
 box(side+'_stock_grain',[a,5.65,21.8],[b,8.7,24.55],9)
 for z in [22.1,24.05]:box(side+'_stock_screw_'+str(z),[a-.025,7.1,z],[b+.025,7.42,z+.32],3)
# Dust cover pressed ribs, front/rear retaining bands.
for z in [4.4,5.4,6.4,7.4,8.4,9.4,10.4,11.4]:
 box('cover_rib_'+str(z),[6.75,10.6,z],[9.25,10.72,z+.16],4)
for z in [-.85,4.4]:
 box('handguard_band_'+str(z),[6.48,5.62,z],[9.52,5.82,z+.3],4)
# Ejection port on right side: dark recess, steel bolt surface and guide rail.
box('ejection_recess',[9.82,8.02,6.4],[9.9,9.45,9.9],6)
box('bolt_visible',[9.91,8.25,6.65],[9.98,9.15,9.6],8)
box('bolt_channel',[9.99,8.8,6.7],[10.035,8.94,9.5],2)
box('charging_knob',[10.7,7.84,6.9],[11.3,8.86,8.12],4)
for z in [7,7.3,7.6,7.9]:box('knob_knurl_'+str(z),[11.3,7.9,z],[11.36,8.8,z+.1],2)
box('selector_arm',[10.02,7.4,11.5],[10.14,7.67,14.3],4)
box('selector_pivot',[10.15,7.15,13.7],[10.23,7.91,14.4],3)
for z in [11.7,12.25,12.8]:box('selector_mark_'+str(z),[9.82,8.4,z],[9.86,8.7,z+.22],11)
# Open notch rear sight (never fill the aiming notch).
box('sight_ramp',[7.15,10.7,11.9],[8.85,11.12,13.8],4)
for x in [7.1,8.58]:box('rear_notch_ear_'+str(x),[x,11.8,13],[x+.32,12.08,13.65],2)
for z in [12,12.35,12.7]:box('sight_range_'+str(z),[7.6,11.13,z],[8.4,11.17,z+.08],11)
# Barrel collars and gas-block fasteners; front face remains exactly at z=-8.
for z in [-5.5,-2.6,1.7]:box('barrel_collar_'+str(z),[7.25,6.88,z],[8.75,8.42,z+.35],4)
for x in [7.05,8.72]:box('gas_pin_'+str(x),[x,8.65,-3.7],[x+.23,9.05,-3.35],3)
# Dark bore inset, with four separate steel muzzle edges (no forward displacement).
box('bore',[7.34,7.03,-8.012],[8.66,8.25,-8.002],6)
for a,b in [([7.08,6.72,-8.024],[8.92,7.02,-8.014]),([7.08,8.26,-8.024],[8.92,8.58,-8.014]),([7.08,7.02,-8.024],[7.33,8.26,-8.014]),([8.67,7.02,-8.024],[8.92,8.26,-8.014])]:box('muzzle_edge',a,b,8)
# Magazine side pressed channels follow each of the three existing curved segments.
for x in [6.69,9.21]:
 for k,(bottom,top,zstart,zend) in enumerate([(1.15,5.7,6.8,9.7),(-1.85,.8,7.8,10.7),(-3.8,-2.15,9.3,12.2)]):
  for j in range(3):
   z=zstart+(zend-zstart)*j/3
   box('mag_flute_'+str((x,k,j)),[x,bottom,z],[x+.1,top,z+.19],2)
box('mag_floorplate',[6.62,-4.18,8.9],[9.38,-4.01,12.65],4)
box('mag_latch',[7.15,4.2,10.05],[8.85,5.15,10.35],4)
# Grip checkering is raised geometry visible even without shader normal maps.
for side,x in [('left',6.78),('right',9.12)]:
 for yy in [2.9,3.4,3.9,4.4,4.9]:box(side+'_grip_groove_'+str(yy),[x,yy,12.7],[x+.1,yy+.12,14.3],5)
# Buttplate ribs and screwheads, sling attachment bracket with open centre.
for yy in [5.6,6.2,6.8,7.4,8,8.6]:box('butt_rib_'+str(yy),[6.6,yy,25.7],[9.4,yy+.15,25.8],2)
for yy in [5.5,8.7]:box('butt_screw_'+str(yy),[7.8,yy,25.81],[8.2,yy+.3,25.84],3)
for a,b in [([6.15,6.3,22.8],[6.57,6.55,23.9]),([6.15,7.2,22.8],[6.57,7.45,23.9]),([6.15,6.55,22.8],[6.4,7.2,23.05])]:box('sling_loop',a,b,4)
# Sink surface details into their support by up to .15 model pixels; no floating plates.
connected=e[:51];pending=e[51:]
while pending:
 reached=[]
 for part in pending:
  for support in connected:
   gaps=[max(support['from'][k]-part['to'][k],part['from'][k]-support['to'][k],0)for k in range(3)]
   if sum(g>0 for g in gaps)<=1 and max(gaps)<=.16:
    for k,g in enumerate(gaps):
     if g>0:
      if part['to'][k]<support['from'][k]:part['to'][k]=support['from'][k]+.005
      else:part['from'][k]=support['to'][k]-.005
    reached.append(part);break
 assert reached,[p['name']for p in pending]
 connected+=reached;pending=[p for p in pending if p not in reached]
m['snowyrails_sever_detail_v2']=True;p.write_text(json.dumps(m,indent=2)+'\n')
# Rebuild just this rifle's effect variants; preserve existing FX geometry and displays.
for suffix,extra in [('firing',3),('smoking',2)]:
 path=R/f'models/item/automatic_rifle_{suffix}.json';old=json.loads(path.read_text())
 variant=copy.deepcopy(m);variant.pop('overrides',None)
 variant['textures'].update({k:v for k,v in old['textures'].items() if k in ['muzzle','smoke']})
 variant['elements']+=old['elements'][-extra:]
 path.write_text(json.dumps(variant,indent=2)+'\n')
print('Sever detailed:',len(e),'parts,',count,'new machined/wood/fastener parts; original transforms and barrel-local FX retained')
