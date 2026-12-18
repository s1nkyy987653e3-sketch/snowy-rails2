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
Total3newForge(146total). These keep probe from trivially accepting all cells.

This establishes only this bounded geometry witness and4real heat detections. It
ignores entities, attacks, cold depletion/recovery duration, movement speed, cobweb
slowdown, hunger, fall/fire damage and button/click/line-of-sight UX. It does not
simulate sprint-jump arcs, gap jumps or parkour; conservative route model is not
Minecraft navigation AI. Cache assertion is same-height <=2block positional reach,
not proof of successful client raycast/click. It is NOT a full first-station survival
run, nor a difficulty/balance certification or proof of fuel/VS2/whole campaign.

LocalPython/assets checks passed;3standaloneJVM skipped withoutjavac. FullJava17 CI49702307819 passed:
146Forge/standaloneJVM/build/strictJAR/publication. Protocol26 unchanged; matching0.45.9required.
No loot/recipes/fuel/stats/models/house/recoil changed. No additional owner check queued.

## Published evidence

Release `v0.45.9-build.393-2e64d75`; gameplay2e64d75. FullCI49702307819 passed
on first full run; all3new test markers required. Actual fixture annotation:
`station1Walk reachableCells=9405 warmStops=4 upperCache=reachable model=0.6x1.8_1blockJump ignoresCombatColdSpeed=true`.
Retained connected3station/12craft/3gate/3reload resource rehearsal passed as well.
JAR12,982,234bytes; SHA-256:
`c684c27fa776cffc38d14cb1f77476d4649df3b5e9ffadd4e7f1bf1cfce7558a`.
GitHub APIassetdigest matched release/CIchecksum. ExactlyJAR+.sha256+.build.json;
no local redownload/signature/client-playthrough certification claimed.
No geometry bug was demonstrated by this probe: stairs/fires were preserved, not
rewritten to satisfy it. Actual station1survival difficulty remains unverified.
