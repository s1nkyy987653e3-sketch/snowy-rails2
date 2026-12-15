from pathlib import Path
r=Path('src/main/java/com/snowyrails')
s=(r/'blockentity/TrainStorageBlockEntity.java').read_text()
for token in ['this.lootTable = null','this.lootTableSeed = 0L','new CompoundTag()','public boolean canOpen','public boolean canPlaceItem','public boolean canTakeItem','public boolean stillValid','survivorLocked ? null : ChestMenu','survivorLocked ? ItemStack.EMPTY']:
 assert token in s,token
assert s.index('this.lootTable = null')<s.index('!this.tryLoadLootTable(tag)')
train=(r/'train/TrainSavedData.java').read_text()
for token in ['Double.isFinite(data.currentSpeed)','Double.isFinite(data.lastShipWorldZ)','if(!hasTrain||isEngineRunning())return 0','Long.MAX_VALUE-1200L','if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return;']:assert token in train,token
route=(r/'world/RouteSavedData.java').read_text()
assert 'num>=1&&num<=4 ? 1<<num : 0' in route and 'num>=1&&num<=3 ? 1<<num : 0' in route
for field,mask in [('StationsBuilt',30),('StationsAnnounced',30),('GatesBuilt',14),('GatesOpen',14),('BeaconCheckedStations',30)]:assert f'tag.getInt("{field}") & {mask}' in route
reserve=(r/'world/StationClothingReserve.java').read_text();assert 'PlayerActionState.isIncapacitated(player)' in reserve
flow=Path('.github/workflows/build.yml').read_text()
for token in ['python3 tools/verify-release.py','${JAR_PATH}.sha256','${JAR_PATH}.build.json','storageReloadReplacesLootSourceWithoutLosingNamedItems','routeMasksNormalizeWithoutResettingClaimsOrFinale']:assert token in flow,token
print('Save batch: no stale loot source; protected storage cannot accept lost hopper cargo; finite train/save/HUD state, cold reserve guard, bounded milestone bits and exact release identity/sidecars')
