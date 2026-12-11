# 0.30.1 — attach flash to actual barrel

Previous flash/powder were free server particles placed at eye+look*.85, so they
stayed behind in world coordinates as player/camera/weapon moved. Remove both
muzzle particle sends. Keep impact dust at hit location, where it belongs.

Three firing item-model variants append a short, tapered original flash directly
to each actual muzzle face. Base item geometry and display transforms are identical;
therefore first/third person, left hand, equip lowering, aim, sway and recoil all
transform flash together with barrel. No separate velocity or world-position math.

Server successful-shot packet now includes entityId and broadcasts to tracking
players and shooter. Client tracks a2-tick override for exact held stack/UUID;
item property chooses firing variant. Reset on logout/no world, prune expired
states, stack swaps suppress old flash. Local shooter alone receives camera kick.
Protocol23 requires server and clients updated. No damage/ammo/cadence changes.
Registered old muzzle particle types/assets retained for resource/save compatibility,
but gun code never emits them. Dust still free at impact. No detached muzzle smoke.

Regression: no muzzle particle sends; firing/base element+display equality,
barrel/flash overlap and joined segments for all3 weapons, short lifetime and exact
stack checks. No graphical client available for live/shader verification.
