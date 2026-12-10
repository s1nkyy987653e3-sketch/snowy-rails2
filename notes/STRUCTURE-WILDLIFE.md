# 0.22.1 — hostile wildlife at wayside structures

Each built explorable procedural route POI outside station/depot exclusion zones
gets one encounter as a survival/adventure player approaches within 64 horizontal
blocks. Deterministic roll: 30% one polar bear, 30% one wolf, 40% 3–5 wolves.
Uses vanilla adult models/sounds; bear health 40, wolf health 20. Vanilla melee,
new nearest-player target goal with 32-block follow range. No automatic attacks
on creative, spectator, dead or cold-knocked-down players. Angry wolves cannot
be tamed/fed through interaction. Untagged normal animals remain unchanged.

Animals spawn in a flank clearing past the structure, above terrain/snow, only in
loaded chunks with clear adult-sized collision volume. No terrain or containers
are removed. Never spawn within ten blocks of a player or on the rail corridor.
No animals at stations (220-block Z exclusion), start/depot, terminal residential
approach or distant non-explorable silhouettes. Polar bears are always solitary
per encounter, not an extra bear alongside a wolf pack.

Per-POI UUID slots in SavedData prevent respawns on approach, chunk unload, reload
or after kills. Partially placed packs retry only unfilled slots. Runtime hostile
goals are reattached on entity load via the persisted predator tag. Peaceful
prevents encounters and removes tagged predators. Ordinary animals are not
altered. Wildlife may pursue a player away from its initial structure.

Existing already-built POIs participate without rebuilding. Asset changes not
needed; all creatures retain standard Minecraft appearance and sounds.
GameTest checks deterministic encounter sizes, station exclusion, actual spawn
on snow, revisit idempotence, wolf hostility/save and creative exclusion.
