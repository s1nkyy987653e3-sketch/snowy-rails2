from pathlib import Path
import re
props=dict(line.split('=',1) for line in Path('gradle.properties').read_text().splitlines() if '=' in line and not line.startswith('#'))
guide=Path('docs/PLAYER-GUIDE.md').read_text();readme=Path('README.md').read_text()
version=props['mod_version'];mc=props['minecraft_version']
assert f'**{version}**' in guide and f'## Сейчас: {version}' in readme
jar=f'snowyrails-{mc}-{version}.jar'
assert jar in guide and jar in readme
for phrase in ['Java17','47.4.0','Valkyrien Skies','JCodec']:
 assert phrase in guide,phrase
for phrase in ['## 1.','## 2.','## 3.','## 4.','## 5.','полный бэкап','docs/PLAYER-GUIDE.md']:
 assert phrase in guide+readme,phrase
assert 'текущая версия описана в разделе `0.12.7`' not in readme
assert '## История ранних этапов (архив)' in readme
assert 'GLFW_KEY_J' in Path('src/main/java/com/snowyrails/client/ClientFieldGuide.java').read_text()
assert 'GLFW_KEY_F8' in Path('src/main/java/com/snowyrails/client/ClientHudToggle.java').read_text()
assert 'snowyrails:snowy_rails' in guide
assert Path('src/main/resources/data/snowyrails/worldgen/world_preset/snowy_rails.json').exists()
assert 'локально пересчитанный' in guide and 'GitHub' in guide
assert re.search(r'\b[a-f0-9]{64}\b',guide)
assert 'не защищает от холода' in guide and 'не объявлена1.0' in guide
assert 'Get-FileHash' in guide and 'sha256sum' in guide
# Local markdown links must resolve. URLs and anchors are not network-checked here.
for file in [Path('README.md'),Path('docs/PLAYER-GUIDE.md')]:
 for link in re.findall(r'\]\(([^)]+)\)',file.read_text()):
  if '://' in link or link.startswith('#'):continue
  dest=(file.parent/link.split('#')[0])
  assert dest.exists(),(str(file),link)
print('Player guide: current source version, pinned JAR name, local links, actual keys/preset, archive separation, backup and honest verification limits')
