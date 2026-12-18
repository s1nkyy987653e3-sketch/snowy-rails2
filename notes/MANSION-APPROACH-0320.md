# 0.32.0 — entry relight, graded forest approach and winding footpath

On completed mansion entry (UUID transition, including relog), cycle house
controlled light emission off, then restore on after2 actual level ticks and
checkBlock in light engine. No lights command dispatch: HeatUntil, LightsOff,
container locks/loot/cooling are untouched. Logical-off house never auto-powers on;
manual off during delay wins. Only unchanged fixture states restored. All fixtures
must be in loaded chunks. On-entry maps clear UUID on logout, avoid every-tick cycle.

One-time budgeted existing-world approach upgrade, persisted column/tree cursors in
house SavedData.151x105 candidate columns,256 per near-player pulse (10ticks), only
in loaded chunks. Grade natural snow/dirt/stone within broad smooth24-block shoulders
around path and house; inner path region at bedY. Can lower hills up to48 blocks,
no ravine fills beyond12. Reject entire column if container/non-natural material
would be overwritten; logs/player structures protected. House rectangle and track
strip excluded. New world terrain foundation also reserves path corridor, preventing
regeneration of a huge separating hill. Explicit replacement resets progress.

Dirt-path walking surface 3ish blocks wide follows seven points from(-105,-1)
through(-73,17),(-55,22) back to(-12,-1), not a direct straight sightline. Bends are
blockwise joined segments; normal snowfall won't cover dirt-path like coarse dirt.
Second pass adds persistent spruce ring6..23 blocks outside house and two staggered
spruce rows across direct train sightline near x-60/-53,z-18..11. Path keeps7-block
clearance; train is revealed after walking around wooded bend. Trees preflight
clear space and don't overwrite buildings. Existing trees/occupied columns may
limit exact result; no broad world bulldozing. Full pass takes about half a minute
near loaded area, pauses for unloaded columns and resumes after restart.

Tests: path bend/distance,24-block snow hill lowered, container preserved, delayed
lamp off/on. Offline scope/state checks. Graphical client/actual light propagation
and sightline visuals not verified in client.
