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

## Published verification

Final sourceb4beea48fbb2dbfd87ecdedb055107de9847ce51 / CI50307513410
success: full build, all424source GameTest runtime markers,405unique explicit
legacy/milestone markers, JAR verification, artifact upload and release. All eight
new cases and original assertions passed. Push50307515129 was cancelled/superseded
by dispatch concurrency, not a test failure.
Release: v0.46.22-build.536-b4beea4.
JAR: snowyrails-1.20.1-0.46.22.jar,13,020,918bytes.
SHA-256: `b6e242bf42de332142330c7db36b4ad958e04a863b99acd25b18cf47d08a759d`.
CI checksum annotation matches the published GitHub JAR asset digest. Protocol27
unchanged. Back up the entire world, remove the old mod JAR and install the same
version on server and every client. No train/house recreation is required.
The guarantee targets legal result stacks and the production vanilla player-slot
layout, not malformed over-max stacks or externally replaced/custom slot behavior.
Real client prediction/correction, multiplayer/VS and full route remain unaccepted.
