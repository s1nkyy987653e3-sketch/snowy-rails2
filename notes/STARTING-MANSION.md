# 0.22.0 — modern departure mansion

Fixed route-relative footprint x25..59, z-17..17 at starting-depot height. The
nearest facade is 25 blocks from the track axis, east/right of the departure train.
35x35-block contemporary home, quartz/white concrete, timber floors, dark frames,
large glazing, skylight, warm lamps, no futuristic or distressed village palette.

Double-height living room (12-block roof), conversation sofas, coffee tables,
media wall, books and plants. Rear wing has a kitchen/dining room, bedroom with
functional double bed, wardrobe and desk, private toilet/shower/vanity/towels.
An open terrace occupies the southwest cut-out, separated by glass and a door.
A nine-block Christmas tree has persistent spruce leaves, individual gold/red
ornaments, luminous topper, star and presents. 29 dedicated furniture models,
clean original material textures, Russian/English localisation, creative items.
Seats work, cabinets/wardrobes/fridges are registered storage block entities.
Sanitary fittings, TV/computer, cooking appliances, mirror and gifts are decor:
no actual video, reflection, plumbing or new cooking mechanics are implied.

## Existing worlds and preservation
Built automatically near the departure origin while players are within 100 blocks.
All affected chunks must already be loaded. 64 columns per route pulse, roughly
10 seconds in a loaded 20TPS world, then furnishing. No forced distant chunk loads.
The structure has independent SavedData keyed by route origin. Completed homes
are never rebuilt or cleared; player edits/containers remain on subsequent ticks.
A preflight refuses the entire build if the footprint contains non-natural blocks
or block entities. It does not bulldoze the old depot, railway, cables or players'
structures. Natural terrain and trees on the accepted footprint are replaced.
Foundation depth is three blocks. A player should not build on the footprint
while its budgeted construction is in progress.

No village/other station rebuild required. Back up existing saves before updates.
If the chosen plot was already occupied, automatic placement is intentionally
refused rather than shifting the requested 25-block setback or destroying it.

## Tests
Asset check: 29 model/state/item/loot sets, UV/element bounds, texture paths,
translations and storage BE registration. Forge test checks completed rooms,
working storage/bed, tall tree, internal circulation to all rooms and terrace,
warm indoors/cold terrace, idempotence and refusal of an occupied plot.
In-game appearance has not been manually verified.
