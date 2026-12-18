# Post-0.46.22 rescue final-tick audit

## Scope

Test-only follow-up to RescueLifecycleGameTests. No new production defect
identified. Current player release remains0.46.22, protocol27; healing, emergency
warmth,30tick hold,100tick knockdown deadline,4block reach and8tick heartbeat
policy unchanged. No drive/fuel/world-format changes or new JAR publication.

Eight new mandatory cases exercise ColdEventHandler.handleReviveInput plus the
actual cold tick exposed by the existing ColdTickTestAccess helper:

- Range loss with29hold ticks already accumulated rejects completion, clears
  ownership/progress and still decrements the downed deadline. Returning to
  exactly4blocks starts at1tick instead of completing.
- Release just before completion retires the whole hold; reacquisition starts
  at1tick and never banks the old29ticks.
- Another helper can replace an invalid heartbeat owner but inherits no progress.
  The old helper's later release cannot clear the successor's hold.
- Switching targets at29ticks resets only the helper's former target. It does not
  touch another helper's unrelated session, and a release naming the old target
  cannot cancel the new target's hold.
- The freeze effect alone (without the YetiFreeze volatile map) invalidates the
  helper at the final tick. Thawing requires a fresh hold.
- Invalid/nonplayer/self/healthy target input does not cancel an otherwise valid
  current hold. The positive target tick proves that hold still progresses.
- A complete30tick hold on the last downed-deadline tick retains the existing
  priority: recovery occurs before lethal expiry, grants6health to a2health
  target and makes no lethal damage attempt. Late inputs cannot repeat it.
- A29tick incomplete hold on the last deadline tick cannot extend that deadline.
  It makes exactly one lethal damage attempt, does not grant partial health and
  clears the hold even if a protected target survives the damage pipeline.

## Fixture / acceptance limits

Reuse the existing scoped server fixtures: FakePlayers registered in the level
and temporarily mapped into PlayerList.playersByUUID for real rescuer lookup.
Cleanup removes constructed players, clears YetiFreeze and restores replaced
UUID map entries. Targets override hurt/die to count lethal attempts without
actually killing test players. Thus expiry tests prove dispatch/cleanup/once-only
behavior, NOT real player death, drops or totems. Existing other tests cover those
separately where stated.

Ticks and input-handler calls are sequential and synchronous; no actual packets,
client aiming/held button, heartbeat delivery jitter, concurrent clients or full
world/player tick progression. Tests do not alter the world's game clock.
Own(...,29) deliberately establishes the boundary state; this is not29naturally
elapsed server ticks. Existing full-hold test remains the positive control for
starting at zero. Invalid -1heartbeat is a known invalid timestamp, not simulated
network latency. No assertion of line-of-sight, wall collision or ship-coordinate
support: current rescue reach compares the two players' world positions.

Out-of-order input targeting the SAME current target from the SAME helper cannot
be distinguished by this packet's id/holding fields; this audit makes no nonce or
reordering guarantee and does not claim such packets are sequenced independently
of Forge's ordered connection. Cross-owner and cross-target isolation is covered.

## Evidence

Local quick-check and git diff-check pass; local Java suites unavailable without
JDK, remote CI required. First six cases sourcee256fdd0bbda95a553216fd985e5a2071e6e903e,
[CI50323817115](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50323817115)
succeeded:452source tests,433explicit mandatory markers, build/JAR/artifact.
Final eight-case sourcead05e5fee721d42590baf020e71e24f57cf1ef03:
[CI50325024972](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50325024972)
succeeded, job155237545435. Headless Forge suite, build, JAR validation and
artifact upload passed; publication skipped as intended.
The mandatory source-discovery terminal gate covers454tests; explicit gates
additionally require435unique success markers.
No src/main files changed.
