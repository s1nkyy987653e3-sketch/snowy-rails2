from pathlib import Path
r=Path('src/main/java/com/snowyrails')
s=(r/'world/SemaphoreGateState.java').read_text()
for token in ['getChunkNow','fullyLoaded(level,ox,gz)','level.getBlockEntity(pos)!=null','state.is(authored)','else if(state.isAir())','route.isGateBuilt(gate.number())','TickEvent.Phase.END','level.getGameTime()%20','level.players().isEmpty()']:
    assert token in s,token
for forbidden in ['getChunk(', 'buildSemaphoreGate(', 'clearAir(', 'setChunkForced(']:assert forbidden not in s,forbidden
assert s.index('if(!fullyLoaded(level,ox,gz))return false;')<s.index('for(int x=-4;')
s=(r/'world/RouteManager.java').read_text();body=s[s.index('public static void syncAllBuiltGates'):s.index('/** PA coverage')]
assert 'SemaphoreGateState.applyLoaded' in body and 'buildSemaphoreGate' not in body
assert body.index('SemaphoreGateState.applyLoaded')<body.index('route.setGateOpen(gate.number(), shouldBeOpen);',body.index('boolean wasOpen'))
print('Semaphores: loaded-only footprint preflight, sparse authored arms/signals, BE/edit preservation, deferred unlock, per-second world reconciliation without recraft/train requirement')
