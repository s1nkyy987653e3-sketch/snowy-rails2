"""Original analytic/noise gun audio and painted radial sprites, no external samples."""
import sys,json,math,random
from pathlib import Path
sys.path.insert(0,str(Path('.cache/pylibs')))
import numpy as np
import soundfile as sf
from PIL import Image
r=Path('src/main/resources/assets/snowyrails');rng=np.random.default_rng(291)
(r/'sounds').mkdir(exist_ok=True)
for name,duration in [('weapon_shot',.32),('weapon_dry',.07)]:
 t=np.arange(int(44100*duration))/44100;n=rng.normal(0,1,len(t));lp=np.convolve(n,np.ones(5)/5,mode='same')
 if name=='weapon_shot':
  y=.6*(n-lp)*np.exp(-t*90)+.6*lp*np.exp(-t*24)+.22*np.sin(2*np.pi*(105*t-90*t*t))*np.exp(-t*32)
 else:y=.4*n*np.exp(-t*150)+.2*np.sin(2*np.pi*1600*t)*np.exp(-t*110)
 y=np.tanh(y*1.8)*.8;sf.write(r/f'sounds/{name}.ogg',y,44100,format='OGG',subtype='VORBIS')
p=r/'sounds.json';data=json.loads(p.read_text())
for name in ['weapon_shot','weapon_dry']:data[name]={'subtitle':'subtitles.snowyrails.'+name,'sounds':[{'name':'snowyrails:'+name,'attenuation_distance':48 if name=='weapon_shot'else 12}]}
p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
(r/'particles').mkdir(exist_ok=True);(r/'textures/particle').mkdir(exist_ok=True)
for name,c in [('weapon_flash',(255,217,139)),('weapon_powder',(153,146,132)),('weapon_dust',(121,108,88))]:
 im=Image.new('RGBA',(32,32));pix=im.load();random.seed(name)
 for y in range(32):
  for x in range(32):
   dx=(x-15.5)/16;dy=(y-15.5)/16;rad=math.sqrt(dx*dx+dy*dy)
   a=max(0,1-rad)**2
   if name=='weapon_flash':a*=.7+.3*math.cos(math.atan2(dy,dx)*5)
   else:a*=random.uniform(.65,1)
   pix[x,y]=c+(int(min(255,a*(255 if name=='weapon_flash'else 155))),)
 im.save(r/f'textures/particle/{name}.png');(r/f'particles/{name}.json').write_text(json.dumps({'textures':['snowyrails:'+name]})+'\n')
for lang in ['ru_ru','en_us']:
 p=r/f'lang/{lang}.json';v=json.loads(p.read_text());v['subtitles.snowyrails.weapon_shot']='Выстрел'if lang=='ru_ru'else'Gunshot';v['subtitles.snowyrails.weapon_dry']='Щелчок затвора'if lang=='ru_ru'else'Dry fire';v['tooltip.snowyrails.gun.full_auto']='Удерживай ЛКМ: автоматический огонь · ПКМ: прицел'if lang=='ru_ru'else'Hold attack: automatic fire · Hold use: aim';p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
print('Original OGG gunshot/dry click and flash/powder/dust sprites generated')
