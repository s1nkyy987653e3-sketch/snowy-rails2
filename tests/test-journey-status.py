from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
p=(r/'network/SyncJourneyS2CPacket.java').read_text();sync=(r/'world/JourneyStatusSync.java').read_text()
client=(r/'client/ClientJourneyState.java').read_text();guide=(r/'client/screen/FieldGuideScreen.java').read_text();hud=(r/'client/ClientModRenderers.java').read_text()
for t in ['NetworkDirection.PLAY_TO_CLIENT','consumerMainThread(SyncJourneyS2CPacket::handle)','PROTOCOL_VERSION = "27"']:assert t in (r/'network/ModNetwork.java').read_text(),t
for t in ['stationsBuilt&=30','reservesClaimed&=14','if(!initialized)']:
 assert t in p,t
for t in ['Phase.END','Level.OVERWORLD','getGameTime()%20','getPlayerList().getPlayers()','!snapshot.equals(LAST.get(player))','PlayerLoggedOutEvent','ServerStoppedEvent','LAST.clear()']:assert t in sync,t
for bad in ['getChunk(','getBlockState(','setBlock(','setItem(','sendToServer']:
 assert bad not in sync+client+p,bad
for t in ['ClientJourneyState.clear()']:assert t in (r/'client/ClientColdEvents.java').read_text(),t
for t in ['ClientJourneyState.revision()','ClientProgressionState.revision()','ClientProgressionState.getTierCount(tier)','journey.claimed(station)','journey.crowbarClaimed()','statusText()']:assert t in guide,t
for t in ['ClientJourneyState.stationAt','int slots =','key.sneak','key.use','reserve_claimed','ClientJourneyState.mansionAt']:assert t in hud,t
assert 'dy>=-2&&dy<=StartingMansion.MAX_Y' in client
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['completed','guardian','depot']:assert d['guide.snowyrails.goal.'+key]
 for key in ['reserve_state','crowbar_state','team_set','route_unknown','claimed','unclaimed']:assert d['guide.snowyrails.'+key]
 assert d['hud.snowyrails.hint.reserve'].count('%s')==4
print('Journey status: changed-only team snapshot, client reset, partial-set refresh, truthful ending/reserve states, mapped-key station hints and exact mansion height')
