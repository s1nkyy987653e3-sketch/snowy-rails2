# 0.45.0 — save/storage, train telemetry, milestones and release identity

This is one combined release across four roadmap workstreams, not a claim that
all P0/P1 client acceptance items are closed. No new mechanics or resource balance.

## 1. Storage preservation and protected inventories

TrainStorageBlockEntity.load explicitly discards previous lootTable/seed before
loading the new NBT. Reusing an entity with ordinary Items must not leave its old
unopened loot source alive and overwrite cargo on later access. Named items, slot
indices, custom container names and valid deferred loot seeds retain vanilla save
semantics. Locked containers still intentionally clear contents when configured as
survivor props (existing behavior); they now reject inserts/extracts through public
container/automation APIs as well as opening/menu validity. Otherwise hopper cargo
could be inserted but never saved, since protected props intentionally omit Items.
Existing opened menus invalidate when locked. Chunk update tags contain only lock
visual, never cargo or unopened loot table. Normal unlocked cargo/drop rules stay.
No starting-mansion light/permission code changed; that is a separate lock system.

## 2. Train save/telemetry lifecycle

Valid speeds, position, ship id/origin, fuel, controls and old ignition migration
are preserved. Nonfinite saved telemetry is normalized before use; invalid live
position updates retain the last valid coordinates, invalid speed becomes zero.
VS bridge position is checked before tick uses it for streaming. This is defensive
handling, not evidence a normal VS build emits NaNs or proof of VS physics safety.
Missing/corrupt coordinate fallback uses saved track origin/bed/minimum only, does
not request chunks or rebuild anything. Removing a train clears its engine, fuel
and cooling deadline; fresh creation already explicitly initializes starter fuel
and engine-off. A nonexistent train cannot warm a player via residual state.
Cooling deadline arithmetic saturates without signed overflow. Fuel math unchanged.
HUD accepts finite telemetry/valid ranges and clears fuel fields on disconnect.

## 3. Route flags / supplies

Public station/beacon IDs limited1..4, gate IDs1..3; invalid IDs cannot alias real
bits through Java shift modulo32(including invalid clear). Load masks only supported
bits plus opaque legacy bit0, which is preserved on disk but never addressable by
ID0. Legitimate claims, guardian defeat and completed-campaign flags retained;
never infer victory or regrant resources from malformed masks. Explicit route reset
continues to clear milestones/claims. This does not repair missing generated world
blocks or rebuild marked stations. Clothing reserve interaction explicitly rejects
incapacitation before loaded chunk/eligibility/claim path. No recipe/cost/top-up change.

## 4. Release integrity / player packaging

CI selects exact snowyrails-MC-version.jar rather than the first alphabetic archive.
Python verifier checks ZIP CRC/unique entries, expected filename, expanded JSON/TOML,
embedded snowyrails identity/version, required main class and absence of GameTest
classes. Emits .jar.sha256 and .jar.build.json with hash/size/versions/commit/runURL.
Both are uploaded with the single JAR to artifact/release, digest appears in release
notes. Neither attests gameplay, VS2 compatibility or cryptographic publisher identity.
Removed release-note claim of a certified Forge/VS combination: choose dependencies
from that VS distribution; current exact real-client matrix still unrecorded.

## Regressions / acceptance

Eight new Forge tests(expected94total): three storage(cargo/loot replacement,
automation/menu lock, private sync/deferred loot); three train(exact good save and
bad telemetry, deletion/cooling/rebuild/legacy, HUD bounds/reset); two route(invalid
indices/legitimate finale, loaded mask cleanup preserving claims/reset).
CI requires all eight success markers. New Python production-wiring regression
and synthetic ZIP verifier tests run locally and in CI. Synthetic class entries
are intentionally not real bytecode; actual Java/JAR verification remains CI.
Local Python suite passed; three standalone Java checks skipped without javac.
Full Java/Forge/release status pending at this entry. Client storage/VS2 movement,
actual network lifecycle, two-player reserve access and full route remain open.
Protected schematic/interiors and completed world builds untouched. Protocol26.
Back up; all clients/server should use0.45.0. One gameplay JAR for entire package.

## Regression caught before publication

First CI49517785719 compiled and ran94tests, but existing legacyRouteStateRoundTrips
failed because strict masking removed opaque bit0from old saves. No release was
published. Fixed loader to preserve bit0alongside legitimate bits; public ID0still
refuses access/mutation. Existing old-save test unchanged, new malformed-mask test
now also asserts opaque bit0never acts as a gameplay flag. Full rerun required.

## Verified publication

Final gameplay commit6d0ceaa(includes b3b115c); rerun49518940784succeeded:
Java17build,94headless Forge tests(89terrain/state +5campfire/beacon), required
markers including unchanged legacyRouteStateRoundTrips, strict JAR verifier and
publication. Release v0.45.0-build.357-6d0ceaa contains exactly the JAR and two
verification sidecars. JAR size12,951,680bytes; SHA-256:
`79013f3ca57782e34478bd1a483046a4ec7f36f888168fe726aa5bf1737a86b1`.
GitHub release API asset digest independently matches the checksum printed by CI
in release notes; this is metadata comparison, not a local redownload of the JAR.

https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.45.0-build.357-6d0ceaa/snowyrails-1.20.1-0.45.0.jar

All selected package blocks implemented/tested/published in one gameplay artifact;
above pending-CI entries are historical, acceptance limitations remain open.
Do not claim full1.0readiness or certified client/VS2matrix from this result.
