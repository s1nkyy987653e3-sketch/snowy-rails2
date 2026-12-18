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
for text in ['setYRot(','setDeltaMovement(','setCanceled(','hideGui=']:assert text not in s,text
for lang in ['ru_ru','en_us']:assert 'key.snowyrails.aim' in json.loads((r/f'lang/{lang}.json').read_text())
print('Original survival weapon details, mirrored transforms, bounded first-person-only camera/hand effects and rebindable hold aim; confirmed-shot aim recoil only; no hand kick')
# Detail hardware must not hover disconnected from the original weapon bodies.
for name,count in [('scrap_pistol',14),('hunting_rifle',28),('automatic_rifle',38)]:
 elements=json.loads((r/f'models/item/{name}.json').read_text())['elements']
 connected=elements[:count];pending=elements[count:]
 def touching(a,b):return all(a['from'][k]<=b['to'][k]and a['to'][k]>=b['from'][k]for k in range(3))
 while pending:
  reached=[e for e in pending if any(touching(e,b)for b in connected)]
  assert reached,(name,'detached weapon detail',pending)
  connected+=reached;pending=[e for e in pending if e not in reached]
print('All added weapon hardware connects to original body geometry')

# Firing must not shove hands/weapon back/up; preserve aim, walking sway and camera.
hand=s[s.index('public static void hand('):s.index('private static void arm(')]
assert 'oldKick' not in hand and 'kick' not in hand and 'Axis.XP' not in hand
assert '+.065*a,0)' in hand
gun=Path('src/main/java/com/snowyrails/item/GunItem.java').read_text()
assert 'boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged)' in gun
assert 'return slotChanged || oldStack.getItem() != newStack.getItem();' in gun
print('No shot-driven hand kick; durability-only survival updates keep weapon equipped; actual slot/item changes animate')

assert 'RECOIL.shot(gun.recoilPitch(),AIM.isDown()||mc.options.keyUse.isDown())' in s
assert 'float impulse=RECOIL.tick()' in s and 'mc.player.setXRot(' in s
assert 'lastSlot!=slot' in s and 'lastPlayer!=mc.player' in s
assert 'e.setYaw(' in s and 'e.setRoll(' in s and '!mc.isPaused()' in s
assert s.index('if(!active(mc))')<s.index('float impulse=RECOIL.tick()')
