from pathlib import Path
root=Path('src/main/java/com/snowyrails')
s=(root/'world/MansionForestApproach.java').read_text()
g=(root/'world/MansionApproachMath.java').read_text()
for bad in ['removeBlock(', 'Blocks.AIR', 'Blocks.DIRT_PATH', 'Blocks.COARSE_DIRT', 'refreshPath', 'column(', 'oldColumns']:
 assert bad not in s,bad
for guard in ['!l.getBlockState(p).isAir()', 'getBlockEntity(p)!=null', 'MansionApproachMath.opening(x,z)', 'LeavesBlock.PERSISTENT']:
 assert guard in s,guard
assert '?34:42' in g and 'TREES=72' in g and 'Math.abs(z+1)<=6' in g
assert 'CURVE' not in g and 'WAYPOINTS' not in g
route=(root/'world/RouteConstants.java').read_text()
assert 'MansionApproachMath.pathDistance' not in route
upgrade=(root/'world/StartingMansion.java').read_text()
assert 'TwoTreeRingsVersion' in upgrade and 'prepareComplete(level,route)' in upgrade
assert 'ForestApproachColumn' not in upgrade and 'SmoothApproachPathColumn' not in upgrade
startup=(root/'train/TrainManager.java').read_text()
assert 'StartingMansion.prepareArrival(overworld,route)' in startup[startup.index('void onServerStarted'):startup.index('void onLevelUnload')]
r=(root/'world/MansionEntryRelight.java').read_text()
for token in ['getGameTime()+2','StartingMansion.lightsOff','BlockStateProperties.LIT,false','getLightEngine().checkBlock','PlayerLoggedOutEvent']:assert token in r
assert 'controlLights(' not in r and 'HeatUntil' not in r and 'closeContainer' not in r
print('Two circular tree rows, straight gap, air-only additions, no terrain/path editing; startup preparation and relight retained')
