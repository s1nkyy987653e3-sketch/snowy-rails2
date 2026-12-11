# 0.32.1 — restore visible attached muzzle flash

Two issues in 0.30.1 override activation/rendering:
- Predicate required exact Java ItemStack identity. Client held-item renderer may
  retain a cached stack while a shot's durability/inventory synchronization replaces
  the held inventory stack; logically same weapon then returned0, suppressing flash.
- Flash texture pointed at particle directory from an item model and had no emissive
  face data, making atlas availability/dark environments unreliable.

Match weapon item and selected hotbar slot instead of stack identity, retaining
entity UUID and2-tick server-confirmed lifetime. Register a dedicated item-directory
sprite. All flash segments have ForgeFaceData block_light15/sky_light15/AOfalse,
verified against Forge1.20.x BlockElement/BlockElementFace parsers (forge_data).
Increase attached tapered flash length2.4->4.5 pixels and width1->1.8 pixels; only
flash glows, not entire weapon. First segment still overlaps actual barrel mouth.
Firing/base transforms+geometry remain identical apart from3 flash segments.

No free particles, no cooldown/damage/ammo/input/protocol changes. Existing light,
forest path, mansion and inventory behavior unchanged. Static regression checks
copy-compatible item/slot matching, correct atlas path and emissive data for all3
weapons. No graphical client available; live shader/visibility validation remains.
