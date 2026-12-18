# 0.27.7 — cooling mansion / unlocked supplies

A transition from powered->off stores HeatUntil=gameTime+600 in the existing site
SavedData. Repeating off while already off never restarts/extends grace. On clears
deadline. Saved game ticks mean reload continues remaining grace, offline time
is not counted; no timers tied to wall clock or individual clients.

Within the existing mansion bounds: train aura remains highest priority; otherwise
power-off overrides heat sources, registered warm shelter and geometric indoor
checks. First600 ticks CozyReason.MANSION_COOLING retains warmth, then NONE uses
normal outside cold/armor rules. No immediate instant damage. Turning power on
returns normal warmth. HUD warm plaque title becomes Heat is fading, pill shows
remaining grace (server synced ticks); standard cold gauge returns after expiry.
Added field to cold sync packet, protocol21 requires client/server update together.

Server RightClickBlock gates container opening while powered, BreakEvent also
prevents mining storage to bypass the lock. Off unlocks immediately and stays
unlocked after expiry. On closes active menus for players inside mansion. Inventory,
other-world storage, train/station containers outside plot are unaffected. This is
not intended as an anti-cheat/anti-explosion/hopper protection plugin.

One-time pending loot table for each unchanged, empty authored cabinet, wardrobe,
fridge; marks per-BE Forge persistent data and site migration version. Never replaces
player contents/other pending loot tables, never refills on toggling or returning.
Every table guarantees money, ammo and food; extra rolls offer starter winter
clothing, basic pistol/rifle, tools, iron, coal, bow/arrows and more money. No automatic
rifle/endgame armor. Existing original export stays untouched; source furniture
contents empty, supplies added after build in completed-house migration/on command.
Explicit destructive mansion replacement remains a deliberate reset.

Tests: 600-tick deadline boundaries, fill all authored storages, real loot table
nonempty rolls and no refill after emptying; offline policy/loot content checks.
No graphical client available for HUD/key/menu visual testing.
