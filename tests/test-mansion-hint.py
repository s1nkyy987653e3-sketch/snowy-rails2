from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'client/ClientModRenderers.java').read_text()
for t in ['mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD','ClientTrainState.isRouteInitialized()','MansionHintBounds.contains','MansionLighting.controlled','Component.keybind("key.sneak")','Component.keybind("key.use")','font.split(text','lines.size() * 10 + 8','width - 28']:
 assert t in s,t
assert s.index('mc.player.isSpectator()')<s.index('MansionHintBounds.contains')
assert s.index('ClientColdState.isKnockedDown')<s.index('MansionHintBounds.contains')
assert 'train_interact_hint' in s and 'registerAbove(VanillaGuiOverlay.CROSSHAIR.id()' in s
assert 'if(!hidden)return;' in (r/'client/ClientHudToggle.java').read_text()
b=(r/'client/MansionHintBounds.java').read_text()
assert '(long)x-originX' in b and '(long)z-originZ' in b
for bad in ['getChunk(','sendToServer','setBlock(','setEngine(']:assert bad not in s+b,bad
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 assert d['hud.snowyrails.hint.mansion_light'].count('%s')==2
print('Mansion hint: saved plot + controlled fixture only, mapped keys, standard HUD visibility, wrapping not shrinking, read-only preview')
