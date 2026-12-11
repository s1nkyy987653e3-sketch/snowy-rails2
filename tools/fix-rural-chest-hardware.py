"""Attach hardware to each chest's actual front, not the shared block boundary."""
import json
from pathlib import Path
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/block'
def box(a,b,t):
 return {'from':a,'to':b,'faces':{f:{'texture':'#'+t,'uv':[0,0,min(16,b[0]-a[0]),min(16,b[1]-a[1])]}for f in ['up','down','north','south','east','west']}}
for variant in range(3):
 p=R/('rural_chest'+(''if variant==0 else '_v'+str(variant))+'.json')
 m=json.loads(p.read_text());front=[1,2,0][variant];back=[15,14,16][variant]
 # Preserve wooden trunk and upholstered lid. Remove the inherited detached rails,
 # old lock and handle, including later generic decorations that used another depth.
 m['elements']=[e for e in m['elements']if not(e['from'][0]==7.7 and e['to'][0]==8.3) and not all(f['texture']in ['#metal','#detail_metal']for f in e['faces'].values())]
 if variant==2:
  # Two narrow iron hoops visibly wrap the trunk; overlap wood by .05 pixels.
  for x in [2,12]:
   m['elements'] += [box([x,0,front-.12],[x+1,10,front+.05],'metal'),box([x,0,back-.05],[x+1,10,back+.12],'metal'),box([x,9.95,front],[x+1,10.12,back],'metal')]
 # Lock plate and handle mounts overlap the front face, so nothing can float.
 m['elements'] += [box([6.5,7,front-.22],[9.5,10,front+.06],'metal'),
                   box([7.7,8,front-.28],[8.3,8.8,front-.20],'dark')]
 for x in [4.5,10.5]:m['elements'].append(box([x,4.8,front-.65],[x+1,6.2,front+.06],'metal'))
 m['elements'].append(box([4.5,4.8,front-.95],[11.5,5.5,front-.60],'metal'))
 # Rear hinges meet the actual back too, irrespective of the selected construction.
 for x in [3,11]:m['elements'].append(box([x,9,back-.08],[x+2,11.5,back+.15],'metal'))
 m['snowyrails_attached_hardware_v1']=True
 p.write_text(json.dumps(m,indent=2)+'\n')
print('All three rural chest models: lock, handle and rear hinges attached to actual body surfaces')
