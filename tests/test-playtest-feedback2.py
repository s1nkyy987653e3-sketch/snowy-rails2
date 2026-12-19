from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
p=(r/'client/ShipAttachedParticles.java').read_text()
assert 'factory.invoke' not in p and 'Modifier.isPrivate' not in p
assert 'ObfuscationReflectionHelper.findField(ParticleEngine.class,"f_107293_")' in p
assert p.index('particle.setParticleSpeed')<p.index('mc.particleEngine.add(new Attached')
assert 'particle.setLifetime(24)' in p and 'particle.scale(.25F)' in p
assert 'positionToWorld(level,camera.x,camera.y,camera.z)' in p
# Do not silently reintroduce the already reported unbound particle path on a ship.
assert 'level.addParticle' not in p[p.index('}catch('):]
hud=(r/'client/StartupObjective.java').read_text()
assert 'snap.mansionHeatTicks()' in hud and 'hud.snowyrails.start.countdown' in hud
assert '(workbenchVisited||!ClientTutorial.enabled())&&!(house&&snap.cozyReason()==CozyReason.MANSION_COOLING)' in hud
brief=(r/'client/JourneyBriefing.java').read_text()
assert 'remaining=240' in brief and 'opacity(' in brief and 'ClientTutorial.enabled()' in brief
assert 'brief.snowyrails.prepare.' in (r/'client/screen/FieldGuideScreen.java').read_text()
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for k in ['hud.snowyrails.start.lights','hud.snowyrails.start.supplies','hud.snowyrails.hint.mansion_light','message.snowyrails.mansion_urgent']:assert '30' in d[k] or k.endswith('supplies')
 for stage in range(4):assert d[f'brief.snowyrails.prepare.{stage}']
 for station in range(1,4):assert d[f'brief.snowyrails.station.{station}']
print('Second playtest feedback: urgent before/after switch warning and real heat countdown; finite route briefings; Forge provider binding, controlled steam drift and no known-broken ship fallback')
