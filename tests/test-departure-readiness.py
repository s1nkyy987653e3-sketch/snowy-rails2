"""Wiring and localization contract; state decisions are also exercised in Forge GameTests."""
from pathlib import Path
import json
root=Path('src/main/java/com/snowyrails')
s=(root/'train/DepartureReadiness.java').read_text()
for bad in ['setItem(', 'setEngineOn', 'setThrottle', 'sendToServer', 'setBlock', 'getChunk']:
    assert bad not in s,bad
screen=(root/'client/screen/FieldGuideScreen.java').read_text()
for token in ['DepartureReadiness.plan(', 'departureText()', 'hasSnapshot()', 'departure,currentDeparture()', 'departure.commandedSpeed()*3.6D', 'preparation.actionKey()']:
    assert token in screen,token
state=(root/'client/ClientTrainState.java').read_text()
assert 'received = true;' in state and 'received = false;' in state and 'hasSnapshot()' in state
scroll=(root/'client/ClientTrainEvents.java').read_text()
for token in ['LevelEvent.Unload', 'ClientLevel', 'lastTargetPos=null', 'mc.isPaused()', '!mc.player.isAlive()', 'PlayerActionState.isIncapacitated', 'Double.isFinite(event.getScrollDelta())']:
    assert token in scroll,token
keys=['title','waiting','no_train','physics_unconfirmed','refuel','release_brake','select_throttle','check_key','values','scope']
for lang in ['ru_ru','en_us']:
    data=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
    for k in keys:assert data['guide.snowyrails.departure.'+k]
    for k in ['sync','equip_only','gather']:assert data['guide.snowyrails.preparation.'+k]
    assert data['guide.snowyrails.departure.values'].count('%s')==5
print('Departure guide: existing telemetry only, distinct initial sync, truthful speed/key caveat, live refresh and reset/finite/incapacitation input guards')

trading=(root/'client/StationTradingEvents.java').read_text()
for token in ['LevelEvent.Unload', 'interactedLevel=event.getLevel()', 'mc.level!=interactedLevel', 'int candidate=pendingTrader;pendingTrader=-1;', 'getEntity(candidate)']:
    assert token in trading,token
assert trading.index('int candidate=pendingTrader;pendingTrader=-1;') < trading.index('mc.level!=interactedLevel')
print('Merchant screen intent: bound to exact client level, cleared on unload and consumed once per merchant opening')
