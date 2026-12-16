# 0.45.9 — first-station climb and warm-up landmarks

Player guide J -> Route for stage0 adds positions BESIDE the four existing permanent
fires on floors1/5/9/13, explains waiting for warmth restoration and not standing in
fire. Positions follow existing layout: x39, y1/17/33/49, z6 relative station. No new
fires/shelters/resources or terrain rebuild. Existing current-layout/old-save/looted/
player-edit caveat applies. Warm spots are not protection from bandits.

New generated-station integration builds actual14floor district then bounded test-only
block-collision BFS from entrance to every rest spot and interaction-distance of the
upper fixed cache. Standing body0.6x1.8, block support, cardinal transitions with at
most1block rise/drop, conservative elevated swept AABB/headroom. Uses real block
collision shapes, including actual stairs, doors and furniture. Search bound100k
reachable nodes. Does not move a player or change geometry to make route pass.
Every advertised spot is separately checked by actual server WarmthDetector for
HEAT_SOURCE and feet not in collision/fire. Cached support/clearance is per probe,
not global. Test results immutable. Helper exists only in src/test, not shipped JAR.

Two negative/sanity tests verify a wall cuts off a previously reachable corridor,
old snapshot doesn't change, clear1block jump works but low-ceiling jump is rejected.
Total3newForge(expected146total). These keep probe from trivially accepting all cells.

This establishes only this bounded geometry witness and4real heat detections. It
ignores entities, attacks, cold depletion/recovery duration, movement speed, cobweb
slowdown, hunger, fall/fire damage and button/click/line-of-sight UX. It does not
simulate sprint-jump arcs, gap jumps or parkour; conservative route model is not
Minecraft navigation AI. Cache assertion is same-height <=2block positional reach,
not proof of successful client raycast/click. It is NOT a full first-station survival
run, nor a difficulty/balance certification or proof of fuel/VS2/whole campaign.

LocalPython/assets checks passed;3standaloneJVM skipped withoutjavac. FullJava17/
146Forge/strictJAR/publication pending. Protocol26 unchanged; matching0.45.9required.
No loot/recipes/fuel/stats/models/house/recoil changed. No additional owner check queued.
