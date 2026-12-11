import gzip,struct,hashlib
from pathlib import Path
# Minimal standard-library NBT reader: keeps CI independent of exporter dependencies.
def read(path):
 data=memoryview(gzip.decompress(Path(path).read_bytes()));p=0
 def take(n):
  nonlocal p
  b=data[p:p+n];p+=n;return b
 def num(fmt):return struct.unpack('>'+fmt,take(struct.calcsize('>'+fmt)))[0]
 def text():return bytes(take(num('H'))).decode()
 def payload(t):
  if t in (1,2,3,4,5,6):return num({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[t])
  if t==7:return bytes(take(num('i')))
  if t==8:return text()
  if t==9:
   k=num('B');return [payload(k) for _ in range(num('i'))]
  if t==10:
   d={}
   while True:
    k=num('B')
    if not k:return d
    name=text();d[name]=payload(k)
  if t in (11,12):return [num('i' if t==11 else 'q') for _ in range(num('i'))]
  raise AssertionError(t)
 assert num('B')==10;text();return payload(10)
a=read('tools/sources/snowy_house.schem');b=read('src/main/resources/data/snowyrails/house/player_house.nbt')
assert (b['Width'],b['Height'],b['Length'],b['GroundLayer'])==(35,29,37,2)
assert b['SourceSHA256']==hashlib.sha256(Path('tools/sources/snowy_house.schem').read_bytes()).hexdigest()
ids=[];v=s=0
for c in a['BlockData']:
 v|=(c&127)<<s
 if c&128:s+=7
 else:ids.append(v);v=s=0
assert ids==b['Blocks'] and len(ids)==37555
for state,i in a['Palette'].items():
 name,sep,props=state.partition('[')
 expected={'Name':name}
 if sep:expected['Properties']=dict(x.split('=')for x in props[:-1].split(','))
 assert b['Palette'][i]==expected
assert len(b['BlockEntities'])==67
for old,new in zip(a['BlockEntities'],b['BlockEntities']):
 old=dict(old);pos=old.pop('Pos');old['id']=old.pop('Id')
 assert new=={'pos':pos,'nbt':old}
 assert not old.get('Items')
print('Player house: all 37,555 cells, 146 palette states and 67 block entities match original schematic exactly; no personal inventory items')
# Author-requested floor overlay is separate from (and never mutates) the original export.
areas=[(2,7,13,23,32,'red'),(2,23,30,23,32,'red'),(2,15,21,25,32,'green'),(2,9,16,17,19,'green'),(8,11,15,17,20,'green')]
backing={}
for y,x0,x1,z0,z1,color in areas:
 for x in range(x0,x1+1):
  for z in range(z0,z1+1):
   assert (x,y,z) not in backing
   backing[x,y,z]=color
   assert b['Palette'][b['Blocks'][x+z*35+y*35*37]]['Name'] in ['minecraft:oak_planks','minecraft:polished_diorite','minecraft:smooth_quartz']
assert len(backing)==250
thin=furniture=0
for y in range(29):
 for z in range(37):
  for x in range(35):
   name=b['Palette'][b['Blocks'][x+z*35+y*35*37]]['Name']
   if name in ['snowyrails:holiday_rug_red','snowyrails:holiday_rug_green']:
    assert backing[x,y-1,z]==name.rsplit('_',1)[1];thin+=1
   if name.startswith('snowyrails:mansion_') and (x,y-1,z) in backing:furniture+=1
assert furniture>20
print(f'Carpet floor overlay: 250 full blocks, covers all {thin} thin carpet cells and {furniture} furniture footprints')
