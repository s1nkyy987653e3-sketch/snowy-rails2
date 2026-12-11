# 0.38.1 — fix transparent train roof eaves

Screenshot73: one eave side disappears/looks transparent through snow/shaders.
The eave model put solid roof+snow and alpha icicles together in minecraft:translucent,
causing the whole roof edge to share alpha sorting with weather/glass (especially
MakeUp Ultra Fast). Both solid boxes already have all6faces, no cullface tags.

Switch only hull_roof_eave to minecraft:cutout, with dedicated binary-alpha copy
of icicle sprite. Preserve every originally visible ice pixel and all gaps; don't
change shared train_icicles texture or any roof geometry/orientation/placement.
No added blocks, train rebuild, ignition/engine/fuel/media/cold/woodland changes.
Existing installed eaves pick up new resource model automatically after restart.

CI regression: solid6faces in both roof/snow boxes, all4rotation variants, exact
geometry digest, copied ice alpha{0,255} and original sharedtexture digest.
Standard61Forge tests retained. No shader/client visual confirmation available.
