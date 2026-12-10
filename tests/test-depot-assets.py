#!/usr/bin/env python3
"""Northern depot static model/texture/audio contract."""
import json, pathlib, struct
root=pathlib.Path(__file__).resolve().parents[1]
a=root/'src/main/resources/assets/snowyrails'
names=['column','truss','bench','clock','timetable','sign','kiosk_food','kiosk_news','garland','ornament_red','ornament_gold','tree_star','wall','floor']
for suffix in names:
 n='depot_'+suffix
 png=(a/'textures/block'/f'{n}.png').read_bytes()
 assert png[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',png[16:24])==(128,128),n
 model=json.loads((a/'models/block'/f'{n}.json').read_text())
 assert model['elements'],n
 for e in model['elements']:
  assert all(0<=x<=16 for x in e['from']+e['to']),n
  assert all(x<y for x,y in zip(e['from'],e['to'])),n
 variants=json.loads((a/'blockstates'/f'{n}.json').read_text())['variants']
 assert set(variants)=={'facing='+d for d in ['north','east','south','west']},n
 json.loads((a/'models/item'/f'{n}.json').read_text())
assert len(json.loads((a/'models/block/depot_column.json').read_text())['elements'])>=11,'protruding bolts missing'
sounds=json.loads((a/'sounds.json').read_text())
assert sounds['depot_announcement']['sounds'][0]['stream']
assert (a/'sounds/depot_announcement.ogg').read_bytes()[:4]==b'OggS'
for lang in ['ru_ru','en_us']:
 t=json.loads((a/f'lang/{lang}.json').read_text())
 assert 'торговц' not in t['message.snowyrails.survivor.depot_talk_2']
print('Northern depot OK: 14 custom models, bolts, four facings, streamed announcement')

clock=json.loads((a/'models/block/depot_clock.json').read_text())
for element in clock['elements'][:-1]:
 assert all(face['texture']=='#case' for face in element['faces'].values()),'clock bracket must not display stretched dials'
for name in ['depot_clock','train_clock']:
 for element in json.loads((a/'models/block'/f'{name}.json').read_text())['elements']:
  assert set(element['faces'])=={'north','south','east','west','up','down'},f'{name}: open/missing clock casing face'
  assert all(all(0<=uv<=16 for uv in face.get('uv',[0,0,16,16])) for face in element['faces'].values())
assert (a/'textures/block/depot_clock_case.png').exists()
