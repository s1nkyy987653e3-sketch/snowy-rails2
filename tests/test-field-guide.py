from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
client=(r/'client/ClientFieldGuide.java').read_text();screen=(r/'client/screen/FieldGuideScreen.java').read_text();hint=(r/'world/PlayerGuideHints.java').read_text()
for text in ['Dist.CLIENT','GLFW.GLFW_KEY_J','KeyConflictContext.IN_GAME','GUIDE.consumeClick()','mc.screen==null','new FieldGuideScreen()']:
 assert text in client,text
for text in ['font.split','visibleLines','maxScroll()','enableScissor','GLFW_KEY_PAGE_DOWN','ClientJourneyState.goalKey','ClientProgressionState.getTierCount(tier)','getNarrationMessage','Component.keybind("key.use")','Component.keybind("key.attack")']:
 assert text in screen,text
for text in ['Player.PERSISTED_NBT_TAG','SnowyPlainsChunkGenerator.isSnowyRailsWorld','markFirstHint','sendSystemMessage','Component.keybind("key.snowyrails.guide")']:
 assert text in hint,text
for bad in ['sendToServer','setGameMode','setDeltaMovement','teleportTo','getCooldowns','setBlock','new ItemStack']:
 assert bad not in client+screen+hint,bad
assert 'setScreen' not in hint # never interrupt first login with a modal
assert hint.index('if(persisted.getBoolean(HINT))return false')<hint.index('persisted.putBoolean(HINT,true)')
for lang in ['ru_ru','en_us']:
 data=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for i in range(4):
  assert data[f'guide.snowyrails.page.{i}'] and data[f'guide.snowyrails.tab.{i}']
 for key in ['title','welcome','goal','server_warning','close']:assert 'guide.snowyrails.'+key in data
 assert '%s' in data['guide.snowyrails.welcome'] and '%s' in data['guide.snowyrails.goal']
 assert '%2$s' in data['guide.snowyrails.page.2'] and '%1$s' in data['guide.snowyrails.page.2']
for w,h in [(320,240),(427,240),(640,360),(960,540)]:
 pw,ph=min(460,w-24),min(272,h-24);top=(h-ph)//2;visible=max(1,(ph-111)//11)
 assert top+61+visible*11<=top+ph-50 and (pw-24)//4-3>=60
print('Field guide: four localized pages, rebindable key, live team objective, bounded scroll, no gameplay writes/modal login, persistent once-only hint')
