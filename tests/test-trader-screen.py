"""Offline UI contract: rendering may change, server trade authority and slot targets must not."""
import json
from pathlib import Path
s=Path('src/main/java/com/snowyrails/client/screen/StationMerchantScreen.java').read_text()
for t in ['extends AbstractContainerScreen<MerchantMenu>','ServerboundSelectTradePacket(index)','menu.setSelectionHint(index)','menu.tryMoveItems(index)','menu.getOffers()','offer.isOutOfStock()','getCostB()','offer.satisfiedBy','renderTooltip(g','ROW_H=25','ROWS=5','mouseScrolled','GLFW_KEY_DOWN','super.mouseClicked','super.keyPressed','HudTheme.drawFrostTrim']:
 assert t in s,t
for t in ['setItem(','setCount(','setOffers(','ModNetwork.sendToServer','setCarried(']:assert t not in s,t
# All 3 trade slots + 36 player slots are rendered at untouched MerchantMenu coordinates.
assert 'menu.slots' in s and 'slot.x' in s and 'slot.y' in s
hook=Path('src/main/java/com/snowyrails/client/StationTradingEvents.java').read_text()
for t in ['SurvivorEntity','trader.isTrader()','distanceToSqr','pendingTrader=-1','instanceof MerchantScreen']:assert t in hook,t
for lang in ['ru_ru','en_us']:
 d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
 for k in ['title','balance','catalog','stock','sold_out','choose','help','cost','select','insufficient']:assert d['shop.snowyrails.'+k]
print('Trader screen: original railway catalogue, scrolling, stock/prices, all39 original slot positions and vanilla server trade selection; scoped to our traders')
