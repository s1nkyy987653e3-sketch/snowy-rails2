"""Keep solid roof/snow out of the translucent pass; preserve cutout icicle silhouettes."""
from pathlib import Path
import json,sys,struct,zlib
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'.cache/pylibs'))
from PIL import Image
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
p=R/'models/block/hull_roof_eave.json';m=json.loads(p.read_text())
m['render_type']='minecraft:cutout'
m['textures']['ice']='snowyrails:block/train_icicles_roof_cutout'
p.write_text(json.dumps(m,indent=2)+'\n')
im=Image.open(R/'textures/block/train_icicles.png').convert('RGBA');w,h=im.size
# Binary alpha avoids translucent sorting for the entire roof while retaining holes between icicles.
rows=[]
for y in range(h):
 row=bytearray([0])
 for x in range(w):
  r,g,b,a=im.getpixel((x,y));row.extend((r,g,b,255 if a else 0))
 rows.append(bytes(row))
def chunk(t,b):return struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b)&0xffffffff)
(R/'textures/block/train_icicles_roof_cutout.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(rows)))+chunk(b'IEND',b''))
print('Roof eave uses cutout pass; icicle-only copied sprite has binary alpha; original geometry/shared textures unchanged')
