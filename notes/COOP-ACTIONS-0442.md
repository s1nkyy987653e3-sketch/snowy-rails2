# 0.44.2 — co-op action and session reliability batch

## Changes

- Rescue ownership change clears previous progress and heartbeat. Repeating the
  same helper heartbeat preserves progress; explicit release clears it. An invalid
  previous helper no longer gives a replacement a nearly finished rescue.
- A new rescue target cancels the same helper's other active target in that level,
  with immediate cold-state sync. Normal client already sends release on target
  change; server now enforces the rule independently. Different helpers can still
  rescue different players. Existing valid helper retains ownership against rivals.
- Loading cold NBT or copying cold state clears live rescue session (including on
  reused data objects). Persistent cold/knockdown/starter state is not reset by this.
- Already open workbench now becomes invalid when knocked down, so custom crafting
  packets cannot bypass the existing normal interaction block while downed.
- Trader customer eligibility includes alive/not removed/not spectator/same level,
  existing eight-block radius and not downed. Stale ownership is cleared on the
  trader's server tick, not only when somebody tries interacting. Active invalid
  customer's vanilla merchant menu is closed normally so payment-slot return uses
  vanilla handling, not custom dropping/consumption. Prices/offers/restock unchanged.
- Radio/TV active runtime broadcasts are explicitly replayed after respawn as well
  as login/dimension transfer. Replay now requires an already loaded correct block,
  LIT state and allowed train power. Does not load chunks or turn devices on.
  It deliberately does not persist playback across server restart or restart an
  unloaded device. Normal tuning, media files and ignition semantics unchanged.

## Regression coverage and limits

Three new Forge tests (81 total across two suites): rescue owner/heartbeat/reset,
NBT load and clone; radio/TV replay block/LIT/type/removed/unloaded checks; trader
near/far/dead eligibility. CI requires all three successful markers. Python static
regression checks actual handler single-target wiring, downed crafting guard,
trader cleanup and respawn replay. These are not real two-client revive/merchant
or audio tests. No new full co-op/VS2/client acceptance claimed. Loaded train
power gate delegates to existing TrainPower; existing ignition tests remain.

Local Python suite passed; three standalone Java checks skipped without javac.
Full Java compilation, headless Forge tests and release require CI confirmation.
No recipes, prices, route flags, world generation, protected house or protocol26
changes. One gameplay build for this entire package. Back up before updating;
all players should use the same version.

## Verified publication

Gameplay commit d9ea85d; CI49457604962 succeeded: Java17 compilation/JAR build,
headless Forge81tests and required markers, JAR verification and release upload.
Release v0.44.2-build.346-d9ea85d contains one gameplay artifact:
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.44.2-build.346-d9ea85d/snowyrails-1.20.1-0.44.2.jar
This supersedes the pre-CI status above, not the client acceptance limits.

Optional later two-client acceptance (not performed here): knock one player down,
hold rescue, change helper and verify full fresh hold; stop/release and verify
reset; confirm opened workbench cannot craft while down; verify a disconnected/
distant customer does not permanently reserve trader; respawn near an active radio
and confirm shared playback without restarting an off TV. No need to reset a save
or rebuild a house for these checks. Keep backup before upgrading.
