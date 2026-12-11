from pathlib import Path
import math
points=[(-105,-1),(-88,3),(-73,17),(-55,22),(-39,14),(-25,-1),(-12,-1)]
length=sum(math.dist(a,b)for a,b in zip(points,points[1:]))
assert length>math.dist(points[0],points[-1])+10
assert max(z for x,z in points)>=20
s=Path('src/main/java/com/snowyrails/world/MansionForestApproach.java').read_text()
geometry=Path('src/main/java/com/snowyrails/world/MansionApproachMath.java').read_text()
for p in points:assert '{'+str(p[0])+','+str(p[1])+'}' in geometry
for token in ['getBlockEntity(p)!=null','!natural(l.getBlockState(p))','!l.hasChunkAt','Blocks.DIRT_PATH','pathDistance(x,z)<5','LeavesBlock.PERSISTENT']:assert token in s
r=Path('src/main/java/com/snowyrails/world/MansionEntryRelight.java').read_text()
for token in ['getGameTime()+2','StartingMansion.lightsOff','BlockStateProperties.LIT,false','getLightEngine().checkBlock','PlayerLoggedOutEvent']:assert token in r
assert 'controlLights(' not in r and 'HeatUntil' not in r and 'closeContainer' not in r
print('Mansion approach: winding route, natural-only grading, protected structures, forest screen; delayed relight independent from gameplay power/cooling/locks')

assert 'CURVE=curve()' in geometry and 'pathWidth' in geometry
assert 'refreshPath' in s
upgrade=Path('src/main/java/com/snowyrails/world/StartingMansion.java').read_text()
assert 'DenseSnowForestVersion' in upgrade and 'prepareComplete(level,route' in upgrade
assert '12_000_000L' not in upgrade and 'ForestApproachTree' not in upgrade
assert 'for(int i=0;i<TREES;i++)' in s and 'pathDistance(x+dx,z+dz)>2.2' in s
surface=s[s.index('private static BlockState surface'):s.index('/** Resurface')]
assert 'Blocks.DIRT_PATH' not in surface and 'Blocks.COARSE_DIRT' not in surface
startup=Path('src/main/java/com/snowyrails/train/TrainManager.java').read_text()
assert 'StartingMansion.prepareArrival(overworld,route)' in startup[startup.index('void onServerStarted'):startup.index('void onLevelUnload')]
print('Dense snow forest: startup preparation, no gameplay-tick growth, snow-only old trail cleanup, canopy-free winding corridor')
