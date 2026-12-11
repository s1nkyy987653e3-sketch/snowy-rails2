# 0.35.1 — rounded clearing and broad smooth transition to hills/mountains

User refines0.35.0: no abrupt rectangular plain/cliff, hills/mountains retained
farther from mansion, straight rail approach must not be blocked. No added forest
or visible path requested.

Newworld relief: minimum distance to rounded house core[-151,-93]z±30 and straight
corridor[-105,-12],z[-7,5]. Quintic smootherstep across96blocks scales original
terrain height. Exactly level core/approach; original mountains at full weight
farther away. River/water influence also fades; no water carving in core. No
large rectangular early surface bypass. Only small core skips decorations.

Existing saves: versioned SoftMansionReliefVersion1 startup migration. Snapshot
all ground heights x[-338,-14],z±208 before writes, ignoring tree crowns.24 rounds
of symmetric radius6 separable box averaging soften old abrupt cuts. Blend heights
with bedY using same core/96block relief weight, fade edits out across24blocks at
outer migration boundary. Snow layers provide1/8block slope steps. No repeated
per-login grading. Existing erased relief cannot be reconstructed exactly; this
smooths current landscape and preserves distant natural hills rather than claiming
lossless restoration. House/BEs/non-natural occupied columns remain protected.
Natural player dirt/snow/logs are indistinguishable: backup recommended.

No weapon/audio/light changes. Pure Java numerical checks: straight corridor,
monotonic bounded weight steps, distant full relief,34block cliff smoothed to
<1block adjacent steps, immutable source snapshot. Forge newworld core heightmaps
and existing terrain/house/chest fixture retained. No client visual verification.
