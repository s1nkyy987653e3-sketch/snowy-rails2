"""Roof must never sort with translucent snow/weather; preserve every side and icicle hole."""
from pathlib import Path
import json,struct,zlib,hashlib
r=Path('src/main/resources/assets/snowyrails')
m=json.loads((r/'models/block/hull_roof_eave.json').read_text())
assert m['render_type']=='minecraft:cutout'
assert m['textures']['ice']=='snowyrails:block/train_icicles_roof_cutout'
assert hashlib.sha256(json.dumps(m['elements'],sort_keys=True).encode()).hexdigest()=='680b477c30e99f7acfee389f3b38dbf71ca1365b4c2adb97bc947dd87dc87aac', 'roof geometry changed'
for element in m['elements'][:2]:
 assert set(element['faces'])=={'north','south','east','west','up','down'}
 assert all('cullface' not in f for f in element['faces'].values())
states=json.loads((r/'blockstates/hull_roof_eave.json').read_text())['variants']
for face,angle in [('north',0),('east',90),('south',180),('west',270)]:
 assert states['facing='+face].get('y',0)==angle
 assert states['facing='+face]['model']=='snowyrails:block/hull_roof_eave'
png=(r/'textures/block/train_icicles_roof_cutout.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n'
w,h,depth,color,_,_,interlace=struct.unpack('>IIBBBBB',png[16:29]);assert (depth,color,interlace)==(8,6,0)
i=8;packed=b''
while i<len(png):
 n=struct.unpack('>I',png[i:i+4])[0];kind=png[i+4:i+8];data=png[i+8:i+8+n];i+=12+n
 if kind==b'IDAT':packed+=data
raw=zlib.decompress(packed);alpha=[]
for y in range(h):
 row=raw[y*(w*4+1):(y+1)*(w*4+1)];assert row[0]==0
 alpha+=list(row[4::4])
assert set(alpha)=={0,255},'roof ice must use cutout, never partial alpha'
assert 0<alpha.count(255)<w*h,'preserve gaps between icicles'
assert hashlib.sha256((r/'textures/block/train_icicles.png').read_bytes()).hexdigest()=='6748453002c311cde30f2042931e0054e61f36d3007e9a7d1a02a3d08db2091b','shared icicle texture changed'
print('Train roof: cutout layer, six closed solid faces, all four rotations, binary ice silhouette, unchanged geometry/shared texture')
