from pathlib import Path
import json
root=Path('src/main/java/com/snowyrails')
gun=(root/'item/GunItem.java').read_text();auto=(root/'item/AutomaticRifleItem.java').read_text();view=(root/'client/ClientWeaponPresentation.java').read_text();controls=(root/'client/ClientWeaponInput.java').read_text()
for bad in ['ParticleTypes.FLAME','ParticleTypes.SMOKE','ParticleTypes.CRIT','ParticleTypes.ENCHANTED_HIT','SoundEvents.EXPERIENCE_ORB_PICKUP','SoundEvents.ARROW_HIT_PLAYER','SoundEvents.GENERIC_EXPLODE','SoundEvents.FIREWORK_ROCKET_BLAST','SoundEvents.STONE_HIT','setXRot(']:assert bad not in gun,bad
assert 'onUseTick' not in auto and 'setXRot' not in auto
assert 'public InteractionResultHolder<ItemStack> fire(' in gun and 'isOnCooldown(this)' in gun
assert 'e.getEquipProgress()' in view and 'e.getItemStack().getItem()!=mc.player.getMainHandItem().getItem()' in view
assert 'mc.options.keyUse.isDown()' in view and 'e.setRoll' not in view
assert 'e.isAttack()' in controls and 'e.isUseItem()' in controls and 'e.setSwingHand(false)' in controls
assert 'AutomaticRifleItem&&m.options.keyAttack.isDown()' in controls
packet=(root/'network/FireWeaponC2SPacket.java').read_text()
for check in ['getSender()','isAlive()','isSpectator()','player.containerMenu!=player.inventoryMenu','getMainHandItem().getItem() instanceof','gun.fire(']:assert check in packet,check
for n in ['weapon_flash','weapon_powder','weapon_dust']:
 p=Path(f'src/main/resources/assets/snowyrails/particles/{n}.json');assert json.loads(p.read_text())['textures']==['snowyrails:'+n]
for n in ['weapon_shot','weapon_dry']:assert Path(f'src/main/resources/assets/snowyrails/sounds/{n}.ogg').read_bytes()[:4]==b'OggS'
print('LMB authoritative fire/RMB aim; no vanilla shooting VFX/hit chimes; synchronized equip arms and confirmed-shot-only cosmetic recoil')
