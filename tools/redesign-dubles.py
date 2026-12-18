"""Original ruble-inspired fictional Dubles engravings. No scans, real seals or real banknote replicas."""
import math,random
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/textures/item'
FONT='/usr/share/fonts/truetype/dejavu/'
def font(n,serif=False):return ImageFont.truetype(FONT+('DejaVuSerif-Bold.ttf' if serif else 'DejaVuSans.ttf'),n)
def mix(a,b,t):return tuple(round(x*(1-t)+y*t)for x,y in zip(a,b))
for value,ink,paper,label,scene in [(100,(113,81,36),(238,223,184),'СТО ДУБЛЕЙ',0),(500,(100,66,109),(233,215,220),'ПЯТЬСОТ ДУБЛЕЙ',1),(1000,(28,100,94),(210,231,210),'ТЫСЯЧА ДУБЛЕЙ',2),(5000,(145,62,39),(240,211,185),'ПЯТЬ ТЫСЯЧ ДУБЛЕЙ',3)]:
 rng=random.Random(value+2701);im=Image.new('RGB',(1024,512));d=ImageDraw.Draw(im)
 for y in range(512):
  for x in range(1024):
   t=.025*math.sin(x/85)+.035*math.cos(y/47)+rng.uniform(-.035,.035)
   d.point((x,y),fill=tuple(max(0,min(255,round(c+t*85)))for c in paper))
 light=mix(paper,ink,.17);medium=mix(paper,ink,.43)
 # Woven fibers and intricate interlocking security waves.
 for _ in range(950):
  x=rng.randrange(16,1008);y=rng.randrange(16,496)
  d.line((x,y,x+rng.randrange(-4,8),y+rng.randrange(2,8)),fill=mix(paper,ink,rng.uniform(.07,.23)),width=1)
 for n in range(95):
  pts=[(x,30+n*4.7+3.6*math.sin(x/22+n*.36)+1.3*math.cos(x/9+n))for x in range(20,1005,2)]
  d.line(pts,fill=light,width=1)
 def rosette(cx,cy,r,depth,lines):
  for k in range(lines):
   pts=[]
   for n in range(721):
    a=n*math.pi/360;rr=r-k*1.1+depth*math.sin(a*13+k*.19)
    pts.append((cx+rr*math.cos(a),cy+rr*.77*math.sin(a)))
   d.line(pts,fill=mix(paper,ink,.25+(k%4)*.04),width=1)
 rosette(140,245,105,8,38);rosette(845,331,106,9,43)
 # Faint architectural watermark, intentionally no real portrait/seal.
 for j in range(5):d.arc((58+j,164+j,223-j,320-j),185,355,fill=mix(paper,ink,.12),width=1)
 d.text((141,232),'СЛ',font=font(53,True),fill=mix(paper,ink,.14),anchor='mm')
 # Fine double border and continuous Cyrillic microprint, unlike the old flat rectangle.
 for n in [14,18,25,30]:d.rounded_rectangle((n,n,1023-n,511-n),radius=3,outline=ink if n in(14,25)else medium,width=1)
 micro='СНЕЖНАЯ ЛИНИЯ • ДУБЛИ • '
 for x in range(40,950,149):
  d.text((x,33),micro,font=font(8),fill=medium)
  d.text((x,471),micro,font=font(8),fill=medium)
 # Segmented metallic security thread, detail visible when held in the hand.
 for y in range(48,462,21):
  d.rectangle((266,y,275,y+15),fill=mix(paper,(98,111,113),.57))
  d.line((269,y+1,269,y+13),fill=(226,225,192),width=1)
  d.text((279,y+3),str(value),font=font(7),fill=medium)
 # Original line-engraved landmarks, not photographs pasted over the note.
 def line(points,w=1,c=None):d.line(points,fill=c or ink,width=w)
 def hatch(box,spacing=5):
  x0,y0,x1,y1=box
  for y in range(y0,y1,spacing):line((x0,y,x1,y),1,medium)
 def window(x,y,w=16,h=25):
  d.rectangle((x,y,x+w,y+h),outline=ink,width=1);line((x+w/2,y,x+w/2,y+h));line((x,y+h/2,x+w,y+h/2))
 if scene in (0,2):
  hatch((335,224,712,349),4);d.rectangle((335,224,712,350),outline=ink,width=2)
  line((322,224,371,195,673,195,725,224,322,224),2)
  for x in range(350,710,31):
   window(x,239,18,29);window(x,285,18,40)
  for x in range(340,714,13):line((x,337,x+8,337))
  d.rectangle((486,173,553,350),fill=paper,outline=ink,width=2);hatch((490,177,549,350),4)
  d.ellipse((496,185,543,232),fill=paper,outline=ink,width=2)
  line((520,191,520,209,533,216),2)
  for a in range(0,360,30):
   t=a*math.pi/180;line((520+18*math.sin(t),209+18*math.cos(t),520+21*math.sin(t),209+21*math.cos(t)))
  if scene==2:
   d.rectangle((498,126,541,173),fill=paper,outline=ink,width=2);line((491,126,520,95,548,126,491,126),2)
   for x in range(503,540,9):window(x,140,5,22)
  for y in range(354,373,4):line((316-(y-354),y,736+(y-354),y),1,medium)
 elif scene==1:
  # Express locomotive, wheel spokes, rods, rails, arched depot background.
  for x in range(334,711,48):
   d.arc((x,195,x+43,284),180,360,fill=medium,width=2);line((x,239,x,283),1,medium)
  d.rectangle((364,276,637,329),fill=paper,outline=ink,width=2);hatch((370,283,635,321),4)
  d.rounded_rectangle((381,241,609,287),radius=13,fill=paper,outline=ink,width=2)
  for x in range(398,595,11):line((x,245,x,282),1,medium)
  d.rectangle((609,224,676,303),fill=paper,outline=ink,width=2);window(619,236,43,30)
  d.rectangle((420,210,443,242),fill=paper,outline=ink,width=2)
  for x in range(389,650,53):
   d.ellipse((x,309,x+38,347),fill=paper,outline=ink,width=2)
   for a in range(0,360,30):
    t=a*math.pi/180;line((x+19,328,x+19+16*math.cos(t),328+16*math.sin(t)))
  line((398,334,634,334),3)
  for y in range(353,375,7):line((321,y,731,y),2,medium)
 else:
  # Cable-stayed bridge over an engraved river, separate composition for 5000.
  for y in range(319,378,3):
   line([(x,y+2*math.sin(x/19+y))for x in range(319,735,2)],1,medium)
  for x in (411,640):
   d.polygon([(x,178),(x+10,178),(x+17,348),(x-8,348)],fill=paper,outline=ink)
   for k in range(-5,6):line((x+5,183,x+k*18,302),1,medium)
  d.rectangle((320,299,734,310),fill=paper,outline=ink,width=2)
  for x in range(323,734,8):line((x,290,x,299),1,ink)
  line((320,290,734,290),1)
 # Foreground topographic curves, rail sleepers, fine leaf scrolls.
 for k in range(11):line([(x,387+k*3+3*math.sin(x/49+k))for x in range(318,735,2)],1,light)
 for x in range(50,242,13):
  d.arc((x,410,x+28,438),180,350,fill=medium,width=1)
 # High-contrast large corner denomination remains recognizable in a 16px inventory icon.
 d.text((47,57),str(value),font=font(47,True),fill=ink)
 d.text((970,119),str(value),font=font(88,True),fill=ink,anchor='rt',stroke_width=1)
 d.text((970,218),'ДУБЛЕЙ',font=font(22,True),fill=ink,anchor='rt')
 d.text((323,60),'БИЛЕТ БАНКА СНЕЖНОЙ ЛИНИИ',font=font(22,True),fill=ink)
 d.text((326,94),'СЕВЕРНАЯ ЖЕЛЕЗНАЯ ДОРОГА • РЕЗЕРВНЫЙ ВЫПУСК',font=font(11),fill=ink)
 d.text((50,360),str(value),font=font(66,True),fill=ink,stroke_width=1)
 d.text((325,426),label,font=font(24,True),fill=ink)
 d.text((53,450),'СЛ '+str(7300000+value*13),font=font(17),fill=(115,45,40))
 d.text((967,69),'СЛ '+str(7300000+value*13),font=font(17),fill=ink,anchor='rt')
 d.text((967,443),'2026',font=font(23,True),fill=ink,anchor='rt')
 d.text((325,456),'ИГРОВАЯ ВАЛЮТА • НЕ ЯВЛЯЕТСЯ ПЛАТЁЖНЫМ СРЕДСТВОМ',font=font(9),fill=ink)
 # Clean paper silhouette in a standard square item texture; 2:1 physical banknote.
 mask=Image.new('L',(1024,512));ImageDraw.Draw(mask).rounded_rectangle((9,9,1014,502),radius=7,fill=255)
 canvas=Image.new('RGBA',(1024,1024));canvas.paste(im,(0,256),mask);canvas.save(ROOT/f'dubles_{value}.png',optimize=True)
 print('Engraved Dubles',value)
