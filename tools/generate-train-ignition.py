"""Ignition key block assets; original brass panel and physically turned key bow."""
from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]/'src/main/resources'
A=R/'assets/snowyrails'
def write(path,obj):
 p=A/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
def box(a,b,texture,rotation=None):
 e={'from':a,'to':b,'faces':{face:{'texture':'#'+texture} for face in ['north','south','east','west','up','down']}}
 if rotation:e['rotation']={'origin':[8,7.5,7],'axis':'z','angle':45}
 return e
for on in (False,True):
 elements=[box([3,3,13],[13,12,16],'metal'),box([4,4,12.7],[12,11,13],'dark'),
  box([6.4,5.9,11.5],[9.6,9.1,13],'brass'),box([7.5,7,7],[8.5,8,12],'metal'),
  box([4.1,9.7,12.4],[5.4,10.7,12.8],'indicator')]
 for x in [3.4,12]:
  for y in [3.4,11]:elements.append(box([x,y,12.7],[x+.6,y+.6,13.1],'brass'))
 for a,b in [([5.5,5.5,6],[6.3,9.5,7.2]),([9.7,5.5,6],[10.5,9.5,7.2]),([6.3,5.5,6],[9.7,6.3,7.2]),([6.3,8.7,6],[9.7,9.5,7.2])]:elements.append(box(a,b,'brass',on))
 write(Path('models/block')/('train_ignition_'+('on' if on else 'off')+'.json'),{'textures':{'metal':'minecraft:block/iron_block','brass':'minecraft:block/gold_block','dark':'minecraft:block/black_concrete','indicator':'minecraft:block/lime_concrete' if on else 'minecraft:block/red_concrete','particle':'minecraft:block/iron_block'},'elements':elements})
write(Path('blockstates/train_ignition.json'),{'variants':{f'facing={f},lit={str(on).lower()}':{'model':'snowyrails:block/train_ignition_'+('on' if on else 'off'),'y':angle} for f,angle in [('north',0),('east',90),('south',180),('west',270)] for on in [False,True]}})
write(Path('models/item/train_ignition.json'),{'parent':'snowyrails:block/train_ignition_off','display':{'gui':{'rotation':[15,-30,0],'translation':[0,0,0],'scale':[1,1,1]}}})
p=R/'data/snowyrails/loot_tables/blocks/train_ignition.json';p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:train_ignition'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},indent=2)+'\n')
for lang in ['ru_ru','en_us']:
 p=A/'lang'/f'{lang}.json';o=json.loads(p.read_text());ru=lang=='ru_ru'
 o.update({'block.snowyrails.train_ignition':'Ключ зажигания поезда' if ru else 'Train ignition key','message.snowyrails.train.engine_on':'Двигатель запущен. Питание включено.' if ru else 'Engine started. Power on.','message.snowyrails.train.engine_off':'Двигатель выключен. Поезд остынет через 60 секунд.' if ru else 'Engine off. Train cools in 60 seconds.','message.snowyrails.train.ignition_no_fuel':'Нет топлива — двигатель не запускается.' if ru else 'No fuel — cannot start engine.','status.snowyrails.cozy_reason.train_cooling':'тепло поезда уходит (до 60 с)' if ru else 'train cooling (up to 60 s)'})
 p.write_text(json.dumps(o,ensure_ascii=False,indent=2)+'\n')
print('Ignition key block: 8state variants, turned key bow, independent on/off indicator, item/loot/localisation')
