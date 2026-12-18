"""Original architectural materials and trim for the user-supplied contemporary house photo."""
from pathlib import Path
from PIL import Image,ImageDraw
import random,json
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/snowyrails'
def save(folder,n,obj):
 p=R/folder/(n+'.json');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
materials={'stucco':(231,230,224),'slate':(45,48,49),'roof_tile':(51,53,55),'paving':(144,145,143),'frame':(30,32,33),'garage_panel':(143,146,148)}
for name,color in materials.items():
 im=Image.new('RGB',(128,128),color);d=ImageDraw.Draw(im);rng=random.Random(name)
 for i in range(7000):
  x=rng.randrange(128);y=rng.randrange(128);v=rng.randrange(-7,8);d.point((x,y),fill=tuple(max(0,min(255,c+v))for c in color))
 if name in ['slate','roof_tile']:
  rows=16 if name=='roof_tile' else 24
  for y in range(0,128,rows):
   d.line((0,y,127,y),fill=(19,21,23),width=2);d.line((0,y+2,127,y+2),fill=(68,70,70))
   for x in range(-32+(y//rows%2)*16,128,32):d.line((x,y,x,y+rows-1),fill=(24,26,27),width=2)
 if name=='garage_panel':
  for y in range(0,128,32):d.line((0,y,127,y),fill='#555b5e',width=2);d.line((0,y+2,127,y+2),fill='#a8abad')
 if name=='paving':
  d.line((0,0,127,0),fill='#686b6a',width=2);d.line((0,0,0,127),fill='#686b6a',width=2)
 im.save(R/f'textures/block/reference_{name}.png')
 save('models/block','reference_'+name,{'parent':'minecraft:block/cube_all','textures':{'all':'snowyrails:block/reference_'+name}})
 save('blockstates','reference_'+name,{'variants':{'':{'model':'snowyrails:block/reference_'+name}}})
 save('models/item','reference_'+name,{'parent':'snowyrails:block/reference_'+name})
im=Image.new('RGBA',(64,64),(194,218,222,8));d=ImageDraw.Draw(im);d.rectangle((0,0,63,63),outline=(28,32,33,160));im.save(R/'textures/block/reference_glass.png')
save('models/block','reference_glass',{'parent':'minecraft:block/cube_all','render_type':'minecraft:translucent','textures':{'all':'snowyrails:block/reference_glass'}})
save('blockstates','reference_glass',{'variants':{'':{'model':'snowyrails:block/reference_glass'}}});save('models/item','reference_glass',{'parent':'snowyrails:block/reference_glass'})
for name,texture in [('roof_stairs','roof_tile'),('white_stairs','stucco')]:
 for suffix,parent in [('', 'stairs'),('_inner','inner_stairs'),('_outer','outer_stairs')]:
  save('models/block','reference_'+name+suffix,{'parent':'minecraft:block/'+parent,'textures':{s:'snowyrails:block/reference_'+texture for s in ['bottom','top','side']}})
 variants={}
 for facing,angle in [('east',0),('south',90),('west',180),('north',270)]:
  for half in ['bottom','top']:
   for shape in ['straight','inner_left','inner_right','outer_left','outer_right']:
    suffix='' if shape=='straight' else '_'+shape.split('_')[0]
    rotation=(angle+(-90 if shape.endswith('left') else 0)+(90 if half=='top' and shape!='straight' else 0))%360
    value={'model':'snowyrails:block/reference_'+name+suffix,'uvlock':True}
    if rotation:value['y']=rotation
    if half=='top':value['x']=180
    variants[f'facing={facing},half={half},shape={shape}']=value
 save('blockstates','reference_'+name,{'variants':variants});save('models/item','reference_'+name,{'parent':'snowyrails:block/reference_'+name})
def box(a,b,t='metal',rotation=None):
 e={'from':a,'to':b,'faces':{d:{'texture':'#'+t,'uv':[0,0,16,16]}for d in ['north','south','east','west','up','down']}}
 if rotation:e['rotation']=rotation
 return e
textures={'particle':'snowyrails:block/reference_frame','metal':'snowyrails:block/reference_frame','glass':'snowyrails:block/reference_glass','white':'snowyrails:block/reference_stucco'}
rotation={'origin':[8,8,8],'axis':'x','angle':-45}
models={
 'gutter':[box([0,0,0],[16,2,3]),box([0,2,0],[16,4,1]),box([0,2,2],[16,4,3])],
 'downpipe':[box([13,0,13],[15,16,15]),box([12.7,3,12.7],[15.3,4,15.3]),box([12.7,12,12.7],[15.3,13,15.3])],
 'rooflight':[box([.5,7,.5],[15.5,7.2,15.5],'glass',rotation),box([0,7,0],[1,8,16],'metal',rotation),box([15,7,0],[16,8,16],'metal',rotation),box([1,7,0],[15,8,1],'metal',rotation),box([1,7,15],[15,8,16],'metal',rotation),box([7.7,7.3,1],[8.3,7.6,15],'metal',rotation)],
 'flue':[box([6,0,6],[10,16,10]),box([5.8,0,5.8],[10.2,1,10.2])],
 'flue_cap':[box([6,0,6],[10,3,10]),box([4,4,4],[12,5,12]),box([5,2,5],[6,4,6]),box([10,2,10],[11,4,11])],
 'wall_light':[box([5,4,14],[11,13,16]),box([5.5,4.5,13.8],[10.5,12.5,14],'white')]
}
for name,e in models.items():
 save('models/block','reference_'+name,{'parent':'minecraft:block/block','render_type':'minecraft:translucent' if name=='rooflight' else 'minecraft:cutout','textures':textures,'elements':e})
 save('blockstates','reference_'+name,{'variants':{'facing='+d:{'model':'snowyrails:block/reference_'+name,'y':i*90}for i,d in enumerate(['north','east','south','west'])}})
 save('models/item','reference_'+name,{'parent':'snowyrails:block/reference_'+name})
names={'stucco':'белая фасадная штукатурка','slate':'графитовая плиточная облицовка','roof_tile':'тёмная кровельная плитка','paving':'крупноформатная тротуарная плитка','frame':'антрацитовая рама','garage_panel':'секционная гаражная панель','glass':'панорамное стекло','roof_stairs':'кровельная лестница','white_stairs':'белая лобовая доска ската','gutter':'водосточный жёлоб','downpipe':'водосточная труба','rooflight':'мансардное окно','flue':'дымовая труба','flue_cap':'колпак трубы','wall_light':'фасадный светильник'}
for n in names:
 p=R.parents[1]/f'data/snowyrails/loot_tables/blocks/reference_{n}.json';p.write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'snowyrails:reference_'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},indent=2)+'\n')
for lang in ['ru_ru','en_us']:
 p=R/f'lang/{lang}.json';data=json.loads(p.read_text())
 for n in names:data['block.snowyrails.reference_'+n]=('Дом: '+names[n])if lang=='ru_ru' else 'Reference house: '+n.replace('_',' ')
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
print('Reference exterior: 15 architectural blocks, 40-state stairs, original slate/stucco/garage materials')
