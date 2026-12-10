"""Reproducible depot furniture and Russian station graphics. Requires Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import json, random
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
FONT='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def tex(name, color, label=None):
    rng=random.Random(name)
    im=Image.new('RGB',(128,128),color); d=ImageDraw.Draw(im)
    if label:
        d.rectangle((2,2,125,125),outline=(209,182,108),width=3)
        lines=label.split('|')
        for n,line in enumerate(lines):
            size=15 if len(line)<14 else 10
            f=ImageFont.truetype(FONT,size)
            d.text((64,12+n*int(105/len(lines))),line,font=f,fill=(248,227,164),anchor='mt')
    else:
        for _ in range(600):
            x,y=rng.randrange(128),rng.randrange(128); v=rng.randrange(-12,13)
            d.point((x,y),fill=tuple(max(0,min(255,c+v)) for c in color))
    if name=='depot_clock':
        d.ellipse((6,6,122,122),fill=(244,232,192),outline=(46,42,34),width=6)
        import math
        for h in range(12):
            a=h*math.pi/6
            d.line((64+45*math.sin(a),64-45*math.cos(a),64+51*math.sin(a),64-51*math.cos(a)),fill=(40,36,30),width=3)
        d.line((64,64,38,48),fill=(29,27,23),width=5);d.line((64,64,92,27),fill=(29,27,23),width=3)
    if name=='depot_floor':
        d.rectangle((0,0,127,127),outline=(91,83,69),width=3)
        d.line((0,64,127,64),fill=(116,106,89),width=2)
    im.save(ROOT/'textures/block'/f'{name}.png')
def box(a,b,texture='main'):
    return {'from':a,'to':b,'faces':{k:{'texture':'#'+texture,'uv':[0,0,16,16]} for k in ['north','south','east','west','up','down']}}
def model(name,elements):
    p=ROOT/'models/block'/f'{name}.json';p.write_text(json.dumps({'parent':'minecraft:block/block','textures':{'main':f'snowyrails:block/{name}','particle':f'snowyrails:block/{name}'},'elements':elements},indent=2)+'\n')
    (ROOT/'blockstates'/f'{name}.json').write_text(json.dumps({'variants':{f'facing={f}':{'model':f'snowyrails:block/{name}','y':y} for f,y in [('north',0),('east',90),('south',180),('west',270)]}},indent=2)+'\n')
    (ROOT/'models/item'/f'{name}.json').write_text(json.dumps({'parent':f'snowyrails:block/{name}'})+'\n')
labels={'depot_sign':'СЕВЕРНАЯ|ПУТИ 1 · 2 · 3|ВЫХОД →|С НОВЫМ ГОДОМ!', 'depot_timetable':'РАСПИСАНИЕ|047 СЕВЕРНЫЙ  23:40|612 ПРИГОРОД  23:52|108 ПОЛЯРНЫЙ  00:15|СЧАСТЛИВОГО ПУТИ!', 'depot_kiosk_food':'БУФЕТ|ГОРЯЧИЙ ЧАЙ|ПИРОЖКИ · КОФЕ','depot_kiosk_news':'СОЮЗПЕЧАТЬ|ГАЗЕТЫ · ЖУРНАЛЫ|ОТКРЫТКИ'}
colors={'depot_column':(64,82,74),'depot_truss':(63,73,67),'depot_clock':(79,66,44),'depot_timetable':(28,48,45),'depot_sign':(27,64,52),'depot_kiosk_food':(97,44,32),'depot_kiosk_news':(29,67,76),'depot_garland':(255,203,82),'depot_ornament_red':(200,35,37),'depot_ornament_gold':(237,180,46),'depot_tree_star':(255,221,92),'depot_wall':(171,138,97),'depot_floor':(166,153,126),'depot_bench':(115,65,32)}
for name,color in colors.items():
    tex(name,color,labels.get(name))
    e=[box([0,0,0],[16,16,16])]
    if name=='depot_column':
        e=[box([5,0,5],[11,16,11]),box([2,0,2],[14,2,14]),box([2,14,2],[14,16,14])]
        for x in [3,11]:
            for z in [3,11]: e+=[box([x,2,z],[x+2,4,z+2]),box([x,12,z],[x+2,14,z+2])]
    elif name=='depot_truss':
        e=[box([0,1,5],[16,3,11]),box([0,13,5],[16,15,11])]
        for x in range(0,16,4):e+=[box([x,3,7],[x+2,13,9])]
    elif name=='depot_bench':
        e=[box([0,7,3],[16,9,13]),box([1,0,5],[3,7,11]),box([13,0,5],[15,7,11])]
        for y in [10,13]:e+=[box([0,y,12],[16,y+2,14])]
        e+=[box([0,9,3],[2,12,12]),box([14,9,3],[16,12,12])]
    elif name=='depot_clock':
        e=[box([7,6,8],[9,10,16]),box([7,6,4],[9,15,8]),box([1,1,2],[15,15,5])]
    elif name in labels:e=[box([0,0,13],[16,16,16])]
    elif name=='depot_garland':
        e=[box([0,13,7],[16,14,8])]
        for x in [1,5,9,13]: e+=[box([x,9-(x%3),6],[x+2,13,9])]
    elif 'ornament' in name:e=[box([5,12,7],[11,16,9]),box([3,3,3],[13,13,13])]
    elif name=='depot_tree_star':
        e=[box([6,0,6],[10,16,10]),box([0,6,6],[16,10,10]),box([3,3,6],[13,13,10])]
    model(name,e)
# Separate casing texture: the dial belongs only on the two faces, never the bracket.
tex('depot_clock_case',(65,65,58))
p=ROOT/'models/block/depot_clock.json'
clock=json.loads(p.read_text());clock['textures']['case']='snowyrails:block/depot_clock_case'
for element in clock['elements']:
    for face in element['faces'].values():face['texture']='#case'
clock['elements'][-1]['faces']['north']['texture']='#main'
clock['elements'][-1]['faces']['south']['texture']='#main'
p.write_text(json.dumps(clock,indent=2)+'\n')
# Wall clock: previously the outer housing omitted all four thin edge faces.
p=ROOT/'models/block/train_clock.json';clock=json.loads(p.read_text())
for element in clock['elements']:
    for side in ['north','south','east','west','up','down']:
        element['faces'].setdefault(side,{'texture':'#brass','uv':[0,0,16,16]})
p.write_text(json.dumps(clock,indent=2)+'\n')

print('Depot assets:',len(colors),'modelled blocks')

# Civilian/staff clothing; preserve each original face, hair and skin tone.
for variant,coat in enumerate([(33,59,89),(61,91,65),(135,61,47)]):
    skin=Image.open(ROOT/'textures/entity'/f'survivor_{variant}.png').convert('RGBA')
    d=ImageDraw.Draw(skin)
    for rect in [(16,20,39,31),(40,20,55,31),(32,52,47,63)]:d.rectangle(rect,fill=coat+(255,))
    # Shirt collar, brass buttons and a winter scarf on the front torso.
    d.rectangle((21,20,26,21),fill=(218,202,158,255))
    d.rectangle((20,22,27,23),fill=(156,112,49,255))
    for y in [25,28,30]:d.point((24,y),fill=(225,187,91,255))
    if variant==0:
        d.rectangle((20,24,21,24),fill=(223,184,78,255))
        d.rectangle((44,20,47,20),fill=(223,184,78,255))
    skin.save(ROOT/'textures/entity'/f'depot_resident_{variant}.png')
