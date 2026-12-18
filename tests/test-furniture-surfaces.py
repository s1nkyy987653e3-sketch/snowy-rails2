import json
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails/models/block')
# Exact regression: soil/bowl top must not compete with a solid ceramic top plane.
for name,material in [('mansion_planter','black'),('mansion_toilet','black')]:
 e=json.loads((r/(name+'.json')).read_text())['elements']
 for a in e:
  if a['faces']['up']['texture']!='#'+material:continue
  for b in e:
   if a is b or b['faces']['up']['texture'] not in ['#white','#ceramic']:continue
   overlap=all(min(a['to'][n],b['to'][n])-max(a['from'][n],b['from'][n])>0.001 for n in [0,2])
   assert not(overlap and abs(a['to'][1]-b['to'][1])<0.001),name
s=Path('src/main/java/com/snowyrails/world/gen/SnowyPlainsChunkGenerator.java').read_text()
assert 'wy + height + 2, wz, SPRUCE_LEAVES' not in s
assert '(dx!=0||dz!=0||y==height+1)' in s
print('Planter/toilet coplanar regression and continuous spruce crown checks passed')
