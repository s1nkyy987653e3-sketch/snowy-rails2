# 0.42.0 — short repeatable driver field guide

Release-readiness step, no quest expansion or balance change. No accessible unified
instructions for cold/key/wheel-operated levers/current stage existed. Added native
read-only client screen with4tabs (start/train/trips/route), J default IN_GAME
rebindable key, ESC/samekey close, Done button, wheel/PageUp/PageDown scrolling,
clipped text area and visible scrollbar, standard buttons/focus/narration.
Text never shrinks to fit. Localized RU/EN; mouse-use/attack hints use actual bound
key names. Route page shows existing synced team stage goal, updated if stage
changes; does not create new quests, unlock gates or mark completion.

One chat hint at first winter-world login resolves actual guide keybinding. Marker
SnowyRailsGuideHintV1 under Forge Player.PERSISTED_NBT_TAG; no auto-modal popup,
teleport, free item, heat or fuel, no new network message or protocol change.
Guide can be opened repeatedly, including old saves. In multiplayer guide does
not pause the world; explicit warning on everypage. Local singleplayer uses native
pause-screen behavior; never implements artificial freezing/immunity.

Content checked against controls: ignition RMB below left front window, scroll
while targeting throttle/brake, coal/firebox,60sengineoffcooldown, VS2required,
clothing/return-time planning, existing inventory-fed ammo and hold-fire automatic,
team revive with interaction, tier2/3/4stage unlocks. Finale unlocked != boss defeated.

Added static read-only/localization/scrollbounds/firsthint tests and Forge test66:
one-time marker idempotent after NBTcopy, travel/othermod markers preserved,
independent player compound. No new world rebuild/generator/inventory changes.
No graphical-client field-guide test available yet. Existing confirmed smoke
checks of0.41.2remain scoped to that version; do not claim new screen verified.
