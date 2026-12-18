# 0.24.0 — reference-photo exterior at departure

Replaces the default design, not the location: plot x25..59,z-17..17 relative to
the starting train origin. Nearest roof/paving edge25; projecting gable wall26.
Visible-photo reconstruction uses two perpendicular gabled wings, pale stucco,
charcoal rectangular slate cladding, dark roof tiles, a projecting white gable,
large corner glazing, a tall glazed entry link, recessed sectional garage panel
and broad low white carport frame. Rear surfaces are extrapolated; one photo
cannot establish an exact unseen rear plan or real-world dimensions.

Original 128px stucco/slate/shingle/paving/frame/garage materials, transparent
panoramic glass, two custom vanilla StairBlock types with all40 blockstates and
inner/outer models. Vanilla quartz slabs, dark-oak entrance door and andesite
tire-track paving are retained. Pitched roof skins and inverted eave/ceiling stair
courses are architectural blocks, not flat painted cubes. Dark gutters/downpipe,
three rear-wing rooflights, a right rooflight, twin roof penetrations, metal flue
cap and two exterior sconces complete the silhouette. Garage panels are static
decoration; no powered garage-door mechanism is implied.

The interior is deliberately EMPTY: no old furniture, Christmas tree, presents,
kitchen, sanitary equipment, storage, room partitions or flat dropped ceilings.
A floor and the building envelope remain. No artificial furniture is placed for
warmth/loot; no new warm-zone boxes are added. Legacy furniture IDs/assets remain
registered so items/other placements in saved worlds do not disappear.

## Existing worlds — explicit destructive replacement
A completed OR partially built old mansion is preserved on automatic load.
Stand next to, but outside, the35x35 plot with its chunks loaded, back up the save,
then use (operator permission2):

/snowyrails mansion replace
/snowyrails mansion replace confirm

The first command only warns. Confirm resets the saved construction cursor; old
blocks and container contents on the plot are removed as64 columns/pulse rebuild.
Players inside the replacement volume cause confirmation to fail. Completed new
houses preserve subsequent edits, just as the old builder did. No automatic
bulldoze and no force-loading. Old warm-zone registrations are removed on confirm.
New worlds get the new shell automatically if the whole natural plot is clear.

## Validation
`PYTHONPATH=.cache/pylibs python3 tools/generate-reference-house.py`
`python3 tests/test-reference-house-assets.py`
Forge regression checks roof/material counts, actual empty interiors, glazing,
garage and entry, preservation on subsequent ticks, confirmed replacement and
refusal to automatically overwrite a player chest. Appearance is not manually
verified in a running client or the user's shader pack.

## 0.24.1 — sealed shell, centered windows, left-side arrival
New plot x=-69..-35 relative to route origin: nearest roof edge35 blocks left
(west) of railway centerline. Model is mirrored, so the front still faces the train.
Saved progress uses a separate key; existing right-side houses/player edits are not
automatically deleted. Explicit replacement now targets only the new left plot.
Full structural backing below all roof stairs seals slopes and valleys. Gable
boundaries, link rear wall and recessed garage shell are closed; rooflights sit
above the structural skin instead of punching it. Upper gable window is centered
on the half-block ridge; lower glazing is centered too. Empty interior retained.
First-time players in the winter preset get the local plot prepared before arrival
in front of the entrance; persisted arrival flag and play-time guard prevent
teleporting returning travellers. World spawn is also in front of the house.
