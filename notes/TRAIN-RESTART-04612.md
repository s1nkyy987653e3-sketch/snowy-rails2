# Restart after full stop: provisional repair

The reported 0.46.11 client uses VS 2.4.11. Its logs show a registered native
listener, successful PhysShip method binding and initially nonzero commanded speed.
Later status commands repeatedly show zero with throttle 1–4, brake OFF and fuel
remaining. The user confirms engine ON. The logs do not identify the failed API.

## Identified code hazard

`driveMovingShip` publishes a fresh asynchronous target, then checks native health
in the same server tick. A fresh start has no health yet. Previously it immediately
tried fallback teleport; a failed teleport made the live tick erase the command,
zero the commanded speed and set the ship static. Thus a functioning native
listener could be starved before consuming the command. This is a plausible
explanation, NOT a confirmed diagnosis of that client.

A currently owned native listener now receives a single 150 ms opportunity per
explicit stop/start (or newly bound listener/ship). It grants no health and records
no teleport progress. After expiry the original fallback/parking policy applies;
repeated drive calls do not extend the window. Missing listeners retain immediate
fallback. Explicit stop, unload and runtime reset revoke/rearm as appropriate.
Five-second rate-limited live rejection warnings improve a subsequent client log.
No ship deletion/reassembly, saved identity change, or control reset is introduced.

## Validation

Mandatory Forge tests cover exact deadline/non-extension/rearm and the production
reflective drive/callback path across two starts with a deliberately failing
teleport API. Existing fallback and stop tests remain mandatory. These are
synthetic objects, not installed VS 2.4.11. Full client stop/restart, passenger and
sleep/wake behaviour still require testing with a backup of the user's world.

Baseline repair commit 26b8c3e: CI 50063582175 succeeded (294 mandatory Forge
checks, build and artifact verification). A further live-tick expiry/failed-fallback
regression and rate-limited diagnostics are included in the final build separately.

## Published verification

- Final source: b7ab8ffa81dd13b9513c9736c419be27bc12ea6d.
- CI 50065725081: success; build, mandatory Forge markers, JAR verification,
  artifact upload and release publication succeeded. Source contains 295 GameTests.
- Release: v0.46.12-build.485-b7ab8ff, JAR 13,009,182 bytes.
- SHA-256: 0de230f715d7abd54b3946a70cb9b4271dc85d979fc3c4ded2a4b8d707c11357;
  GitHub asset digest matches CI verification annotation and release body.
- Runs 50064813054 / 50064803506 were superseded/cancelled while isolating
  synthetic fixture disposal; 50065726492 was superseded by the manual final run.
- At publication user client restart was UNVERIFIED.
- Subsequent owner report: «все работает, продолжай [18:45 17.12.2026]»,
  following the 0.46.12 replacement/repeated-start instructions. Accept the reported
  restart regression as working in that tested client context (previous logs identify
  VS 2.4.11); do not infer full route, coop, all VS versions or JVM-restart coverage.
