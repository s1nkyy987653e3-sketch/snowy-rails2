# 0.27.6 — switchable mansion lighting

OP2 commands, runnable from server console (without slash) and in-game:
/snowyrails mansion lights on|off|toggle; no argument is toggle.
Uses command source dimension's initialized route and completed start-house site.
Bounded chunk loading of the house plot, no house rebuild. Saves LightsOff in the
existing house SavedData and LIT in chunk blockstates; restart preserves state.

Custom panel replaces7 sea lanterns, cage pendant replaces3 vanilla hanging lanterns,
custom ember/log hearth replaces3 campfires. New custom geometry, warm textured
lenses and dark switched-off lenses. Off hearth keeps logs/charcoal, removes flames,
particles and crackle and ceases providing heat via heat_sources/LIT. Existing warm
shelter registration of the house is intentionally unchanged.

Existing5 floor lamps,3 table lamps, star, wall lights,105 garlands and183 boughs
have LIT(default true), zero emission when off and distinct darkened bulb materials.
Other instances outside mansion are not switched. RuralFixtureBlock LIT defaults
true even for non-light decorations; no behavior/emission change for those blocks.
No redstone auto-relighting. New placed fixtures default on.

Automatic old-house migration replaces only exact authored vanilla light states;
keeps extinguished campfire state. Cooking campfires containing items are preserved
and switched in place by command, not deleted. Deleted/modified other cells remain.
Raw schematic/NBT stays lossless; placement overlay substitutes light fixtures.
Original67 BEs become64 (3 empty campfires now non-container hearths), preserving
all furniture/storage inventories. No cooking inventory is imported from export.

Forge existing exact-house test now checks every controlled light, zero block
emission for EVERY block in plot after off, and complete restore after on. Graphical
client visuals and propagation updates need in-game verification.
