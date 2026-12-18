# Weapon and consumable validation

## Identified hazards and bounded changes

- Gun geometry was obtained after ammunition/durability/cooldown cost. WeaponRay
  now rejects nonfinite/zero direction, nonfinite eye/range/end and nonpositive
  range before those costs. A finite normalized server-owned ray is reused by the
  original clip/entity sweep. The VS2 clipping path was NOT replaced with a custom
  BlockGetter, and this change does not establish loaded-only weapon ray traversal.
- Gun fire now rejects active item use (including offhand use). RMB gun aim still
  uses PASS without vanilla item-use state; ordinary gunfire/aim remain available.
- Before a hit, the original gun policy lowers target invulnerability time to <=3.
  A declined hit previously left that change behind. On false acknowledgement, we
  restore the old value only if it is still exactly the submitted value. A distinct
  replacement timer from the target/protection hook is preserved. Accepted hits
  retain the existing cadence. A valid attempted shot still costs one round even
  when damage is declined; there is no refund/retry or health rollback.
- ConsumableUse previously checked active useItem identity but not current held
  identity. Between replacement and the next use tick, a detached old stack could
  still finish and grant benefits. Completion now additionally checks the current
  stack in getUsedItemHand(). It does not introduce a custom duration protocol;
  vanilla remains responsible for elapsed use time.

## Mandatory coverage and limits

Nine new Forge tests cover invalid/finite/normalized rays, rejected live aim cost,
offhand use/fire recovery, false hit acknowledgement restoration, protection-hook
replacement immunity, accepted cadence, repeated fire request cost, and detached
main-hand medicine/offhand drink completion followed by valid current-stack use.
Final versioned suite also includes endpoint-overflow coverage.

FakePlayer and a test Zombie execute the real gun ray/cost and hurt dispatch. The
Zombie records/declines/acknowledges a hit or replaces its timer; it does not prove
all real mob damage/armor, other mods' hooks, real VS2 moving-ship clipping, muzzle
animation, client latency, or multiplayer. Consumable completion is called through
real item methods after setting active use and swapping stacks, not via a complete
client animation/network-duration loop. No claim that an ordinary vanilla client
can send a standalone medicine-finish packet: the fix is server callback validation.

Local quick-check passes (three Java suites skipped without local JDK); full remote
Forge validation is required. Previous literal wiring check for <=3 iframe policy
is preserved alongside the new acknowledgement/ownership checks.

Baseline source 6f676859b4ccf293500635a4ac1df9a0cb74c6e2 / CI50160381074
succeeded: build, mandatory Forge success markers (347 source GameTests), JAR
verification and artifact upload passed. Release skipped before version bump.

## Published verification

Final source f879ed9133705384b251ac6ce17416680edf626c / CI50161686092 success:
build, mandatory Forge success markers (347 source GameTests), JAR verification,
artifact upload and release publication passed. Superseded push 50161679030 is
not a test failure. Release: v0.46.16-build.506-f879ed9.
JAR size: 13,013,773 bytes. SHA-256:
`30134c4b66910bb3987930e1a650eb1e5638326b0e90d8bed1b85b8b5156e3fa`.
CI verification annotation matches the published GitHub asset digest. Real-client
weapon/consumable/VS2 acceptance remains open; no client-shot slot-history token
was added to the intention-only fire packet.
