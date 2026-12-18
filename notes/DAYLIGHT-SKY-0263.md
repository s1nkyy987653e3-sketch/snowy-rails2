# 0.26.3 — vanilla daytime sky no longer hard-coded night blue-black

The winter biome retained sky_color726564 (#0B1624) and fog_color1582652
(#18263C) from the permanent-night artwork. Vanilla uses biome sky color even at
noon; shaders may replace the sky independently, explaining the discrepancy.
Set sky_color8364543 (#7FA1FF) and fog_color12638463 (#C0D8FF), normal daylight
biome colors. Vanilla time/weather modulation still darkens them at night or in
bad weather. No forced-bright client renderer, time reset, gamerule override,
weather change or house/template change in this patch. This fix does NOT establish
why an external action may keep switching doDaylightCycle back to false.
Existing worlds keep the same biome key; restart game/server to reload registry
resources. No new world or house rebuild required.
Forge test checks the actually loaded biome sky/fog colors and snowy temperature.
Visual shader/nonshader comparison has not been performed in a running client.
