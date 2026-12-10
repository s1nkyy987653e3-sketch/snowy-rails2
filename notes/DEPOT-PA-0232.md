# 0.23.2 — synchronized physical depot PA network

Replaces per-player playNotifySound at station 4 with 25 stationary sound origins:
x=-32,-16,0,16,32 crossed with z=-48,-24,0,24,48, height10, relative to the depot.
All use the same clip/pitch and are dispatched in one server tick every 180s while
a listener is present; first occupied pulse starts the broadcast. A later player
entering does not restart the announcement for everybody or get a separate clock.
Ordinary network/audio-device latency between different clients is not eliminated.

Dedicated fixed-range SoundEvent (192 blocks) ensures low-volume source packets
reach clients. Resource attenuation distance48 with overlapping coverage; each
source volume0.13 to reduce summation overload. Hall x±38,z-52..58,y1..27 has a
source within25 blocks, checked across the volume in a Forge GameTest. Sounds
remain at their sources as the player walks, not at the position at which the
player first heard the old notification. Minecraft sound category: Voice.

Same 150KB Ogg asset, preloaded nonstreaming resource for shared decoded audio
buffer instead of25 independent streamed decoders. Legacy sound event retained
for saved resource compatibility; no duplicate call from the old notification.
No physical block placements, building reset or station rebuild required.
Local volume and Voice/Master sliders still apply. No manual in-game audio or
third-party sound-occlusion mod test has been performed.
