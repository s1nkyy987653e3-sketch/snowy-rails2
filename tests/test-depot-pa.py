import json
from pathlib import Path
root=Path('src/main/resources/assets/snowyrails')
sound=json.loads((root/'sounds.json').read_text())['depot_public_address']['sounds'][0]
assert sound['name']=='snowyrails:depot_announcement'
assert sound['stream'] is False and sound['preload'] is True
assert sound['attenuation_distance']==48
assert (root/'sounds/depot_announcement.ogg').read_bytes()[:4]==b'OggS'
src=Path('src/main/java/com/snowyrails/world/DepotPublicAddress.java').read_text()
assert 'for(var speaker:SPEAKERS)' in src and 'level.playSound' in src
assert 'playNotifySound' not in src
assert 'now-last<PERIOD' in src
print('Depot PA: shared clock, grid broadcast, 48-block overlap, preloaded shared voice clip OK')
