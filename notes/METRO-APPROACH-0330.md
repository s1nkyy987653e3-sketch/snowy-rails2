# 0.33.0 — weapon effect/audio and forest approach follow-up

Confirmed user feedback: all three muzzle flashes and mansion illumination now
work; hand kick was removed in0.32.3 and must remain removed. MakeUp Ultra Fast
shader in use; no graphical client here for shader validation.

- Shot audio restored exactly to pre0.30 pair: GENERIC_EXPLODE + FIREWORK_ROCKET_BLAST,
  same rapid/normal volumes and soundPitch multipliers. No hit chimes restored.
- Original (not copied Metro assets) barrel-local fire: white-hot core/orange rim,
  crisp80ms then200ms stippled gray smoke plume. Smoke is crossed, thin attached
  model geometry, not a free eye-position particle. Explicit baked model selector
  retained, item/slot gates retained. Repeated shots restart phases; no hand kick.
- Route uses sampled Catmull-Rom curve through same anchors, no sharp waypoint
  corners. Width varies smoothly; center compacted path/coarse dirt, irregular
  coarse-dirt shoulders transitioning into snow. ~3blocks walkable.
- Existing worlds receive separate persisted SmoothApproachPathColumn pass:
  resurface old/new corridor only at bedY, limited old path/snow/coarse surfaces,
  skip BEs/occupied blocks/edits. No mansion rebuild, no forest reset.
- Initial grading/tree budgets256->2048 columns and8->48 candidates per half-second,
  bounded by12ms shared deadline (one individual chunk load/column/tree may exceed
  it). Missing initial chunks requested one at a time to avoid indefinite stalled
  cursor. All forest still incremental to avoid one massive startup freeze.
- Existing completed forest left intact; loading still follows Minecraft chunks.
  Natural player-placed snow/dirt cannot be distinguished from generated terrain.

Static smoke/selector/audio checks; pure Java curve anchors/width tests; Forge test
extends hill/chest/relight fixture with mixed path and edited-surface preservation.
Video upload could not be downloaded (asset-host restriction); no visual claims.
