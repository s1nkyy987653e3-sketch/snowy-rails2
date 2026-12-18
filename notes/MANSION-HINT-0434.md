# 0.43.4 — make mansion light interaction discoverable

Owner asked where the light switch was, then confirmed fixture interaction works.
Added contextual hint to the existing train_interact_hint overlay when crosshair
is on MansionLighting.controlled fixture within saved route's mansion X/Zplot
in overworld. Text explicitly says mansion lights/hearth, current mapped sneak+
use keys, both hands empty. No separate switch, extra blocks, world migration or
server behavior change. No polling server or new packet. Reads existing synced
route origin and only currently targeted client block state.

Hint is a preview, not permission/completion/height validation: client telemetry
has no mansion completion/bedY. Server's exact3Dbounds, completed house, loaded
chunks, build rights, reach and empty hands remain authoritative. A player-placed
controlled fixture vertically above plot may show preview but not toggle; not a
reason to expand server permissions. No hints outside overworld/horizontal plot
or before route sync. No hints in screen/spectator/knockdown/vanilla hiddenGUI;
existing Forge overlay cancellation also respects F8hideHUD. Does not change hand
or atmosphere rendering. Does not claim on/off or crate state without server data.

All existing crosshair hints now wrap at min(360,screenWidth-28), at normal font
size instead of overflowing one unbounded panel. Panel derives from actual wrapped
line count/width and stays above screen bottom for normal supported GUI sizes.
No assertion of fitting arbitrary extreme tiny window or unbounded key-name text.

New Forge test72 exercises shared plot constants at zero/positive/negative route
origins, exact edge exclusion/inclusion, intoverflow. Static test covers actual
render wiring/mapped keys/visibility/limited reads and RU/EN placeholders. Not a
graphical screenshot/layout/GUI-scale acceptance. Native client renderer remains
Dist.CLIENT. Only pure bounds helper referenced by headless GameTest.

Installation guide/README source version and download filename updated0.43.4;
previous0.43.3asset digest removed from current instructions to prevent comparing
new JAR against old hash. Historical test and owner evidence remains explicitly
0.43.3until currentCI completes; no extrapolation of owner confirmation to new hint.
