# Radio / TV chunk lifecycle

## Bug and change

Block removal stops radio/TV entries, but chunk unload does not call block removal.
The static ACTIVE registry could retain those entries, allowing an old entry to
be replayed on a later login once the chunk was loaded and the block remained lit.
This violated the managers' stated unloaded-device playback lifecycle.

Both managers now handle server ChunkEvent.Unload. Only keys belonging to that
chunk in that dimension are retired through the existing stop/broadcast method.
Chunk coordinates use floor division, including negative positions. There are no
block queries/writes, chunk loads, track or engine changes in this handler.
An unloaded block's saved LIT state is deliberately not rewritten during unload;
this does not persist/resume a media session or repair every stale visual indicator.

## Coverage and limits

- Actual Forge unload event handler: matching entries removed, adjacent chunk and
  foreign dimension entries preserved, repeat unload idempotent, blocks unchanged.
- A detached LevelChunk at negative coordinates exercises the handler without
  registering/loading its source or neighbor chunks. This is a constructed event,
  not proof of live VS2 shipyard chunk streaming.
- Real radio/TV block replacement callbacks retire old entries, preserve the other
  device, and do not resurrect old filenames when a fresh block is placed.
- Previous 304-test package covers valid/repaired saves, first loaded drive tick,
  cooling deadline persistence and final cross-dimension server shutdown cleanup.
- Client packet delivery, audible stop, TV decoder cleanup, multiplayer and moving
  VS2 shipyard streaming remain unverified in a real client.

CI evidence is recorded after the complete versioned build finishes.

Baseline source 5f55bab: CI 50085817439 success, build/mandatory Forge checks
(306 source GameTests)/JAR verification succeeded. No release from that run.

## Published verification

Final source ba7cc1f735ca7389ac26d4eddd2629128ca9f8aa; CI 50087501379 success.
Build, mandatory Forge markers (307 source GameTests), JAR verification, upload
and publication succeeded. Superseded push run 50087503154 is not a test failure.
Release v0.46.13-build.492-ba7cc1f contains all preceding save-recovery changes.
JAR size: 13,010,241 bytes. SHA-256:
`dfc30b2a6b02ede8f58a376681907b6ec26bcb042383f1153da9108d8a1103c4`.
CI annotation and GitHub release asset digest agree. Real-client media playback
and live VS shipyard chunk-unload behaviour remain unverified.
