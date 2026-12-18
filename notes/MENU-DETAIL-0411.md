# 0.41.1 — dispatch-console detail pass for the main menu

Visual-only: preserve2main actions/player save browser/one-click developer world,
Options/Quit, keyboard narration/focus/tooltips, generation and all gameplay.

Always-visible additions: cast metal perimeter corners, screwheads/slots, fine
border scale marks, etched frost crystals, narrow pane reflections; SR/P47serial
plate; brass analog+digital clock showing actual local system time (refreshed
once/second, never simulating a game clock); recessed enamel title plaque;
metal-panel grain, inner bevel/highlight/shadow; button latches/status lenses,
lower ventilation and separators. Route now has5socketed station lamps, ties and
slow traveling dispatch pulse. Increased snow overlay42->64lightweight flakes.

Wide/tall layouts only(total>=450 and sufficient bottom clearance): extra43px
3section instrument rail: analog pressure-style dial, dispatch indicator bank,
animated radio-style spectrum. These are decorative instruments, NOT live world
telemetry/network status. Hidden rather than shrunk on small GUI to preserve
readable labels/no overlap. RU/EN labels. Clock always fits in compact top corner.

Original painted1600x900backdrop adds far station hut/timber boards/door glazing/
windows/SR47enamel sign/gutter/chimney/icicles, carriage rivets/vents/step, signal
ladder/enamel plate/base, subtle warm blurred window/signal halos. No generated
AI/external art; deterministic existing Pillow generator. Keeps existing mood and
train silhouette. Backdrop shared by developer-loading screen, function unchanged.

Static regression covers decorative-only helper, clock, responsive visibility/
bottom clearance, labels plus previous save-creation/preset/permissions safety.
All existing64Forge tests retained. No graphical-client UI preview available.
