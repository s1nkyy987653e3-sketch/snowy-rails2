# Post-0.46.22 preparation shopping-list audit

## Scope

Read-only CampaignPreparation planner used by J -> Route. No new production
problem identified; no item costs, unlock conditions, UI text, screen behavior,
protocol27, saved format, drive/fuel or player JAR changed. Version remains0.46.22.

Seven new mandatory server GameTests:

1. All768combinations of stage0..2, shared credit mask0..15 and locally carried
   armor mask0..15. Carried excludes already-credited bits. Material requirements
   equal the sum of recipes for only uncredited AND unheld pieces. No inventory
   changes. Both partial and fully covered sets included.
2. Split main/offhand material counts; removal immediately changes a fresh plan.
   The old immutable material-count snapshot remains unchanged.
3. Every target-tier piece, named, at final durability point and NBT-restored in
   offhand: only that exact recipe is excluded. No repair/name/wear/count changes.
4. Duplicate same-slot pieces and all armor from another tier cannot cover other
   missing slots. Unrelated dirt cannot contribute to materials.
5. Every tier with exact recipe totals is affordable; removing one unit of EACH
   material makes it unaffordable. Restoring it returns identical inventory NBT.
6. Partial team credit survives in-memory saved-data roundtrip, excludes exactly
   credited recipes, and does not invent local items or carried-piece credit.
7. Equip each full found set, collect through actual ProgressionManager.collectEquipped,
   recompute stage and NBT-roundtrip: planner advances to next tier, does not count
   old armor as next-tier pieces and stops requesting suits at finale. Repeated
   collectEquipped returns false; inventory remains unchanged. This explicitly
   exercises the real collector and stage recomputation, not the tick broadcaster.

## Interpretation and limitations

Plan.affordable means only that remaining requested material quantities are
covered. It does NOT authorize crafting or guarantee workbench proximity, output
space or unlock access. A full uncredited found set legitimately has no material
costs and is affordable; carriedMask still requests equipping. This audit does not
claim the existing generic "craft remaining pieces; equip found pieces" wording
is the ideal text when zero pieces remain to craft.

Recipe sums are derived from actual TrainRecipeRegistry, not a second balance
catalog. They detect mask filtering/count/snapshot regressions, but intentionally
follow recipe balance changes rather than rejecting any balance edit. Existing
recipe-total tests separately pin published totals. All768combinations run within
one GameTest: this is seven new test methods, NOT774new independent GameTests.

Uses GameTest mock-player inventory and synchronous production planner/collector
calls. No Minecraft client, GUI font wrapping, dynamic screen rebuild, rendering,
real player input, server packet delivery, network reorder or shared live co-op
acceptance. NBT roundtrip is in-memory, not disk/crash/JVM restart. Mock inventory
has no world-spawned player; no world saved-data replacement or client static
snapshot mutation is performed. No actual crafting or campaign travel occurs.

## Evidence

Local quick-check and diff-check pass; Java suites need remote JDK.
First six-case source6bcaa52fe4f68f25faf1b463dc3cb1c01bc6c590,
[CI50341780266](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50341780266)
succeeded:468source GameTests, build/JAR/artifact. Final collector/stage
transition sourced44698f3c4fd7072e8fa8a71cbb7aba35a27de67:
[CI50343336780](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50343336780)
succeeded, job155301389543. Build, full headless Forge suite, JAR verification
and artifact upload succeeded. Release publication skipped as intended.
Mandatory terminal verifier covers469source GameTests; workflow additionally
requires450explicit unique success markers. All seven new cases passed without
production changes. No new production defect was reproduced.
No src/main or version changes; no player update/publication requested.
