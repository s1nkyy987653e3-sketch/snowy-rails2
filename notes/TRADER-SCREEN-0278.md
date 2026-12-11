# 0.27.8 — original station trading catalogue

Replaces the old tinted vanilla MerchantScreen with an original 284x190 railway
interface: walnut slats, brass trim/rivets, dark green header, gentle frost edging
from HudTheme. Five visible catalogue rows: item icon/count, truncated display name,
price, selected/hover states, unavailable strike-through, proportional scroll thumb.
Wheel over catalogue or arrow keys selects/navigates. Full result/payment names and
both payment quantities are in row tooltip; stock and insufficient payment shown
below the active trade. Balance sums actual Dubles denominations in main inventory;
it is informational only, not automatic banknote change/conversion.

Use: select offer, vanilla autofill moves exact required items if available, collect
result on right. Shift-click, slot hover, carried stacks, inventory number keys,
Escape all inherited from AbstractContainerScreen. No client item creation/count
modification, purchase packet or server offer changes. ServerboundSelectTradePacket
and vanilla MerchantMenu continue authoritative payment/result/stock validation.
All3 trade and36 inventory/hotbar slots retain their actual menu coordinates.

Scope corrected: only following interaction with our SurvivorEntity trader (5sec
window, distance check); vanilla villagers/wandering traders keep vanilla UI.
Custom screen is not a MerchantScreen subtype, avoiding vanilla render overlays;
merchant offer packets populate MerchantMenu as usual. No MenuType re-registration.

Offline contract test runs in CI. Forge server tests cover unchanged economic
behavior. No graphical-client verification of screen scaling/input/tooltips done.
