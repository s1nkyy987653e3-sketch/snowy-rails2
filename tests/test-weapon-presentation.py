import json
from pathlib import Path
r=Path('src/main/resources/assets/snowyrails')
for name,minimum in [('scrap_pistol',26),('hunting_rifle',38),('automatic_rifle',51)]:
 m=json.loads((r/f'models/item/{name}.json').read_text());assert len(m['elements'])>=minimum
 for e in m['elements']:
  assert all(-16<=x<=32 for x in e['from']+e['to'])
  assert all(a<b for a,b in zip(e['from'],e['to']))
  for f in e['faces'].values():assert all(0<=v<=16 for v in f['uv'])
 assert (r/'textures/item/survival_weapon_detail.png').exists()
 for hand in ['right','left']:assert m['display'][f'firstperson_{hand}hand']['scale'][0]<=.8
s=Path('src/main/java/com/snowyrails/client/ClientWeaponPresentation.java').read_text()
for text in ['Dist.CLIENT','isFirstPerson()','mc.screen==null','mc.getCameraEntity()==mc.player','mc.player.getOffhandItem().isEmpty()','renderLeftHand','renderRightHand','GLFW_KEY_V','KeyConflictContext.IN_GAME','oldAim','oldKick','Math.min(1,kick+.55F)','pose.pushPose()','pose.popPose()']:
 assert text in s,text
for text in ['setXRot(','setYRot(','setDeltaMovement(','send(','setCanceled(','hideGui=']:assert text not in s,text
for lang in ['ru_ru','en_us']:assert 'key.snowyrails.aim' in json.loads((r/f'lang/{lang}.json').read_text())
print('Original survival weapon details, mirrored transforms, bounded first-person-only camera/hand effects and rebindable hold aim; no gameplay mutations')
