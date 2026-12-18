"""Original painted winter-railway title backdrop, no third-party imagery/fonts."""
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/".cache/pylibs"))
from PIL import Image,ImageDraw,ImageFilter
import random,math
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/textures/gui'
R.mkdir(parents=True,exist_ok=True);w,h=1600,900;r=random.Random(4020)
im=Image.new('RGB',(w,h));d=ImageDraw.Draw(im)
for y in range(h):
 t=y/h;c=tuple(int(a+(b-a)*t)for a,b in zip((11,23,31),(89,120,129)));d.line((0,y,w,y),fill=c)
# Far alpine ridgelines, layered atmospheric haze.
for layer in range(4):
 pts=[(0,h)]
 for x in range(-60,w+61,40):
  yy=330+layer*55+55*math.sin(x*.005+layer)+r.randrange(-30,31)
  pts.append((x,yy))
 pts.extend([(w,h)])
 d.polygon(pts,fill=[(29,49,60),(36,58,68),(44,68,77),(54,80,87)][layer])
# Frosted sparse pine forest.
def pine(x,y,size,c):
 d.rectangle((x-size*.025,y-size*.6,x+size*.025,y),fill=c)
 for j in range(6):
  yy=y-size+j*size*.115;half=size*(.08+j*.027)
  d.polygon([(x,yy),(x-half,yy+size*.26),(x+half,yy+size*.26)],fill=c)
for x in range(-20,w+20,27):pine(x,600+r.randrange(-22,23),r.randrange(65,145),(34,57,64))
d.polygon([(0,650),(500,600),(1100,590),(1600,630),(1600,900),(0,900)],fill=(94,117,121))
for i in range(35):
 x=r.randrange(w);y=r.randrange(650,900);d.arc((x-160,y-13,x+210,y+22),185,350,fill=(116,137,137),width=2)
# Perspective track curving into a distant snowstorm.
for offset in [-22,22]:
 d.line([(830+offset,601),(690+offset*4,730),(500+offset*9,900)],fill=(29,41,44),width=7)
 d.line([(830+offset,599),(690+offset*4,728),(500+offset*9,898)],fill=(150,163,157),width=2)
for i in range(21):
 t=(i/20)**1.8;y=606+t*294;x=830-330*t
 d.line((x-30-170*t,y,x+30+170*t,y+2),fill=(45,57,58),width=max(1,int(2+9*t)))
# Railway power poles and two fine wires into distance.
for i in range(7):
 t=i/6;x=1300-420*t;y=759-155*t;s=1-t*.83
 d.rectangle((x-6*s,y-290*s,x+6*s,y),fill=(31,48,53))
 d.line((x-60*s,y-245*s,x+62*s,y-245*s),fill=(28,44,49),width=max(1,int(7*s)))
 for dx in [-45,45]:
  d.rectangle((x+dx*s-5*s,y-259*s,x+dx*s+5*s,y-241*s),fill=(124,149,146))
for dx in [-45,45]:d.arc((905+dx,340,1610+dx,610),184,265,fill=(31,48,54),width=2)
# Green sleeper car: hand-painted stepped metalwork, snow-covered roof, warm windows.
x0,y0,x1,y1=65,492,685,733
# Wheel undercarriage.
d.rectangle((96,696,658,737),fill=(17,28,31))
for x in [170,215,537,582]:
 d.ellipse((x-28,713,x+28,769),fill=(17,25,29),outline=(86,103,104),width=4)
 d.ellipse((x-10,731,x+10,751),fill=(55,66,64))
d.rectangle((x0,y0,x1,y1),fill=(22,51,46),outline=(14,31,31),width=4)
for y in range(y0+3,y1-3):
 shade=int(5*math.sin(y*.1));d.line((x0+3,y,x1-3,y),fill=(24+shade,53+shade,47+shade))
for x in range(x0+10,x1,17):d.line((x,y0+5,x,y1-5),fill=(25,58,51))
d.rectangle((x0,548,x1,556),fill=(162,147,102));d.rectangle((x0,684,x1,693),fill=(148,132,84))
for x in range(105,645,90):
 d.rectangle((x-4,560,x+56,650),fill=(151,135,86));d.rectangle((x,564,x+52,646),fill=(33,46,48))
 d.rectangle((x+4,568,x+48,641),fill=(203,152,75));d.rectangle((x+8,571,x+44,637),fill=(231,184,106))
 d.rectangle((x+4,568,x+11,641),fill=(92,44,37));d.rectangle((x+40,568,x+48,641),fill=(92,44,37))
 d.line((x+26,568,x+26,641),fill=(90,85,62),width=3)
for x in [75,276,471,670]:
 d.rectangle((x,510,x+9,702),fill=(152,130,80))
 for yy in range(522,695,25):d.ellipse((x+2,yy,x+5,yy+3),fill=(208,185,124))
d.rounded_rectangle((58,477,693,511),radius=13,fill=(181,199,197),outline=(72,96,101),width=3)
d.rectangle((60,500,692,520),fill=(75,97,101))
for x in range(65,690,9):
 length=r.randrange(5,26);d.polygon([(x,511),(x+4,511),(x+1,511+length)],fill=(148,177,183))
for x in [160,410,600]:
 d.rectangle((x,468,x+27,479),fill=(40,63,68));d.ellipse((x-4,462,x+31,471),fill=(169,189,190))
# Distant signal: warm ruby lamp and iron ladder.
d.rectangle((1025,575,1031,693),fill=(32,45,49));d.rounded_rectangle((1016,550,1041,591),radius=8,fill=(20,30,35))
d.ellipse((1023,557,1035,569),fill=(214,90,57));d.ellipse((1025,559,1033,567),fill=(255,164,83))
# Distant station hut: timber boards, warm door, glazed transom, gutter and snow.
d.polygon([(1352,598),(1430,566),(1533,596)],fill=(45,62,67))
d.rectangle((1367,596,1518,695),fill=(40,59,60))
for xx in range(1370,1516,8):d.line((xx,598,xx,692),fill=(52,72,71))
d.polygon([(1347,595),(1429,559),(1539,593),(1535,600),(1430,571),(1353,602)],fill=(170,191,188))
d.rectangle((1422,628,1456,696),fill=(25,38,42));d.rectangle((1426,632,1452,663),fill=(190,146,79))
d.rectangle((1429,635,1449,660),fill=(220,178,103));d.line((1439,635,1439,660),fill=(73,77,61),width=2)
d.rectangle((1390,615,1412,645),fill=(135,151,139));d.rectangle((1393,618,1409,641),fill=(208,167,99))
d.rectangle((1472,615,1494,645),fill=(135,151,139));d.rectangle((1475,618,1491,641),fill=(208,167,99))
d.rectangle((1414,604,1466,619),fill=(18,35,41),outline=(142,132,97));d.text((1422,606),'SR 47',fill=(213,196,153))
for xx in range(1357,1535,11):
 yy=599 if xx<1400 or xx>1470 else 578
 d.polygon([(xx,yy),(xx+3,yy),(xx+1,yy+r.randrange(4,12))],fill=(151,181,185))
d.rectangle((1478,562,1490,582),fill=(37,51,54));d.rectangle((1475,559,1494,564),fill=(143,163,163))
# Fine carriage panel hardware and separate snow-capped entrance step.
for xx in range(85,679,27):
 for yy in [530,675,707]:
  d.ellipse((xx,yy,xx+2,yy+2),fill=(95,113,96))
for xx in [118,298,478]:
 d.rectangle((xx,656,xx+43,669),fill=(16,35,36),outline=(89,104,82))
 for yy in [660,664]:d.line((xx+5,yy,xx+38,yy),fill=(58,78,69))
d.rectangle((637,696,683,705),fill=(37,49,47));d.rectangle((637,695,683,698),fill=(153,176,177))
# Foreground semaphore base with iron bolts, ladder and enamel identification plate.
d.rectangle((1017,688,1040,698),fill=(46,59,59));d.line((1037,590,1037,690),fill=(90,108,107),width=2)
for yy in range(603,686,12):d.line((1029,yy,1037,yy),fill=(88,107,106),width=2)
d.rectangle((1020,617,1036,635),fill=(164,163,137));d.text((1024,620),'4',fill=(28,44,48))
# Soft localized light halos, kept behind snow and UI (never animate a full-screen flash).
glow=Image.new('RGBA',(w,h));gd=ImageDraw.Draw(glow)
for xx in range(105,645,90):gd.ellipse((xx-19,552,xx+72,671),fill=(231,159,65,32))
gd.ellipse((999,539,1059,594),fill=(255,114,52,38))
glow=glow.filter(ImageFilter.GaussianBlur(16));im=Image.alpha_composite(im.convert('RGBA'),glow).convert('RGB');d=ImageDraw.Draw(im)
# Snow particles painted in background; UI adds a second slow layer.
for i in range(1100):
 x=r.randrange(w);y=r.randrange(h);v=r.randrange(1,3);c=r.choice([(117,144,152),(142,165,169),(94,122,132)])
 d.ellipse((x,y,x+v,y+v),fill=c)
# Cinematic vignette leaves the central panel readable without washing out art.
p=im.load()
for y in range(h):
 for x in range(w):
  edge=min(1,((x-w*.5)/(w*.73))**2+((y-h*.48)/(h*.85))**2)
  shade=1-.52*edge
  p[x,y]=tuple(int(c*shade)for c in p[x,y])
im.save(R/'main_menu_winter.png',optimize=True)
print('Original 1600x900 layered winter railway title art generated')
