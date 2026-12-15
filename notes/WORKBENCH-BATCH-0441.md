# 0.44.1 — workbench transactions and lifecycle resynchronization

Grouped package: no per-fix micro-release. Gameplay recipes/costs/outputcounts,
route flags/balance, train movement and network protocol26 unchanged.

## Safe crafting / output capacity

Previously CraftRecipeC2SPacket consumed ingredients then inventory.add(result),
dropping overflow at the player. That is especially risky aboard a moving train.
New WorkbenchCrafting plans one entire craft on copies of all normal Inventory
slots (including armor/offhand, matching previous ingredient search). Consumes
required ingredients in the copy, merges output only with same-item+same-NBT
stacks, then fills empty MAIN inventory/hotbar slots up to item/container limits.
Freed ingredient slots count. Cannot insert output into equipment/offhand.
If any material or full output space missing: no writes to original inventory,
no drops, no progression credit. On success writes only changed slots, then marks
inventory changed. Existing server main-thread handler calls progression credit
only after success. Each of up to4shift crafts is a separate complete transaction;
earlier successful crafts stay done if next one cannot fit/afford. Creative skips
cost but still needs space, no overflow drop. No cross-file crash atomicity claim.

Empty/invalid output or nonpositive survival cost rejected without consumption.
Cost preview aggregates duplicate ingredient entries, and the copied sequential
planner also cannot underpay duplicates. Removed now-unused unsafe
TrainRecipe.consumeIngredients entrypoint to keep one mutating crafting path.
No current catalog recipe changed. Custom invalid recipe behavior is defensive,
not an assertion that the current catalog was exploitable.

UI uses the same read-only planner for selected recipe capacity and actual click,
shows localized NO ROOM, avoids sending obviously unavailable craft requests.
Server remains authoritative with menu validity, alive/removed/spectator checks,
recipe lookup/stage and transaction validation. Menu deliberately has no static
block-distance anchor to preserve the existing moving-VS2workbench behavior;
this package does not claim proximity protection for an already opened menu.

## Lifecycle consistency

Both shared progression and journey snapshot now explicitly re-send on login,
respawn and dimension change, using overworld authoritative state. Per-second
changed-only journey updates remain; a lifecycle send seeds recipient cache to
avoid immediate duplicate. Logout/server-stop cleanup preserved. No state reset
or re-grant during lifecycle events. Identical sanitized progression sync no longer
increments client revision/rebuilds guide; genuinely new mask still does. Old
world/save compatibility and claim flags unchanged; allplayers same0.44.1advised.

## Regression scope

Three new Forge tests(expected78total):
- Full/partially mergeable output inventory unchanged on failure; unlike-tag
  stacks not merged; exact merge succeeds; slots freed by ingredients accepted.
- Every current catalog recipe produces exact output with inputs removed and
  named unrelated item intact; batch3affordable attempts stops before fourth;
  duplicate-cost fixture cannot consume three iron as if it paid four.
- Creative full inventory refusal/one-slot success without spending ingredients;
  identical progression re-send does not churn revision, real partial-mask change
  does refresh. Static checks production packet->planner and lifecycle wiring.
CIexplicitly requires success markers for all3new tests. UI rendering, actual
respawn/dimension network delivery and moving VS2crafting still require a client;
these are not validated by mock inventory/state tests alone.

## Published package

Gameplay commit b6bd29b, workflow49452712233 passed build, headless Forge tests,
required per-test markers, JAR validation and publication.78Forge tests across
both test suites. Release v0.44.1-build.343-b6bd29b:
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.44.1-build.343-b6bd29b/snowyrails-1.20.1-0.44.1.jar
One gameplay artifact for all package tasks. Local Python tests passed; Java tests
executed in CI(no local javac). Graphical/VS2/multiplayer lifecycle acceptance
remains open, as above.
