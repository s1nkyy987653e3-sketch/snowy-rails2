from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'train/TrainSavedData.java').read_text()
for token in ['TrainHeatUntil','EngineOn','Math.min(Long.MAX_VALUE-1200L,Math.max(0L,now))+1200L','if(engineOn==on)return','isEngineRunning()','initializeEngineOff']:
 assert token in s,token
p=(r/'train/TrainPower.java').read_text()
for token in ['KEY_X=2,KEY_Y=3,KEY_Z=24','localToShipBlock','isEngineRunning()','ServerRadioManager.stopRadio','ServerTvManager.stopTv','FlickeringLampBlock.POWERED','PoweredTrainDecoBlock','TrainGaugeBlock','setThrottleLevel(0)','setBrakeEngaged(true)']:
 assert token in p,token
for name in ['ServerRadioManager','ServerTvManager']:
 text=(r/f'train/{name}.java').read_text()
 assert 'TrainPower.canUseDevice(level,pos)' in text
 assert text.index('MAX_INTERACT_DIST_SQ)')<text.index('TrainPower.canUseDevice(level,pos)')
m=(r/'train/TrainManager.java').read_text()
assert 'if (data.isEngineRunning() && hasCoal' in m and 'if (data.isEngineRunning() && tickCounter %' in m
assert 'if(data.isEngineRunning())tickFlickeringLamps' in m and 'fireChug = data.isEngineRunning()' in m
cold=(r/'cold/WarmthDetector.java').read_text()
assert cold.index('!train.isEngineRunning()')<cold.index('CozyZoneRegistry.isInsideCozyZone')
assert 'CozyReason.TRAIN_COOLING:CozyReason.NONE' in cold
A=Path('src/main/resources/assets/snowyrails')
v=json.loads((A/'blockstates/train_ignition.json').read_text())['variants'];assert len(v)==8
for variant in v.values():assert (A/'models'/Path(variant['model'].split(':')[1]+'.json')).exists()
for name in ['on','off']:
 model=json.loads((A/f'models/block/train_ignition_{name}.json').read_text());assert len(model['elements'])>=10
for lang in ['ru_ru','en_us']:
 lang=json.loads((A/f'lang/{lang}.json').read_text());assert 'block.snowyrails.train_ignition' in lang
print('Train ignition: saved switch/1200tick grace, no off-state fuel/smoke/chug, train-scoped lights/devices, cold override, key assets')

assert 'support.isFaceSturdy' in p and 'var backing=key.south()' in p
assert 'var old=d.localToShipBlock(1,3,23)' in p
hud=(r/'client/hud/SnowyHudOverlay.java').read_text()
assert 'if (!cooling && availReasonW >= 18)' in hud
print('Ignition mounted below left windshield on sturdy backing; cooling HUD omits tiny reason text')
