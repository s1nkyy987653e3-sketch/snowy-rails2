from pathlib import Path
root=Path('src/main/java/com/snowyrails')
s=(root/'world/MansionOpenField.java').read_text()
g=(root/'world/MansionFieldMath.java').read_text()
assert 'MansionFieldMath.house(x,z)' in s and 'getBlockEntity(p)!=null' in s
assert 'BlockTags.LOGS' in s and 'BlockTags.LEAVES' in s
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
assert 'MansionFieldMath.core(baseX+8,baseZ+8)' in gen
assert 'd/96.0' in g and 't*t*t*(t*(t*6-15)+10)' in g
r=(root/'world/MansionEntryRelight.java').read_text()
for token in ['getGameTime()+2','StartingMansion.lightsOff','BlockStateProperties.LIT,false','getLightEngine().checkBlock','PlayerLoggedOutEvent']:assert token in r
assert 'controlLights(' not in r and 'HeatUntil' not in r and 'closeContainer' not in r
print('Soft mansion landscape: small rounded clearing, straight level rail corridor, smooth96block relief fade, snapshot-based existing-edge smoothing, house/container guards')
