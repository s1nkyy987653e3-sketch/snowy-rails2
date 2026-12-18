# 0.46.23 — integrated preparation for owner playtest

## What this package does

One gameplay build and one owner-facing checklist, following the request to stop
splitting every small verification into another continuation. This is NOT1.0 and
NOT a claim that a real client, VS2 journey or co-op was run in the sandbox.

### Actionable route guide

J -> Route now includes a read-only departure panel using the existing
SyncTrainDataS2CPacket fields. Distinguishes no received data from a confirmed
absent train via ClientTrainState.hasSnapshot. Displays fuel units, selected
throttle, brake and signed COMMAND speed in km/h. Chooses a conservative next
step: wait / no train / assembly-or-bridge unconfirmed / refuel / brake / throttle /
check key. Never calls the engine "on", physics "healthy", train "stationary" or
journey "safe" based on these fields. Existing packet has no engine-key bit or
physical velocity. Loaded-ship/native-ack are also unknown. Fuel units are not
travel-time predictions. The panel refreshes with the guide's existing10screen-tick
poll on change and participates in narration/scroll layout. Initialized waiting
plan keeps pre-init narration safe; double conversion avoids float overflow during
speed formatting. No new packet/channel/command or world state change.

CampaignPreparation.Plan.actionKey distinguishes gather, craft, equip-only,
pending stage sync and finale. Full found suit no longer gets the generic craft
instruction. Partially found suits still retain the equip reminder plus gathering
or crafting action. Existing empty/missing inventory behavior is not changed.

### Client transition/input cleanup

ClientTrainEvents resets target/partial wheel delta on ClientLevel unload, rejects
nonfinite deltas and dead/paused/incapacitated input before intercepting hotbar
scroll or adjusting media/controls. Existing server authorization remains intact.

StationTradingEvents records exact client Level identity, consumes a pending
merchant-screen intent once even if rejected/expired and clears it on unload.
This prevents an old local NPC id/time/position from surviving into a different
world's merchant skin selection. It does NOT add a server merchant identity nonce,
change vanilla merchant packets or guarantee arbitrary same-world opening
correlation. Only the custom skin is affected; previous server ownership/refund
and capacity guards remain unchanged.

### Consolidated review and owner handoff

Reviewed server train startup/load, pause/missing-runtime/fuel/stop branches,
shared progression collection/stage repair, actual final arrival/victory gates,
client state lifecycle, controls, guide refresh and media unload. No new train
controller, balance or campaign-state defect was reproduced in this review.
Existing broad mandatory regression suite is retained, not weakened.

`docs/PLAYTEST-04623.md` is the single progressive owner checklist: backup/install,
old save/J, actual VS2 start-stop/save-restart, survival route/finale, UI/media and
optional second-client co-op. It records no successful manual outcomes in advance.
No obligation to provide long diagnostics or play everything in one sitting;
first failure + latest.log is enough to resume fixes.

## Unchanged / explicitly not claimed

- Drive/native/fallback, fuel rates, recipes, resource quantities, enemies, cold,
  station geometry, house/train identity, gameplay saves and protocol27 unchanged.
- Protected house source untouched. SHA256 tools/sources/snowy_house.schem:
  0a16ad242fc1cb2023fef9ebdb0a4108a23c608b34cdc3d5d81fac4f7acf0964.
- No new dependencies. Existing working VS2/Forge profile should be kept for first
  comparison; do not change many dependencies/shaders together during diagnosis.
- No actual Minecraft UI rendering/input, installed VS2 physics, streaming ride,
  audio/video playback, multi-client networking, performance benchmark or full
  command-free survival journey was run. Ship adapters in existing tests remain
  synthetic. In-memory saved-data tests are not crash/JVM restart certification.
- Input and merchant UI wiring checked structurally + full Java compile, not with
  synthetic events falsely advertised as a rendered real client session.

## Tests / publication evidence

Five new mandatory GameTests cover all availability/fuel/brake/throttle decision
combinations, malformed primitive telemetry, initial/absent/received/logout state,
found/credited/finale actions and exact outstanding-material craft action.
Existing768mask case now also verifies action choice for every shared/carried
combination. These are read-only planner/client-state fixtures, not real UI.
New structural/localization test is run by quick-check and a mandatory workflow
step. All old tests remain gated by the whole-source terminal log verifier.

Baseline sourcebb091cd00fa21705d185949d4a8e379f3dbe91d8:
[CI50364564998](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50364564998)
succeeded:474source GameTests and455explicit mandatory markers, build/JAR/artifact.
Final source7aa1b4e1c5ae3b5d3121ce4b7cea09ae5c0967e6 includes client intent
cleanup, defensive narration initialization, extended mask assertion and version/docs.
[CI50366514677](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50366514677)
succeeded, run556/job155382015062: all474source-discovered GameTests,
455explicit unique markers, Java build, JAR validation, artifact upload and release
publication. The simultaneous push run50366503564was superseded/canceled by
this deliberate publication run, not a test failure.
Local quick-check/diff-check pass; no local Java compiler, remote JDK required.

Published [v0.46.23-build.556-7aa1b4e](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/tag/v0.46.23-build.556-7aa1b4e).
JAR snowyrails-1.20.1-0.46.23.jar,13026984bytes. SHA256:
1f3338516f1796757a71e1a1c8f3e89b1f961056c4a7edacdbb44dbf37977193.
GitHub asset digest, release body and CI Built JAR SHA-256 annotation match.
Sibling .sha256 and .build.json assets present. Asset was not redownloaded locally;
this verifies published metadata, not a signature or actual client compatibility.
All player clients/server should replace the old mod JAR after full world backup.
No house/train/world recreation needed. The remaining owner checklist is not
marked passed by this evidence.
