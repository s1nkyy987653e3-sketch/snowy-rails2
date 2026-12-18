# Post-0.46.22 winter equipment and melee audit

## Scope

Test-only audit; no production defect identified. No armor values, weapon damage,
repair costs, frost duration, cold balance, protocol27, drive/fuel or saves changed.
Published player version remains0.46.22. No new release/world migration required.

Eight additional mandatory server GameTests:

1. All16registered winter armor pieces add warmth only when equipped. Holding
   or storing them does not add protection. Equipped contribution matches the item.
2. Full sets retain30/60/150/300seconds capacity. Mixed tiers sum only their slots;
   full-set tooltip matches actual all-four-piece capacity.
3. Armor at its final durability point retains existing warmth. ItemStack NBT
   roundtrip preserves damage; actual hurtAndBreak empties the item and removes
   its warmth contribution. Unenchanted survival stacks used to avoid RNG.
4. All tiers accept existing repair ingredients and reject dirt. Only winter boots
   implement powder-snow walking support. Ingredient acceptance is NOT an anvil
   transaction or repair-cost/XP test.
5. All three melee weapons use real Player.attack against a Zombie while frozen
   or knocked down: event authorization prevents health loss, wear and frost.
6. Accepted real attack damages target, spends exactly one durability and only
   ice pick applies55ticks slownessII plus70freeze ticks.
7. An invulnerable target rejecting hurt does not cause wear or ice effects.
8. Creative attacks still damage and apply ice-pick effect without wear.

## Fixture limitations

Forge FakePlayer instances and direct synchronous Player.attack calls, not actual
client packets/button input, reach/line-of-sight authorization or combat pacing.
Targets are unspawned constructed Zombies, without AI/world ticks. Damage is
asserted as positive, NOT as exact weapon damage/DPS: attribute updates, attack
cooldown, enchantments, critical/sweeping hits and full combat loop aren't advanced
by this fixture. No claim about target death, repeated frost stacking, PVP or boss
immunities. Armor tests calculate capacity directly, not warmth depletion over time
or actual powder-snow collision/physics. Existing real-cold tick tests are separate.
Production Forge Player patch was inspected: onPlayerAttackTarget runs before the
vanilla attack path; positive accepted-hit tests prevent a vacuous blocked result.

## Evidence

First six tests: sourcefa2fb5b0f89a2d2d8fcd4656052814e7086d8722,
CI50313192427success,444source GameTests. Preceding docs-only source570398a
run50312307494was canceled by the newer push; not a gameplay/test failure.
Final eight-case source17fb187427cdebfd7cf4f1b96e0997735fec2a74:
[CI50314241467](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50314241467)
succeeded; job155200078644. All446source-discovered tests are enforced by the
mandatory terminal log verifier; explicit workflow gates require427unique success
markers. Build, headless Forge suite, JAR verification and artifact upload passed.
Release publication skipped as intended. No new production bug reproduced.
Local quick-check, source discovery, explicit workflow gates and git diff-check pass.
No src/main changes and no JAR publication requested.
