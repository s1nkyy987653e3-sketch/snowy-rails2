# 0.43.3 — one guaranteed shared starter melee weapon

Station1 reserve now includes1fresh existing CROWBAR, alongside unchanged5pelts
and5fabric. No recipe/material/boss/damage/durability/loot changes. One per team,
not each player. This closes dependence on random weapon drops or spending the
same materials on required clothing and weapon. Does not claim a crowbar alone
makes the700HP boss easy or guarantees survival/durability through every playstyle.

Same deliberate local interaction as0.43.1: sneak+use unlocked station1 storage,
both hands empty. All old distance/world/stage/player/loaded-chunk guards retained.
No crate replacement, loot rolling, inventory-container reads/writes, chunk load,
world scan, item drops, teleport or administrative permission change.

Independent route NBT StarterCrowbarClaimedV1 (missing=false), saved/dirty on claim,
reset only by existing explicit route reset. Old clothing flags remain intact.
Old0.43.1/2world that already collected station1clothing can receive crowbar only,
with1empty main inventory slot. Fresh station1claim requires3empty slots for the
entire bundle. If insufficient room: no partial gift, no flag consumption. Clothing
may also still be pending if an imported save has crowbar flag only; then grants
only clothing. Separate flags allow both cases without duplicating past supplies.
Losing/breaking/transferring the crowbar never replenishes it. Other teammates
and reconnect use the same shared flag. Vanilla save/manual rollback limitations
remain as documented for station reserves; not cross-file crash atomicity.

RU/EN guide and full/given messages updated. Other stations unchanged. No packet
or protocol change. Existing arithmetic audit still reads clothing-only contents()
and stays valid; crowbar intentionally assembled separately in pending bundle.

Forge test71 covers an old built station with clothing already claimed, missing
crowbar field, full inventory failure with flag unchanged, one-slot grant of new
undamaged crowbar, every other item preserved, reload and lost-item no refill,
direct duplicate rejection, new-route/unbuilt guards, fresh two-slot capacity
failure with both claim flags untouched. Existing reserve test69 additionally
asserts fresh station1grants crowbar in third slot and once-only across team/reload.
Static tests cover production guard/flag/capacity order/localization. No real-client
interaction/full melee fight acceptance is implied by automated test results.

Remaining release work is verification, resource accessibility and packaging, not
another weapon system. A concise installation/control/backup/known-limitations
review should precede adding further content. Full route/co-op/VS2client gates in
ROAD-TO-1.0remain open; do not label1.0ready on this commit alone.
