# 0.27.4 — normal car proportions

Keep the five existing parked-car blocks, their positions/facing, materials and
all details. Transform the complete assembled geometry, NOT each section around
its own origin (which would cause gaps): width48->32 model pixels centered on x8,
height23->26 pixels, longitudinal world coordinates*0.9 around the front anchor.
Final overall width2 blocks, roof1.625 blocks, length~4.55 blocks including bumpers.
Tire side-face height/length ratio is now much closer to circular, rather than flat.

Matching collision shapes: two-block cross-section, per-part hood/cabin heights,
rebased front/back extents and continuous section seams, rotated for all4 facings.
No noPhysics, car block relocation, house generation/migration or interior edits.
All already placed cars update when model resources/code reload on game restart.
Still a parked decorative vehicle, not driveable.

Idempotent tools/resize-car-models.py preserves texture UVs and rejects unexpected
base model sizes. The base holiday asset generator calls it after generating the
five raw parts, so regeneration won't restore the wide/flat version.
Offline asset test checks combined width/height/length and chassis seam alignment;
Forge test checks collision width in every facing, part joins and roof height.
No running-client visual verification performed.
