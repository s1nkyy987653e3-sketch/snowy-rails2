# 0.43.1 — precise one-time team clothing reserves

Closes the audited baseline clothing deficits, not the entire balance milestone.
Adds5pelts+5fabric at station1;5lining+5reinforced cloth+3wiring at2;
5membrane+3coils+5alloy at3. Recipes, ordinary random loot, enemies and POI rewards
unchanged. No full suits, extra scrap/fuel/medicine/weapons, or per-player duplication.

Claim: sneak+main-hand use, both hands empty, on existing unlocked TrainStorage
container inside a built unlocked station1–3 region. J/Route explains it. Normal
non-sneaking open remains unchanged. Empty containers and old built stations work;
not dependent on whether RNG loot was opened before upgrading. Player-placed
storage in station bounds can serve as access too: still exactly one shared grant.
No claim at mansion/train shipyard/finale, outside station bounds, from spectator,
dead/adventure(no build permission) player or beyond6blocks. Creative can test.
Interaction remains subject to Forge cancellation by other protection handlers.

Only clicked FULL chunk accessed via getChunkNow, no chunk requests, ticking world
scans or block replacement. Never reads/rolls/writes clicked container inventory or
loot table. Requires2or3empty main inventory slots and writes only those; no stack
merging, partial grants, dropping on ground or overwriting player items. Failure
leaves both player inventory and claim unchanged. Success marks shared route bit
and inventory changed in the same main-thread handler, synchronizes menus.

Route NBT ClothingReservesClaimedV1 bits1–3; missing=unclaimed for old routes,
mask sanitized on load, dirty on successful claim. Other teammates and reload
cannot repeat claim. Only existing explicit route reset clears it, not login or
station loading. Player/level saves use vanilla lifecycle; no promise of atomic
cross-file recovery from power failure/manual rollback. Independent rolling back
player/route NBT or admin new-route reset is outside ordinary once-only guarantee.

Added Forge test69: live recipe costs vs audited baseline+reserves, exact stacks,
full inventory/one free slot no partial/overwrite/consumption, unbuilt station,
second player, NBT reload, legacy marker absence, invalid station, offset bounds,
nonfinite coordinates and route reset. Static tests check actual event guards,
no container edits/force-load, localization, exact deficits from earlier audit.
Known-deficit test still describes baseline caches; new assertion covers top-up.
No graphical-client claim/old-save survival test yet. One unlock suit != all co-op
players equipped, nor replacement after item loss. Fuel/ammo audits still pending.
