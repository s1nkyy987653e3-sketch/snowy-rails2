# 0.44.4 — incapacitation authorization and cold entity lifetime

## Shared custom-action authorization

Custom fire packets call GunItem.fire directly rather than vanilla use events.
Neither fire layer previously checked cold knockdown or yeti freeze. PlayerActionState
now centralizes the cold capability, synced freeze effect and authoritative server
freeze tracker checks. Both fire packet and fire entrypoint refuse incapacitation.
The entrypoint also requires the player's exact server level, living/nonremoved/
nonspectator player, main hand holding this gun and no open external menu before
ammo, durability, cooldown, sound or ray processing. Invalid intents have no cost.
Normal damage/cadence/range/ammo cost, upward recoil, flash and legacy sounds unchanged.

The same incapacitation gate is used by existing custom lever/radio/TV actions,
workbench validity, trader eligibility/interaction and rescuer acceptance/continued
validation. Knockdown was already checked on those paths; freeze was missing.
Frozen helpers no longer keep accumulating rescue progress. Cold knockdown and boss
freeze remain distinct states: boss freeze is not revivable. This does not add
new freeze damage or change its60tick duration. Client weapon input/presentation and
rescue targeting also suppress these actions using synced state, avoiding repeated
requests and aim animation while blocked. Server remains authority.

## Entity/session state

Cold snapshots clamp timer/max/downed/revive/cooling values for safe HUD fractions;
living snapshots cannot retain knockdown/revive counters. Negative entity IDs ignored.
Client entity-leave forgets that player's cached snapshot/hovered rescue target;
client level-unload clears cold HUD animation and revive input state. Shared route/
progression is not reset on dimension transfer. Normal server lifecycle re-sync
from prior versions remains. No new packet layout or protocol bump.

Yeti freeze clear/expiry/death/logout removes its tracked timer and mirror effect
immediately, clearing frozen visual ticks only when this freeze owned state. Server
stop clears the volatile map. Unrelated potion effects are not removed. Dimension
transfer keeps the preexisting freeze countdown policy.

## Tests and honest limits

Three new Forge tests(expected86total): malformed/boundary cold snapshots and
entity-ID reuse; blocked gun actions (knockdown/freeze/offhand/menu/wrong item) keep
ammo/durability/cooldown; frozen/downed/recovered workbench/trader eligibility.
Static regression checks shared gate wiring, input suppression and event cleanup.
No graphical client, two-player PvP/rescue, actual shader recoil or moving VS2 test
claimed. Mock-player tests do not prove packet delivery timing across dimensions.
Local Python suite passed, three Java scripts skipped without javac; CI pending.

No price/recipe/resource/route/world-generation/protected-house changes. All server
and client players should use0.44.4; protocol remains26. One JAR for entire batch.

## Verified publication

Gameplay commit087eeda; CI49506574782 succeeded: Java17build,86headless Forge
GameTests(81terrain/state +5campfire/beacon), required new test success markers,
JAR validation and GitHub publication. Release v0.44.4-build.352-087eeda:
https://github.com/s1nkyy987653e3-sketch/snowy-rails2/releases/download/v0.44.4-build.352-087eeda/snowyrails-1.20.1-0.44.4.jar
One gameplay JAR for all fixes. This replaces pending-CI status above, not client
acceptance limits. Optional later two-client check: cold-downed or boss-frozen
player holding gun cannot fire/spend ammo; after revive/thaw normal fire returns.
Leave/rejoin tracking or change world; no lingering downed cold HUD/hover should
come from cached cold state. Not performed here; no save reset needed. Back up.
