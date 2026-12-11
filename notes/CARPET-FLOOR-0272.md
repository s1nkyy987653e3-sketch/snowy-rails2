# 0.27.2 — full red/green carpet floor blocks

Added holiday_rug_red_block / holiday_rug_green_block, full solid directional
wool-sounding cubes. All faces reuse the corresponding EXISTING holiday_rug_red /
holiday_rug_green texture, no replacement/recoloring of selected carpet artwork.
Block items are in the existing house-decoration creative listing; proper loot
and RU/EN names included. Existing thin rug blocks remain unchanged.

Source schematic/runtime NBT remain byte-content unchanged. A separate placement
overlay replaces250 original floor cells in FIVE complete rug footprints: two red
areas downstairs, two green areas downstairs, one green area upstairs. Includes
holes occupied by sofas/chairs/tables/gifts, rather than only visible thin rugs.
Surface orientation matches the thin rug directly above or nearest matching thin
tile for furniture holes. Floor height stays identical; furniture and beds don't
move. No floor outside the rug areas is replaced, and no void/gallery is filled.

New houses place overlay as part of regular budgeted construction. Existing
completed houses at the current105-block site get a one-time, loaded-chunk-only
floor upgrade: requires original floor block plus unchanged source block above;
skips edited floors, altered furniture cells and block entities. Does not touch
container inventory or overwrite the house. Saved CarpetBackingVersion prevents
repeat migration. No rebuild/command required; return near the house after update.

Validation: offline tests retain exact raw schematic comparison and additionally
verify all visible carpet tiles/under-furniture masks. Forge compares placement
with overlay, checks all250 full collision cubes, unchanged furniture/BEs, and
non-destructive old-floor migration with a protected diamond floor edit.
No running-client visual check performed.
