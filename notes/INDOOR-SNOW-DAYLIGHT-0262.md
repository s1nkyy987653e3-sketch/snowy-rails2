# 0.26.2 — indoor snow and ordinary time
Replace sky-light checks for atmospheric snowfall with motion-blocking cover,
which includes glass roofs and upper floors. Snowflake particles now check roof
cover on spawn and before/after EVERY move; enable collision and remove on landing.
This prevents outdoor flakes drifting under roofs/windows later in their lifetime.
The vanilla snowflake provider is replaced client-side using vanilla snow sprites;
windborne white-ash accent uses the same protected snow provider. Outdoor vanilla
weather is retained, and no blocks/furniture/house template are changed.

Versioned one-time daylight restoration enables doDaylightCycle even in saves
already carrying the old migration flag. Does NOT setDayTime, accelerate time or
reset the day counter; later deliberate admin gamerules remain respected.
Existing winter weather/thunder policy unchanged (daytime may still be overcast).
Regression: transparent/opaque cover, upstairs, open sky and above-roof positions;
legacy old migration flag now upgrades, V2 reload doesn't override admin changes.
