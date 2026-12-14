# 0.42.2 — bounded progression audit and save recovery

## Confirmed by code, not a full survival playthrough

- TrainRecipeRegistry: four Tier2 recipes require stage0, Tier3 stage1, Tier4
  stage2. CraftRecipeC2SPacket validates the open train workbench menu, stage and
  ingredients on server, consumes materials, then calls ProgressionManager.
- ProgressionManager: crafting credits armor immediately; equipped armor is
  checked every20ticks and shared globally through overworld SavedData and sync.
  Merely carrying found armor never credits it. Guide now explicitly explains it.
- Four distinct slot bits per tier; duplicates cannot advance progress. Complete
  Tier2->stage1, Tier3->stage2, Tier4->stage3. Stages never naturally decrease.
- RouteConstants gates5180/10180/15180 require stages1/2/3 respectively, target
  stations2/3/4 and clothing tiers2/3/4. RouteManager physical gate blocking and
  semaphore placement read the same stage; unlock synchronizes built gates.
- Guardian death guarded by route identity and EncounterDeathHandled. Victory
  persists in RouteSavedData.YetiDefeated; leftover drift cleanup after victory
  and saved-route tests already exist. Finale unlock is not boss victory.
- Depot arrival text directs players into the warm depot, but is emitted when
  the station is built, not proof of physical arrival/completion. A durable,
  arrival-based campaign-completion indication still needs separate review.

## Narrow fixes

ProgressionSavedData.load now monotonically recomputes the stage from recorded
masks. Before this, inconsistent/older NBT with a full mask and stale stage remained
stuck: re-equipping the already credited pieces returns false, so did not trigger
unlock recomputation. No report of a real player save affected; fix is defensive,
not a claim to have reproduced a user failure. Existing stage overrides preserved;
missing masks are never invented and higher-tier masks cannot skip missing Tier2.
Recovery marks SavedData dirty so it will persist. Does not broadcast celebration
on load; first login sync gets the recovered stage and route gates read it.

Invalid armor slot indexes now rejected instead of wrapping with &3. Current
production callers already validate slots; this hardens the public state API.
No recipe/cost/loot/generator/route reset/network protocol changes.

## Regression

New Forge test67 exercises every partial/full set, duplicates, invalid slots,
per-tier save/load, no repeated unlock, stale-stage recovery+dirty flag, preserved
legacy/admin stage, out-of-order masks, sanitation and every gate/station threshold.
Static regression checks also included in quick-check and CI. Real-client route,
resource sufficiency, co-op and completion UX are not declared accepted here.
