"""Client-only HUD toggle safety contract (no graphical client in CI)."""
from pathlib import Path
p=Path('src/main/java/com/snowyrails/client')
s=(p/'ClientHudToggle.java').read_text()
for token in ['RegisterKeyMappingsEvent','event.register(TOGGLE)','KeyConflictContext.IN_GAME','GLFW_KEY_F8','mc.screen==null','consumeClick()','hidden=!hidden','LoggingOut','hidden=false','Dist.CLIENT','Phase.END']:
 assert token in s,token
for token in ['FROSTBITE.id()','VIGNETTE.id()','!id.equals(ATMOSPHERE)','!id.equals(BLACKOUT)']:
 assert token in s,token
assert '.hideGui=' not in s.replace(' ','')
assert 'RenderHandEvent' not in s and 'ModNetwork' not in s
assert 'if (ClientHudToggle.isHidden()) return;' in (p/'KnockdownOverlay.java').read_text()
import json
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 assert d['key.snowyrails.toggle_hud'] and d['key.categories.snowyrails']
print('HUD toggle: client-only, rebindable, reversible; frost/warmth/hand retained; no vanilla hideGui mutation')
