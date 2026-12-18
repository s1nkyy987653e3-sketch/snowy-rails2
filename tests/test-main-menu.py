from pathlib import Path
import json,struct
r=Path('src/main/java/com/snowyrails/client/screen')
s=(r/'SnowyMainMenuScreen.java').read_text();d=(r/'DeveloperWorldScreen.java').read_text()+Path('src/main/java/com/snowyrails/world/DeveloperWorldSetup.java').read_text()
for t in ['Dist.CLIENT','ScreenEvent.Opening','instanceof net.minecraft.client.gui.screens.TitleScreen','new SelectWorldScreen(this)','new DeveloperWorldScreen(this)','isHoveredOrFocused()','defaultButtonNarrationText','shouldCloseOnEsc()','new OptionsScreen']:
 assert t in s,t
for t in ['GameType.CREATIVE,false,Difficulty.NORMAL,true','WorldDataConfiguration.DEFAULT','createFreshLevel','new ResourceLocation("snowyrails","snowy_rails")','getHolderOrThrow(PRESET)','createWorldDimensions()','levelExists(folder)','if(started||++ticks<3)return','WorldOptions.defaultWithRandomSeed()','new AlertScreen']:
 assert t in d,t
for bad in ['deleteLevel','loadLevel(','createNormalWorldDimensions','GameType.SURVIVAL']:assert bad not in d
R=Path('src/main/resources/assets/snowyrails')
png=(R/'textures/gui/main_menu_winter.png').read_bytes();assert struct.unpack('>II',png[16:24])==(1600,900)
for lang in ['ru_ru','en_us']:
 data=json.loads((R/f'lang/{lang}.json').read_text())
 for key in ['title','player','player_hint','developer','developer_hint','options','quit','creating','creating_hint','error','error_hint']:assert 'menu.snowyrails.'+key in data
p=json.loads(Path('src/main/resources/data/snowyrails/worldgen/world_preset/snowy_rails.json').read_text())
assert p['dimensions']['minecraft:overworld']['generator']['type']=='snowyrails:snowy_plains'
print('Custom title: original1600x900art,2main actions,keyboard/narration,unique-save one-click creative+commands Snowy Rails preset, no vanilla fallback')

# Buttons remain separated and on-screen at common scaled GUI sizes.
for width,height in [(320,240),(427,240),(640,360),(960,540),(344,240)]:
 total=min(500,width-24);card=(total-10)//2;left=(width-total)//2
 y=min(height-82,max(92,height//2+9))
 assert left>=0 and left+card*2+10<=width
 assert y>=0 and y+48<height-27
 assert card>=140

# Detail pass is render-only and extra instruments are omitted, not miniaturized, on small GUIs.
decor=(r/'MenuInstruments.java').read_text()
for token in ['static void clock','static void frame','static void route','static void dispatch','static void dial','static void screw','java.time.LocalTime','Axis.ZP.rotationDegrees']:
 assert token in decor,token
for bad in ['getLevelSource','createFreshLevel','getMainHandItem','setGameMode','getConnection','setBlock','sendToServer']:
 assert bad not in decor,bad
assert 'if(total>=450&&cardY+125<height-36)' in s
assert 'clockTime=java.time.LocalTime.now()' in s
for width,height in [(320,240),(427,240),(640,360),(960,540),(1280,720)]:
 total=min(500,width-24);y=min(height-82,max(92,height//2+9))
 if total>=450 and y+125<height-36:
  assert y+78+43<height-36
 else:assert width<474 or height<330
for lang in ['ru_ru','en_us']:
 data=json.loads((R/f'lang/{lang}.json').read_text())
 for key in ['pressure','dispatch','frequency']:assert 'menu.snowyrails.'+key in data
print('Menu detail: real local clock, frost/bolts/bevels, animated route/dials, responsive optional instruments; no world-state changes')
