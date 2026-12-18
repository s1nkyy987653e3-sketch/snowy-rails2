# 0.31.0 — entry decorations, gifts, bright lights and source cleanup

Photo-inspired2 stockings+1 wreath placed on verified solid entry-hall wall faces,
not glass/doorways (local22,5,16;26,5,20;21,5,20). Existing decorations retained.
All5 installed car sections removed in placement overlay/existing-house upgrade;
registry/assets kept for save compatibility, not deleted out from under old worlds.

Bough and garland block light7->15(max), still LIT conditional, off remains0 so
mansion light command/cooling/storage logic unchanged. No forced relighting.

Six registered small/medium wrapped gift models (3 colours) height7/10 pixels;
full-size models unchanged.32 authored red-rug spots directly under lowest tree
canopy receive alternating small/medium gifts; original4 large gifts retained =>36.
Former12 additional large gifts selectively upgraded, no furniture/trunk moved.

Identified exact stray dirt at template0,28,0. Remove that one above-roof block,
not foundation dirt. Remove source snow-block/layer wall cells at export edges
(z0/36,x34) above ground layer(y>=3), keep snow-covered ground/base. No broad terrain
or building-material deletion, no alteration of original schematic/NBT.

One-time FestiveRefreshVersion migration on loaded completed house, no rebuild.
Only matches unchanged source state or known former12 gift cells, skips BEs/player
replacement blocks. Does not refill loot/restart cooling/touch containers. New
builds use same overlay. Existing changed/deleted cells conservatively skipped.

Offline source/support/size tests and Forge existing-house cleanup regression,
including a diamond replacement preserved. No graphical client check performed.
