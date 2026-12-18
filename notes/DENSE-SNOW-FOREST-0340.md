# 0.34.0 — dense forest and snow-only opening prepared before entry

Requested: remove visible dirt path entirely, dense trees all around house, obvious
opening leading to train, no incremental visible growth after entry.

- Terrain surface now snow only; migration replaces previous dirt_path/coarse_dirt
  in exact old/current corridor at bedY, preserving non-natural blocks/BEs/occupied
  surfaces. Existing native/player natural materials remain indistinguishable.
- Trees candidates spaced5+jitter instead of7, higher9–13block spruce and wider
  forest ring5..40blocks from house. Same screen toward train. Four-block-wide
  winding snow corridor has no new trunks or canopy; canopy clipped2.2blocks from
  centerline, trunks excluded5. Entrance/house buffer preserved. Legacy trees kept.
- All approach chunk preload/grading/cleanup/trees run synchronously once via
  prepareArrival, called ServerStartedEvent for winter preset before logins, and
  login fallback for existing/custom route saves. No forest work in gameplay tick.
- Persist DenseSnowForestVersion1 after successful completion. Reconnects don't
  regenerate trees or undo edits. Completed legacy grading cursors honored; other
  unfinished columns completed. House/template source never rebuilt.
- Cost is shifted to initial startup/update: larger first load possible. Client
  chunk streaming/render distance is Minecraft behavior, cannot promise zero load.
- No weapon/audio/light/gameplay changes.60Forge tests, existing hill/relight test
  now checks snow resurfacing/edited-block preservation and dense spruce planting.
  Static checks assert startup hook, no progressive cursor tick loop, snow surface.
- No graphical-client validation of density/sightline available.
