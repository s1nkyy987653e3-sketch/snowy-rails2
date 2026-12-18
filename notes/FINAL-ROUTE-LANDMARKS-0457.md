# 0.45.7 — cache directions and guardian dead-end prevention

## Playthrough-facing directions

J -> Route adds current-layout storage landmarks beside next-suit shopping list.
Station1: top14thfloor residential storage, stairs not jammed decorative elevator;
station2: actual relaxed village parcel; station3: both upper apartment caches from
actual CityLayout apartment plans. World coordinates use long additions of synced
route anchor and station offset. Same4scrollable pages/narration, no packets/world
queries/chunk loads or item writes. Guidance explains one-team reserve, both empty
hands/3slots, guardian vs suit vs depot arrival. Stage3 shows lair/depot depending
on real synced guardian state; completed state stays completed. Current layout is
explicitly NOT a scanner: looted/edited/older storage may differ. No auto refill.

CampaignLandmarks is read-only. Existing real generated3station integration now
requires every discovered fixed cache to match the displayed landmark set(count1/1/2).
Station1coordinate is intentionally tied to furnishing style2 at floor13room3 and
will fail CI if the actual generated cache moves. Other hints use live layout plans.
This is not proof of walking/stair accessibility under cold/fire or client rendering.

## Actual final-route blocker

YetiBossEntity shouldDespawnInPeaceful was already true, while ledger retained its
UUID after permanent DISCARD. Returning to Normal could leave drift permanently
blocking: no live guardian, but ledger's known ID prevented recreation forever.
Removal now notifies encounter. Only DISCARD/KILLED and only exact UUID of current
initialized undefeated route can clear record. Does not grant victory or clear wall.
Chunk unload/server unload/changed dimension keep ledger identity; absent in a loaded
entity query alone is still NOT evidence of death/missing entity. Peaceful ensure
waits without creating a repeated spawn/discard loop. Normal combat can recreate
permanently removed guardian. Actual death still marks victory first and will not
recreate defeated boss. Stats/AI/cadence/rewards unchanged. spawn helper now respects
addFreshEntity failure rather than recording an entity rejected by server/event.

This protects future definitive removal. An already orphaned legacy UUID with no
live removal callback cannot safely be erased merely because a chunk is unloaded;
no automatic repair of every historical orphan save claimed. Peaceful is not a
new alternate completion route; return to combat difficulty for guardian fight.

## Verification scope

Four new Forge tests(137total): actual discard/recreation without victory;
actual UNLOADED_TO_CHUNK retaining saved identity/no duplicate; actual peaceful
checkDespawn + ensure/no loop + recreation helper after Normal; foreign guardian
cannot erase active record. Tests swap/restore route/difficulty in finally; test-only
ledger inspection is under src/test, not shipped API. Recreation test helper bypasses
entity-ticking proximity, so does not certify natural spawn timing or real reload/drive.
Existing actual death, gate and connected survival resource chain retained/extended.
Local Python/assets/wiring checks passed;3JVM suites skipped locally without javac.
FullJava17 CI49694173501 passed: build/137Forge/standaloneJVM/strictJAR/publication. Protocol26 unchanged;
matching0.45.7for clients/server. No recipe/loot/fuel/balance/house/model/recoil changes.

## Published evidence

Release `v0.45.7-build.386-e3cdd58`; gameplaye3cdd58. FullCI49694173501 passed
on first full run. All4new guardian lifecycle markers required; connected actual
3station survival resource chain passed with all4guide cache coordinates matched.
JAR12,978,642bytes; SHA-256:
`cef124f193566d0e961e255a8a22a213d792c0799189df1c16477eac7160824d`.
GitHub APIassetdigest matched release/CIchecksum. ExactlyJAR+.sha256+.build.json;
no local redownload/signature/client certification claimed. Models, terrain, loot
and balance unchanged. Natural spawn after real travel/reload, UI rendering and
full battle/whole-route playthrough remain open client acceptance.
