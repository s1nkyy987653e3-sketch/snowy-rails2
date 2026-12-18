# Player recovery and yeti freeze lifecycle

## Identified hazards

1. Downed anchors copied/saved in old world coordinates survived server-managed
   travel. The next knockdown tick could teleport the player toward old X/Z in a
   new dimension or after an End return. Login, dimension-change and respawn
   handlers now reanchor to the actual current position, clear rescue heartbeat,
   clear sampled cozy reason and restore the appropriate pose. Downed duration
   is preserved on nondeath travel; death respawn still clears the state.
2. The UUID tracker and registered freeze potion could disagree after short
   refreshes, an orphaned longer/infinite potion, or player clone. Refreshes retain
   at least the active remaining duration and replace only this effect's mirror;
   the existing 1–200 tick cap remains. Login forgets volatile freeze. Nondeath
   clones transfer the remaining timer and mirror; death clones clear both.
3. The dedicated effect already owns a -100% movement modifier. The extra vanilla
   Slowness amplifier 6 could overwrite unrelated potions and outlive the grip.
   It is no longer applied; unrelated Slowness is not removed or rewritten.
4. Vanilla action handlers checked cold knockdown only, unlike custom actions.
   Actor guards now use PlayerActionState (knockdown or yeti freeze). Target checks
   for a downed teammate remain specific to knockdown. Starting either state
   interrupts active item use. Upward-only motion is held too; falling is allowed.

Normal snowball freeze duration, cold balance, train drive and packet format are
unchanged. This does not promise compatibility with other mods cancelling effect
removal, or model every possible teleport performed without Forge player events.

## Mandatory coverage

18 additional Forge tests cover bounded refresh and potion alignment, expiry,
orphaned infinite effect on login/refresh, logout idempotence, same-UUID nondeath
and death clone handling, unowned powder-snow ticks and Slowness preservation;
login/dimension/End/death cold recovery; 8 vanilla action events while healthy,
frozen and recovered; ongoing item-use interruption; upward hold and safe fall.

These use FakePlayer and invoke production Forge event handlers. Dimension-change
and clone events are constructed explicitly: they do NOT perform a real portal,
credits/End-return transfer, death screen, socket reconnect or JVM restart. They
do not prove client animation/HUD/input, real VS ride, inventory retention through
Minecraft's clone pipeline or multiplayer revive timing.

## Validation history

Initial source 3707352 / CI50141800159: build compiled; 4/320 GameTests failed.
Three fixtures requested a 300-tick downed duration despite the existing 100-tick
cap, then expected 300. They now use 60. One same-UUID clone assertion incorrectly
expected UUID-based lookup to distinguish old/new objects; it now checks removal
of the old object's effect and transfer of the timer/current mirror. Production
behaviour was not weakened to satisfy those assertions.

Local Python/wiring quick-checks pass. Local Java suites are skipped (no JDK);
full remote CI is required. Final versioned evidence is recorded after completion.

Baseline source 7eb64ea9ba4c5e18c7ca61d306d67e570c1c74db: CI50143016271
succeeded. Build, mandatory Forge markers (325 source GameTests), JAR verification
and artifact upload succeeded; release skipped. This is before the version bump.

## Published verification

Final source 1a8b1effe03f9272c6c400b144a4b05e7746538b, CI50144055630 success:
build, mandatory Forge markers (325 source GameTests), JAR verification, artifact
upload and release succeeded. Superseded push 50144049131 is not a test failure.
Release: v0.46.14-build.498-1a8b1ef. JAR size: 13,010,544 bytes.
SHA-256: `625fc1a494ff4cacf0c15ebd04fd85d23ff61a40bb11d95799736b7d3ead3fc0`.
CI verification annotation matches the GitHub release asset digest. Real-client
portal/reconnect, freeze input/animation and multiplayer acceptance remain open.
