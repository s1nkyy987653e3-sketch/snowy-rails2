"""Bounded power scan, render hot-path regressions and repository hygiene."""
from pathlib import Path
import subprocess
root=Path('src/main/java/com/snowyrails')
power=(root/'train/TrainPower.java').read_text()
assert 'getChunkNow(cx,cz)' in power and 'new BlockPos.MutableBlockPos()' in power
assert 'chunk.getBlockState(cursor)' in power and 'hasChunkAt(' not in power
assert 'getChunk(' not in power and 'p.immutable()' in power
# Chunk partition visits the same3248cells once at positive, negative and boundary origins.
for ox in [-33,-17,-16,-15,-1,0,1,15,16,17,33]:
 for oz in [-33,-17,-16,-1,0,1,15,16,33]:
  loX,hiX,loZ,hiZ=ox-3,ox+3,oz-27,oz+30
  visited=[];chunks=0
  for cx in range(loX//16,hiX//16+1):
   for cz in range(loZ//16,hiZ//16+1):
    chunks+=1
    for x in range(max(loX,cx*16),min(hiX,cx*16+15)+1):
     for y in range(8):
      for z in range(max(loZ,cz*16),min(hiZ,cz*16+15)+1):visited.append((x,y,z))
  assert len(visited)==len(set(visited))==3248 and chunks<=10
screen=(root/'client/screen/SnowyMainMenuScreen.java').read_text()
render=screen[screen.index('@Override public void render('):]
assert 'ModList.get()' not in render and 'Math.floorMod' in screen
instruments=(root/'client/screen/MenuInstruments.java').read_text()
dial=instruments[instruments.index('static void dial('):instruments.index('static void frame(')]
assert 'Math.sin(' not in dial and 'Math.cos(' not in dial
assert 'String.format' not in instruments
assert 'lastCooldown' not in (root/'client/ClientWeaponPresentation.java').read_text()
assert 'for test in tests/test-*.py' in Path('tests/quick-check.sh').read_text()
tracked=subprocess.check_output(['git','ls-files'],text=True).splitlines()
for path in tracked:
 assert not path.endswith(('.pyc','.class','.tmp','.bak','.log')),path
 assert '__pycache__/' not in path,path
assert 'gradle/wrapper/gradle-wrapper.jar' in tracked # dependency, not junk
print('Maintenance: exact power-scan bounds/<=10chunk lookups, no force-load, cached menu hot paths, auto-discovered tests, no tracked scratch files')

# Reject silently shadowed JSON keys as well as malformed resources.
import json
def unique_keys(pairs):
 result={}
 for key,value in pairs:
  assert key not in result, 'Duplicate JSON key: '+key
  result[key]=value
 return result
for resource in Path('src/main/resources').rglob('*.json'):
 try:json.loads(resource.read_text(),object_pairs_hook=unique_keys)
 except Exception as exc:raise AssertionError(str(resource)+': '+str(exc))from exc
print('All JSON resources parse without duplicate keys')
