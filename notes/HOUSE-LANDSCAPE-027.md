# 0.27.0 — house 70 blocks farther left, feathered snow apron
Nearest selection edge moves from35 to105 blocks off rail axis (x=-139..-105,
z=-18..18). Spawn moves to x=-107,z=-1 facing the copied entrance at x=-111.
Player schematic and every interior block remain unchanged.

A one-time, budgeted16-block rounded apron interpolates natural surface elevations
to the house's floor elevation using smoothstep, gentle spatially varying width
and small snow banks. Eighth-block snow layers soften integer steps. The outer
boundary has exactly zero influence. Raising/cutting includes shallow subsurface
support, hiding the exported foundation sides instead of adding a vertical wall.
Trees, water/ice, containers and non-natural occupied columns are left alone.
Ravines/mountains over12 blocks off floor are not bulldozed. Blend never touches
any column inside the exported35x37 selection. New-world terrain and decoration
reservations move with the house and include the apron/crown margin.

Distinct destination SavedData key prevents an old completed near-rail house
from suppressing generation at the farther site. It does NOT delete or move the
old house/inventory; existing near-rail builds stay intact. New house auto-builds
at the new position on login if the new site is natural. Existing players keep
their saved location; new arrivals/world spawn use the new entrance. Completion
protects both house and apron from replay over later player edits.
Explicit confirmed replace targets the new site; backup saves before using it.

Forge: all37,555 copied states +67 BEs checked at the new location, automatic
arrival/idempotence, new reservation masks, rounded apron height continuity,
untouched outer terrain and occupied-column protection. Visual in-client
landscape inspection not performed.
