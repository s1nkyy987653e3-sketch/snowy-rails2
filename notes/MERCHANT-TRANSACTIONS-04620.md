# Live merchant-menu authorization and real server transaction regressions

## Failure window

SurvivorEntity checked customer eligibility on interaction and in aiStep, but
getTradingPlayer returned the raw owner regardless of current eligibility. Vanilla
MerchantMenu.stillValid uses getTradingPlayer identity, including in the vanilla
server click handler. A prepared trade could therefore remain authorized after
freeze/knockdown, movement, player death/removal or merchant removal until NPC
cleanup ran. This is a server path issue; no real-client exploit is claimed.

getTradingPlayer now exposes the current owner only while the entity is a trader
and canTradeWith(owner) still passes. The getter is side-effect-free and retains
the private raw owner for aiStep/menu-removal cleanup and payment return. It does
not spend items, restock, close menus, modify offers, or create a custom menu type.
The canTradeWith predicate also accepts null safely (false). Eight-block entity
range, world identity, player life/spectator/incapacitation policies are unchanged.

If eligibility recovers before any menu closure, the pending owner can use the
menu again; this is not permanent invalidation or a cryptographic replay nonce.
Once vanilla menu removal clears ownership, an old menu cannot authorize trades.
The surrounding vanilla container ID gate is retained unchanged.

No prices, offers, currency denominations, stock limits/restock interval, crafting,
train drive/fuel, saved-data schema, screen or network packet layout changes.
Protocol remains27. Server and clients should use the same mod version.

## Test approach

Forge 1.20.1 FakePlayer installs a private FakePlayerNetHandler whose
handleContainerClick AND handleSelectTrade implementations are no-ops. Calling
those would not prove server validation. The tests instead construct a real
ServerGamePacketListenerImpl subclass with only outbound send methods silenced;
the inherited click/selection handlers execute their real vanilla logic on the
server thread against a real MerchantMenu, SurvivorEntity and payment/result slots.
Positive tests prove these handlers are active and actually consume/produce items.
This is not a socket/client synchronization or latency test.

Thirteen new mandatory GameTests cover:

- real repeated paid bread purchases, exact uses/cost/output and empty-payment replay;
- prepared-result packets rejected before any NPC aiStep for freeze, knockdown,
  distant/dead/removed customers and removed merchant;
- exact existing eight-block boundary and recovery before cleanup;
- old customer ownership and wrong container ID;
- full inventory shift-trade, then retry without lost money/uses;
- two named payment stacks returned once by actual aiStep-driven close after freeze,
  with a second removal unable to duplicate payment;
- all six denomination-exchange directions through actual result clicks;
- final available stock sale, no replay/spending once exhausted, and preserved uses/prices on reload;
- a two-cost offer requiring both payments and preserving a named damaged tool;
- real selection packet rejected while frozen before it can move notes from the
  inventory, with the valid selection preparing the existing coal offer on recovery.

Fixtures use actual server players/menus and entity instances but no real network
or physically loaded merchant NPC. Currency/stock balance and client interaction
acceptance remain separate. Existing save/restock/station UUID tests continue.

## Evidence

Local quick-check/diff-check pass; local JDK suites defer to CI.
Initial source387623c / CI50294609188 compiled and ran405tests:404passed,
one fixture assertion failed (deadAndRemovedCustomersCannotTakePendingMerchantResult).
The fixture used Player.discard(), which correctly closes the vanilla menu and
returns/drops payment, then compared the state to BEFORE that lifecycle change.
The test now deliberately retains the pending menu and marks the player removed
via setRemoved(UNLOADED_TO_CHUNK), checking that a packet cannot use that reference.
It no longer mistakes legitimate removal/close effects for effects of a later click.
No production assertion or guard was weakened. This removed-reference test is not
proof of a full real-player chunk-unload sequence. No release came from this run.
The selection-packet case and actual aiStep refund strengthening await the rerun.

Corrected baseline source565a538d0d6f41da6d58c3941e51b494368edf1c /
CI50295618618 succeeded: build, all406source GameTests and runtime markers,
JAR verification and artifact upload. The selection packet and actual aiStep
refund cases passed. Versioned release and the extra stock/reload case require
a complete final run before publication.
