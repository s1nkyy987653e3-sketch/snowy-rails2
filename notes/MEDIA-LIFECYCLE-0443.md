# 0.44.3 — client media session / asynchronous resource batch

## Correctness and resource lifetime

- Client level unload disposes both media registries and TV decode cache, including
  dimension transfer, not only network logout. Sound instances also bind to the
  exact ClientLevel object and stop if it changes (same coordinates cannot carry
  old audio into another world). Unloaded source chunks mute audio until available;
  no transforms, raycasts or chunk reads while source is unavailable.
- Removed TVs have their sound, screen and texture disposed by client tick even
  when their block entity no longer exists to tick. Stopped radio entries pruned.
- TvScreenState.close invalidates asynchronous work, cancels outstanding task,
  releases current asset/frame references and closes texture. Unload then clears
  the shared decoded cache. The executor stays daemon/session-reusable; no thread
  is recreated per TV. Cancel cannot forcibly abort third-party decoder code, but
  late results cannot republish screen/cache/chat after close.
- Decoder publication goes through the client executor with generation check both
  before queuing and on application. Retuning cancels prior task and schedules the
  new one even if old work is finishing; previous decodeQueued could skip that work.
  Switching to no-signal clears old channel key/asset instead of retaining picture.
  Cache bound corrected to at most12entries, cleared on world departure.
- Repeated same radio selection/silent no-signal TV replay reuses the current
  playback instead of recreating stream/texture. Normal changed selection still
  switches immediately. Existing matching-video TV dedup preserved.
- Sound async completions after stop explicitly close newly opened streams rather
  than hand them to playback. Delayed audio error chat checks stopped/world state.
  CustomRadioAudioStream serializes read/close so shutdown cannot race decoder
  ownership and reopen a source after close. Standard sound-engine ownership still
  applies after a valid handoff; this is not a blanket guarantee of all driver races.

## Verification scope

Two new Forge tests(expected83total): generation/retune/queued callbacks/close/
new-session independence; live resource handoff/late closure/close-error cancellation.
Static regression wires these primitives to actual audio/TV paths and unload/tick.
Actual OpenGL texture release, media decoding/display/audio, timing under rapid
world changes and VS2 acoustics need a real graphical client. No such test claimed.
This package changes no media content, controls, route balance, train physics,
world generation, protected house or protocol26. One release/JAR for whole batch.

Local Python suite passed; three standalone Java checks skipped without javac.
CI compilation, Forge tests, JAR validation/publication pending at this entry.
