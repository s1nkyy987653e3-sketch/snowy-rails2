from pathlib import Path
r=Path('src/main/java/com/snowyrails')
trader=(r/'entity/SurvivorEntity.java').read_text()
for token in ['setRole(tag.contains("Role")?tag.getInt("Role"):ROLE_HOUSE_RESIDENT)','homePos=null','Math.min(level().getGameTime(),tag.getLong("MoneyRestock"))','this.tradingPlayer=null']:
 assert token in trader,token
fire=(r/'block/TrainFireboxBlock.java').read_text()
for token in ['PlayerActionState.isIncapacitated(player)','if(!canRefuel(data,pos))','TrainFuelLoading.load','TrainManager.syncFuelState(serverLevel,data)']:assert token in fire,token
assert 'TrainManager.addCoalFuel(' not in fire
assert fire.index('if(!canRefuel(data,pos))')<fire.index('TrainFuelLoading.load')
assert fire.count('TrainManager.syncFuelState(serverLevel,data)')==1
for name in ['ClientMuzzleFlash','ClientWeaponInput','ClientWeaponPresentation']:
 assert 'LevelEvent.Unload' in (r/f'client/{name}.java').read_text(),name
assert '!m.isPaused()' in (r/'client/ClientWeaponInput.java').read_text()
assert 'EntityLeaveLevelEvent' in (r/'client/ClientMuzzleFlash.java').read_text()
print('Trade/fuel: reused entity clears role/customer, restock clock bounded; authorized ship-space refuel, one batch sync and preserved partial policy; weapon state unload and paused input guard')

getter=trader[trader.index('public Player getTradingPlayer()'):trader.index('public MerchantOffers getOffers()')]
assert 'isTrader() && tradingPlayer != null && canTradeWith(tradingPlayer) ? tradingPlayer : null' in getter
assert 'player != null && this.isAlive()' in trader
assert 'tradingPlayer = null' not in getter and 'tradingPlayer=null' not in getter
assert 'closeContainer' not in getter and 'resetUses' not in getter
print('Merchant menu authority: every current-customer lookup rechecks live eligibility without losing raw refund owner or mutating stock')

menu=(r/'menu/SurvivorMerchantMenu.java').read_text()
for text in ['extends MerchantMenu','player==customer','if(removed||player!=customer)return','removed=true','removeTradingMenu(customer,()->super.removed(player))']:
 assert text in menu,text
for text in ['menu.belongsTo(this,previous)','new com.snowyrails.menu.SurvivorMerchantMenu','finally{removingMenuCustomer=previous;}',
             'if(player==null&&removingMenuCustomer!=null&&this.tradingPlayer!=removingMenuCustomer)return;']:
 assert text in trader,text
assert 'containerMenu instanceof net.minecraft.world.inventory.MerchantMenu' not in trader
assert trader.count('retireTradingCustomer();')==3
assert 'sendMerchantOffers' in trader and 'this.tradingPlayer=null; // A refused open' in trader
print('Merchant sessions: bound server menu keeps vanilla screen/refund logic, exact-merchant cleanup, close-once and successor-safe scoped removal, refused-open ownership released')
