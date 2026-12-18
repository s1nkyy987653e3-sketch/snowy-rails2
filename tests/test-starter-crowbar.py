from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'world/StationClothingReserve.java').read_text()
for t in ['station==1&&!route.isStarterCrowbarClaimed()','if(!clothingPending&&!crowbarPending)','if(clothingPending)java.util.Collections.addAll','if(crowbarPending)stacks.add(new ItemStack(ModItems.CROWBAR.get()))','if(crowbarPending)route.claimStarterCrowbar()']:assert t in s,t
assert s.index('if(slots.size()<stacks.size())')<s.index('if(crowbarPending)route.claimStarterCrowbar()')<s.index('inventory.setItem(')
s=(r/'world/RouteSavedData.java').read_text()
for t in ['tag.getBoolean("StarterCrowbarClaimedV1")','tag.putBoolean("StarterCrowbarClaimedV1", starterCrowbarClaimed)','this.starterCrowbarClaimed = false','!isStationBuilt(1)||starterCrowbarClaimed']:assert t in s,t
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 assert ('ГАРАНТИРОВАННЫЙ ЛОМ' if lang=='ru_ru' else 'GUARANTEED CROWBAR') in d['guide.snowyrails.page.3']
print('Starter crowbar: separate saved team flag, old clothing claims eligible, all-or-nothing capacity, no refills/loss compensation')
