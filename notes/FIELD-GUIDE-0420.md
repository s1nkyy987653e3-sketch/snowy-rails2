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

## 0.42.1 — survival access to the existing mansion supplies

Audit confirmed no player-facing call to controlLights: only OP2 command. Existing
storage locks made authored loot inaccessible by normal container use while lit.
Added deliberate sneak+use on any controlled mansion light, with both hands empty.
This uses existing fixtures (including reachable lamps/garlands), adds no blocks
and never rebuilds the house. Ordinary clicks and item placement remain unchanged.
Server checks survival/build permission, non-spectator, six-block reach, completed
house bounds, controlled fixture and all house chunks already FULL/getChunkNow.
If any chunk is unavailable, refuses instead of force-loading or partially toggling.
Commands retain OP2 and their previous explicit chunk-loading behavior.

Both interaction and commands use a shared setLights lifecycle: migration, all
lights/hearth, one-time supplies fill, existing 600-tick warmth grace, no refresh
of grace on repeated off commands, menu closure when lights re-lock containers,
persisted LightsOff/HeatUntil and dirty flag. Localized success/failure/locked
hints and the repeatable guide explain the action and its warmth cost.
Added static guard/lifecycle/localization regression. Existing Forge house,
supplies, cooling tests remain relevant; no claim of graphical survival verification.
