# 0.41.0 — original custom title and one-click developer world

Replaces TitleScreen only via CLIENT ScreenEvent.Opening; no pause/container UI
replacement. Original1600x900painted winter railway artwork (mountain layers,
pines, warm green/brass carriage with icicles, rails/signal/power poles, vignette),
animated snow overlay, large Snowy Rails title, engraved railway badge/rules,
double-framed brass/steel cards with rivets, hover/focus accents and5stop route
line.2primary actions + small Options/Quit utilities. RU/EN localization, native
AbstractButton keyboard activation/focus/narration and full descriptive tooltips;
labels not scaled into tiny text. Layout tested for320/427/640/960GUI widths.

For player -> ordinary SelectWorldScreen (existing saves/new world wizard retained,
no forced settings or changes to existing saves). For developer -> loading screen,
3tick paint-before-launch delay, exactly-once guard -> vanilla1.20.1 public
WorldOpenFlows.createFreshLevel4arg flow. Full standard pack/world-loader pipeline,
uses Registry WORLD_PRESET snowyrails:snowy_rails -> createWorldDimensions, NOT a
vanilla/flat fallback. Shared DeveloperWorldSetup sets CREATIVE,commands=true,
hardcore=false, normal difficulty, new GameRules and default pack configuration.
New randomseed, timestamp+UUIDfolder with levelExists collision guard; never loads,
replaces or deletes existing worlds. Preset lookup fails visibly/logged instead
of silently selecting vanilla. Vanilla loading errors honored, returned-without-
launch flow gives explicit alert. Escape cancels only before loading starts.
Dev action is a convenience, not a password/security boundary for singleplayer.

Existing train/mansion/winter spawn generation executes normally. Large first
world preparation cost unchanged. No new permission/protocol/gameplay changes.
Tests: title hook/actions/localization/art, launch-once/unique-save/preset flags,
no deletion/no normal-world fallback; Forge settings/resource test64 confirms
creative+commands+correct bundled winter generator. No graphical client or actual
integrated-server UI click-through available here; API/build tested in CI.
