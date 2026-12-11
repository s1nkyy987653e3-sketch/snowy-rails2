"""Original cosmetic detail pass for the hunting rifle; retain body, grips and FX anchors."""
from pathlib import Path
import json,copy,random,sys,math
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'.cache/pylibs'))
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
p=R/'models/item/hunting_rifle.json';m=json.loads(p.read_text())
m['elements']=[e for e in m['elements']if not e.get('name','').startswith('rifle_detail_')]
im=Image.new('RGB',(256,256));d=ImageDraw.Draw(im);rng=random.Random(3902)
colors=[(56,63,64),(28,33,34),(107,65,36),(145,151,145),
        (75,82,80),(17,21,21),(77,50,30),(185,170,119),
        (104,114,112),(42,47,47),(125,81,44),(213,211,181),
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
im.save(R/'textures/item/rifle_machined_detail.png')
m['textures']['detail']='snowyrails:item/rifle_machined_detail';e=m['elements']
def box(name,a,b,mat=0):
 x=mat%4*4;y=mat//4*4
 e.append({'name':'rifle_detail_'+name,'from':a,'to':b,'faces':{f:{'texture':'#detail','uv':[x+.125,y+.125,x+3.875,y+3.875]}for f in ['north','south','east','west','up','down']}})
# Full wooden stock side panels and inset screwheads follow the original stepped stock.
for side,a,b in [('left',7.04,7.16),('right',8.84,8.96)]:
 box(side+'_stock_grain',[a,6.65,16.9],[b,8.4,20.1],2)
 for z in [17.2,19.6]:
  box(side+'_stock_screw_'+str(z),[a-.03,7.15,z],[b+.03,7.5,z+.35],7)
  box(side+'_screw_slot_'+str(z),[a-.04,7.3,z+.06],[b+.04,7.36,z+.29],5)
 # Fore-end wood grain and carved grip grooves.
 aa,bb=(7.03,7.16)if side=='left'else(8.84,8.97)
 box(side+'_forewood',[aa,7.65,-3.2],[bb,8.65,3.05],10)
 for z in [-2.6,-1.8,-1,-.2,.6,1.4,2.2]:
  box(side+'_foregrip_'+str(z),[aa-.02,7.8,z],[bb+.02,8.45,z+.12],6)
 # Rear action side plates/pins, backed by the original receiver.
 aa,bb=(6.95,7.06)if side=='left'else(8.94,9.05)
 box(side+'_receiver_seam',[aa,8.45,4.4],[bb,8.62,11.1],1)
 for z in [4.7,8.8,10.7]:
  box(side+'_action_pin_'+str(z),[aa-.02,9.05,z],[bb+.02,9.37,z+.3],3)
# Barrel bands/retainers, without adding any geometry ahead of the existing muzzle.
for z in [-5,-4.7,-1.75,2.8]:box('barrel_band_'+str(z),[7.34,8.65,z],[8.66,9.95,z+.22],4)
for z in [.12,3.65]:
 for x in [6.53,9.39]:
  box('band_screw_'+str((x,z)),[x,7.65,z],[x+.08,8.05,z+.25],7)
# Bolt/extractor on the right; etched chamber guide, safety and safety marks.
box('ejection_recess',[8.95,9.15,5.1],[9.08,9.86,8.7],5)
box('exposed_bolt',[9.08,9.28,5.3],[9.16,9.7,8.5],8)
box('bolt_guide',[9.16,9.42,5.4],[9.19,9.52,8.4],1)
box('extractor',[9.06,9.72,7.9],[9.19,9.88,9.05],4)
box('bolt_handle_collar',[9.8,8.8,9.3],[10.05,9.6,9.98],4)
for yy in [8.85,9.05,9.25]:box('bolt_knurl_'+str(yy),[10.5,yy,9.29],[10.63,yy+.1,9.91],1)
# The original rear cocking lever stays in place, with tactile knob ridges.
for yy in [8,8.3,8.6,8.9,9.2]:box('cocking_knurl_'+str(yy),[11.3,yy,10.88],[11.4,yy+.12,11.7],1)
box('safety',[8.9,9.5,10.2],[9.22,9.76,11.15],4)
for z in [10.3,10.65,11]:box('safety_mark_'+str(z),[8.95,9.82,z],[9.02,9.99,z+.12],11)
# Original scope dimensions/height and aim transform stay fixed.
# Raised scope tube bands, split mounting rings and slotted clamp bolts.
for z in [3.9,5.3,9.4,10.2]:
 box('scope_ring_top_'+str(z),[7.28,12.15,z],[8.72,12.27,z+.24],4)
 box('scope_ring_left_'+str(z),[7.23,11.06,z],[7.36,12.22,z+.24],4)
 box('scope_ring_right_'+str(z),[8.64,11.06,z],[8.77,12.22,z+.24],4)
for z in [5.4,9.4]:
 for x in [7.28,8.56]:
  box('scope_clamp_'+str((x,z)),[x,10.25,z],[x+.16,10.65,z+.34],3)
# Fine grooved focus/objective rings wrap the existing bells without opaque lens covers.
for z in [1.5,1.85,2.2,2.55,3.25,10.85,11.2,11.55,11.9,12.25]:
 a,b=(7.08,8.92)if z<4 else(7.13,8.87)
 low,high=(10.65,12.4)if z<4 else(10.7,12.35)
 box('scope_focus_top_'+str(z),[a,high-.1,z],[b,high,z+.1],1)
 box('scope_focus_left_'+str(z),[a,low,z],[a+.1,high,z+.1],1)
 box('scope_focus_right_'+str(z),[b-.1,low,z],[b,high,z+.1],1)
# Elevation turret cap, side adjustment dial and readable ticks.
box('turret_cap',[7.55,12.55,6.8],[8.45,12.72,7.9],4)
for z in [6.95,7.2,7.45,7.7]:box('turret_tick_'+str(z),[7.7,12.72,z],[8.3,12.75,z+.06],11)
box('windage_dial',[8.65,11.2,6.8],[9.05,11.95,7.7],4)
for yy in [11.3,11.5,11.7]:box('windage_knurl_'+str(yy),[9.05,yy,6.9],[9.1,yy+.08,7.6],1)
# Trigger ridges and magazine floorplate edge, preserving open trigger guard.
for yy in [6.05,6.3,6.55]:box('trigger_groove_'+str(yy),[7.76,yy,10.54],[8.24,yy+.1,10.65],1)
box('mag_floorplate',[7.3,6.02,5.95],[8.7,6.16,9.65],4)
box('mag_latch',[7.7,6.15,9.4],[8.3,6.65,9.75],4)
# Buttplate: individual transverse ribs and two slotted screws.
for yy in [4.5,5,5.5,6,6.5,7,7.5,8]:box('butt_rib_'+str(yy),[7.15,yy,21.3],[8.85,yy+.14,21.39],1)
for yy in [4.65,8.05]:
 box('butt_screw_'+str(yy),[7.8,yy,21.3],[8.2,yy+.3,21.43],7)
 box('butt_slot_'+str(yy),[7.84,yy+.13,21.43],[8.16,yy+.18,21.45],5)
# Muzzle bore and4rim segments remain rooted at the original -10.5 muzzle face.
box('bore',[7.58,8.88,-10.53],[8.42,9.72,-10.49],5)
for a,b in [([7.33,8.63,-10.52],[8.67,8.85,-10.49]),([7.33,9.75,-10.52],[8.67,9.97,-10.49]),([7.33,8.85,-10.52],[7.55,9.75,-10.49]),([8.45,8.85,-10.52],[8.67,9.75,-10.49])]:box('muzzle_rim',a,b,8)
# Ensure surface hardware physically touches; small support overlaps avoid hovering and z fighting.
connected=e[:38];pending=e[38:]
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
m['snowyrails_rifle_detail_v2']=True;p.write_text(json.dumps(m,indent=2)+'\n')
for suffix,extra in [('firing',3),('smoking',2)]:
 path=R/f'models/item/hunting_rifle_{suffix}.json';old=json.loads(path.read_text());variant=copy.deepcopy(m);variant.pop('overrides',None)
 variant['textures'].update({k:v for k,v in old['textures'].items()if k in ['muzzle','smoke']})
 variant['elements']+=old['elements'][-extra:];path.write_text(json.dumps(variant,indent=2)+'\n')
print('Detailed hunting rifle:',len(e),'connected parts; original38body parts/displays and exact flash/smoke retained')
