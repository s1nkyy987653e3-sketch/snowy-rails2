"""Original flash is actual barrel-local geometry, not a particle emitted at eye+look."""
from pathlib import Path
import json,copy,shutil,struct,zlib,math

def png(path, pixel):
 def chunk(t,b):return struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b)&0xffffffff)
 raw=b''.join(b'\0'+bytes(v for x in range(32) for v in pixel(x,y)) for y in range(32))
 path.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',32,32,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/models/item'
def flash_pixel(x,y):
 d=math.hypot((x-15.5)/16,(y-15.5)/16)
 return (255,250 if d<.35 else 170,205 if d<.35 else 45,255 if d<.95 else 0)
def smoke_pixel(x,y):
 d=math.hypot((x-15)/14,(y-16)/15)
 visible=d<.9 and (x*13+y*7)%11>int(d*8)
 return (155,152,146,255 if visible else 0)
png(R.parents[1]/'textures/item/weapon_muzzle_flash.png',flash_pixel)
png(R.parents[1]/'textures/item/weapon_muzzle_smoke.png',smoke_pixel)
def box(a,b,uv):return {'from':a,'to':b,'shade':False,'forge_data':{'block_light':15,'sky_light':15,'ambient_occlusion':False},'faces':{f:{'texture':'#muzzle','uv':uv}for f in ['up','down','north','south','east','west']}}
for name,y,z in [('scrap_pistol',9.95,-1),('hunting_rifle',9.3,-10.5),('automatic_rifle',7.65,-8)]:
 p=R/f'{name}.json';base=json.loads(p.read_text());base['overrides']=[{'predicate':{'snowyrails:muzzle_flash':1},'model':'snowyrails:item/'+name+'_firing'}]
 firing=copy.deepcopy(base);firing.pop('overrides',None)
 firing['textures']['muzzle']='snowyrails:item/weapon_muzzle_flash'
 # First segment overlaps the actual barrel by .04 pixels. Narrow, tapered flash,
 # total length only 4.5 pixels; its origin never moves away from the muzzle face.
 firing['elements'] += [box([7.1,y-.9,z-1.1],[8.9,y+.9,z+.04],[4,4,12,12]),
                        box([7.4,y-.6,z-2.6],[8.6,y+.6,z-1.05],[5,5,11,11]),
                        box([7.8,y-.2,z-4.5],[8.2,y+.2,z-2.55],[6,6,10,10])]
 smoking=copy.deepcopy(base);smoking.pop('overrides',None)
 smoking['textures']['smoke']='snowyrails:item/weapon_muzzle_smoke'
 # Thin crossed, stippled plume rooted at the barrel; never emitted at eye coordinates.
 def smoke(a,b):return {'from':a,'to':b,'shade':False,'faces':{f:{'texture':'#smoke','uv':[0,0,16,16]} for f in ['north','south','east','west']}}
 smoking['elements'] += [smoke([7.95,y-.1,z-2.8],[8.05,y+2.5,z+.02]),smoke([6.9,y+.3,z-1.5],[9.1,y+2.8,z-1.4])]
 (R/f'{name}_smoking.json').write_text(json.dumps(smoking,indent=2)+'\n')
 p.write_text(json.dumps(base,indent=2)+'\n');(R/f'{name}_firing.json').write_text(json.dumps(firing,indent=2)+'\n')
print('Three barrel-local firing models: exact base displays, short attached tapered flash, no independent particle motion')
