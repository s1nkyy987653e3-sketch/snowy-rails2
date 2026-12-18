# Post-0.46.22 shared reserve claims audit

## Scope / unchanged behavior

Eight new server interaction cases for StationClothingReserve; no production bug
identified. No new release: player JAR remains0.46.22, protocol27. Contents,
recipe costs, empty-slot-only delivery, survival/creative access, station gates,
loot, drive/fuel and save format unchanged.

The reserve is world/team-shared, not per-player or a refill for consumed/lost
items. Station1 clothing and starter crowbar have independent persisted claims.
Stations2/3 do not grant crowbars. The give method intentionally needs enough
empty MAIN inventory slots for ALL pending stacks; compatible partial stacks,
armor and offhand slots do not substitute for empty slots. This audit does not
change that economy or introduce inventory merging/drops.

## Eight mandatory cases

1. After a successful first-player claim and RouteSavedData NBT roundtrip, a
   different player receives no duplicate; first player's inventory and clicked
   storage loot NBT remain unchanged.
2. Survivor-locked storage rejects without consuming claims or rolling loot.
   Unlocking permits the original legitimate claim.
3. Adventure mode, offhand duplicate event and ordinary nonsneaking open attempts
   cannot claim. Returning to the intended survival interaction succeeds.
4. Station2/3 actual events reject while progression-locked, then grant exact
   registered contents/counts after unlock, preserve clicked loot and never consume
   station1 crowbar claim. Repeat event cannot duplicate.
5. Both possible split station1 histories survive NBT roundtrip. Only the still
   pending clothing/crowbar is granted, using only its needed empty slots. No
   unrelated inventory mutation and no duplicated already-claimed component.
6. A capacity failure for the first player does not consume shared eligibility:
   another player with room can claim; retry by the first player changes nothing.
7. Two empty slots cannot partially accept either three-stack later reserve.
   Complete inventory, saved route and loot NBT remain unchanged on failure;
   NBT roundtrip + third empty slot permit an exact successful retry.
8. An unlocked but unbuilt station cannot grant or mutate route/inventory/loot.
   Marking it built permits delivery; crowbar flag changes only at station1.

## Fixture and claims of evidence

Actual RightClickBlock event objects sent directly to the production subscriber;
not Forge bus dispatch, client clicks or network packets. New cases reuse the
existing fixture's isolated RouteSavedData and ProgressionSavedData replacement
and restore both in close. Storage block and player cleanup also remain scoped.
Constructed second FakePlayers are always discarded in finally. Cases run
sequentially on the server thread, not concurrently; this proves shared-state
isolation, not live co-op UI, lag, reconnect races or concurrent transaction locks.

NBT roundtrip is in memory, not a full disk/JVM restart or crash-during-grant
atomicity proof. The clicked crate deliberately retains an unopened loot table:
NBT equality proves these paths do not roll/replace its contents, not the visual
client screen. Station fixtures relocate saved route origin around their crate;
these are not newly generated complete stations or a train journey.

The pure give helper is not itself a player authorization entry point: event
validation is tested separately. External arbitrary server code calling give is
outside the network/user contract. Ordinary exceptions/custom Inventory overrides
mid-grant are not rolled back and are not claimed atomic by these tests.

## Evidence

Local quick-check/diff-check pass. Remote JDK needed for Java suites.
Initial six-case source833756336dea64c0c71cfb387edac522d8aa1c2a,
CI50327448744failed1/460: later-station repeat assertion incorrectly expected
an occupied-main-hand event to be canceled after delivery had filled selected
slot0. Production correctly rejected it unchanged. Fixture now moves the granted
stack to slot10 before snapshot/repeat so the positive empty-hand prerequisite
holds. This was not a duplicate grant and no production gate was weakened.
Two additional boundary cases are included in the corrected full rerun below.
Corrected eight-case source9a59c25bcadb6ecf51b075d2edf4e98072851858:
[CI50328945975](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50328945975)
succeeded, job155251208109. Mandatory whole-source terminal verifier covers
462GameTests, with443additional explicit unique required markers. Headless
Forge tests, build, JAR verification and artifact upload passed. Publication was
skipped as intended. No production defect reproduced; no player update required.
No src/main or version-property edits.
