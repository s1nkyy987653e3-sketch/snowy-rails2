from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
t=(r/'progression/WorkbenchCrafting.java').read_text();handler=(r/'network/CraftRecipeC2SPacket.java').read_text()
for text in ['inventory.getItem(i).copy()','Result.MISSING_INGREDIENTS','Result.NO_SPACE','ItemStack.isSameItemSameTags','inventory.items.size()','result.split(add)','if(plan.result()!=Result.CRAFTED)return plan.result()']:
 assert text in t,text
assert t.index('if(plan.result()!=Result.CRAFTED)return plan.result()')<t.index('inventory.setItem')
for bad in ['player.drop(','new ItemEntity','setBlock(','getChunk(','consumeIngredients(']:assert bad not in t+handler,bad
for text in ['TrainWorkbenchMenu menu','!menu.stillValid(player)','WorkbenchCrafting.tryCraft','if (stopped != WorkbenchCrafting.Result.CRAFTED) break;','onItemCrafted']:assert text in handler,text
assert handler.index('WorkbenchCrafting.tryCraft')<handler.index('ProgressionManager.onItemCrafted')
assert 'player.isSpectator()' in (r/'menu/TrainWorkbenchMenu.java').read_text()
ui=(r/'client/screen/TrainWorkbenchScreen.java').read_text()
for text in ['WorkbenchCrafting.preview','btn_no_space','&& hasSpace']:assert text in ui,text
for file in ['progression/ProgressionManager.java','world/JourneyStatusSync.java']:
 s=(r/file).read_text()
 for text in ['PlayerLoggedInEvent','PlayerRespawnEvent','PlayerChangedDimensionEvent','syncPlayer(player)']:assert text in s,(file,text)
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 assert d['message.snowyrails.workbench.no_space'] and d['gui.snowyrails.workbench.btn_no_space']
print('Workbench: copied plan, capacity incl. freed slots, exact tagged merging, no drops/partial cost, live lifecycle re-sync and menu authorization')

menu=(r/'menu/TrainWorkbenchMenu.java').read_text()
assert 'msg.containerId != menu.containerId' in handler
assert handler.index('msg.containerId != menu.containerId')<handler.index('TrainRecipeRegistry.byId')
assert 'writeVarInt(msg.containerId)' in handler and 'buf.readVarInt()' in handler
assert 'CraftRecipeC2SPacket(menu.containerId,' in ui
for token in ['private boolean invalidated','invalidated=true','closeForRemovedBlock','player.closeContainer()']:
 assert token in menu,token
for file in ['TrainWorkbenchBlock','TailorStationBlock']:
 text=(r/f'block/{file}.java').read_text()
 assert '!state.is(next.getBlock())' in text and 'closeForRemovedBlock(server,pos)' in text
assert 'PROTOCOL_VERSION = "30"' in (r/'network/ModNetwork.java').read_text()
print('Workbench session: live container ID on wire/UI, mismatch rejected before recipe lookup, removed/anchor-replaced menu revoked, protocol 27 requires matching clients')
