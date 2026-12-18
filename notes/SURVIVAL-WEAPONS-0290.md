# 0.29.0 — original survival-style first-person weapon presentation

Atmosphere inspired by worn underground survival equipment, not reproductions of
Metro meshes/textures/character arms. Original procedural worn steel, walnut,
rubber/tape and brass detail atlas. Existing pistol14->26 parts, rifle28->38,
automatic38->51: barrel bands, open rear/front sights, grip/stock tape, bolts,
receiver hardware and bolt handle. Original base material atlases retained.
Both left/right first-person displays adjusted; all other item contexts preserved.

ClientWeaponPresentation: holdV (rebindable) eases toward a16% FOV reduction and
centred raised weapon stance. This is a presentation/zoom stance, not a claim of
pixel-calibrated iron-sight ballistics. Gentle frame-interpolated breathing/walking
motion, reduced while aiming. Bounded cosmetic kick follows rising server cooldown,
decays quickly and never writes player rotation. Existing gun aim recoil, hit rays,
fire rate, damage, ammunition, durability and packets unchanged.

Render local skin/sleeves via PlayerRenderer, mirrored by dominant arm; support arm
only when offhand empty. No offhand item cancellation. First-person main-hand guns
only, no screens, spectator or detached camera. Arms invisible when player invisible.
State resets outside applicable view. F1 and independent HUD-toggle logic untouched.

Static CI checks: model bounds/UVs/material, both hand displays, client-only scope,
free-offhand guard, paired matrix pushes/pops and no gameplay mutations. Existing
Forge tests remain. No graphical-client verification/calibration yet: arm alignment,
shader compatibility and exact sight framing must be checked in a running client.
