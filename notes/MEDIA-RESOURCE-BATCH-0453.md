# 0.45.3 — media decode, memory, audio IO and discovery batch

## 1. Image/GIF/video decode bounds and cancellation

PNG/JPEG uses ImageReader metadata first: reject invalid/>4096side/>8,388,608pixel
images before pixel read. TV files >256MiB rejected. GIF canvas uses actual logical
screen descriptor instead of first subframe dimensions, checks canvas/each frame,
reads sequentially up to existing480frame cap (no unbounded getNumImages scan),
and disposes Graphics2D/readers on failure/cancel. Image phases and each GIF/video
iteration check interruption. Interrupted decode reports cancellation rather than
successful stale partial asset. Existing generation checks still prevent publication.
MP4 source-frame budget14,400(60sec*240fps) bounds traversal even for bad timestamps;
nonfinite timestamps rejected. Existing6fps/60sec/360outputframes policy preserved.
Video dimensions checked on decoded picture before conversion, NOT a guarantee
against decoder-internal allocations before that first decoded picture. No claim
that third-party codecs are sandboxed or all malformed input has bounded CPU/heap.
No actual H.264 clip/real client run tested in this batch.

## 2. Decoded payload cache

Replace clear-all-at12entries cache with access-ordered weighted cache: <=12entries
and <=64MiB retained frame-array payload. Uses decodedBytes after completion, evicts
least recently used until both limits hold, rejects single oversized entries,
handles replacement/overflow/negative weights. Active playback still owns its asset
and can exceed this budget; codec working memory/Java objects/GL/audio buffers are
not counted. This is not a whole-process RAM cap or measured FPS improvement.
World departure still clears cache. Existing per-channel frame caps unchanged.

## 3. WAV stream IO / real regression fixture

Audio read demand >1MiB or negative rejects before native buffer allocation. WAV
accepts1..8channels and8k..192kHz finite sample rate. Existing8/16/24/32bit conversion
paths remain; no-progress read exits instead of spinning. Existing serialized
read/close prevents post-close reopening. Extended no-device radio JVM suite with
real generated stereo16bit WAV: exact mono downmix, EOF, looping, repeated close,
closed stream, oversize demand and corrupt file. Ogg API is stubbed only for compile;
this test does not exercise Vorbis/native audio/OpenAL or hardware output.

## 4. Shareable filenames / channel list

Network sanitizer rejects ISO control chars and >160UTF-16-unit basenames rather
than truncating to a different file. Existing basename path stripping, colon/dot
rules preserved; ordinary Cyrillic names remain. Both local selectors skip names
that would change in transit. TV discovery has deterministic case-tie sorting and
returns immutable channel/rejected snapshots; sidecar audio never becomes standalone
video. File content stays local; this does not distribute custom files to teammates.

## Tests and acceptance

Six new Forge tests(113total): cache byte/LRU/replacement/oversize/clear;
count/overflow/zero/negative weights; real PNG+forged oversized IHDR without giant
allocation; real two-frame GIF/scaling/loop/payload; cancellation at entry; Unicode/
control/length names+real temporary discovery/sidecar/immutability. New static
wiring checks. Extended existing standalone radio JVM test for real WAV(not another
Forge test). Local Python suite passed;3Java suites skipped without javac. Full CI49668015726 passed, including standalone WAV,113Forge tests, strict JAR verification and publication.
All temporary media generated in OS temp dirs/cleaned, not committed assets.
No changes to models, route, physics, weapon recoil, protected house, prices or
resource balance. New limits on user media are intentional and documented.
Protocol26; same0.45.3for clients/server. One JAR plus verification sidecars.

## Published evidence

Release `v0.45.3-build.369-0ab0d41`, gameplay066bad4 + runtime-path fix0ab0d41.
First full run49667127625 compiled and ran113tests, but3real decode tests failed:
JCodec was embedded only for packaging, absent from Forge source-run module path.
Added same pinned0.2.5 via minecraftLibrary; no decoder stub/test weakened.
Rerun49668015726 succeeded, all113Forge tests and standalone Java suites passed.
Published JAR12,963,763bytes. SHA-256:
`f6ff3a1b3b3f1ef3df0b3cd95f1cf3d1efda2146a3126fa8dd448fade1e8e5ae`.
GitHub asset digest independently matched release/CI checksum via API; not a local
redownload or signature. Exactly JAR + sha256 + build.json assets. Only JAR in mods.
No graphical client launch, full route, actual MP4/Vorbis/OpenAL/shader/VS2/coop
acceptance claimed. Existing owner reopen-world quickcheck still unconfirmed.
