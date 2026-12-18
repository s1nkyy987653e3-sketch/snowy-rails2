# Post-0.46.22 timed consumable lifecycle audit

## Scope and unchanged policy

No new production defect has been identified in the reviewed consumable paths.
This is a test/CI audit, not a new gameplay release. Published0.46.22 remains the
player JAR; no Item implementation, food value, healing, warmth, duration,
cooldown, balance, train drive/fuel, protocol27 or saved-world format is changed.

MedkitItem and EnergyDrinkItem already validate the active held stack and player
state at completion. Existing detached-stack tests remain. VillageDrinkItem uses
vanilla food completion, two nutrition and0.3saturation modifier, DRINK animation
and32use ticks. These are NOT energy drinks. Current registered drinks have no
return-container behavior: this audit does not introduce free bottles, buckets
or a new crafting remainder. Absorption medicine at full health and partial
warmth-item wastage remain existing policies, not defects "fixed" here.

## Lifecycle fixture

FakePlayer.tick is a no-op. These tests instead subclass FakePlayer only to expose
LivingEntity.updateUsingItem, then call real item.use and advance the protected
item-use countdown through the final tick. Vanilla/Forge completion, stop-use and
item callbacks run. No effect/food/world/entity tick, physics or clock advancement
is fabricated by this helper. Cooldowns advance explicitly via ItemCooldowns.tick.

The final-tick assertions do NOT call item.finishUsingItem as a substitute for
normal use. Additional direct calls only probe replay/rejected completion after
a real start/finish/cancel. This is not a duration-based security gate against
arbitrary external server callers invoking an Item callback by hand. Existing
Forge event listeners are used; the temporary canceled-start listener is scoped
to the exact player and always unregistered in finally.

## Fourteen additional mandatory cases

- all three medicines, both hands: no early effect/cost, exact final heal/warmth,
  regeneration/absorption, one survival item, cooldown and no callback replay;
- existing40/100/160medicine cooldown boundaries and restart;
- creative medicine count retained, benefits/cooldown still apply;
- energy drink in both hands: exact instant warmth, source duration/rate,
  speed/haste, one item and200tick cooldown, no replay;
- interruption immediately before completion: no effect, cost or cooldown;
- freeze/downed transition at the final tick: no consumption/benefit;
- last offhand energy drink at full inventory leaves all main slots untouched;
- creative energy drink keeps count while applying existing effects/cooldown;
- full-health/full-warm start policy, including army absorption eligibility;
- all six village beverages in both hands: real food completion, nutrition,
  saturation, one item, no energy buff/warmth/cooldown or new return containers;
- canceled Forge start cannot produce a later consumable benefit/cost;
- last medicine of every type/hand at full inventory changes only that hand;
- offhand use/completion cannot hijack an active main-hand medicine; subsequent
  legitimate energy-drink use remains allowed despite medicine's own cooldown;
- warmth-only completion at full health saturates safely at the current gauge cap.

Fixtures are synchronous server actions with real item-use completion, not actual
held-button input, sockets, a full player tick loop, client animations, multiplayer
or survival combat. No actual bottle/can-drop world behavior is claimed for items
which do not currently implement it. No world/global progression data is changed.

## Evidence

Local quick-check/diff-check pass (local Java suites require CI JDK).
Initial source1a76e32a790ce59a6d8df45d94f91f36d9c4028a / CI50309636624
succeeded: full build,435source GameTest/runtime markers, JAR verification and
artifact upload.

Final test source3266e758fa721182d6bda77e20f26acb908c4313:
[CI50311143439](https://github.com/s1nkyy987653e3-sketch/snowy-rails2/actions/runs/50311143439)
succeeded, job155189429617. All438source-discovered GameTests are covered by
the mandatory terminal log verifier; the explicit workflow gate additionally
requires419unique success markers. Both new test-list gates and source discovery
checks pass locally. Remote build, headless tests, JAR validation and artifact
upload succeeded; publication was skipped as intended. The initial435test run
also passed. No failed production probe was needed: the14new cases passed without
changing any src/main file.

Published release remainsv0.46.22-build.536-b4beea4. Its JAR GitHub digest was
rechecked after final CI and remains
b6e242bf42de332142330c7db36b4ad958e04a863b99acd25b18cf47d08a759d.
No new player download or world migration is needed for this test-only audit.
