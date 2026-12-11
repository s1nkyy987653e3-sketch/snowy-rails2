# 0.37.1 — only randomize tree positions

User explicitly requests no unrelated changes. Replace row/jitter layout with
fixed-seed random rejection scatter: coordinates chosen independently across zone,
accept only>=10block trunk distance. Same house/straight approach exclusion, same
complete tree shape/preflight, same terrain, same repair behavior for fresh worlds.
Target780candidates,100000attempt bound. Spatial buckets accelerate distance tests
but do not place trees on bucket centers. Saved deterministic pattern prevents
reconnect drift. No terrain/weapon/Vasya/trade/audio changes.

For0.37.0 saves: separate RandomMansionWoodlandVersion1 relocation only. Reconstruct
old26x34grid coordinates and exact generated tree plan (same seed/height). Remove
only intact matching trunks/persistent leaves/snow; ignore naturally updated leaf
distance/snow thickness, remove supported weather-added snow to avoid floaters.
Modified/non-matching trees remain. No broad repairComponent scan, no resculpting,
no rerun of SoftMansionReliefVersion. New worlds flag random layout at first forest
creation and skip relocation. Ground untouched by this relocation.

Tests: all candidate pair distances, >600candidates, >180unique X and >220unique Z
(no narrow rows); Forge modified-tree preservation, intact tree removal, extra snow
removal and terrain invariance. Existing full-crown/chunk/obstacle tests retained.
No client visual verification. Backup recommended before one-time tree relayout;
intact old generated-shape copies cannot be distinguished from player copies.
