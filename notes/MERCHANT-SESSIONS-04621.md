# Merchant customer handoff and exact-menu retirement

## Findings

The 0.46.20 per-click eligibility fix did not establish safe customer handoff.
Three related source paths could still retire the wrong session:

- NPC aiStep/setRole closed any MerchantMenu held by a previous customer, without
  proving that menu belongs to this NPC. A stale reference could close a different
  merchant's newly opened screen.
- mobInteract cleared an invalid owner before accepting a successor, but did not
  first close the old customer's menu and return its payment slots.
- vanilla MerchantMenu.removed unconditionally calls merchant.setTradingPlayer(null).
  A late old-menu removal could clear a different newly assigned buyer.

These are server lifecycle findings, not a user-reported client/coop reproduction.

## Implementation

SurvivorMerchantMenu extends vanilla MerchantMenu and uses its existing MERCHANT
menu type, slots, offers, screen and payment-return policy. It binds the exact NPC
and buyer. Removal is customer-specific and once-only; a removed menu cannot
revive. There is no extra client screen, registry entry or wire field.

NPC retirement revokes the raw customer first, then closes ONLY a bound menu
matching this exact NPC and buyer. It is shared by invalid-customer AI cleanup,
role/load transitions and pre-handoff cleanup. It never closes an unrelated
merchant menu merely because its class happens to be MerchantMenu.

The bound menu invokes the vanilla removal/refund method within a scoped owner
context. Its unqualified setTradingPlayer(null) is ignored when the raw buyer
has already changed to a different customer. The context is restored in finally,
including nested calls/exceptions. Vanilla refund mechanics are not reimplemented,
and the getter remains a side-effect-free eligibility view as in 0.46.20.

openTradingScreen uses the bound server menu but retains standard merchant offer
sync. A refused OptionalInt.empty open releases this NPC's invisible busy owner.
A null/ineligible direct opener is ignored. This does not promise rollback after
an arbitrary external openMenu/refund callback throws or provides side effects.

Only mod-created bound menus have this cleanup contract; arbitrary externally
constructed vanilla/custom merchant menus from other mods are not claimed covered.
All ordinary production SurvivorEntity openings now create a bound menu.

Prices, stock limits/restock interval, denominations, balance, drive, fuel, recipes,
save schema and protocol27 are unchanged. Transient menu/removal context is not
saved. Death/disconnect/full-inventory drops remain vanilla policy, not insurance.

## Coverage

Nine new mandatory server GameTests exercise actual production NPC interact ->
openTradingScreen -> ServerPlayer.openMenu (with ordinary FakePlayer output
suppressed), not just manual construction:

- vanilla client menu type and exact NPC/buyer identity;
- valid current customer cannot be stolen by another buyer;
- frozen old buyer is closed/refunded before successor opens; stale cleanup and
  retained old menu do not disturb the new buyer;
- stale old NPC AI cannot close another NPC's current menu;
- old NPC role change cannot close another NPC's current menu;
- deliberately retained late old menu returns BOTH own payments, preserves a
  successor's payment/stock/ownership, and cannot refund twice;
- refused opening releases busy ownership; null direct opening is ignored;
- wrong customer cannot remove/refund someone else's menu; removed menu stays dead;
- role change closes/refunds the exact currently bound owner.

The previous thirteen real server click/selection/refund/currency/stock tests now
use the same bound menu. Their real ServerGamePacketListenerImpl handlers remain
active, not the FakePlayer no-op click handlers. No asserted refund policy was
weakened. New handoff tests run synchronous sequential server actions, not truly
parallel sockets, client synchronization, reconnect races or a real coop campaign.

## Evidence

Local quick-check/diff-check pass; local JDK suites defer to CI. Baseline
sourcecca8b5b497c2270af1d6baa93eb9b64adba8013c / CI50298959538 succeeded:
full build,416source GameTest/runtime markers, JAR verification and artifact
upload. No baseline release. Final null-opener guard/test,
versioned build and publication still require complete remote validation.
The final handoff fixture also snapshots/restores isolated route data so unrelated
station NPC cleanup policy cannot influence its synchronous aiStep assertions.

## Published verification

Final source81239ca8a3e6f944067a160895a0b0b2cc70583b / CI50300081958
success: build, all416source GameTest runtime markers,397unique explicit legacy/
milestone markers, JAR verification, artifact upload and release. Null-opener and
isolated-route fixtures passed too. Push50300083328 was cancelled/superseded by
dispatch concurrency, not a test failure. No failed baseline run for this package.
Release: v0.46.21-build.531-81239ca.
JAR: snowyrails-1.20.1-0.46.21.jar,13,020,227bytes.
SHA-256: `0d1b94e1a3a506689dabadc9a52ae8e26e04eab0af5592b8888599bdabbaacfc`.
CI checksum annotation matches the published GitHub asset digest. Protocol27
unchanged; back up the full world, remove the old mod JAR and install the same new
version on server and clients. No train/house recreation required. Real client,
concurrent socket/reconnect timing, VS and full coop campaign remain unaccepted.
