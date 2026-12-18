# 0.38.3 — preserve snow around streamed preset rails

Screenshot75, terrain disappearing after station3 during train travel: canonical
winter preset's streamer called classic-world layTrackSegment clearCorridor=true,
deleting all blocks y+1..9 in x+-5, rewriting bed and shoulder snow. The generator
already provided track/bridges/snow; the redundant bulldozer cut generated drifts.

Canonical preset at x0/groundY now loads two track chunk columns normally then
calls existing conservative repairLoadedRails (original gravel/plank beds and
empty/snow rail cells only). No world/shoulder writes outside those2rail cells,
no forced rebuild of snow/terrain/player edits. Classic worlds and old off-axis
routes keep existing support/clearing path. This prevents further cuts throughout
the route, not only station3. Already erased terrain is not blindly reconstructed.

New Forge test beyond station3z16352 checks full snow blocks+5layer caps on both
sides survive two streaming passes, missing rail heals and diamond player block
is preserved. Existing bridge streaming test retained. Static branch check in CI.
