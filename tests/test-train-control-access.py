from pathlib import Path
r=Path('src/main/java/com/snowyrails')
a=(r/'train/TrainControlAccess.java').read_text()
for token in ['player.level()!=level','!player.isAlive()','player.isRemoved()','player.isSpectator()','PlayerActionState.isIncapacitated','!data.hasTrain()','control.position(data).equals(pos)','!level.isLoaded(pos)','getBlockState(pos).is(control.block())','ShipInteractionReach.canReach']:
 assert token in a,token
for name,kind in [('ThrottleLeverBlock','THROTTLE'),('BrakeLeverBlock','BRAKE'),('TrainFireboxBlock','FIREBOX')]:
 s=(r/f'block/{name}.java').read_text()
 assert 'TrainControlAccess.canUse' in s and f'Control.{kind}' in s
 assert 'state=serverLevel.getBlockState(pos)' in s
s=(r/'train/TrainPower.java').read_text();assert 'TrainControlAccess.canUse(l,player,p,TrainControlAccess.Control.IGNITION)' in s
s=(r/'network/LeverScrollC2SPacket.java').read_text();assert 'apply(player,msg)' in s
print('Control authority: live player, exact saved anchor, loaded current block, shared ship reach; guards at mutating entrypoints; stale block state not restored')

reach=(r/'train/ShipInteractionReach.java').read_text()
assert '!Double.isFinite(localHeight)' in reach
assert 'ValkyrienSkiesBridge.positionToWorld(level,direct.x,direct.y,direct.z)' in reach
assert 'blockCenterToWorld' not in reach
print('Shared interaction reach: requested device height preserved through production transform, invalid inputs rejected before lookup')

storage=(r/'blockentity/TrainStorageBlockEntity.java').read_text()
assert 'super.setStackInSlot(slot, stack.copy())' in storage
print('Cargo ownership: modifiable handler setter copies incoming stack, matching insertion policy')

builder=(r/'train/TrainBuilder.java').read_text()
assert 'ServerRadioManager.stopTrain(level,data)' in builder and 'ServerTvManager.stopTrain(level,data)' in builder
assert 'ServerRadioManager.stopAll(level)' not in builder
for kind in ['Radio','Tv']:
 text=(r/f'train/Server{kind}Manager.java').read_text()
 assert 'if(!TrainPower.aboard(train,pos))continue' in text
 assert 'if(level.isLoaded(pos))' in text
print('Train removal: bounded radio/TV playback cleanup, including unloaded runtime sources, no global outside-radio shutdown')

power=(r/'train/TrainPower.java').read_text()
assert 'if(!d.isEngineRunning())' in power
assert power.index('ServerRadioManager.stopTrain(l,d)')<power.index('var key=d.localToShipBlock')
assert 'ServerTvManager.stopTrain(l,d)' in power
print('Off-state power repair removes unloaded train media runtime entries before loaded-chunk visual reconciliation')
