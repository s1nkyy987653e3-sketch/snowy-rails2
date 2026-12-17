# Rescue session lifecycle and freezing damage

## Scope

The previous code revalidated a rescuer every downed server tick, but an old
heartbeat/progress was left until then when the helper logged out, travelled,
respawned or became incapacitated. A same-UUID replacement could be looked up as
that helper before the old session timed out. Explicit lifecycle cleanup now
retires all rescue sessions owned by that UUID across the server's loaded levels.

`RescueSessions.releaseOwnedBy` iterates existing level player lists, clears only
matching owners and synchronizes their targets. It never queries/loads chunks or
resets the target's knockdown timer. It runs on login/logout/dimension/respawn and
new knockdown/freeze. Normal helper death/offline/spectator state is still checked
by the existing live validator; this patch does not treat a cancellable death
event as proof that the player died. Logout also resets the leaving player's
incoming rescue heartbeat; durable downed state is not erased.

The freezing expiry path formerly called `hurt(Float.MAX_VALUE)` and, if still
alive, directly set health to zero and called `die` again. The second step could
bypass a protection/totem/damage cancellation. It now makes one normal damage
attempt and honors the resulting state, without forcing a second death. The
expired downed state is cleared as before; a surviving player returns to normal
cold processing, not a permanent invulnerability state. Existing death listeners
were not redesigned into post-acceptance hooks: late same-priority death-event
cancellation compatibility is not claimed.

## Coverage and limits

13 new mandatory Forge cases exercise:

- 100 input heartbeats without extra progress, followed by one production cold tick;
- full 30-step server-tick rescue, health/warmth recovery and late packet no-op;
- valid owner protection, switching targets, owner-only release;
- live range/stale/future heartbeat checks, fresh takeover without inherited progress;
- logout, login, dimension and respawn cleanup; freeze/downed helper interruption;
- invalid/null/self/non-down/remote inputs; dead, spectator and missing UUID lookup;
- both false and true damage acknowledgements leaving a survivor: exactly one
  damage attempt, no forced health-zero/death fallback, tested through the actual
  expiry tick.

Fixtures register distinct FakePlayers in the real level and a temporary UUID
lookup entry so production ownership/online validation runs. All inserted entries
are removed/restored. Cold ticks are explicitly stepped; heartbeat tests do not
simulate real network latency or wall-clock time. Travel/respawn events are
constructed, not actual portals, death screens or socket reconnects. The protected
player overrides the damage call to record acknowledgement/survival: this proves
the caller honors the result, NOT real totem consumption, every Forge damage/death
hook, inventory drops or compatibility with every protection mod. Client revive
HUD/held-input timing, multiplayer and real moving VS ships remain unverified.

Balance constants and train drive are unchanged. No new packet fields.
Local quick-check passes; three local Java suites require the remote JDK/CI.
Full remote evidence is appended after verification.

Baseline source 68d960bfafa597d4eefe405edd15649e0942f9ad / CI50156602891
succeeded: build, mandatory Forge success markers (338 source GameTests), JAR
verification and artifact upload passed. Release was skipped before version bump.

## Published verification

Final source c1cfdcf25513e150edd1ad81c9d99e3485ce0a13; CI50157891468 success.
Build, mandatory Forge success markers (338 source GameTests), JAR verification,
artifact upload and release publication passed. Superseded push 50157879837 was
cancelled, not a test failure. Release: v0.46.15-build.502-c1cfdcf.
JAR size: 13,012,136 bytes. SHA-256:
`38d8ab8808399318bc0fbc803b47c64fd44875d0da6f3139f9b299c8d88a4e0f`.
CI verification annotation matches the published GitHub asset digest. Real-client
coop/reconnect/VS and real totem/protection-mod acceptance remain open.
