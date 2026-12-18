# Physical mansion switch and station reserve authorization

## Defect and boundary fix

StartingMansion.toggleLightsFromFixture previously checked spectator/build/reach
but not alive/removed state, dimension identity, freeze or knockdown. The general
Forge cold handler cancels incapacitated RightClickBlock events, but both it and
the mansion callback subscribe at the default priority. Mutation should not rely
on which listener happens first or whether a caller remembered to post that event.
The actual shared physical-action method now validates these conditions before
reading block state or changing lights, the cargo lock or heat deadline. This is
code-path hardening, not a claim of a user-reported/reproduced client exploit.

The clicked FULL chunk must already be present (getChunkNow) before querying its
block; the existing full-plot loaded-only preflight remains. OP light commands
remain separate and intentionally do not inherit survival-player restrictions.

Both the physical switch and station reserve now use the existing finite distance
predicate, comparing feet position to block center with squared radius 36. The
old '> 36' negative rejection admits NaN mathematically; an explicit finite
positive check does not. Ordinary range is still six blocks, not the train's
eye-position range. No VS transform is added for static authored stations/house.
Removed reserve players and pre-canceled directly invoked callbacks are ignored.
No assertion is made that vanilla client movement ordinarily admits NaN positions.

## Resource policy preserved

The reserve still needs sneak + main-hand interaction with BOTH hands empty,
a living capable builder, a built/unlocked station 1-3, an already loaded clicked
storage and the existing survivor-lock rule. Capacity remains deliberately empty
main-inventory slots, NOT merging into partial stacks. No partial grants, drops,
loot-table roll or clicked-container edits. Clothing and starter crowbar retain
independent once-per-team flags and legacy-save behavior. Costs/content/balance,
recipe progression, train drive/fuel and world/network schema are unchanged.
Protocol stays 27; install the same mod version on server and every client.

## Added coverage

Seven mansion cases cover actual switch lifecycle, direct callback rejection,
freeze, knockdown/recovery, dead/removed/cross-dimension/null callers, exact six-
block boundary, pre-canceled and occupied-hand callbacks, and nonfinite input.
An eighth posts real frozen and recovered block-interaction events on the Forge
bus: cancellation alone must not leave light/heat/storage side effects.

Seven reserve cases invoke the real event callback for once-per-team delivery
across route reload, full-inventory retry, freeze/downed recovery, cancellation
and occupied hands, dead/spectator/removed players, range and nonfinite inputs.
They compare pending loot NBT to prove the clicked crate is not rolled or edited.

Malformed positions are deliberately synthetic getter fixtures: entities/chunks
are not actually moved to NaN/infinity. Mansion fixtures install isolated completed-
site metadata, a real light and a real loaded crate, not a whole reconstructed
house. Fixtures restore route/progression/site state and changed blocks. These
are server authorization tests, not client visuals, multiplayer, moving VS,
performance, complete house-template migration or full survival acceptance.

## Evidence

Local quick-check/diff-check pass. Initial source 5aedb299a645c46fc6db66b315fea3cabb27f518 / CI50285127404
succeeded: full build, 393 source GameTests and their mandatory runtime markers,
JAR verification and artifact upload. No release from this baseline.
Final source 108a5dc20ce75de5a87c8c71dce4f7d8130a2285 / CI50286158785
succeeded: full build, all 394 source methods emitted required runtime markers,
375 unique explicit legacy/milestone gates, JAR verification, artifact upload and
publication. The extra real Forge-bus freeze/recovery case passed. Superseded push
CI50286159618 was cancelled by dispatch concurrency, not a test failure.

Release: v0.46.19-build.522-108a5dc.
JAR: snowyrails-1.20.1-0.46.19.jar, 13,018,130 bytes.
SHA-256: `746d7e85d3d9a0d126a178cefeb630241a72170714356649135de83c26eb0c70`.
CI checksum annotation matches the published GitHub JAR asset digest. No real
client, multiplayer or VS acceptance is inferred. Back up the full world, remove
the old mod JAR and update server/clients to the same version. No house/train
reconstruction is required. Protocol remains27 (0.46.18 protocol), not26.
