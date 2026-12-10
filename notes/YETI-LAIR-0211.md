# 0.21.1 — guardian completion, lair ambush and fur

Direct die lifecycle handling supplements the Forge death event; encounter death
is idempotent and only runs for tagged/recorded route guardians. It marks saved
victory, clears loaded drift blocks and removes loaded legacy duplicate guardians.
Later loaded leftovers are removed around the defeated encounter as route ticks.
A SavedData UUID ledger prevents a missing/unloaded guardian chunk from being
mistaken for an absent boss. Cache lookup is scoped by level and route position.
This deliberately does not auto-respawn a guardian removed with /discard or by
another mod; unloaded entities must never duplicate. Route test reset still has
its explicit spawn hook.

New guardians wait in the lair with NoAI (state saved in Forge persistent data),
then rush a living, non-creative, non-spectator, non-downed outdoor player within
32 blocks. Outdoor = server canSeeSky above feet. Indoors/train roof does not
trigger the ambush. Snow/ice blocks in the body-width breach inside the 11x11
lair are broken without item drops; blocks with block entities and other material
are never removed. The rush uses existing charge combat for 30 ticks, then normal
boss AI resumes. No general terrain/train/building destruction is enabled.

Health 420 -> 700. On load older bosses receive the new maximum while preserving
their remaining health fraction (not healing a damaged boss to full).

The rig's pelvis was positioned at y15.5 even though the hip-to-foot chain reaches
approximately 24 pixels already. Its origin is now y0, bringing the feet to the
Minecraft model ground plane. Lair spawn/body volume clears full snow and powder
snow too, not just loose snow. NoAI waiting clears weather accumulation there.

Eighteen textured volumetric fur locks reuse a valid mantle UV patch. Each entity
has a damped spring reacting to movement-speed change plus small wind oscillation;
state uses weak entity keys, separate from shared render pose. This is visual
inertial fur, not strand-by-strand collision physics or a new physics dependency.

Regression test invokes actual guardian die with the real SavedData storage hook,
checks victory, wall clearance, NBT reload and no regenerated track blockade.
Asset/UV validation retained. In-game rendering and ambush visuals not manually
verified. Existing erroneous victories that never saved a defeated flag cannot
be inferred reliably: defeat the current guardian once after updating.
