# 0.39.0 — detailed automatic rifle «Север»

Cosmetic-only asset pass: 51->175 connected cuboids. Original51body elements and
all GUI/first/third-person display transforms preserved byte-equivalent in parsed
JSON. New256x256 deterministic16material atlas: brushed/blued metal, recessed
dark steel, warm varied wood grain, worn edge and engraved-mark materials.

Raised receiver seams, rivets with screw slots, dust cover ribs, framed handguard
vents, stock grain panels/screws, ejection-port dark insert+exposed bolt/channel,
charging-knob knurling, selector arm/pivot/marks, open rear sight notch/range marks,
barrel collars/gasblock pins, dark bore/4muzzle rim strips,18pressed magazine flutes,
floorplate/latch, grip checkering, ribbed buttplate/screws and open sling loop.
Tiny added surface parts sink into supporting geometry; connectivity regression
checks prevent floating detached pieces. Original overall proportions unchanged.

Firing/smoking variants rebuilt with identical new body but original3flash/2smoke
parts preserved. No gameplay code, ammo, damage, timings, sounds, hands/recoil,
camera/aim transform changes. Other guns and world/train features untouched.
Generator calls new detail pass last to retain it on regeneration. New tests
verify exact original body/display hashes, detail parts/materials, atlas dimension,
matching effect variant bodies. Existing weapon-control/attachment tests retained.
No graphical client visual verification available.
