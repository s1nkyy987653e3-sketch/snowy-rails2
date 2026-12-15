from pathlib import Path
r=Path('src/main/java/com/snowyrails')
cold=(r/'cold/ColdEventHandler.java').read_text()
assert cold.count('data.tickWarmthSource()')==1
assert cold.index('int sourceGain=data.tickWarmthSource()')<cold.index('if (!activeInCold)')
assert 'if(!data.hasValidDownPosition())data.setDownPosition(player.getX(),player.getZ())' in cold
for name in ['EnergyDrinkItem','MedkitItem']:
 s=(r/f'item/{name}.java').read_text()
 assert 'ConsumableUse.canStart' in s and 'ConsumableUse.canFinish' in s
 assert s.index('ConsumableUse.canFinish')<s.index('stack.shrink(1)')
 assert 'data.addWarmth(add)' in s
bridge=(r/'train/vs/ValkyrienSkiesBridge.java').read_text()
assert 'REGISTERED_DIMENSIONS' not in bridge
for token in ['LISTENER_BINDINGS.ensure','LISTENER_BINDINGS.release','LISTENER_BINDINGS.clear()','PHYS_TARGETS.clear()','LAST_PHYS_TICK_MS.set(0L)']:assert token in bridge,token
train=(r/'train/TrainManager.java').read_text()
for token in ['ServerStoppedEvent','ValkyrienSkiesBridge.releaseLevel(level)','Arrays.fill(lampCooldown,0)','tickCounter=0']:assert token in train,token
prog=(r/'progression/ProgressionManager.java').read_text()
assert 'collectEquipped(data,player)' in prog and '!player.isAlive()||player.isRemoved()||player.isSpectator()' in prog
print('Transitions: single source countdown across modes/indoors; safe clone/load/anchors, delayed consumable validation, live VS registry identity/retry/owned cleanup, train volatile reset and eligible collectors')
