# 0.26.1 — automatic login preparation
House preparation now runs after route initialization on EVERY player login,
not only within the new-player (<100 play ticks, no arrival flag) teleport path.
Completed plots return immediately before loading chunks; no replay, inventory
reset or teleport of returning travellers. New-player spawn behavior is retained.
Failed preparation does not consume the player's arrival marker anymore.

Natural andesite, cobblestone, clay and blue ice from our own winter generator
previously vetoed the entire plot. They now pass the natural-terrain guard.
New chunks reserve the left house foundation and a surrounding decoration margin
through the existing terrain/water/tree/detail masks. Non-natural player blocks
and all block entities still block automatic overwriting; old completed builds
and old partial-version builds remain protected. No destructive automatic upgrade.

Regression: login-preparation API (without player flags/commands) builds over all
four natural materials, repeated preparation preserves edits; generation masks
reserve the real plot. Original exact-schematic and occupied-plot tests retained.
