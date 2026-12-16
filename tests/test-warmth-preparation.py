from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'cold/WarmthPreparation.java').read_text()
for token in ['COZY_WARMUP_TICKS_PER_TICK','(long)max-current','State.INACTIVE','State.DOWN','State.COLD','coolingMayEndBeforeFull','CozyReason.TRAIN_COOLING','CozyReason.MANSION_COOLING']:
 assert token in s,token
for bad in ['net.minecraft.client','setColdTimer','setBlock','getChunk','sendToServer']:
 assert bad not in s,bad
s=(r/'client/screen/FieldGuideScreen.java').read_text()
for token in ['isPauseScreen(){return false;}','ClientColdState.get(player.getId())','snap==null?null:','Objects.equals(warmth,currentWarmth())','refreshTicks%10','page==0||page==3?warmthText()']:
 assert token in s,token
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for key in ['unknown','inactive','down','cold','warming','full','short_cooling','scope','fire']:
  assert d['guide.snowyrails.warmth.'+key],key
 for key,n in [('gauge',2),('recovery',1),('cooling',1)]:
  assert d['guide.snowyrails.warmth.'+key].count('%s')==n,key
print('Warmth preparation: read-only real snapshot, bounded exact ordinary recovery, residual heat warning, missing/inactive/down states, live no-pause guide, RU/EN narration')
