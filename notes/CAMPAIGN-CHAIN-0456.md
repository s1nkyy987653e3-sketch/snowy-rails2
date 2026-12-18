# 0.45.6 — playable progression focus: preparation + connected resource rehearsal

## Player-facing next-suit preparation

J -> Route now starts with a live next-suit list, derived from actual recipes rather
than duplicated constants. Sum only uncredited armor pieces for next tier(stage0/1/2
-> tier2/3/4). Carried uncredited armor is excluded from recrafting costs but clearly
requires equipping for actual team credit. Counts only this player's inventory,
including armor/offhand, not unopened containers or teammates. Reports held/required/
missing per material; shared credited pieces not charged again. No crafting, item
awards, claims, progression writes or C2S packets. List is immutable; refresh every
10screen ticks if counts change, plus existing team/journey revisions. Same4pages,
scroll/clipping/narration preserved. Stage3 shows guardian/depot preparation reminder,
not another armor requirement. This is a shopping aid, not a weapon/medicine sufficiency
claim or a promise that every collected item is expendable. Preserve clothing resources
until next-stage unlock. One suit unlocks team; does not equip an entire co-op group.

## Connected server resource chain

New headless test actually builds current station1/2/3 layouts at an isolated fixture
route, locates4fixed caches in loaded chunk BE maps without rolling deferred loot,
extracts through real Forge ITEM_HANDLER, claims3once-team reserves, crafts12armor
pieces in survival with WorkbenchCrafting, equips them and uses actual equipment
credit + recomputeStageUnlock. Builds3closed semaphore gates, checks actual RouteManager
blocking before suit and sync/open after. Saves/reloads inventory, progression and
route between every leg; verifies reserves cannot duplicate. Tests finale still needs
guardian victory and eligible depot arrival, then persists completion. Fixture finally
restores original route/progression SavedData references. No creative ingredients,
trades, enemy drops, RNG loot or direct recipe-cost injection. Starter clothing/actual
travel not part of fixture. The test's guardian victory is explicitly set, not a fight;
arrival eligibility evaluated without moving an actual player there. Existing boss
lifecycle/depot geometry tests remain separate. This is NOT an end-to-end client run.

Three further Forge tests: all-tier recipe totals, shared/carried/partial costs and
inventory immutability, snapshot immutability/credited/full/invalid/finale cases.
133totalForge. Structural wiring/localization checks included.

## What this closes and what it does not

Strengthens the non-RNG resource chain for one team-unlock suit at each station and
checks connected save/unlock transitions. Does NOT certify reaching the caches on foot
under cold/fire, fuel/VS2travel, actual boss ammunition/skill/survival, a whole team of
suits, physical looting UX, client rendering, shadermenu or networked co-op. Random
optional spending/loss can still deplete required materials; list warns to reserve them.
Do not mark P0 whole-route or P1 play-balance accepted based on this rehearsal alone.
No recipe/loot/fuel/enemy stats/route topology/model/house/recoil changes.

## Verification

Local Python/assets/wiring checks passed;3standaloneJVM skipped locally(nojavac).
FullJava17 CI49692111772 passed: build/133Forge/standaloneJVM/strictJAR/publication. Protocol26 unchanged;
matching0.45.6for all participants. No new owner check stacked onto earlier requests.

## Published evidence

Release `v0.45.6-build.383-8b80a47`; gameplay8b80a47. FullCI49692111772 passed
on first full run. Required marker verified; fixture annotation:
`campaignChain generatedFixedCaches=4 reserveClaims=3 survivalArmorCrafts=12 openedGates=3 reloadLegs=3 finalArrival=saved noDriveOrFight=true`.
This closes automated integration uncertainty about those actual fixed resources
funding the12progression crafts in sequence. It does NOT close whole-route gameplay.
JAR12,974,415bytes; SHA-256:
`f54310b1d25af8b16f9a7e1dd87558edd1dc6114d3e108ebfae20ca70ea5a83f`.
GitHub API asset digest matched release/CIchecksum; no local redownload/signature
claim. ExactlyJAR+.sha256+.build.json assets. OnlyJARinmods.

Next readiness priority is playable travel/combat/accessibility, not additional
unrelated hardening batches or increasing the test count for its own sake.
