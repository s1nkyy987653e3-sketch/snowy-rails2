# 0.28.0 — photo55–65 rural furniture and shop drinks

Photographed corrections apply to all random model variants, without replacing
world blocks or inventories. Furniture now uses independent fine walnut/joinery,
iron, enamel, label and woven upholstery materials, not entire nailed wall planks
on each handle. Proportional UVs reduce small-part texture stretching. Architecture
textures/layouts untouched. Clocks have original numbered round dial and hands;
shop board has aspect-correct typography. Plastic wrapping is low-alpha without
hard glass-frame borders. Some translucent sorting remains engine/shader dependent.

Beds rebuilt with common mattress/frame dimensions in all3 variants; footboard
moved to outer z14..16, not z0 (the seam against head half). This removes the bar
across middle of assembled bed while keeping proper endboards/pillow. Chairs have
slatted backs, seat cushion, thin posts/stretchers and rural-only matching rotated
outline; inherited sitting preserved. Basin has open bowl/rim, drain and thin tap,
not solid enamel cube. Stove has burners, separate door/handle and reduced flue.
All desks/cabinets/counters/till variants gain separated hardware and clean materials.
Rural clock/stove/basket outlines narrowed to visible fixture extents.

Six genuine drink items: berry mors, village kvass, lemonade, apple juice, black
tea flask, milk coffee. Each restores2 hunger points, .3 saturation modifier, drinks
in32 ticks and is usable at full hunger; no energy-drink buffs/warmth changes. Stack16.
Village station2 trader adds missing offers on getOffers (100 Dubles buys2 drinks),
preserving original uses/restock/prices and saved trade inventory. Other stations
unchanged. Bottle displays use six matching colours; no new shop/house regeneration.

Offline asset/geometry tests and Forge price/idempotent-offer/drink-animation tests.
Run base rural generator, upgrade script, which chains refinement and drink assets.
No graphical client available; screenshots identify targets, not proof of all shader
or visual issues being resolved in game.
