"""Photo67: remove inherited floating rails and mount cabinet pulls to real fronts."""
from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/block'
KINDS=['cupboard','sideboard','counter','table','writing_desk','sewing_desk','freezer','till']
def box(a,b):return {'from':a,'to':b,'faces':{f:{'texture':'#metal','uv':[0,0,2,2]}for f in ['north','south','east','west','up','down']}}
def touch(a,b):return all(a['from'][k]<=b['to'][k]and a['to'][k]>=b['from'][k]for k in range(3))
for kind in KINDS:
 for p in R.glob('rural_'+kind+'*.json'):
  m=json.loads(p.read_text())
  if m.get('snowyrails_cabinet_hardware_v1'):continue
  def obsolete(e):
   if all(f['texture']=='#detail_metal' for f in e['faces'].values()):return True
   a,b=e['from'],e['to']
   return all(f['texture']=='#metal' for f in e['faces'].values()) and (
    (a[0],b[0],a[2],b[2]) in [(5,6,1,2),(10,11,1,2),(5,11,.5,1)])
  elements=[e for e in m['elements']if not obsolete(e)]
  # Metal details must connect to structural geometry, directly or via another metal piece.
  pending=[e for e in elements if all(f['texture']=='#metal'for f in e['faces'].values())]
  connected=[e for e in elements if e not in pending]
  while pending:
   attached=[e for e in pending if any(touch(e,b)for b in connected)]
   if not attached:break
   connected+=attached;pending=[e for e in pending if e not in attached]
  elements=[e for e in elements if e not in pending]
  if kind in ['cupboard','sideboard']:
   # Find a solid door face under each attachment, not the model/block bounding box.
   for x in [6,10]:
    surfaces=[e for e in elements if e['from'][0]<=x and e['to'][0]>=x+1 and e['from'][1]<=8 and e['to'][1]>=9
              and all(f['texture']in ['#wood','#dark']for f in e['faces'].values())]
    if surfaces:
     front=min(e['from'][2]for e in surfaces)
     elements += [box([x,8,front-.5],[x+1,9,front+.05]),box([x+.2,8.2,front-.8],[x+.8,8.8,front-.45])]
  m['elements']=elements;m['snowyrails_cabinet_hardware_v1']=True
  p.write_text(json.dumps(m,indent=2)+'\n')
print('Photo67: cabinet, sideboard, counter, desk, table, freezer and till hardware audited across all variants')
