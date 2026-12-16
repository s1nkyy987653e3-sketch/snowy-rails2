# 0.45.4 — authoritative interaction lifetime batch

## 1. Real workbench/tailor anchor

Previously the server menu checked only the player's alive/spectator/incapacitated
state. An already open menu could craft after departure or removal of the station.
Server creation now binds owner UUID, actual Level instance, immutable source BlockPos
and source block type. Before every packet craft and vanilla menu tick: require same
owner/world, loaded source, same station type, alive/not removed/non-spectator/not
incapacitated, <=8block eye reach (world or shipyard coordinates). No chunk loads.
Both workbench and tailor pass their actual source position. Client still receives
only tab byte; source-free client constructor never authorizes server crafting.
Replacing with the same block type at the same position is permitted (not a unique
block-instance identity). No restriction to original generated train: placed stations
remain usable. No change to recipes/costs/batch4/output capacity or armor progression.

## 2. Shared finite train-device reach

Radio/TV/scroll now share loaded-only finite reach: eye and target coordinates plus
squared radius/distance must be finite and inside inclusive boundary. Accept direct
shipyard/seat or transformed world position. NaN no longer slips past a `distance >
limit` comparison. Existing10block media /7block lever radii retained. Radio/TV also
reject invalid transformed sound positions. Lever now supports same direct-seat
fallback as devices. No change to throttle/brake physics or fuel. Transform library
fallback semantics unchanged; tests do not stand in for real VS2 integration.

## 3. Ongoing co-op rescue

Acquisition and continuation share finite position checks, retaining existing reach.
Removed/spectator targets and removed helpers cannot participate. Heartbeat must be
nonnegative, not in future, and within inclusive existing tick timeout. Clock rollback
or subtraction overflow cannot keep an invalid rescue alive. No line-of-sight rule,
new resource cost, changed duration or balance. Existing one-helper ownership and
release semantics retained. No claim of actual networked co-op test.

## 4. Transaction boundary regressions

Craft packet delegates to one server-thread execute method used by both handler and
regression. Actual stale/closed-menu packet path must leave inventory and progression
unchanged; no cost/result/drop/message before authorization. New tests cover station
removal/movement, tailor/type replacement/owner/incapacitation, unbound/foreign-world/
mutable-position anchors, rejected packet transaction, reach NaN/infinity/overflow/
boundary, rescue timeout and rescue positions. Seven new Forge tests (120total).
Additional Python checks require the shared guards remain wired into real entry points.

## Verification status

Local Python/structural checks passed; standalone JVM suites skipped without javac.
Full Java17 CI49682105654 passed: build,120Forge tests, standalone JVM suites, strict JAR verification and publication. Protocol26 unchanged;
packet layout unchanged; everyone should use matching0.45.4. Graphical menu while
walking/riding VS2, actual reconnect/route/shaders/co-op remain owner/client acceptance.
Protected house, models, map generation, sounds and weapon recoil unchanged.

## Published evidence

Release `v0.45.4-build.374-8b33860`, gameplaye618578 + fixture8b33860.
Initial full CI49681329908 ran120tests:119passed; the legacy healthy/incapacitated
menu fixture still constructed an unbound menu. It now places a real nearby station
and binds it; healthy/frozen/downed/recovered assertions all retained. Full rerun
49682105654 passed. No authorization bypass introduced to satisfy old fixture.
JAR12,966,230bytes; SHA-256:
`d2ef708e3fe1e6eed75043d07ccc5514cda8fd9e44fd2a6baaaff53f26a6ed04`.
GitHub API asset digest matched release/CI checksum. No local redownload or signing
claim. Exactly JAR + .sha256 + .build.json. Only JAR belongs in mods.
No graphical client/realVS2/co-op or whole-route acceptance from these tests.
