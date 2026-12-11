from pathlib import Path
root=Path('src/main/java/com/snowyrails')
s=(root/'world/MansionOpenField.java').read_text()
g=(root/'world/MansionFieldMath.java').read_text()
assert 'MansionFieldMath.house(x,z)' in s and 'getBlockEntity(p)!=null' in s
assert 'BlockTags.LOGS' in s and 'BlockTags.LEAVES' in s
assert 'Blocks.SNOW_BLOCK' in s and 'Blocks.AIR' in s
assert 'Math.max(by+1,top)' in s
assert not (root/'world/MansionForestApproach.java').exists()
assert not (root/'world/MansionApproachMath.java').exists()
upgrade=(root/'world/StartingMansion.java').read_text()
assert 'OpenSnowFieldVersion' in upgrade and 'MansionOpenField.prepareComplete(level,route)' in upgrade
assert 'prepareForest' not in upgrade and 'TwoTreeRingsVersion' not in upgrade
gen=(root/'world/gen/SnowyPlainsChunkGenerator.java').read_text()
assert 'if(com.snowyrails.world.MansionFieldMath.contains(wx,wz))continue;' in gen
assert 'MansionFieldMath.Z0-4)return;' in gen
r=(root/'world/MansionEntryRelight.java').read_text()
for token in ['getGameTime()+2','StartingMansion.lightsOff','BlockStateProperties.LIT,false','getLightEngine().checkBlock','PlayerLoggedOutEvent']:assert token in r
assert 'controlLights(' not in r and 'HeatUntil' not in r and 'closeContainer' not in r
print('Open snowy mansion field: no forest generation, no hills/water in field worldgen, existing natural hills/trees restored, house/container guards')
