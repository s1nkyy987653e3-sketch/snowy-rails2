"""Remove coplanar box faces (z-fighting) and add readable rural furniture details.
Run after the original rural/mansion generators. Idempotent enrichment marker is
kept outside model JSON; details have dedicated texture keys for detection.
"""
from pathlib import Path
import json,copy
R=Path('src/main/resources/assets/snowyrails/models/block')
def box(a,b,t):return {'from':a,'to':b,'faces':{s:{'texture':'#'+t,'uv':[0,0,16,16]}for s in ['north','south','east','west','up','down']}}
def fix(m):
 e=m.get('elements',[])
 # Equal outside planes compete in the depth buffer. Offset the smaller box,
 # not the atlas/alpha mode; tiny separations remain invisible at normal scale.
 for repeat in range(8):
  changed=False
  for i,a in enumerate(e):
   for b in e[i+1:]:
    for axis in range(3):
     other=[n for n in range(3)if n!=axis]
     if not all(min(a['to'][n],b['to'][n])-max(a['from'][n],b['from'][n])>0.001 for n in other):continue
     for end,sign in [('from',-1),('to',1)]:
      if abs(a[end][axis]-b[end][axis])>0.0001:continue
      area=lambda obj:(obj['to'][other[0]]-obj['from'][other[0]])*(obj['to'][other[1]]-obj['from'][other[1]])
      small=a if area(a)<area(b)else b
      shift=sign*0.018
      if small['from'][axis]+shift< -16 or small['to'][axis]+shift>32:continue
      small['from'][axis]=round(small['from'][axis]+shift,5);small['to'][axis]=round(small['to'][axis]+shift,5)
      changed=True
  if not changed:break
for p in sorted(R.glob('*.json')):
 if not(p.stem.startswith('rural_')or p.stem.startswith('mansion_')):continue
 m=json.loads(p.read_text());e=m.get('elements',[])
 if not e:continue
 if p.stem=='mansion_planter':
  m['elements']=[box([3,0,3],[13,1,13],'white'),box([3,1,3],[4,10,13],'white'),box([12,1,3],[13,10,13],'white'),box([4,1,3],[12,10,4],'white'),box([4,1,12],[12,10,13],'white'),box([4,1,4],[12,9.4,12],'black')]+e[2:]
 if p.stem=='mansion_toilet':
  # The old base top and black bowl were exactly at y9, causing the screenshot artifact.
  m['elements']=[v for v in e if not(v['from']==[2,7,2]and v['to']==[14,9,14])]
  m['elements'] += [box([2,7,2],[4,9,14],'ceramic'),box([12,7,2],[14,9,14],'ceramic'),box([4,7,2],[12,9,4],'ceramic'),box([4,7,11],[12,9,14],'ceramic')]
 if p.stem.startswith('rural_') and 'detail_metal' not in m.get('textures',{}):
  m['textures']['detail_metal']='snowyrails:block/rural_metal';m['textures']['detail_paper']='snowyrails:block/rural_paper'
  name=p.stem[6:].split('_v')[0];detail=[]
  if name in ['table','sewing_desk']:
   detail=[box([2,14.05,4],[7,14.3,9],'detail_paper'),box([9,14.05,7],[12,17,10],'detail_metal'),box([12,15,8],[13,16.2,9],'detail_metal')]
  if name in ['cupboard','chest','counter']:
   detail=[box([3,3,-.2],[13,3.5,0],'detail_metal'),box([4,4,-.25],[4.5,8,0],'detail_metal'),box([11.5,4,-.25],[12,8,0],'detail_metal')]
  if name=='stove':
   detail=[box([2,5,-.3],[10,10,-.1],'dark'),box([9,7,-.7],[12,7.7,-.3],'detail_metal'),box([3,13.6,4],[8,13.9,9],'dark'),box([3,4,0],[10,4.3,.2],'detail_metal')]
  if name=='washstand':detail=[box([6,12.6,6],[10,12.8,9],'dark'),box([5,15,13],[6,16,14],'detail_metal'),box([10,15,13],[11,16,14],'detail_metal')]
  if name in ['bench','stool']:detail=[box([2,7,2],[3,7.3,3],'detail_metal'),box([12,7,12],[13,7.3,13],'detail_metal')]
  m['elements']+=detail
 fix(m)
 p.write_text(json.dumps(m,ensure_ascii=False,indent=2)+'\n')
print('Rural furniture enriched; coplanar furniture surfaces separated; planter and toilet bowls rebuilt')
