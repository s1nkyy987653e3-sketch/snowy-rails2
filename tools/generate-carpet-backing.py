"""Full floor cubes reuse the selected thin festive carpet texture byte-for-byte."""
import json
from pathlib import Path
r=Path(__file__).resolve().parents[1]/'src/main/resources'
a=r/'assets/snowyrails'
for color in ['red','green']:
 name='holiday_rug_'+color+'_block'
 def save(rel,data):
  p=r/rel;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
 base='assets/snowyrails/'
 save(base+'blockstates/'+name+'.json',{'variants':{'facing='+f:{'model':'snowyrails:block/'+name,'y':n*90}for n,f in enumerate(['north','east','south','west'])}})
 save(base+'models/block/'+name+'.json',{'parent':'minecraft:block/cube_all','textures':{'all':'snowyrails:block/holiday_rug_'+color}})
 save(base+'models/item/'+name+'.json',{'parent':'snowyrails:block/'+name})
 save('data/snowyrails/loot_tables/blocks/'+name+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 for lang in ['ru_ru','en_us']:
  p=a/f'lang/{lang}.json';d=json.loads(p.read_text());d['block.snowyrails.'+name]=('Красный' if color=='red' else 'Зелёный')+' новогодний ковёр — полный блок' if lang=='ru_ru' else color.title()+' festive carpet floor block'
  p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n')
