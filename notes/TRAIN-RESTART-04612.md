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
