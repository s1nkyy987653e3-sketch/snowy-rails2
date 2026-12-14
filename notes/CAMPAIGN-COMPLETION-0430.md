# 0.43.0 — persistent arrival-based journey completion

Existing arrival announcement is tied to station generation. It remains an
approach/PA hint, not a completion trigger. Added CampaignCompleted to route NBT,
missing=false for legacy worlds, save/load, reset=false only on existing explicit
new-route reset. Does not infer completion from an already built depot or victory.

Server overworld level END tick, once per second, checks initialized route,
station4built, guardian defeated, existing shared progression finale unlocked,
then online alive non-spectator inside authored heated depot bounds relative to
route origin/bedY/station4.worldZ. Bounds x[-38,38],y[0,27],z[-52,58], not broad PA
radius, chunk-loading distance, train telemetry or client claims. Finite coordinates
only. No block/chunk reads, no requiring the original train to remain present.
Completion is shared: one eligible teammate suffices; no per-player achievement
or forced inventory/armor requirement at destination. Creative can test this too.

Successful false->true transition marks data dirty before broadcasting localized
completion+freeplay text and one per-player vanilla toast sound. No title overlay,
credits, input lock, rewards, teleport, boss respawn, world close, rebuild or new
network packet/protocol. Subsequent ticks/other arrivals do nothing. Login after
completion gives one quiet saved-result chat reminder without re-celebrating.
Guide explains actual completion condition and differentiates construction hint.
The normal current stage goal remains the tier/finale unlock status, not new quest
tracking; saved result is explicitly available in chat on reconnect.

Forge test68: prerequisites, missing station/guardian/stage/arrival, all six bounds,
NaN/infinity, alive/spectator eligibility, dirty flag, second arrival, save/reload,
legacy missing marker, explicit route reset. Static CI/quick-check wiring verifies
server hook+position offsets, no chunk/block reads/rewards, RU/EN strings. This is
not a substitute for a complete survival route or graphical completion check.
