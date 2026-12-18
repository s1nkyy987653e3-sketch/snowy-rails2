from pathlib import Path
r=Path('src/main/java/com/snowyrails')
for file in ['item/GunItem.java','network/FireWeaponC2SPacket.java','network/LeverScrollC2SPacket.java','menu/TrainWorkbenchMenu.java','entity/SurvivorEntity.java','train/ServerRadioManager.java','train/ServerTvManager.java','cold/ColdEventHandler.java']:
 s=(r/file).read_text();assert 'PlayerActionState.isIncapacitated(' in s,file
s=(r/'item/GunItem.java').read_text()
for token in ['level != player.level()','player.isRemoved()','!player.getItemInHand(hand).is(this)','player.containerMenu!=player.inventoryMenu']:assert token in s,token
assert s.index('PlayerActionState.isIncapacitated')<s.index('ammoStack.shrink(1)')
s=(r/'client/ClientColdEvents.java').read_text()
for token in ['LevelEvent.Unload','EntityLeaveLevelEvent','ClientColdState.forget','resetReviveInput()']:assert token in s,token
s=(r/'entity/YetiFreeze.java').read_text()
for token in ['ServerStoppedEvent','FROZEN.clear()','player.removeEffect(','clear(player)']:assert token in s,token
for name in ['ClientWeaponInput','ClientWeaponPresentation']:
 assert 'ClientColdState.isKnockedDown' in (r/f'client/{name}.java').read_text()
print('Actions: shared cold/freeze authorization, validated held gun/menu/world, client suppression, cold ID lifetime/sanitization and freeze cleanup')
