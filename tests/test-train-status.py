"""Diagnostic wiring only; behavior and command non-mutation run as mandatory Forge tests."""
from pathlib import Path
import json,re
r=Path('src/main/java/com/snowyrails')
s=(r/'train/TrainStatus.java').read_text()
for forbidden in ['setCoalTicks(', 'setThrottleLevel(', 'setBrakeEngaged(', 'updatePhysTarget(', 'setShipStatic(', 'teleportShip(', 'coolingTicks(', 'ensurePhysListenerRegistered(']:
    assert forbidden not in s, forbidden
for token in ['getShipVelocity(', 'isNativePhysTickActive(', 'Double.isFinite(velocity.x)', 'Double.isFinite(velocity.y)', 'Double.isFinite(velocity.z)', 'velocity.z*3.6', 'Double.isFinite(kmh)', 'Locale.ROOT']:
    assert token in s,token
command=(r/'command/ModCommands.java').read_text()
assert 'TrainStatus.capture(overworld,data)' in command and 'diagnostics::details' in command
keys=['status','status_details','physics_static','physics_missing','unavailable','on','off','native_recent','native_none']
langs=[json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{name}.json').read_text()) for name in ['en_us','ru_ru']]
for suffix in keys:
    key='command.snowyrails.train.'+suffix
    assert key in langs[0] and key in langs[1],key
    assert sorted(re.findall(r'%\d*\$?s',langs[0][key]))==sorted(re.findall(r'%\d*\$?s',langs[1][key])),key
assert 'Commanded speed:' in langs[0]['command.snowyrails.train.status']
assert 'Заданная скорость:' in langs[1]['command.snowyrails.train.status']
print('Train status: command vs optional VS longitudinal speed, no drive setters, matching diagnostic translations; actual command/save/lease behavior covered by Forge')
