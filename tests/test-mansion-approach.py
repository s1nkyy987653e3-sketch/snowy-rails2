from pathlib import Path
root=Path('src/main/java/com/snowyrails')
s=(root/'world/MansionOpenField.java').read_text()
g=(root/'world/MansionFieldMath.java').read_text()
assert 'MansionFieldMath.house(x,z)' in s and 'getBlockEntity(p)!=null' in s
replaceable=s[s.index('private static boolean replaceable'):s.index('private static double groundHeight')]
assert 'BlockTags.LOGS' not in replaceable and 'BlockTags.LEAVES' not in replaceable
assert 'Blocks.SNOW_BLOCK' in s and 'Blocks.AIR' in s
assert 'Math.max(full+1,top)' in s and 'SnowLayerBlock.LAYERS,layers' in s
assert 'MansionFieldMath.smooth(original,w,h)' in s and 'MansionFieldMath.edgeWeight(x,z)' in s
assert not (root/'world/MansionForestApproach.java').exists()
assert not (root/'world/MansionApproachMath.java').exists()
upgrade=(root/'world/StartingMansion.java').read_text()
assert 'SoftMansionReliefVersion' in upgrade and 'MansionOpenField.prepareComplete(level,route)' in upgrade
assert 'prepareForest' not in upgrade and 'TwoTreeRingsVersion' not in upgrade
gen=(root/'world/gen/SnowyPlainsChunkGenerator.java').read_text()
assert 'if(mansionRelief==0)continue;' in gen and 'totalH *= (float)mansionRelief' in gen
assert 'MansionFieldMath.Z0-8)return;' in gen
assert 'if(!level.ensureCanWrite(p))return;' in gen
assert 'd/96.0' in g and 't*t*t*(t*(t*6-15)+10)' in g
r=(root/'world/MansionEntryRelight.java').read_text()
for token in ['getGameTime()+2','StartingMansion.lightsOff','BlockStateProperties.LIT,false','getLightEngine().checkBlock','PlayerLoggedOutEvent']:assert token in r
assert 'controlLights(' not in r and 'HeatUntil' not in r and 'closeContainer' not in r
print('Soft mansion landscape: small rounded clearing, straight level rail corridor, smooth96block relief fade, snapshot-based existing-edge smoothing, house/container guards')

wood=(root/'world/MansionWoodland.java').read_text()
for token in ['repairComponent','component.size()>24000','if(!safe)return','protectedHouse(r,p)','plan.putIfAbsent','if(!l.hasChunkAt(p)','old.isAir()','LeavesBlock.PERSISTENT','MansionWoodlandLayout.COUNT']:
 assert token in wood,token
assert 'WholeMansionWoodlandVersion' in upgrade and 'MansionWoodland.prepareComplete' in upgrade
assert upgrade.index('MansionOpenField.prepareComplete')<upgrade.index('MansionWoodland.prepareComplete')
assert 'for(var p:plan.keySet())' in wood and wood.index('for(var p:plan.keySet())')<wood.index('for(var e:plan.entrySet())')
print('Woodland: whole-component repair, full-plan preflight, loaded cross-chunk crowns, no clipping, spaced deterministic candidates, startup version gate')

layout=(root/'world/MansionWoodlandLayout.java').read_text()
assert 'new Random(' in layout and 'dx*dx+dz*dz<100' in layout
assert 'RandomMansionWoodlandVersion' in upgrade
relocate=wood[wood.index('public static void randomizeExisting'):wood.index('private static void preload')]
assert 'treePlan(base,10+Math.floorMod(i*37,7))' in relocate
assert '!actual.equals(expected)' in relocate and 'LeavesBlock.PERSISTENT' in relocate
assert 'for(var p:snow)l.removeBlock' in relocate
assert 'repairComponent' not in relocate and 'MansionOpenField' not in relocate
print('Random woodland scatter: minimum distance retained; old intact generated trees only, no terrain or broad cleanup in relocation')
