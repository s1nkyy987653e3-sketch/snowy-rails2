# Read-only train diagnostics and actual firebox regression coverage

## Diagnostic issue

The old status labelled the controller's requested speed simply "Speed". It also
called a saved assembled ship a "Static (no VS2)" train whenever the bridge was
unavailable. Both are misleading when investigating a stationary train.

The existing status command now labels controller speed as commanded, and adds
key-on versus fuel-backed engine-running flags, an optional VS-reported signed
world-Z velocity component converted to km/h, and the existing recent native force
acknowledgement. Missing bridge, absent ship, unsupported/throwing velocity getter,
nonfinite vector or overflowing conversion return unavailable, never fabricated
zero. Valid zero stays zero. The component is signed, not the full vector magnitude;
the existing metersPerSecToKmh helper takes abs and is deliberately not used for it.

Native acknowledgement is only a recent successful force-call lease, NOT proof
of displacement, health of all VS systems, or absence of collisions. No recent
acknowledgement is normal when stopped, in fallback mode, or without a native
listener. Velocity and acknowledgement are independent samples, not an atomic
physics snapshot. API values on a real VS version may be unavailable/stale.
The status command does not restart the train or confirm an attempted repair.

TrainStatus contains no control setters, listener registration, static/teleport
operations, cooling timer repair or command publication. A command test checks NBT,
player position and published target identity before/after the real dispatcher.
The packet schema, HUD, drive, fuel balance and loading algorithm are unchanged.
New translations are provided in Russian and English.

## Fuel audit

No new spending defect was identified in the examined firebox path. Six new
mandatory cases invoke actual block use and preserve its existing policy:
full capacity costs nothing; all vanilla/mod registered fuels use their values;
refuel does not auto-ignite; batch stops before a subsequent sub-half item, but
accepts exactly half; a first single partial item is still accepted/consumed;
creative batch fills without item cost; stale/replaced and foreign in-bounds
fireboxes cannot consume fuel. This does not change or eliminate intentional
partial-item wastage. Existing live-player/reach/freeze authorization stays intact.

## Coverage and limitations

11 new mandatory Forge tests: six actual firebox interactions, four status snapshots
and one real command-dispatch read-only check. VS velocity is an explicitly
synthetic getter; this is not real VS2.4.11 telemetry/client chat acceptance,
physical-speed measurement or ride testing. No test asserts that issuing status
causes movement. No new long-running/background simulation is introduced.

Local quick-check includes a new diagnostic wiring/translation-placeholder guard.
Three local Java suites require the remote CI JDK. Remote evidence is recorded after
completion; code changes to diagnostics do not establish complete client/coop/route
acceptance or a guarantee that every command-side API is pure in every third-party
VS implementation.

Initial source 76190aa / CI50223254658 compiled and ran 358 GameTests; one failed:
the negative VS rail-speed case. The first implementation reused the existing
metersPerSecToKmh helper, which intentionally takes abs for command/HUD speed.
The diagnostic now converts velocity.z * 3.6 directly to retain direction. The
assertion was not weakened; all other 357 cases passed in that run. Final corrected
versioned build is gated on a complete rerun, not that failed baseline.

## Published verification

Final corrected source f65f728e7e8b59980e7e8279f355c5f9f0d76a62 / CI50224372847
success: build, mandatory Forge success markers (358 source GameTests), JAR
verification, artifact upload and release passed. Superseded push 50224367145 was
cancelled, not a test failure. Release: v0.46.17-build.510-f65f728.
JAR size: 13,016,697 bytes. SHA-256:
`b2bbd7e70b6567ead795e9a5b8b198a8c52dcce743e5120b74e66f0a92bddbfb`.
CI verification annotation matches the published GitHub asset digest. Real VS2
velocity/command chat, client HUD, ride and multiplayer acceptance remain open.
