from pathlib import Path
r=Path('src/main/java/com/snowyrails')
menu=(r/'client/screen/SnowyMainMenuScreen.java').read_text()
assert 'new SurvivalDifficultyScreen(this)' in menu
choice=(r/'client/screen/SurvivalDifficultyScreen.java').read_text()
for token in ['Difficulty.EASY,Difficulty.NORMAL,Difficulty.HARD','new CampaignCreationScreen(this,chosen)','minecraft.setScreen(parent)']:assert token in choice
assert 'createFreshLevel' not in choice
bench=(r/'block/TrainWorkbenchBlock.java').read_text()
assert bench.index('NetworkHooks.openScreen')<bench.index('WorkbenchOnboarding.opened(player)')
assert 'block instanceof TrainWorkbenchBlock&&player.containerMenu instanceof TrainWorkbenchMenu' in bench
assert 'if((workbenchVisited||!ClientTutorial.enabled())&&!(house&&' in (r/'client/StartupObjective.java').read_text()
assert 'StartupObjective.setWorkbenchVisited(false)' in (r/'client/ClientColdEvents.java').read_text()
for name in ['TrainDecoBlock','TrainFireboxBlock','TrainRadioBlock']:
 s=(r/f'block/{name}.java').read_text()
 assert 'level.addParticle(' not in s and 'ShipAttachedParticles.add(level,pos,' in s
p=(r/'client/ShipAttachedParticles.java').read_text()
for token in ['ObfuscationReflectionHelper.findField','f_107293_','mc.particleEngine.add(new Attached','delegate.setPos','delegate.tick()','new OffsetCamera','particleTransform','distanceSquared(anchor)>64*64']:
 assert token in p,token
assert p.index('delegate.setPos')<p.index('delegate.tick()')
print('Follow-up: explicit difficulty choice before creation, server-confirmed persistent engineer visit, generic anchored emitter particles without double engine insertion/VS transform')
