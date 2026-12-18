from pathlib import Path
import json
root=Path('src/main/java/com/snowyrails')
gun=(root/'item/GunItem.java').read_text();auto=(root/'item/AutomaticRifleItem.java').read_text();view=(root/'client/ClientWeaponPresentation.java').read_text();controls=(root/'client/ClientWeaponInput.java').read_text()
for bad in ['ParticleTypes.FLAME','ParticleTypes.SMOKE','ParticleTypes.CRIT','ParticleTypes.ENCHANTED_HIT','SoundEvents.EXPERIENCE_ORB_PICKUP','SoundEvents.ARROW_HIT_PLAYER','SoundEvents.STONE_HIT','setXRot(']:assert bad not in gun,bad
assert 'onUseTick' not in auto and 'setXRot' not in auto
assert 'public InteractionResultHolder<ItemStack> fire(' in gun and 'isOnCooldown(this)' in gun
assert 'e.getEquipProgress()' in view and 'e.getItemStack().getItem()!=mc.player.getMainHandItem().getItem()' in view
assert 'mc.options.keyUse.isDown()' in view and 'e.setRoll' in view # requested tiny camera shake
assert 'e.isAttack()' in controls and 'e.isUseItem()' in controls and 'e.setSwingHand(false)' in controls
assert 'AutomaticRifleItem&&m.options.keyAttack.isDown()' in controls
packet=(root/'network/FireWeaponC2SPacket.java').read_text()
for check in ['getSender()','isAlive()','isSpectator()','player.containerMenu!=player.inventoryMenu','getMainHandItem().getItem() instanceof','gun.fire(']:assert check in packet,check
for n in ['weapon_flash','weapon_powder','weapon_dust']:
 p=Path(f'src/main/resources/assets/snowyrails/particles/{n}.json');assert json.loads(p.read_text())['textures']==['snowyrails:'+n]
for n in ['weapon_shot','weapon_dry']:assert Path(f'src/main/resources/assets/snowyrails/sounds/{n}.ogg').read_bytes()[:4]==b'OggS'
print('LMB authoritative fire/RMB aim; restored legacy shot audio, no vanilla shooting VFX/hit chimes; synchronized equip arms and confirmed-shot-only cosmetic recoil')
# Muzzle flash must follow baked weapon transforms, never leave an eye-position particle behind.
assert 'sendParticles(com.snowyrails.registry.ModWeaponParticles.FLASH' not in gun
assert 'sendParticles(com.snowyrails.registry.ModWeaponParticles.POWDER' not in gun
r=Path('src/main/resources/assets/snowyrails/models/item')
for name,y,z in [('scrap_pistol',9.95,-1),('hunting_rifle',9.3,-10.5),('automatic_rifle',7.65,-8)]:
 base=json.loads((r/f'{name}.json').read_text());firing=json.loads((r/f'{name}_firing.json').read_text())
 assert base['overrides'][0]['predicate']=={'snowyrails:muzzle_flash':1}
 assert firing['display']==base['display']
 assert firing['elements'][:-3]==base['elements']
 assert 'overrides' not in firing
 flash=firing['elements'][-3:]
 assert flash[0]['to'][2]>z and flash[0]['from'][2]<z
 assert flash[1]['to'][2]>=flash[0]['from'][2] and flash[2]['to'][2]>=flash[1]['from'][2]
 assert abs(flash[0]['from'][1]-(y-.9))<.001
state=(root/'client/ClientMuzzleFlash.java').read_text()
for check in ['System.nanoTime()+280_000_000L','stack.is(entity.getMainHandItem().getItem())','stack.is(shot.item())','shot.slot()!=slot','SHOTS.clear()']:assert check in state
print('Muzzle regression: no free muzzle particles; barrel-local flash matches all weapon transforms and flash 80ms then attached smoke 200ms')

assert 'shot.stack()==stack' not in state and 'stack!=entity.getMainHandItem()' not in state
for name in ['scrap_pistol','hunting_rifle','automatic_rifle']:
 firing=json.loads((r/f'{name}_firing.json').read_text())
 assert firing['textures']['muzzle']=='snowyrails:item/weapon_muzzle_flash'
 for e in firing['elements'][-3:]:assert e['forge_data']=={'block_light':15,'sky_light':15,'ambient_occlusion':False}
assert Path('src/main/resources/assets/snowyrails/textures/item/weapon_muzzle_flash.png').exists()
print('Muzzle visibility: copied/durability-synced held stacks supported, item-atlas sprite, fullbright flash-only geometry')

selection=(root/'client/WeaponFlashModels.java').read_text()
for check in ['ModelEvent.RegisterAdditional','ModelEvent.ModifyBakingResult','new Selector(base,firing,smoking)','phase==2?firing:phase==1?smoking:base','ItemOverrides getOverrides()']:assert check in selection,check
assert 'ItemProperties.register' not in state
print('Direct baked-model resolver selects actual firing geometry, independently of JSON item predicates; monotonic shot lifetime')

assert 'SoundEvents.GENERIC_EXPLODE' in gun and 'SoundEvents.FIREWORK_ROCKET_BLAST' in gun
assert 'ModSounds.WEAPON_SHOT.get()' not in gun

for name in ['scrap_pistol','hunting_rifle','automatic_rifle']:
 base=json.loads((r/f'{name}.json').read_text());smoke=json.loads((r/f'{name}_smoking.json').read_text())
 assert smoke['elements'][:-2]==base['elements'] and smoke['display']==base['display']
 assert 'overrides' not in smoke and 'smoke' in smoke['textures']
assert 'remaining>200_000_000L?2:remaining>0?1:0' in state
