# Post-release cargo/lever transaction audit (0.46.18 source)

## Scope

No new production gameplay defect was identified in the examined cargo transfer
or lever normalization paths. This is a regression/CI package, not a new JAR or
balance/drive change. Published 0.46.18 remains the player download. Protocol27,
world format, recipes and resource costs are unchanged.

## Twelve additional real server cases

Nine new CargoTransactionGameTests call the actual vanilla ChestMenu returned by
TrainStorageBlockEntity, its slot/click operations and its real Forge InvWrapper:

- full player inventory: shift-take does not lose stored cargo;
- partially available matching named stack: only the fitting quantity moves;
- identical item with different NBT: no forbidden merge;
- full cargo: shift-deposit leaves both sides unchanged;
- partial shift-deposit: exact tagged remainder and saved/reloaded cargo;
- right pickup / right place / left merge: tagged stack split and total preserved;
- partial capability insert: correct remainder, caller input unchanged, no alias
  from incoming/remainder stack into owned stored cargo;
- simulated insertion/extraction: no mutation, detached preview, oversized real
  extraction returns existing quantity once;
- damaged, enchanted, named unstackable tool: roundtrip shift transfer preserves
  every item property without duplication.

Three TrainControlAccessGameTests use real packet encode/decode and the production
packet/control path. They cover all 256 signed byte directions, ensure a throttle
request changes at most one step without coal consumption/auto-ignition, and check
that zero/repeated brake requests leave saved state unchanged.

These direct menu operations deliberately test valid transactions, not a fake
replacement for Minecraft's ServerGamePacketListenerImpl checks. They do NOT
prove delayed packet handling, real-client click synchronization, VS movement,
coop races, world unload timing or physical braking. Existing tests separately
cover live menu access, block identity, moving transforms, locks and revoked
retained automation handlers. No new null/malformed-wire policy is introduced.

## Source-discovered CI gate

Previous work repaired 60 missing manual success gates. This follow-up adds an
automatic check against every @GameTest method in src/test/java, including extra
method annotations. It fails closed on unparsed annotations, wrong namespace,
empty discovery and duplicate marker names. Every discovered method must emit
its exact terminal successful marker in the actual Forge server log. Duplicate
markers cannot stand in for another test. Existing explicit fixture milestone
gates remain too; the automatic method gate is additional, not a replacement.

This prevents a future test from silently missing the hand-maintained CI list.
The parser is intentionally restricted to current Java test conventions: if those
change, CI must be reviewed, not silently skip the new syntax. It is not a Java
compiler or proof of the adequacy of assertions inside any test. Local regressions
exercise missing/prefix/nonterminal/duplicate markers and invalid discovery.

## Evidence

Local quick-check and diff-check pass; three JDK-dependent suites are deferred to
remote CI. Baseline test source db0f993 / CI50280926846 succeeded: build,
379 source GameTests, required markers, JAR verification and artifact upload.
No release was requested or published for this test-only package.
Final source 3e48a25 / CI50281938129 succeeded: full build, headless Forge
server, all 379 source-discovered successful method markers, the 360 explicit
unique legacy/milestone success gates, JAR verification and artifact upload.
Release publishing was skipped, as intended. Local quick-check/diff-check passed.
GitHub log archive download via the sandbox returned EOF, so no local replay of
the downloaded full log is claimed; the new verifier ran inside the successful
required headless step in CI. Both independent complete server runs were green.
Published v0.46.18-build.515-27e985c remains unchanged, with JAR asset digest
`f520f2dad16842f9e6f10a2c30a8d447214f664c6b5bb9d179416f657e538c96`.
