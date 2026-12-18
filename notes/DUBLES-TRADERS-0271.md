# 0.27.1 — engraved Dubles, protected station merchants

All four existing Dubles item IDs and economy values retained (100/500/1000/5000).
Original1024px square RGBA item atlases hold2:1 paper-note artwork, replacing128px
icons. Ruble-inspired sand/mauve/teal/terracotta palettes, paper fibers, guilloche
rosettes/waves, woven fields, metallic security thread, Cyrillic microprint,
serials, denomination lettering and distinct line-engraved station/locomotive/
clocktower/bridge scenes. Fictional Snow Line bank, Dubles name and small game-
currency disclaimer; no real banknote scan, official seal or actual ruble replica.
Generate via tools/redesign-dubles.py (Pillow + DejaVu fonts); the original currency
asset tool delegates to this renderer so future regeneration retains HD artwork.
No loot/trade/denomination changes, no resource pack required.

Survivor trader roles reject damage (including fire/drowning/void), attackability,
projectile hits, physical entity collisions, pushes and combat knockback. They
retain their pickable selection hitbox and unchanged right-click mobInteract /
merchant menu / offers. No noPhysics or removal of terrain collision: they do not
fall through floors. Fire visuals cleared and health/air maintained for existing
living merchants. A Forge left-click attack handler cancels combat before effects;
right-click events are untouched. Administrative discard/old duplicate retirement
remain possible. Ordinary residents are NOT granted trader protection.

Existing saved merchants obtain protection from their saved role, with no UUID or
stock resets. Stations1,2,4 retained; station3 intentionally still has no trader.
Forge currency/trader test covers damage sources, collision vs pickability,
velocity protection, reload role/stock/protection and unaffected ordinary residents.
Actual client GUI opening/visual hit-feedback not manually tested.
