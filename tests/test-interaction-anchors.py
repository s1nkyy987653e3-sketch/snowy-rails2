from pathlib import Path
r=Path('src/main/java/com/snowyrails')
menu=(r/'menu/TrainWorkbenchMenu.java').read_text()
for token in ['owner.equals(player.getUUID())','player.level() == sourceLevel','pos.immutable()','sourceLevel.isLoaded(sourcePos)','getBlockState(sourcePos).is(sourceBlock)','ShipInteractionReach.canReach']:
    assert token in menu,token
for file in ['block/TrainWorkbenchBlock.java','block/TailorStationBlock.java']:
    assert 'openWorkbench(sp, pos, 0, TITLE)' in (r/file).read_text(),file
for file in ['network/LeverScrollC2SPacket.java','train/ServerRadioManager.java','train/ServerTvManager.java']:
    s=(r/file).read_text();assert 'ShipInteractionReach.canReach' in s,file
    assert 'Math.min(directDistSq, worldDistSq)' not in s,file
s=(r/'cold/ColdEventHandler.java').read_text()
assert s.count('RescueRules.withinReach(')==2
assert 'RescueRules.recentInput(' in s
s=(r/'network/CraftRecipeC2SPacket.java').read_text()
assert s.index('!menu.stillValid(player)')<s.index('WorkbenchCrafting.tryCraft(')
print('Interactions: owner/world/block-bound workbench, shared finite ship reach and rescue heartbeat guards wired to server paths')
