# 0.23.0 — surface artifacts, station policy and boss mechanics

Planter: hollow pot walls and recessed soil rather than two full overlapping tops.
Toilet: actual rim and recessed bowl rather than a black plane on a solid white
base top. Coplanar same-facing box faces in rural/mansion models are separated
by 0.018 model units. Rural furniture gains identifiable handles, metal fittings,
stove door/hotplate, basin drain and table crockery. Run the surface-refinement
generator AFTER the original furniture generators. These are geometry changes;
no blanket opaque/translucent rendering-mode change or shader dependency.

Spruce crowns no longer place snow on the central crown column before adding
leaves above it, and the redundant detached extra tip is removed. Loaded-chunk
repair gradually removes ONLY nonpersistent spruce leaf/snow/leaf isolated-tip
patterns near players, with any snow cap. Player persistent leaves are excluded.

Station population now only fills final-station slots. Station 1/2 merchants no
longer spawn, station 3 stays absent. Saved survivors with homes inside station
1/2/3 footprints discard when ticking, including old NoAI traders. Final station
and unrelated wayside-house survivors remain. Broad station footprint is x±150,
z±140. Does not alter villagers, bandits or wildlife entity classes.

Final-depot per-listener PA coverage enlarged to x±120,z-110..120,y±50, retaining
one notification per listener per 180 seconds and no spatial attenuation.

Yeti: 200-tick armor cycle: first 120 ticks ice armor, last 80 ticks full damage.
Armor reduces player damage to 35%; successful player hits limited to once per
4 ticks, incoming player hit capped at 18 before armor. /kill bypass preserved.
At 70% and 35% HP (one-time saved phases) and periodically afterward, a frost
wave attack gives 42 ticks of perimeter particles/roar/actionbar warning, then
rings at radii 4,8,12 separated by 10 ticks. Rings deal 7 damage near the ring,
require sight and can be jumped (>0.8 block above boss feet) or outranged. Armor
is down during the wave. No new terrain destruction, summons or regeneration.
Leap protection for slowed/frozen players remains. Phase/cycle/cooldown persist.

Assets/regression/GameTests validate the changes. In-game shader appearance and
boss balance have not been manually play-tested; screenshots should be rechecked
with the user's shader pack after update. No station rebuild is required for
model replacements, survivor removal, audio or boss mechanics.
