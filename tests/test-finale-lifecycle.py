from pathlib import Path
r=Path('src/main/java/com/snowyrails')
s=(r/'entity/YetiBossEntity.java').read_text()
assert 'void onDeath(LivingDeathEvent' not in s
assert 'hasAcceptedDeath() { return dead; }' in s
method=s[s.index('@Override public void die('):s.index('public void beginLairRush')]
assert method.index('super.die(source)')<method.index('if(hasAcceptedDeath()')<method.index('YetiEncounter.handleDeath')
s=(r/'world/YetiEncounter.java').read_text()
assert 'if(yeti.level()!=level||!yeti.hasAcceptedDeath())return;' in s
method=s[s.index('public static void onGuardianDefeated'):s.index('private static boolean cleanupChunksLoaded')]
assert method.index('if(route.isYetiDefeated())return;')<method.index('route.markYetiDefeated()')
s=(r/'world/CampaignCompletion.java').read_text()
assert 'tryCompleteLoadedArrival(level)' in s
assert 'public static boolean tryCompleteLoadedArrival(ServerLevel level)' in s
assert 'level.players().stream()' in s and 'tryCompleteCampaign(true,arrived)' in s
assert 'if(level.dimension()!=Level.OVERWORLD)return false;' in s
for bad in ['getBlockState(', 'getChunk(', 'setBlock(', 'teleportTo(', 'new ItemStack']:
 assert bad not in s,bad
p=Path('src/test/java/com/snowyrails/world/GeneratedFinaleTestAccess.java').read_text()
for token in ['BlockWalkProbe','WarmthDetector.detectCozyReason','ColdTickTestAccess.tick','boss.hurt(','CampaignCompletion.tryCompleteLoadedArrival','SyncJourneyS2CPacket.from','RouteSavedData.load','level.addNewPlayer']:
 assert token in p,token
print('Finale lifecycle: only committed vanilla death after Forge cancellation, idempotent victory; production level-player arrival path and generated depot continuation, no chunk/gameplay mutation in arrival detector')
