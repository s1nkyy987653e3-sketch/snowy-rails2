# 0.45.1 — player/world transition batch

## 1. Cold-state and timed warmth

Nondeath player clone preserves remaining timed warmth/rate with existing cold and
starter-gear state; death clears temporary warmth/knockdown/rescue but does not
clear received-starter flag. Both re-evaluate current environment instead of copying
cozy flags. Reusing a cold data object for legacy/empty NBT resets stale runtime/
default fields rather than inheriting its previous player's maximum/cozy state.
Knockdown countdown limited to existing100ticks. Missing/nonfinite down anchors
stay invalid through save/load; before pinning a knocked-down player, server anchors
to their current position, not a fabricated0,0. Valid old anchor coordinates persist.

Drink duration now advances once per player game tick including indoors/inactive
cold modes, so walking back into a blizzard cannot bank an hours-old ten-second
effect. Warmth is applied outdoors as before; indoors follows existing cozy recovery.
The final active source tick pays its gain before expiring(200ticks at existing rate
120/sec =1200warmth ticks, rather than199payments). Durations/rates/configured benefits
unchanged; this intentionally fixes timer behavior, not new resource balance.
Nondeath clone preserves only remaining ticks, not a fresh duration. Offline game
time is still paused. Saturating addition prevents corrupt large gauges wrapping.

## 2. Delayed medicine / energy drinks

Shared start/finish checks require living nonremoved nonspectator player in the same
level, correct nonempty item, no item cooldown and no cold/yeti incapacitation.
Finish additionally requires that exact active use stack. No benefit/cost/cooldown
on invalid completion. Existing configured healing/warmth/buffs and creative no-cost
semantics retained. Invalid direct callbacks cannot heal during knockdown or spend
an interrupted item. Village food uses vanilla completion and is unchanged. These
checks do not introduce custom use-duration skipping or a new network packet.

## 3. VS listener and train runtime isolation

Old REGISTERED_DIMENSIONS set lived for JVM lifetime and marked a dimension before
reflection/registration succeeded. A different server world with same dimension, a
recreated external registry, or a failed first registration could therefore skip
needed installation. New ListenerBindings tracks actual registry+proxy identity,
installs idempotently, retries failures, detaches owned listeners on world change,
and only removes objects it owns during cleanup. Proxies check current binding
before dispatch. Cleanup invalidates late old-world callbacks; already in-flight
external physics execution is still governed by VS's shutdown/threading contracts.

Level unload releases target/listener; server start/stop also clears binding/target/
last-tick state and all train volatile schedules/cooldowns/warnings. No SavedData,
block/ship recreation, physics gains, velocity algorithm or installed VS dependencies
changed. Reflection path still requires real VS2 verification; helper tests are not
a moving train test or a certified compatibility matrix.

## 4. Shared progression collectors

Equipment collector refuses dead/removed/spectator players and does not revoke any
previously credited team piece. Creative equipment acquisition remains supported.
Centralized collector used by periodic tick; craft hook also checks eligibility.
No recipe/stage/armor stats/gate thresholds or progression-save migration changed.

## Regression coverage / status

Eight new Forge tests(expected102total): nondeath/death clone; reused/corrupt/valid
cold NBT/anchors; exact duration/overflow; blocked+valid medicine; energy active-use/
duplicate completion; live registry world swap/late callback identity; failed registry
retry/foreign ownership cleanup; living/dead duplicate collector behavior.
Static checks production integration and exactly one source countdown before cold
mode/environment branches. No graphical client, real End return, physical VS2 world
swap, actual item-use animation or two-client progression delivery claimed.
Local Python suite passed,3standalone Java scripts skipped without javac. CIpending.
One gameplay JAR for all workstreams, protocol26. Back up; same0.45.1all players.

## Verified publication

Gameplay commit75df2c5; CI49661403718succeeded: Java17build,102headless Forge tests
(97terrain/state +5campfire/beacon), required eight new success markers, strict JAR
identity/CRC/structure verifier and GitHub publication. An earlier dispatch was
cancelled by the push/manual concurrency race before tests; this is the completed
publishing run, not a claim that a cancelled run passed.
Release v0.45.1-build.362-75df2c5 contains one JAR plus checksum/build-info.
JAR size12956461bytes, SHA-256 `8df1e19cb99e85b5d36ea12cc461d82e9e127875a5fb9e23c896a01c99de1459`.
GitHub asset digest matches the CI release-note checksum; no local redownload.
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.45.1-build.362-75df2c5/snowyrails-1.20.1-0.45.1.jar

This replaces pending-CI status above; client acceptance limits remain. One useful
later2min check: leave a working train world to the menu and reopen without closing
Minecraft; normal ignition/short movement should still work. This is proposed,
not performed. Back up first; no route or house reset needed.
