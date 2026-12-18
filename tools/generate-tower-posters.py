"""Original constructivist-style space exhibition prints; run with Pillow installed."""
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails/textures/block'
FONT='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def label(d,y,text,size=16):
    f=ImageFont.truetype(FONT,size)
    w=d.textbbox((0,0),text,font=f)[2]
    d.text(((256-w)/2,y),text,font=f,fill='#8d302a')
for name in ['gagarin','sputnik','moon','cosmos']:
    im=Image.new('RGB',(256,256),'#e8d9b4');d=ImageDraw.Draw(im)
    d.rectangle((5,5,250,250),outline='#99352f',width=5)
    d.rectangle((16,49,239,202),fill='#1c3444')
    d.polygon([(25,196),(115,65),(211,53),(78,196)],fill='#ba4232')
    for x,y in [(31,71),(208,85),(185,157),(54,130),(222,182),(142,75)]:
        d.line((x-3,y,x+3,y),fill='#f6e7be');d.line((x,y-3,x,y+3),fill='#f6e7be')
    if name=='gagarin':
        d.ellipse((83,75,176,172),fill='#eee1bb');d.ellipse((97,104,162,166),fill='#c58760')
        d.rectangle((97,103,162,122),fill='#354955')
        d.polygon([(76,193),(91,164),(167,164),(185,193)],fill='#eee1bb')
        d.text((109,82),'СССР',font=ImageFont.truetype(FONT,13),fill='#a3332c')
        top='12 АПРЕЛЯ 1961';bottom='ПОЕХАЛИ!'
    elif name=='sputnik':
        d.line((60,180,180,75),fill='#eee1bb',width=3);d.line((85,190,165,68),fill='#eee1bb',width=2)
        d.ellipse((101,100,159,158),fill='#aebdc1',outline='#f4e6c8',width=3)
        top='4 ОКТЯБРЯ 1957';bottom='ПЕРВЫЙ СПУТНИК'
    elif name=='moon':
        d.ellipse((163,70,223,130),fill='#e4d4a6')
        d.polygon([(75,172),(91,97),(106,80),(117,99),(110,178)],fill='#f1e2bb')
        d.polygon([(75,166),(63,186),(85,178)],fill='#d24b34')
        d.polygon([(105,171),(113,188),(112,155)],fill='#d24b34')
        d.polygon([(84,178),(89,197),(103,180)],fill='#efb143')
        top='К ДАЛЁКИМ МИРАМ';bottom='НАУКА И МЕЧТА'
    else:
        d.ellipse((72,84,186,194),fill='#508b91',outline='#e7d6ab',width=3)
        d.arc((51,110,210,174),0,340,fill='#eee1bb',width=3)
        d.line((83,178,154,83),fill='#eee1bb',width=4)
        top='КОСМОС — ДЛЯ ВСЕХ';bottom='МИР • ТРУД • ПРОГРЕСС'
    label(d,23,top);label(d,216,bottom);im.save(ROOT/('tower_poster_'+name+'.png'))
