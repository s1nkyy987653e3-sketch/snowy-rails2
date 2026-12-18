from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'world/YetiEncounter.java').read_text()
assert 'forgetDestroyed(route,yeti.getUUID())' in s
assert 'RemovalReason.DISCARDED' in s and 'RemovalReason.KILLED' in s
assert s.index('if(level.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return;')<s.index('YetiBossEntity spawned = spawnGuardian')
s=(r/'entity/YetiBossEntity.java').read_text()
assert 'YetiEncounter.handleRemoval(server,this,reason)' in s
assert 'if(!level.addFreshEntity(yeti))return null;' in s
s=(r/'world/CampaignLandmarks.java').read_text()
for token in ['VillageLayout.houses()', 'CityLayout.apartmentPlan', 'new BlockPos(52,53,17)']:assert token in s,token
for forbidden in ['getBlockState','getChunk','setBlock','getDataStorage']:assert forbidden not in s
s=(r/'client/screen/FieldGuideScreen.java').read_text()
assert 'CampaignLandmarks.clothingCaches(station)' in s and '.append(landmarkText())' in s
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['title','station.1','station.2','station.3','reserve','scope']:assert d['guide.snowyrails.landmark.'+key]
 for key in ['cache','yeti','depot']:assert d['guide.snowyrails.landmark.'+key].count('%s')==3
print('Campaign landmarks: current layouts/no chunk queries, narration/localization; permanent guardian removal releases exact UUID, unload retained, Peaceful spawn loop gated')

assert 'CampaignLandmarks.cacheEntrances(station)' in (r/'client/screen/FieldGuideScreen.java').read_text()
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 assert d['guide.snowyrails.landmark.entrance'].count('%s')==3
