# 0.35.0 — restore house on open flat snow field

Screenshot70 feedback supersedes tree-ring request. Remove both ring classes and
all ring generation. House remains exact authored template, contents untouched.

MansionFieldMath reserves broad local field x[-258,-14],z[-128,128], keeping rail
and power line beyond it. New preset surface generation skips raised relief and
carved water in that field; biome decorations skip intersecting field chunks plus
4block margin (after track/power/depot handling). Rest of20km route keeps terrain.

Existing saves get one startup OpenSnowFieldVersion1 restoration: preload chunks,
level replaceable natural columns at route bedY with snowy top, remove natural
hills/floating snow/logs/leaves above, fill up to16blocks beneath. House rectangle
excluded entirely. Any non-natural build/BE blocks column edits; no house reset.
Natural player-made snow/dirt/stone/logs/leaves in field cannot be distinguished
and can be removed. This is a one-time landscape restoration, not lossless undo.
Previous source-state provenance does not exist. Changed interior/player builds
(non-natural) retained, but columns with those blocks may remain uneven.

First load can be longer due to preloading/restoration. No work is spread across
visible gameplay ticks. Flag prevents re-levelling on subsequent logins.

Static integration checks, pure field-boundary tests, Forge natural hill+floating
snow removal, chest/house preservation, actual newworld surface samples and
heightmap checks. Existing60Forge test count retained. No client visual test.
