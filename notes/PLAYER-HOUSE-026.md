# 0.26.0 — player's actual house, not a reconstruction

Source: https://github.com/krllgnshn-creator/SnowyHouse/blob/main/snowy_house.schem
GitHub blob SHA c2ccc14eec1f6fe5a0d3f7c24b28c70699fc0e04.
Original pinned at tools/sources/snowy_house.schem. Sponge schematic v2, MC data
version3465. Dimensions35x29x37 (X,Y,Z),146 blockstates,37,555 cells and67 block
entities (60 Snowy Rails storage,4 bed halves,3 campfires). No exported entities
list and no inventory items; therefore no entity import or personal-item copying.
Only minecraft/snowyrails blocks. The entire selection, including air/snow/terrain
and a dirt block high above the roof, is retained as authored, not beautified.

Developer conversion: install nbtlib, then run tools/import-player-house.py.
Bundled runtime NBT at data/snowyrails/house/player_house.nbt; vanilla Java NBT
reader plus strict property/registry validation, no WorldEdit dependency at runtime.
The source offset/clipboard origin is not used as a teleport target (it is29
blocks above the selection). Floor layer2 is aligned to route bed height.
No rotation/mirroring or old procedural exterior/interior finishing is applied.
Every blockstate, stair shape, facing, door open state and block entity is copied.
BE positions are rebased to the destination, not the original absolute coords.

Destination x=-69..-35,z=-18..18 relative to route origin; nearest selection edge
35 blocks left of track axis. Original east-facing entrance now at x=-41,z=-1;
existing spawn x=-37,z=-1 faces it. Selection vertical extent bedY-2..bedY+26;
one supporting stone-brick course at bedY-3.35x37 columns placed in bounded pulses.
First-arrival preparation remains automatic for winter-preset new players.

Existing completed houses/edits are never auto-overwritten. Old unfinished builds
are also protected instead of resuming with a different column stride. To use
this house in an existing save, BACK UP first, then operator commands:
/snowyrails mansion replace
/snowyrails mansion replace confirm
Stand outside the entire left35x37 plot, nearby with its chunks loaded. Confirm
removes all blocks/inventories/edits within that plot and height, then copies the
export. Old right-side houses are untouched.

Validation: standard-library offline test decodes source and runtime NBT, compares
all37,555 indices,146 states and all67 block entities byte-content semantically;
Forge test compares EVERY placed cell, requires all67 real BEs, verifies the entry,
completed-site edit preservation, confirmed rebuild and refusal of occupied plot.
No in-client visual inspection; the actual source design is not replaced by our
previous room-layout/roof/airtightness assumptions.
