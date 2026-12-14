# 0.41.2 — targeted maintenance / optimization pass

No balance/content/visual changes; no broad removal of allegedly-unused resources.
Tracked-file audit found no .pyc/.class/.tmp/.bak/.log or __pycache__ junk; Gradle
wrapper JAR is required and retained. Docs, generator tools and pinned house
schematic retained. Removed only ignored local tests/tools Python bytecode caches;
quick-check uses python-B to avoid recreating those while running regressions.

TrainPower:3248-block scan previously allocated3248BlockPos and did a world chunk
presence check+world state lookup per block, every second. Now gets each intersecting
FULL chunk once (<=10for7x58footprint), reuses1MutableBlockPos and reads chunk states
directly. Immutable positions retained for actual world writes/packets. Key retrofit
also checks getChunkNow instead of hasChunkAt (the latter can report pending holders
which later force a wait/load through getBlockState). Same fixture bounds, cadence,
user ENABLED lamp states, media stopping and heat/fuel behavior. Empty/unloaded
chunks skipped; no persistent fixture cache that could miss replacements/unloads.

Menu: caches modversion at init; clock string once/second, not every rendered frame;
precomputes96static sin/cos values for dial ticks instead of rerunning trigonometry
per dial/frame. Fixes negative snow X modulo wrapping. Removed unused Mth/ModItems
imports and obsolete never-read lastCooldown field; aim/recoil behavior unchanged.
Muzzle effect expiry captures monotonic time once per cleanup, not once per entry.

Local quick-check discovered only13Python regressions before; now automatically
runs all32Python tests (including new maintenance) plus3pureJava suites. No new test
can silently be forgotten there. CI includes maintenance check. Resource audit
parses everyJSON and rejects duplicate keys. New Forge test65 verifies unloaded
train power causes no chunk loads, opposite negative-coordinate boundary lamps,
outside-bound lamp preserved, manual-disabled lamp survives restart, idempotent
scan/no fuel mutation. Original ignition/media/warmth/cooling tests retained.

Local:32Python tests pass;3Java suites skipped due missing localjavac, run by CI.
No FPS/TPS percentage claims: no before/after runtime profiler or graphical/VS2
client available. This is a bounded hot-path improvement, not a complete audit of
every subsystem or a guarantee all bugs are fixed.
