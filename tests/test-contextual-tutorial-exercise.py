from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
t=(r/'world/TutorialProgress.java').read_text()
for token in ['!enabled(p)','isPoiBuilt(poi.id())','poi.distant()','p.isPassenger()','isPlayerInsideTrain','SnowySeenHints','SnowyNextHint','Player.PERSISTED_NBT_TAG']:assert token in t,token
b=(r/'client/JourneyBriefing.java').read_text()
assert 'ClientJourneyState.stationAt' not in b and 'prepared|=' not in b
assert 'remaining/30F' in b and '(240-remaining)/20F' in b
w=(r/'cold/WarmingExercise.java').read_text()
for token in ['now+120','now+1200','now-last<4','action!=expected','s.score>=12','ACTIVE.remove','PlayerActionState.isIncapacitated','cold.isCozy()']:assert token in w,token
c=(r/'cold/ColdEventHandler.java').read_text()
assert c.index('WarmingExercise.pending(player)')<c.index('data -> tickServerPlayer')
assert 'new ItemStack(net.minecraft.world.item.Items.TORCH)' in c
assert 'CreateWorldScreen' in (r/'client/screen/SnowyMainMenuScreen.java').read_text()
assert 'new CampaignCreationScreen' in (r/'client/screen/SurvivalDifficultyScreen.java').read_text()
for name in ['apartment_fridge','apartment_remnants']:
 d=json.loads(Path(f'src/main/resources/data/snowyrails/loot_tables/chests/{name}.json').read_text())
 assert len(d['pools'][1]['entries'])>=3 and d['pools'][1]['rolls']==1
print('POI-only persistent optional tutorial, finite fading, bounded server rhythm, active inventory mirror and useful loot')
