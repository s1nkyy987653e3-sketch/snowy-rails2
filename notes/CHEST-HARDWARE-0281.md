# 0.28.1 — photo66 chest hardware

The three rural chest constructions start at front Z1, Z2 and Z0 respectively.
Inherited upgrade-script rails sat at Z-.25..0 for every construction, visibly
floating ahead of the inset wooden bodies (especially upholstered variant1).
Later generic handles also used one depth for all three versions.

Remove those rails/old generic hardware and individually attach lock plate,
keyhole, handle mounts, grip and rear hinges to actual body front/back. Grip
connects to mounts and mounts overlap body; variant2 hoops overlap trunk too.
Block IDs, facing states, random variants, container/menu/loot code untouched.
Existing placed chests update from assets, without breaking/replacing containers.
Regeneration fix runs at end of rural refinement. Connectivity regression test
floods component overlap graph from solid chest bodies and requires every metallic
component to connect. All three constructions tested. No graphical client test.
