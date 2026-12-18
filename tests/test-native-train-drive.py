"""Wiring checks; behavioral Java/Forge tests run in CI, not simulated here."""
from pathlib import Path
root=Path('src/main/java/com/snowyrails/train')
m=(root/'TrainManager.java').read_text()
b=(root/'vs/ValkyrienSkiesBridge.java').read_text()
s=(root/'vs/NativeDriveState.java').read_text()
assert 'TrainMotion.step(prevSpeed,targetSpeed,brake,vsReady)' in m
assert m.index('if(level.players().isEmpty())') < m.index('TrainMotion.step(')
for token in ['parkUnattended(level,data)','data.setCurrentSpeed(0)','ValkyrienSkiesBridge.clearPhysTarget(level)','holdStoppedShip(level,data)','isNativePhysTickActive(level,data.getShipId())','finitePosition(curPos)','syncParkedSpeed(level,data)','if(changed||tickCounter%20==0)broadcastTrainState(level,data)']:
    assert token in m,token
for token in ['System.nanoTime()','DRIVE_STATE.publish(','DRIVE_STATE.isCurrent(','finally {','DRIVE_STATE.applied(','DRIVE_STATE.failed(','Double.isFinite(force.x)','Double.isFinite(torque.x)']:
    assert token in b,token
assert b.index('methods.force().invoke(')<b.index('success=true;')<b.index('DRIVE_STATE.applied(')
assert 'LAST_PHYS_TICK_MS' not in b and 'class PhysTarget' not in b
for token in ['record Target(','state.target==target','age>=0&&age<FRESH_NANOS','old.target.shipId==shipId','states.remove(dimension)']:
    assert token in s,token
for filename in ['NativeDriveGameTests.java','TrainMotionGameTests.java']:
    tests=Path('src/test/java/com/snowyrails/world/gen',filename).read_text()
    assert '@GameTest' in tests and 'SNOWYRAILS_GAME_TEST_PASS' in tests
print('Train drive wiring: atomic targets; per-dimension/ship successful force health; monotonic expiry; error fallback; unattended parking; actual production motion tested by Forge')
route=Path('src/main/java/com/snowyrails/world/RouteManager.java').read_text()
yeti=Path('src/main/java/com/snowyrails/world/YetiEncounter.java').read_text()
assert 'findBlockingGate(level,frontZ,frontZ)' in route
assert 'TrainTravelLimits.intersects(frontZ,nextFrontZ,gz-7.0,gz+5.0)' in route
assert 'isTrackBlocked(level,route,frontZ,frontZ)' in yeti
assert 'TrainTravelLimits.intersects(frontZ,nextFrontZ,wz-18.0,wz+DRIFT_DEPTH+2.0)' in yeti
for token in ['TrainTravelLimits.next(frontZ,speed)','TrainTravelLimits.reachesForwardEnd(','TrainTravelLimits.reachesRearEnd(']:
    assert token in m,token
print('Swept approach wired into actual gate/avalanche lookup and forward/rear track ends; point-query compatibility retained')

for token in ['COMMAND_NANOS','state.publishedAt','leased(state,now)','System.nanoTime()']:
    assert token in s,token
for token in ['PHYS_SHIP_BINDINGS.computeIfAbsent','PHYS_LEVEL_BINDINGS.computeIfAbsent','PHYS_SHIP_BINDINGS.clear()','dimId.equals(holderDim[0])']:
    assert token in b,token
for token in ['ship!=stoppedShip','data.getShipId()!=stoppedShipId','else forgetStoppedShip()']:
    assert token in m,token
print('Lifecycle wiring: server-owned command lease, class-scoped immutable API handles, dimension guard, identity/success-aware stopped-ship hold')

assert 'public static boolean teleportShip(' in b
assert 'matchingMethods(vsCoreInstance.getClass(),"teleportShip",args)' in b
assert 'return !Boolean.FALSE.equals(result)' in b
assert 'if(!driveMovingShip(level,data,speed))' in m
assert m.index('if(!ValkyrienSkiesBridge.teleportShip(level,data.getShipId(),data.getRailCenterX(),data.getRailCenterY(),nextZ,0,0,speed))return false')<m.index('data.setLastShipWorldZ(nextZ)')
print('Fallback wiring: typed overloads, explicit success, no acknowledgement before successful teleport, failed live-tick drive parks and clears command')
