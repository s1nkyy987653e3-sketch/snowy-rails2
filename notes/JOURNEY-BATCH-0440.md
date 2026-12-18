# 0.44.0 — grouped journey reliability / UX package

Owner asked for several related tasks per release, not a separate JAR per tiny
change. This package covers read-only state replication, live guide progress,
reserve discovery and truthful ending, plus tighter hint bounds and regression CI.

## 1. Authoritative journey snapshot

New18byte PLAY_TO_CLIENT packet: initialized,originX,bedY,originZ,builtMask,
reserveClaimMask,crowbar,yeti,completion. Sanitizes bit masks and zeroes all fields
for absent route. Reads existing RouteSavedData only; no save-schema migration or
new client claims. Network protocol26 deliberately rejects mismatched25client.

Overworld END level tick each20ticks computes one immutable snapshot if players
exist. Sends to each server player, including other dimensions, iff changed from
that recipient's last snapshot. WeakHashMap keyed by ServerPlayer; explicit removal
on logout and clear on server stop. New login/respawn player identity gets current
state by next scheduled pulse. Same-origin explicit route reset also propagates
changed flags. No chunk lookups, coordinate-based scans, inventory writes or
per-frame network traffic. Server completion sync may lag one pulse depending
on event order. A stale client hint cannot authorize a grant; all old server
checks/once-only flags/capacity checks remain unchanged.

Client immutable snapshot+revision, cleared via existing client logout lifecycle.
Pure helper is loadable in headless tests; no Minecraft client access in packet
construction/codec or server subscriber. DistExecutor isolates client application.
Unknown snapshot does not claim reserves available: guide says not received/no
route, hints wait for initialized snapshot and built+unlocked station.

## 2. Live guide and honest final objective

Page3 adds current team Tier2/3/4counts and reserve1–3/crowbar claim flags.
Existing ClientProgressionState gets a revision so adding a piece without changing
stage refreshes open guide (old screen watched only stageLevel). Journey revision
also refreshes guide on claims/boss/completion, retaining clamped scroll. No rebuild
for an identical journey snapshot. Narration includes the same status/objective.

At finale stage: defeat guardian -> enter depot -> journey completed/freeplay.
Completed flag is durable even if an admin later changes stage; guide does not
undo saved completion. Route stage objectives before finale preserved. Claim text
says 'not claimed', not 'currently unlocked' or 'enough inventory space'.

## 3. Contextual reserve hints + accurate plot height

On existing nonlocked station storage inside built+unlocked station, overworld:
mapped sneak/use keys, both hands empty, exact required slots of remaining bundle.
Independent cloth/crowbar flags produce3/2/1/0slots at station1; stations2/3need3
or0. When done, normal-open hint instead of offering repeat claim. No new claim
input, containers, rewards or access permissions. All normal HUD hide/spectator/
knockdown/screen/linewrap behavior unchanged. No hints on locked survivor storage.

Mansion light preview now also checks synced bedY[-2..MAX_Y], alongside saved
horizontal plot. Does not have authoritative completion/build-rights flags and
remains a preview, not an action guarantee. Server still checks them.

## 4. Regression / release scope

Three new Forge tests(expected75total):18byte roundtrip/bufferconsumption,
legacyNbt/no invented progress/sanitization/reload/invalid bits; client revision,
actual saved origin/height and built stations, all pending-bundle slots, guardian/
depot/completed goals and world clear; real first/second inventory shared claim,
NBTreload/reset changes and partial suit mask revision. Existing69–72tests kept.
CIrequired marker list expanded to include modern reserve/finale/cadence tests,
not just older worldgen smoke markers. Static wiring/guard/locale regression added.

No actual two-client VS2 session, new screen screenshot or complete survival route
claimed. No balance/generation/player edits/house replacement/sound/recoil change.
Guide/README current artifact filenames and mandatory matching network versions
updated together; previous owner evidence remains scoped to0.43.3.

## Published result

Commit3142bd6, workflow49436673216 succeeded: build, Forge tests, JAR validation
and publish. Release v0.44.0-build.340-3142bd6; one gameplay artifact for the package:
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.44.0-build.340-3142bd6/snowyrails-1.20.1-0.44.0.jar
Source now contains75GameTests; new required markers are checked in CI. Local
Python checks passed; Java suites ran in CI(no local javac). Real client/co-op
acceptance remains separate, not asserted by successful server automation.
