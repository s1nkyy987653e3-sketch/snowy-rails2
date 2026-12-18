# 0.45.2 — trading reload, refuel authority/batching and weapon session cleanup

## 1. Merchant lifetime / persistence

Audit confirmed old specialist depot roles are intentionally migrated to ordinary
residents. Do NOT re-enable them or change Vasya's station3identity/position/looks.
Station-trader MoneyOffers already persisted; now reused/missing-role entity loads
cannot inherit a previous trader's role/customer/home. Role changes detach transient
customer and close vanilla merchant menu normally. Partial home tags do not retain
previous home. Prices/offer uses/metadata are round-trip tested rather than rebuilt.
Corrupt future restock clock clamps to current game time on load (does not give
free immediate restock). Valid elapsed clock preserved;6000tick interval unchanged.
Station-specific drinks and offers unchanged. No trader spawning/UUID policy changed.

## 2. Refuel authorization

Block interaction refuses removed/dead/spectator/incapacitated player. A firebox
must be aboard an existing train's authored bounds in ship/block coordinates,
matching existing TrainPower.aboard semantics. Detached placed block cannot refill
remote train or consume fuel into nonexistent train data. Localized refusal explains
no fuel spent. Not an absolute block-position world reach replacement; vanilla/VS
block use still owns reach. Additional onboard firebox remains eligible; no geometry
changes or one-block-only anchor added. Engine-off loading remains allowed.
TrainManager.addCoalFuel also returns0for nonexistent train/nonpositive amount.

## 3. One fuel operation / publication

TrainFuelLoading executes the prior loop policy in memory then writes coal once,
shrinks the held stack once and publishes one train-state update per successful
interaction. Previously each item in shift stack called addCoalFuel/sync. Threshold
warnings and lit-state publication run once after final state; sounds/UI unchanged.
The old first-item partial fill and subsequent half-item-space cutoff are deliberately
preserved, including creative no-cost behavior. No new fuel value/capacity/efficiency
or promise of lossless overflow. Seed/template/world fuel supply untouched.

## 4. Client weapon world lifetime

World unload immediately clears muzzle/smoke records, auto-fire scheduling, aim/
recoil and held-item references, in addition to logout cleanup. Entity departure
removes its flash record. Paused input cannot send new fire intent. No changes to
shot cadence, upward recoil, hand transforms, legacy sounds or280msmodel effect.
Actual visual transition timing still needs a client; static event wiring is not
an ADS/shader/VS2test. No new server/client packets; protocol26.

## Tests / limits

Five new Forge tests(expected107total): station offers/uses/future restock clock;
reused entity/customer/retired-role migration; ship-space firebox eligibility;
336fuel scenarios(value/capacity/count/batch/creative combinations=4*7*3*2*2=336)
matching original loop and costs; no-consumption for absent/full/invalid loading
plus fuel save roundtrip. Static regression checks actual integration/publication/
client event wiring. Test scenarios are not336separate GameTests or client launches.
Local Python suite passed; three Java scripts skipped without javac. Full Java CI
and publication pending. Existing client/co-op/full-route acceptance remains open.
Back up; same0.45.2on all clients/server; one JAR plus verification sidecars.

## Verified publication

Gameplay commit3d593e0, CI49664967301succeeded: Java17build,107headless Forge
tests(102terrain/state +5campfire/beacon), required new markers, strict JAR checks,
sidecar generation and publication. Release v0.45.2-build.365-3d593e0:
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.45.2-build.365-3d593e0/snowyrails-1.20.1-0.45.2.jar
JAR size12959331bytes; SHA-256 `d1a41d9a84bafd1a5a1fd3a79abd6059459bbc605e5e5398ac7cdd57bdadfc07`.
GitHub API asset digest matches CIrelease-note checksum; no local redownload.
One gameplay JAR plus .sha256/.build.json. This supersedes pending-CI status, not
client/VS2acceptance limits. No new manual check requested while previous same-JVM
world-reopen train check remains unconfirmed.
