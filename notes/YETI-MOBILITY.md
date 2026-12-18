# 0.20.2 — yeti mobility and fair leaps

Walking base speed 0.13 -> 0.22. Saved bosses receive the same base speed on
load; health and attack values are unchanged. Pursuit goal refreshes its path
every 10 ticks instead of waiting for the old path to finish. Charges unchanged.

Snow boulder uses a dedicated full block renderer (no GUI item transform),
exactly one block wide/high/deep. Entity dimensions also changed 1.1 -> 1.0.
No terrain damage or new resource assets.

Vanilla Slowness of any level and the yeti ice-grip effect prevent leap selection
and beginLeap itself. Original leap target is checked again before takeoff;
newly slowed/dead/missing target cancels the prepared leap. In-flight movement
is not abruptly teleported/cancelled, but landing damage, knockback and freezing
debris skip protected players, including bystanders in co-op. Normal melee,
throws, charge and ground slam remain dangerous; this is not full boss immunity.

GameTest checks normal/slowed/frozen eligibility, windup cancellation, movement
upgrade and snow dimensions. Visual renderer size not manually checked in game.
