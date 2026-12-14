from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'world/CampaignCompletion.java').read_text()
for t in ['LevelTickEvent','Phase.END','Level.OVERWORLD','getGameTime()%20','isCampaignCompleted()','isStationBuilt(4)','isYetiDefeated()','isFinaleUnlocked(level)','p.isAlive(),p.isSpectator()','getX()-route.getOriginX()','getY()-route.getBedY()','getZ()-sz','tryCompleteCampaign(true,arrived)','PlayerLoggedInEvent','campaign.saved']:
 assert t in s,t
for t in ['getChunk(','getBlockState(','setBlock(','teleportTo(','setGameMode(','sendToServer','new ItemStack','System.currentTimeMillis']:
 assert t not in s,t
s=(r/'world/RouteSavedData.java').read_text()
for t in ['tag.getBoolean("CampaignCompleted")','tag.putBoolean("CampaignCompleted", campaignCompleted)','this.campaignCompleted = false','!yetiDefeated||!finaleUnlocked||!eligibleArrival','campaignCompleted=true;setDirty();return true']:
 assert t in s,t
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['completed','continue','saved']:assert d['message.snowyrails.campaign.'+key]
print('Campaign completion: actual depot bounds/living arrival, shared persisted milestone, no force-load/gameplay writes, once-only celebration and login reminder')
