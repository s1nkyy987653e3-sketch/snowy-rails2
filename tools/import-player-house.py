"""Convert pinned Sponge v2 schematic into lossless runtime NBT. Dev dependency: nbtlib."""
from pathlib import Path
import hashlib,nbtlib
from nbtlib import Compound,List,Int,IntArray,String
root=Path(__file__).resolve().parents[1]
src=root/'tools/sources/snowy_house.schem'; f=nbtlib.load(src)
assert int(f['Version'])==2
w,h,l=(int(f[k]) for k in ['Width','Height','Length'])
assert (w,h,l)==(35,29,37)
a=[];value=shift=0
for v in f['BlockData']:
 b=int(v)&255;value|=(b&127)<<shift
 if b&128:
  shift+=7;assert shift<=28
 else:a.append(value);value=shift=0
assert shift==0 and len(a)==w*h*l
palette=[None]*int(f['PaletteMax'])
for name,idx in f['Palette'].items():
 base,sep,props=name.partition('[');tag=Compound({'Name':String(base)})
 if sep:tag['Properties']=Compound({k:String(v)for k,v in (p.split('=')for p in props[:-1].split(','))})
 assert base.split(':')[0] in ('minecraft','snowyrails'),base
 palette[int(idx)]=tag
assert all(p is not None for p in palette) and max(a)<len(palette)
entities=[]
for original in f['BlockEntities']:
 tag=Compound(original);pos=tag.pop('Pos');tag['id']=tag.pop('Id')
 assert len(tag.get('Items',[]))==0,'Personal contents need explicit consent'
 entities.append(Compound({'pos':IntArray(pos),'nbt':tag}))
nbtlib.File({'Width':Int(w),'Height':Int(h),'Length':Int(l),'GroundLayer':Int(2),
 'SourceSHA256':String(hashlib.sha256(src.read_bytes()).hexdigest()),
 'Palette':List[Compound](palette),'Blocks':IntArray(a),'BlockEntities':List[Compound](entities)},gzipped=True).save(root/'src/main/resources/data/snowyrails/house/player_house.nbt')
print('Imported',len(a),'cells,',len(palette),'states,',len(entities),'block entities; no inventory items')
