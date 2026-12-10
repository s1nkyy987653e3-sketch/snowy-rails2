# 0.21.0 — village interiors and merchant changes

- Automatic rifle parent changed from item/handheld (generated-item ancestor) to
  block/block, retaining all 38 elements and hand/inventory transforms.
- All existing village furnishing categories have original structural model
  alternatives, three builds per category. Weighted blockstate selection is
  position-seeded, not a per-frame random change. Bed parts also have iron cot,
  wooden frame and divan alternatives. Optional bookcases, writing desks,
  sideboards, rocking chairs, log baskets and wall clocks have distinct meshes.
  Existing chair/bed/storage mechanics are retained. Optional fixtures follow
  house-number rules; essentials remain. Variants are not new colour palettes.
- Recessed fridge bottles with shoulders, necks, caps and label panels. Tins have
  seams/rings/labels, bread crust cuts, bags have folds and printed patches.
  Fridge door remains translucent. Cash register faces east, toward staff.
- Panes explicitly connect along the wall axis, rather than depending on which
  neighbouring block had been built first. Decorative snow upstairs only occurs
  in damaged houses. Weather snow below solid rural roof is periodically cleared
  in loaded village chunks near players; no furniture/containers are cleared.
- Thin flues above stoves preserve complete floor/roof cubes as sleeve models,
  retaining solid walkable structure. They do not bulldoze arbitrary blocks.
- Merchant screen keeps server menu/offer validation and vanilla controls, but
  uses the railway's muted green/brass frame, rivets and recoloured labels.
  Applies to all merchant menus. This is a themed vanilla-layout screen, not a
  new trade protocol or balance change.
- City station 3 alone no longer spawns a merchant. Old saved station-3 merchants
  remove themselves when loaded, including those with NoAI. Stations 1/2/4 stay.
  A bespoke weathered three-block-wide notice at route-relative x14,z14965,ybed+2
  reads «ПРОДАВЕЦ УШЁЛ / В ШЕСТЁРОЧКУ». One-time placement in air/snow only;
  existing player buildings are not overwritten. No real shop relocation/NPC is
  implied: there is no station-3 trading after this change.

## Existing worlds
Back up first. Models, rifle, trading skin and loaded city trader removal update
without rebuilding. Existing furniture gets the coordinate-stable new models.
NEW optional furniture, till placement, pane placement and sleeve blocks require
manual village rebuild if the village has already generated:
`/snowyrails station village_rebuild`
`/snowyrails station village_rebuild confirm`
This rebuild is destructive to modifications inside village parcels; no automatic
rebuild is performed. Existing container restoration uses the established rebuild
mechanism. Use a copy of the save before confirmation.

## Reproduction / checks
`PYTHONPATH=.cache/pylibs python3 tools/generate-rural-assets.py`
`PYTHONPATH=.cache/pylibs python3 tools/upgrade-rural-furnishings.py`
`python3 tests/test-rural-assets.py`
`python3 tests/test-automatic-rifle-assets.py`
The second generator must follow the first. CI exercises model/atlas references,
structural variants, detailed fridge placement, pipe sleeves, actual house access,
remaining merchants and till orientation. No manual in-game visual check yet.
