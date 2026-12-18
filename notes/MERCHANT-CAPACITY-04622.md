# Whole-result capacity before merchant Shift purchase

## Reproduced failure

Five new regression cases were first run against the unchanged 0.46.21 merchant
logic (source3faaf1d / CI50304641603). Full server compilation succeeded and421
GameTests ran:419passed, two failed:

- merchantShiftRejectsSpaceForOnlyPartOfResult: only two bread fit, while one paid
  offer produces three; the transaction changed instead of refusing intact;
- merchantRepeatedShiftStopsBeforePartialNextResult: first complete result fits,
  but the repeated Shift action also consumes a partial next trade.

Exact-fit output, a partial-space cursor click and incompatible tagged-stack
checks passed. These are real ServerGamePacketListenerImpl click tests, not a
mocked transaction or FakePlayer's no-op click callback. No failed build was
published. This reproduces a server transaction issue, not real-client latency.

The inherited vanilla MerchantMenu quickMoveStack accepts a partially successful
moveItemStackTo for its result, then continues result/offer accounting. Our NPC
must refuse an incomplete paid result, rather than simply reuse that policy.
Only the mod's SurvivorMerchantMenu is hardened; vanilla villagers and unrelated
mods' merchant menus are not patched globally.

## Fix

Before delegating a Shift transfer of result slot2 to vanilla, the server menu
requires room for the ENTIRE current result. This is checked on every invocation,
including every iteration of vanilla's repeated Shift-click purchase loop.

The pure preflight examines exactly vanilla's destination slots3..38 (main player
inventory + hotbar). It honors item/slot stack limits, slot acceptance and exact
item+NBT compatibility, combining room across compatible partial stacks/empty
slots. Armor, offhand, cursor, payment and result slots are not counted as room.
No stack copies are committed or mutated, no cost/use is charged and no item is
dropped by the preflight. If it fails, return ItemStack.EMPTY before calling
super.quickMoveStack. Authorized complete purchases still use vanilla accounting.
The override also rejects wrong/removed/ineligible owners and invalid slot indices.

This does not reserve space across arbitrary third-party callbacks or promise
rollback after exceptions. The production menu has vanilla player slots. Payment
slot Shift returns retain the existing partial movement policy (they are refunds,
not purchases); normal cursor clicks retain vanilla rules. Prices, quantities,
stock/restock, resource balance, saved data, drive/fuel and protocol27 do not change.

The client still uses its standard merchant menu and may predict a transfer the
server rejects; real client correction/feedback is not accepted by headless tests.
No new custom screen, packet or localization is introduced.

## Eight new mandatory cases

The five original cases remain unchanged. Three further tests exercise combined
room across several compatible stacks, a max16 ender-pearl output (partial denied,
exact capacity accepted), and a named damaged enchanted unstackable tool delivered
whole by Shift. All call the inherited real server click handler; prior packet,
ownership/handoff, currency, stock/reload and refund regressions remain enabled.

## Evidence

Local quick-check and diff-check pass (local Java suites require CI JDK).
Corrected sourcead0ff59e4841697dc21cc9d42f60fc970141dd5a / CI50305971243
succeeded: full build, all424source GameTest/runtime markers, JAR verification
and artifact upload. The original two assertions were not weakened. No baseline
release. Final versioned publication still requires a complete green rerun.
