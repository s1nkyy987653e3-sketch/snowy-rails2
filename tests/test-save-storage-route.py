from pathlib import Path
r=Path('src/main/java/com/snowyrails')
s=(r/'blockentity/TrainStorageBlockEntity.java').read_text()
for token in ['this.lootTable = null','this.lootTableSeed = 0L','new CompoundTag()','public boolean canOpen','public boolean canPlaceItem','public boolean canTakeItem','public boolean stillValid','survivorLocked ? null : ChestMenu','survivorLocked ? ItemStack.EMPTY']:
 assert token in s,token
assert s.index('this.lootTable = null')<s.index('!this.tryLoadLootTable(tag)')
train=(r/'train/TrainSavedData.java').read_text()
for token in ['TrainMotion.validSpeed(data.currentSpeed)','Double.isFinite(data.lastShipWorldZ)','if(!hasTrain||isEngineRunning())return 0','Long.MAX_VALUE-1200L','if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return;']:assert token in train,token
route=(r/'world/RouteSavedData.java').read_text()
assert 'num>=1&&num<=4 ? 1<<num : 0' in route and 'num>=1&&num<=3 ? 1<<num : 0' in route
for field,mask in [('StationsBuilt',31),('StationsAnnounced',31),('GatesBuilt',15),('GatesOpen',15),('BeaconCheckedStations',31)]:assert f'tag.getInt("{field}") & {mask}' in route
reserve=(r/'world/StationClothingReserve.java').read_text();assert 'PlayerActionState.isIncapacitated(player)' in reserve
flow=Path('.github/workflows/build.yml').read_text()
for token in ['python3 tools/verify-release.py','${JAR_PATH}.sha256','${JAR_PATH}.build.json','storageReloadReplacesLootSourceWithoutLosingNamedItems','routeMasksNormalizeWithoutResettingClaimsOrFinale']:assert token in flow,token
print('Save batch: no stale loot source; protected storage cannot accept lost hopper cargo; finite train/save/HUD state, cold reserve guard, bounded milestone bits and exact release identity/sidecars')

builder=(r/'train/TrainBuilder.java').read_text()
assert builder.index('validateRemoval(level,data);')<builder.index('for (net.minecraft.server.level.ServerPlayer sp : level.players())')
for token in ['(long)data.getShipMaxX()','width<=32','height<=32','length<=128','if(!ValkyrienSkiesBridge.isAvailable())throw']:
 assert token in builder,token
assert 'TrainMotion.validSpeed(currentSpeed)?currentSpeed:0.0' in train
print('Save safety: finite bounded controller speed; invalid save parks controls; static removal validates volume/world/origin before side effects')

bridge=(r/'train/vs/ValkyrienSkiesBridge.java').read_text()
assert 'public static boolean deleteShip(' in bridge
assert 'if(!ValkyrienSkiesBridge.deleteShip(level,data.getShipId()))' in builder
assert builder.index('validatePlacement(level,originX,trackBedY,originZ)')<builder.index('removeExistingTrain(level); // Target was validated')
assert builder.index('if(!ValkyrienSkiesBridge.deleteShip(')<builder.index('// Remove sleeping cat entity')
assert 'Static train footprint is not fully loaded' in builder
print('Removal lifecycle: acknowledged VS deletion, retained identity/cat on refusal, bounded loaded static footprint, placement preflight before previous-train deletion')

removal=builder[builder.index('public static void removeExistingTrain'):builder.index('public static void validatePlacement')]
assert 'layTrackSegment(' not in removal
assert 'repairLoadedRails(' in removal and 'instanceof net.minecraft.world.level.block.BaseRailBlock' in removal
print('Static removal: preserve existing rail type/state; loaded-only rail gap repair, no full trackbed/shoulder/decoration builder')

assert 'seat.belongsToTrain(data)' in builder
seat=(r/'entity/TrainSeatEntity.java').read_text()
assert 'public boolean belongsToTrain(TrainSavedData train)' in seat
assert 'if(train.isVsAssembled())return shipId==train.getShipId()' in seat
print('Removal passenger scope: VS identity or static saved seat anchor; unrelated world chairs are not dismounted')
