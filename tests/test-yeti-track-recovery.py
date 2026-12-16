from pathlib import Path
s=Path('src/main/java/com/snowyrails/world/YetiEncounter.java').read_text()
assert 'existing.getBlock() instanceof BaseRailBlock' in s
assert 'new BlockPos(ox + dx, by + 2, wz + dz)' in s
assert 'route.getBedY() + 2, wz' in s
cleanup=s[s.index('private static boolean cleanupChunksLoaded'):s.index('// ------------------------------------------------------------------ train blocking')]
for token in ['getChunkNow','if(!cleanupChunksLoaded(level,ox,wz))return;', 'dy==0&&Math.abs(dx)==2&&dz>=0&&dz<DRIFT_DEPTH','bed.is(Blocks.GRAVEL)||bed.is(Blocks.DARK_OAK_PLANKS)','RailShape.NORTH_SOUTH','getBlockEntity(pos)!=null']:
 assert token in cleanup,token
assert 'level.getChunk(' not in cleanup and '.collapse(' not in s[s.index('public static void onGuardianDefeated'):s.index('private static boolean cleanupChunksLoaded')]
assert cleanup.index('getBlockState(pos).is(com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get())') < cleanup.index('BlockState replacement')
print('Yeti track: preserve BaseRailBlock, overhead core blocks train, loaded-neighbor preflight, replace only own legacy drift over authored beds; no arbitrary air/support/cargo rebuild')
