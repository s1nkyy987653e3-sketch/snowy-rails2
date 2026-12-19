from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
load=(r/'world/StartupPreparation.java').read_text()
assert 'player.server.getTickCount()+1200' in load and 'session.token==token' in load
assert load.count('WAITING.put(')==1 and 'PlayerLoggedOutEvent' in load
cold=(r/'cold/ColdEventHandler.java').read_text()
assert cold.index('StartupPreparation.pending(player)')<cold.index('data -> tickServerPlayer')
ui=(r/'client/StartupLoading.java').read_text()
for t in ['isPauseScreen(){return false;}','stable>=10','hasChunk(center.x+x,center.z+z)','ticks>=1100','StartupReadyC2SPacket(token)']:assert t in ui,t
radio=(r/'client/audio/ClientRadioManager.java').read_text()
for t in ['sound.completed()','getSoundManager().isActive(sound)','LOCAL_TUNERS.contains(pos)','attempts>=3','STARTED_AT.put','!mc.level.isLoaded(pos)']:assert t in radio,t
sound=(r/'client/audio/TrainRadioSoundInstance.java').read_text()
assert 'this.looping = false' in sound and 'new CompletionAudioStream' in sound
heat=json.loads(Path('src/main/resources/data/snowyrails/tags/blocks/heat_sources.json').read_text())['values']
assert 'snowyrails:broken_radiator' not in heat and 'snowyrails:train_radiator' in heat
for name in ['apartment_fridge','apartment_remnants']:
 d=json.loads(Path(f'src/main/resources/data/snowyrails/loot_tables/chests/{name}.json').read_text())
 assert len(d['pools'])==2 and d['pools'][0]['rolls']['max']==3 and d['pools'][1]['rolls']==1
 assert all(e['type']=='minecraft:item' and e.get('functions') is None for e in d['pools'][0]['entries'])
cp=(r/'world/StationCheckpoint.java').read_text()
for t in ['station>previous','isStationBuilt(station)','isPassenger()','CozyReason.HEAT_SOURCE','safe(level,player.blockPosition())','Player.PERSISTED_NBT_TAG','setRespawnPosition']:assert t in cp,t
print('Playtest survival wiring: bounded token-gated loading, real chunk progress, playlist EOF/source recovery, sparse heating/remnants, safe forward-only checkpoints')
