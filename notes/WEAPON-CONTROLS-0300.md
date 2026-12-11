# 0.30.0 — synchronized arms, attack/use controls and original gun effects

RMB/use becomes hold aim (V mapping remains optional alternate), LMB/attack fires.
Automatic rifle repeats requests every2 ticks while held. Semi-auto fires on click.
Client prevents vanilla attack swings/mining/use interactions while main-hand gun;
server cancels block mining and melee with held gun. Empty-payload C2S fire intention
checks live nonspectator sender, closed container and actual held main-hand GunItem.
GunItem.fire alone owns cooldown, ammunition, durability, ray and damage; no client
coordinates/targets/rate accepted. Item.use no longer fires. Automatic onUseTick
firing removed. Existing server cadence/range/damage/ammo/headshot balance retained.
Protocol22: update client and server together.

Render arms only when event's actually displayed item matches held weapon; arm
lowering uses the same event equipProgress as vanilla weapon drawing and doesn't
appear at fully lowered progress. Thus main inventory changes don't immediately
show hands ahead of old/new item. Support arm only when free, skin/sleeves retained.
Visual recoil triggered only by successful-shot S2C confirmation, not by inferred
cooldown/dry click. Decays to neutral, no direct player-angle writes, no added roll.
Existing gentle breathing/movement damped during aim and smooth FOV transition kept.

Remove vanilla flame/smoke/crit/enchanted-hit trails and hit-confirm XP/arrow chimes,
block stone-hit sound and explode/firework shot sounds. Original procedural OGG
shot/dry click (no sampled game assets) and custom registered flash/powder/dust
particles with own original sprites. No entity impact-confirm sound or sparks;
normal target hurt audio isn't globally suppressed. Tiny dust effect on block hit.

Offline controls/assets/security contracts, updated Forge automatic test verifies
RMB does not fire, authoritative fire respects cooldown and consumes exactly ammo,
creative and break behavior retained. No graphical client testing; animation timing,
hand alignment and subjective audio quality still require an in-game check.
