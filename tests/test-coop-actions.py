from pathlib import Path
r=Path('src/main/java/com/snowyrails')
data=(r/'cold/PlayerColdData.java').read_text()
assert 'Objects.equals(this.activeRescuer, activeRescuer)' in data
for method in ['public void copyFrom','public void loadNBT']:
 assert 'resetRevive();' in data[data.index(method):data.index(method)+140]
handler=(r/'cold/ColdEventHandler.java').read_text()
for token in ['for (ServerPlayer other : rescuer.serverLevel().players())','if (other == target) continue;','otherData.resetRevive();','getValidRescuer(target, targetData) == null']:
 assert token in handler,token
assert handler.index('otherData.resetRevive();') < handler.index('targetData.setActiveRescuer(rescuer.getUUID())')
menu=(r/'menu/TrainWorkbenchMenu.java').read_text();assert 'PlayerActionState.isIncapacitated(player)' in menu
trader=(r/'entity/SurvivorEntity.java').read_text()
for token in ['player.level() == this.level()','!player.isRemoved()','player.distanceToSqr(this) <= 64.0','PlayerActionState.isIncapacitated(player)','!canTradeWith(tradingPlayer)','serverPlayer.closeContainer()']:
 assert token in trader,token
for name in ['Radio','Tv']:
 s=(r/f'train/Server{name}Manager.java').read_text()
 for token in ['PlayerRespawnEvent','if (!canReplay(level, e.getKey())) continue;','if (!level.isLoaded(pos)) return false;','TrainPower.canUseDevice(level, pos)']:
  assert token in s,(name,token)
 gate=s[s.index('public static boolean canReplay'):s.index('private static void syncActiveToPlayer')]
 assert gate.index('!level.isLoaded(pos)')<gate.index('level.getBlockState(pos)')
 for forbidden in ['getChunk(','setBlock(','setEngine(']:assert forbidden not in gate
print('Co-op: rescue ownership/session reset, single rescue target, downed crafting guard, trader eligibility/cleanup, loaded powered media replay and respawn sync')
