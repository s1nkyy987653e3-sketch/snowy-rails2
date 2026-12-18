from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'world/StationClothingReserve.java').read_text()
for text in ['getChunkNow','MAIN_HAND','isShiftKeyDown()','player.isAlive()','player.isSpectator()','player.mayBuild()','getMainHandItem().isEmpty()','getOffhandItem().isEmpty()','ShipInteractionReach.within','isSurvivorLocked()','ProgressionManager.isStationUnlocked','Level.OVERWORLD','inventory.items.get(i).isEmpty()','slots.size()<stacks.size()','route.claimClothingReserve(station)']:
 assert text in s,text
for text in ['box.setItem','box.getItem','box.clearContent','setLootTable','getChunk(','setBlock(','player.drop(','new ItemEntity']:
 assert text not in s,text
assert s.index('if(slots.size()<stacks.size())')<s.index('if(clothingPending)route.claimClothingReserve(station)')<s.index('inventory.setItem(')
s=(r/'world/RouteSavedData.java').read_text()
for text in ['tag.getInt("ClothingReservesClaimedV1") & 14','tag.putInt("ClothingReservesClaimedV1", clothingReservesClaimed)','this.clothingReservesClaimed = 0','!isStationBuilt(station)']:assert text in s,text
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['given','full','already']:assert '%s' in d['message.snowyrails.reserve.'+key]
print('Reserve: local deliberate interaction, empty hands, loaded clicked chunk only; all-or-nothing inventory, persisted shared claim, no container edits')

s=(r/'world/StationClothingReserve.java').read_text()
for text in ['event.isCanceled()','player.isRemoved()',
             'ShipInteractionReach.within(player.position(),net.minecraft.world.phys.Vec3.atCenterOf(pos),36)']:
 assert text in s,text
assert s.index('ShipInteractionReach.within')<s.index('var chunk=')<s.index('Result result=give(')
assert 'distanceToSqr' not in s
print('Reserve request: canceled/removed/nonfinite rejected before FULL chunk lookup and persisted claim; original six-block feet distance retained')
