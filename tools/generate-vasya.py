"""Original textile/alien material atlas for the bespoke Vasya geometry. No borrowed photo pixels."""
from pathlib import Path
import random, sys, math
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'.cache/pylibs'))
from PIL import Image, ImageDraw, ImageFont
R=Path(__file__).resolve().parents[1]
S=8
colors=[(164,177,131),(7,11,14),(244,249,230),(24,27,32),(32,35,40),(16,19,23),(59,62,63),(125,129,132),(72,76,78),(19,21,23),(91,105,72),(99,119,128),(36,39,44),(22,25,29),(168,35,44),(40,43,48)]
im=Image.new('RGB',(2048,2048));pix=im.load();rng=random.Random(713603)
for i,color in enumerate(colors):
 ox=(i%4)*512;oy=(i//4)*512
 for y in range(512):
  for x in range(512):
   noise=rng.randrange(-4,5) if i not in (1,2,14) else rng.randrange(-1,2)
   weave=(1 if x%5==0 else 0)-(1 if y%7==0 else 0)
   # Low-frequency mottling and directional ripstop weave, not only white noise.
   cloth= i in (3,4,5,6,8,9,12,13,15)
   fold=round(2.5*math.sin(x*.11)+1.5*math.sin(y*.047+x*.025)) if cloth else 0
   grid=2 if cloth and (x%32<2 or y%32<2) else 0
   skin=round(3*math.sin(x*.073)*math.cos(y*.091)) if i in (0,10) else 0
   eye=round(8*math.exp(-((x%64-16)**2/110+(y%64-18)**2/260))) if i==1 else 0
   pix[ox+x,oy+y]=tuple(max(0,min(255,c+noise+weave+fold+grid+skin+eye)) for c in color)
d=ImageDraw.Draw(im)
font='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
def front(mat,depth,w,h):
 u=(mat%4)*64+depth;v=(mat//4)*64+depth
 return int(u*S),int(v*S),int((u+w)*S),int((v+h)*S)
# The actual front face UV of each label cube, not an unrelated painted atlas region.
x0,y0,x1,y1=front(13,.15,7,1.7)
d.rectangle((x0,y0,x1,y1),fill=(20,22,25),outline=(137,132,111),width=1)
f=ImageFont.truetype(font,8)
d.text((x0+3,y0+1),'POLAR',font=f,fill=(213,209,184))
d.text((x0+3,y0+8),'EXPEDITION',font=ImageFont.truetype(font,5),fill=(167,164,148))
for x in range(x0+2,x1-1,4):
 d.line((x,y0+1,x+1,y0+1),fill=(185,178,153))
 d.line((x,y1-1,x+1,y1-1),fill=(185,178,153))
x0,y0,x1,y1=front(14,.4,3.1,2.2)
d.rectangle((x0,y0,x1,y1),fill=(153,37,45));fw=x1-x0;fh=y1-y0
cx=x0+fw*.36;cy=y0+fh*.48
d.rectangle((cx-3,y0,cx+3,y1),fill=(216,216,197));d.rectangle((x0,cy-3,x1,cy+3),fill=(216,216,197))
d.rectangle((cx-1,y0,cx+1,y1),fill=(34,48,75));d.rectangle((x0,cy-1,x1,cy+1),fill=(34,48,75))
x0,y0,x1,y1=front(15,.25,2.9,2.7)
d.ellipse((x0,y0,x1,y1),fill=(19,22,27),outline=(129,127,113),width=2)
d.line((x0+4,y1-6,x0+9,y0+6,x0+13,y1-6,x0+18,y0+7),fill=(173,179,171),width=2)
# Broken, individually visible embroidered stitches around the sleeve badge.
for k in range(16):
 a=k*2*math.pi/16;cx=(x0+x1)/2;cy=(y0+y1)/2
 px=cx+math.cos(a)*(x1-x0-2)/2;py=cy+math.sin(a)*(y1-y0-2)/2
 d.point((round(px),round(py)),fill=(189,185,160))
p=R/'src/main/resources/assets/snowyrails/textures/entity/vasya.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p,optimize=True)
print('Vasya: original 2048px woven textile/skin/gloss atlas; chest expedition label, Norway flag, sleeve badge')
