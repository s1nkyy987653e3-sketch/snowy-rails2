from pathlib import Path
import json
root=Path('src/main/java/com/snowyrails')
s=(root/'world/StartingMansion.java').read_text()
physical=s[s.index('public static boolean toggleLightsFromFixture'):s.index('private static int setLights')]
for text in ['player.isSpectator()','!player.mayBuild()','ShipInteractionReach.within','contains(route,pos)','getBoolean("Complete")','MansionLighting.controlled','getChunkNow','setLights(level,route,"toggle")']:assert text in physical,text
assert 'level.getChunk(' not in physical
assert s.count('MansionLighting.apply(level,route,on)')==1 # shared command/physical lifecycle
assert 'if(!on&&!state.getBoolean("LightsOff"))' in s and 'level.getGameTime()+600' in s
s=(root/'world/MansionStorageEvents.java').read_text()
for text in ['MAIN_HAND','isShiftKeyDown()','getMainHandItem().isEmpty()','getOffhandItem().isEmpty()','toggleLightsFromFixture','InteractionResult.SUCCESS']:assert text in s,text
assert '.requires(src->src.hasPermission(2))' in (root/'command/ModCommands.java').read_text()
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['off','on','unloaded']:assert d['message.snowyrails.mansion_switch_'+key]
 assert '30' in d['guide.snowyrails.page.0']
print('Mansion switch: local survival interaction, both hands empty, no force-load, shared heat/storage lifecycle, OP commands unchanged')
