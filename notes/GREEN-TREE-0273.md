# 0.27.3 — green underside, more baubles and gifts

holiday_fir_bough no longer has two exposed oak crossbars. Continuous green needle
geometry covers the underside, with a second lower green tier; all remaining leaf
faces are green, including particle material. Every existing placed bough updates
from resources without rebuilding any tree. Added two hanging red/gold baubles
with stems and glints to each bough: four colored baubles plus one white light
per bough, instead of two colored baubles plus one white light. New spheres extend
slightly below the needle surface, rather than being hidden inside the green mass.
Tree height, silhouette, trunk/star and all existing standalone ornaments retained.

12 additional wrapped presents fit beneath the lowest canopy on the existing red
rug (original4 retained =>16 total). Four added red, four green, four gold; new
green/gold gift blocks use existing materials and physically sized gift outlines.
No furniture/walkway/tree block is replaced. Carpet floor backing remains below.

New-house placement overlay includes the gifts without modifying source schematic.
Existing completed current-site houses gain gifts once when chunks are loaded;
requires unchanged original rug cell, matching backing and intact bough above.
Player changes/containers are not overwritten and removed presents aren't respawned
on every login. Existing carpet migration runs first. No rebuild command needed.

Asset test checks green lower face and absence of oak crossbar faces. Forge tests
check all12 additions, intact canopy, old-tree upgrade and preservation of a player
replacement. No running-client visual verification performed.
