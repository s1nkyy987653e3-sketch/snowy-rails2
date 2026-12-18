# 0.27.5 — HUD-only key binding

F8, rebindable under Options / Controls / Key Binds / Snowy Rails. Client-only
Forge key mapping, IN_GAME context; consumed at end tick only in a loaded world
with no open screen. Second press restores normal HUD; logout resets to visible.
No packets, saved-world data, cold logic, hand renderer or Options.hideGui changes.
F1 retains its vanilla behavior (and still hides the hand if pressed separately).

RenderGuiOverlayEvent.Pre hides interface overlays, including vanilla crosshair,
chat, player list, debug and subtitles and our hotbar/vitals/revive/train hints.
Allowlist retains vanilla frostbite/vignette and Snowy Rails atmosphere/blackout.
Knockdown overlay retains blackout and frost but skips countdown text in this mode.
Menus and inventory screens remain usable, as do revive and other input actions.
Other mods that bypass Forge HUD overlay events aren't controlled by this toggle.

Offline safety contract checks key registration/localization/context, reversible
state/reset, allowlist and absence of hideGui/network/hand changes. Actual keyboard,
shader/client rendering and GUI behavior require graphical-client testing.
