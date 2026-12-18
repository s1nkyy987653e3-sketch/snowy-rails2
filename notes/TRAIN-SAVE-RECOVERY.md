# Train save and shutdown recovery (after published 0.46.12)

## Scope

The owner reported that 0.46.12 works after the stop/restart repair. That accepts
that specific client regression in the reported context, not all VS versions,
network play, a full route or process-restart coverage.

This follow-up changes defensive recovery, not the balance or normal driving:

- Nonfinite saved rail alignment is repaired as before, but now also parks the
  saved command (speed/throttle zero, brake engaged). A repaired reference must
  not itself authorize continued motion. Train ID, origin, track bounds, fuel,
  engine flag and cat UUID are preserved.
- Normalized coordinates, throttle/fuel caps, negative heat deadline and negative
  retrofit version mark SavedData dirty. Otherwise repairs could remain memory-only
  if an empty server never performs another train update before saving.
- Radio and TV runtime registries have a final ServerStopped cleanup in addition
  to dimension-unload cleanup. It does not read or write blocks, load chunks,
  send packets, or change saved train power. Runtime playback is not persisted.

## Coverage

Seven new mandatory Forge tests exercise valid save equality/clean dirty flag,
9 nonfinite axis/value combinations, persisted caps, negative cooling deadline,
valid engine-off cooling, actual drive shutdown revocation with installed SavedData,
and cross-dimension media runtime cleanup/idempotence with block preservation.
Two further mandatory tests run loaded NBT through the production level-tick handler:
a repaired alignment remains parked, while a valid moving save resumes acknowledged
fallback movement and remains stable across the subsequent NBT roundtrip.

The live-tick fixtures use FakePlayer and explicitly synthetic ship/teleport objects.
NBT roundtrip is NOT a Minecraft process restart, and the tests do not validate real
VS2 physics, sleep/wake, passenger movement, sound/video output or client HUD.

## Evidence

- Source 2693f89aef27a4484c682c82f280e2f631c555b0: CI 50080582918 success;
  build, mandatory Forge checks (302 source GameTests), JAR verification and
  artifact upload succeeded. Release publication skipped.
- Follow-up source a087285b3541a184930e030713701998804c32e1: CI 50082071511
  success; build, mandatory Forge checks (304 source GameTests), JAR verification
  and artifact upload succeeded. Release publication skipped. The two live-tick
  tests are mandatory success markers, not optional/discovered-only coverage.
- Local quick-check passed; local Java suites skipped because no JDK is installed.
- Subsequently included in published 0.46.13, CI 50087501379 success (307 source GameTests); see [release evidence](MEDIA-CHUNK-RECOVERY.md). The earlier published 0.46.12 asset is unchanged.
