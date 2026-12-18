from pathlib import Path
import json,copy
R=Path('src/main/resources/assets/snowyrails')
def save(p,d):p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n')
for color in ['red','green','gold']:
 source='mansion_gift'if color=='red'else'holiday_gift_'+color
 original=json.loads((R/f'models/block/{source}.json').read_text())
 for size,width,height in [('small',.55,7),('medium',.80,10)]:
  n=f'holiday_gift_{color}_{size}';m=copy.deepcopy(original);top=max(e['to'][1]for e in m['elements'])
  for e in m['elements']:
   for key in ['from','to']:
    x,y,z=e[key];e[key]=[round(8+(x-8)*width,4),round(y*height/top,4),round(8+(z-8)*width,4)]
  save(R/f'models/block/{n}.json',m);save(R/f'models/item/{n}.json',{'parent':'snowyrails:block/'+n})
  save(R/f'blockstates/{n}.json',{'variants':{'facing='+d:{'model':'snowyrails:block/'+n,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
  save(Path('src/main/resources/data/snowyrails/loot_tables/blocks')/f'{n}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
  for lang in ['ru_ru','en_us']:
   p=R/f'lang/{lang}.json';d=json.loads(p.read_text());d['block.snowyrails.'+n]=({'small':'Маленький','medium':'Средний'}[size]+' подарок — '+{'red':'красный','green':'зелёный','gold':'золотой'}[color])if lang=='ru_ru'else size.title()+' '+color+' gift';save(p,d)
print('Six small/medium gift variants generated; existing full-size gifts preserved')
