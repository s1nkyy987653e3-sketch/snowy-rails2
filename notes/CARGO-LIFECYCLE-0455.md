# 0.45.5 — cargo access, automation, lock and persistence batch

## 1. Cargo menus and live block identity

Train storage menus previously delegated stillValid to vanilla's direct-coordinate
container reach and did not recheck custom cold/freeze incapacity. Access now requires
alive/nonremoved/nonspectator/capable player, same Level, loaded chunk, this exact BE
still registered at position, unlocked storage, inclusive8block finite eye reach in
world or shipyard/seat space. Detached same-position objects and replaced containers
cannot authorize old menus. canOpen validates before deferred loot unpacking, so a
rejected remote opening does not roll loot. Failed open no longer plays opening sound.
Real VS2 moving-client compatibility remains unverified, no claim of physics testing.

## 2. Resolved Forge ITEM_HANDLER lifetime

Forge LazyOptional invalidation alone does not prevent a consumer using a previously
resolved Java handler. Storage's real InvWrapper now checks live source, server side,
access lock and captured capability generation on read/insert/extract/validation/
modifiable-set. invalidateCaps advances generation; old resolved handlers stay revoked
even after explicit Forge capability revival. Removed/replaced/unloaded sources refuse
insert without swallowing caller stack and refuse extract. New revived handler can use
same retained cargo. Slot/count behavior otherwise remains Forge InvWrapper's.
Insertion passes a copy into InvWrapper because its empty-slot fast path can retain
input reference: subsequent extraction must not mutate the caller's original stack.
No new automation item limits, extraction costs or loot amounts.

## 3. Temporary mansion power lock without destruction

Custom storage now consults actual StartingMansion saved completion/power state for
menu and Forge automation access, rather than only initial right-click interception.
Turning lights on revokes stale menu/handler access without erasing cargo or changing
saved inventory. Lights off allows the same cargo again. Permanent survivorLocked
semantics (intentional empty protected resident storage) unchanged. This is NOT a
universal sandbox against other mods or a new lock for every vanilla container/
mechanical transport; vanilla/modded containers outside this custom BE remain unchanged.

## 4. Integration coverage for persistence and drops

Nine new Forge tests(129total): real cargo menu range/incapacity/removal;
rejected menu preserves deferred loot; real Forge handler simulated/real operations
and names/input; cached lock/removal guards; LazyOptional invalidation/explicit revival;
replacement rejects old menu/handler;27named-slot NBT relocation to different storage
variant and drained reload without refill; actual block removal drops exact37named
items once; mansion saved-state power lock revokes access but keeps saved contents.
Mansion fixture seeds completion/LightsOff via test-only reflection and restores
original route/site in finally. It tests actual lock read, not schematic generation,
physical switch click or client light rendering. No public production test bypass.
NBT relocation is a storage serialization test, not actual VS2 assembly.

## Verification

Local Python/wiring/asset checks passed. Three standalone JVM suites skipped locally
without javac; full Java17 CI49690104533 passed: build/129Forge/standaloneJVM/strictJAR/publication. Protocol26,
packet layout, recipes, fuel, balance, exact house schematic, models and recoil unchanged.
Matching0.45.5required for all participants. Graphical client, actualVS2/co-op/whole-route
and shader acceptance remain open; no additional owner check queued here.

## Published evidence

Release `v0.45.5-build.379-9d6680d`; gameplay7a5c945 + fixture9d6680d.
First CI49689049564 ran129tests:128passed. Legacy kitchen migration fixture's
MenuProbe stood at world0 rather than beside its test fridge. Moved that probe to
fixture's nearby position; all six variant/migration/NBT/drop assertions retained.
Full rerun49690104533 succeeded, including9new tests and real Forge ITEM_HANDLER.
JAR12,968,265bytes; SHA-256:
`43b12b177bd6ffcea5e6813479b4721b379dacb07639493834570c2a4ab65719`.
GitHub API asset digest matched release/CI checksum. No local redownload/signature
claim. Exactly JAR + .sha256 + .build.json. No client/VS2/whole-route certification.
