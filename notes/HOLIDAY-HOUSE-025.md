# 0.25.0 — furnished reference house

The existing sealed exterior and left-of-rail 35-block plot are retained. This
supersedes the previous empty-interior requirement. Interior installs once, after
shell completion, NOT on every tick/login. Existing completed shells/edited saves
are protected. Back up the world and explicitly use `/snowyrails mansion replace`
then `/snowyrails mansion replace confirm` to rebuild the LEFT plot with furniture.
Old right-side mansions are not touched. Inventories/edits on the left plot are
removed by confirmed replacement. No automatic destructive migration.

## Plan (u=width, v=depth, world x=originX-35-v, z=originZ+u-17)
- Ground: glazed entry link -> rear hall and right great room.
- Great room u21..32/v2..27: no intermediate floor, approximately 15-block ridge
  height. Fourteen-block Christmas tree under the ridge, layered original 3D fir
  branches/lights, attached ornaments and gifts. Contemporary red/green rugs with
  snow crystals and little firs, NOT traditional ethnic carpet ornament. Brick
  fireplace/guard/hearth/mantel/flue, stockings, garland, L-shaped sittable sofa,
  coffee/book tables, armchair, library, reading lights, 3x2 dining table and eight
  sittable chairs. Suspended chandelier is attached to the roof, not floating.
- Kitchen u2..11/v14..22: tiled floor, storage cabinets and wall cupboards, fridge,
  hob/oven/hood, sink/tap, kettle, four-seat bar island, festive place settings and
  greenery. Main circulation stays between island and stair hall.
- Bathroom u2..10/v24..30: separate partitions/door, toilet and paper, double
  vanity/mirrors, towels, walk-in shower with dry tray/glass. No flooding sources.
- Two-wide six-rise staircase u13..14/v15..20, floor at y6 in rear wing ONLY.
- Upper bedroom u2..10/v18..28: two adjacent usable vanilla beds (double bed),
  joined headboard/nightstands/lamps, nine fitted wardrobe modules covering the
  entire rear wall. Reading corner, rug and mirror. Separate door to landing.
- Upper gallery/study: desk, chair, bookcase, plant and lamp; glass guard overlooks
  the great room without covering its volume. No second floor above the tree.
- Garage rear work cabinets. A static modern estate car is parked under the
  existing canopy (garage rear is too shallow for a full-size vehicle). Five
  distinct detailed sections: bumpers/lights/grille/number plate, alloy wheels,
  tires, hood, glasshouse/dashboard/mirrors/seats, doors/handles and tailgate.
  It is decoration, NOT a driveable vehicle. Appliances/showers are decorative;
  chairs can be sat in, cabinets/fridge/wardrobes use existing storage, beds sleep.

Original `holiday_*` models/textures generated with tools/generate-holiday-interior.py.
Thin detail blocks have appropriate low/no collision instead of invisible cubes.
No new shelter/warm-zone rules; fireplace gives light but does not globally alter
cold mechanics. Existing facade, spawn, trader and depot behavior is unchanged.

## Validation
Offline holiday/mansion/reference asset checks and diff whitespace check.
Forge regression checks actual room contents, double bed halves, full-wall
wardrobes, huge tree, red/green rugs, car sections, void above living room, stair
headroom and ground-floor circulation, sealed shell, preservation of player edits,
confirmed replacement and automatic refusal of occupied terrain.
No running-client/shader visual inspection performed.
