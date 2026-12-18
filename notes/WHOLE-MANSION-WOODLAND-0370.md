# 0.37.0 — repair cropped trees and add spaced complete mansion woodland

Screenshot72: floating spruce logs/leaves/fence twigs and sliced forest edges.
Causes addressed: old per-column terrain replacement accepted tree parts and
could erase parts while occupied columns stayed; native worldgen wrote trees cell
by cell with ensureCanWrite, silently cropping crowns at write/rail boundaries.

- Terrain replacement no longer treats logs/leaves as removable ground. Previously
  completed relief migration isn't rerun. WholeMansionWoodlandVersion1 runs once
  after any pending relief preparation, before player arrival.
- Whole connected spruce-component repair over field plus8block inspection skirt,
  following26-neighbor crowns out to24block safety halo, chunks preloaded27blocks.
  Remove spruce logs/leaves/fence twigs and snow sitting on removed parts together,
  never half a component. Skip components touching protected house, BEs, non-natural
  construction, unloaded region/outer halo, or >24000cells. Previously visited unsafe
  components also protect attached tails. No generic cobble/building cleanup.
- New deterministic woodland across zone:12block jittered grid, trunk minimum10,
  crowns radius<=3 so normally >=4block gaps.884candidates before clearance and
  collision rejections. Clear house10block buffer, straight railway approach18wide.
- Complete tree plan includes rooted trunk, connected layered crown, supported
  snow caps. All planned cells preflighted loaded/air-or-snow/BE-free before any
  write. No side trimming. Height10..16. Existing occupied trees/builds reject whole
  candidate. Persistent spruce foliage; no extra terrain shaping or visible paths.
- Native worldgen decoration suppressed in this bounded zone (including edge skirt)
  to prevent duplicate unmanaged/clipped trees; all local trees planted after terrain.
  Native varied spruce elsewhere now validates full radius3/height+snow volume and
  rail clearance before first trunk write rather than accepting truncated crowns.

Pure Java full-zone minimumspacing/count/approach tests; existing Forge fixture now
covers cross-chunk whole crowns, obstacle/no-partial-trunk, connected tip, whole
repair/no-side-fragments and floating leaf+snow cleanup. Static preflight/order and
smoothing no-tree-replacement tests.60Forge tests retained. No live client visuals.

One-time startup work may extend first load. Back up saves: no provenance exists
for player-placed spruce trees/logs in open terrain; natural-looking spruce pieces
away from protected buildings can be included in repair. Protected/ambiguous
components intentionally left intact rather than destructively guessed.
Weapons, Vasya, lighting, trading and mansion interior unchanged.
