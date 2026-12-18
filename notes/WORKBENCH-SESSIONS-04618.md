# Workbench request/session lifecycle hardening

## Failure modes and fix

Craft requests previously contained only recipe and batch selection. A delayed
request could therefore target a different currently open workbench menu. The
packet now carries vanilla containerId; the server rejects mismatched IDs before
recipe lookup or inventory/progression mutation. The UI sends its actual menu ID.
Wire layout changed: protocol 26 -> 27. Server and ALL clients must update together.

Menu removal permanently invalidates that menu object. Workbench and tailor block
onRemove hooks also revoke matching live anchored menus before closing them when
the block type changes. Removing and immediately replacing a block of the same
type must not resurrect the previous menu. A same-block facing/property update
is not removal and deliberately preserves the menu. Unrelated anchors are ignored.

This uses vanilla container IDs, not a cryptographic nonce. IDs wrap and do not
provide unlimited anti-replay protection. Repeated legitimate requests within the
same open session are allowed. Reach, live-player/freeze, dimension, source-block,
progression and inventory-capacity validation remain authoritative server checks.

No recipe/cost/balance, output merging, main-inventory capacity, batch limit, train
drive, fuel or saved-world format change. Ship assembly/removal of an anchor may
close its menu; real moving-VS/client multiplayer acceptance remains necessary.

## Regression coverage

Nine new mandatory server GameTests cover wire roundtrip, prior-menu delayed
requests, wrong/null session requests without progression credit, workbench and
tailor replacement, facing-only update, retained closed menu, unrelated removal,
and the four-craft batch limit with exact cost. Existing media/menu lifecycle test
now calls removed() and checks that reinstalling the old object cannot revive it,
then verifies a fresh menu still crafts. Static wiring guards cover packet, screen,
protocol and removal hooks. FakePlayer is explicitly registered with the level for
the block-removal hook tests and removed at cleanup; blocks/progression are restored.
These are server fixtures, not actual screen/network latency or coop/VS tests.

Local quick-check and diff checks pass (local Java suites require CI JDK).
Baseline source e976456 / CI50276841575 succeeded: build, all 367 source
GameTests including mandatory new markers, JAR verification and artifact upload.
Versioned publication requires another full run; it is not yet recorded.

## CI gate audit before publication

The first versioned run CI50278025255 was deliberately cancelled before release.
Audit found 60 recent test markers (including these nine) in the failure-diagnostic
loop only, absent from the success-path mandatory-marker loop. Forge still ran
its registered tests in the baseline, but that gate did not independently prove
these names executed. All 60 markers are now also required on success. A new
local regression ensures diagnostic-list names are a subset of mandatory success
names and that each has a source method. Publication requires a full new run.

## Published evidence

Final source: 27e985c351ebe57cf064cd8ae01e0a7d13fdeac2.
CI50278221750 succeeded: build, headless Forge suite (367 source @GameTest
methods), all 348 unique required success markers including the 60 repaired
gates, JAR verification, artifact upload and release. These counts differ because
not every registered test has a separate marker, and some markers are fixture
milestones rather than test methods. Superseded push runs were cancelled, not
failed tests. Release: v0.46.18-build.515-27e985c.
JAR: snowyrails-1.20.1-0.46.18.jar, 13,017,772 bytes.
SHA-256: `f520f2dad16842f9e6f10a2c30a8d447214f664c6b5bb9d179416f657e538c96`.
The CI checksum annotation matches the GitHub asset digest. Full client, moving
VS and multiplayer acceptance remain open. Back up the entire world, remove the
old mod JAR and update server plus every client together (protocol 27).
