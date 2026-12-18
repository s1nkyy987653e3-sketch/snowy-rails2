# 0.38.0 — cab ignition, train power and60second residual warmth

Fixed brass ignition lock+key in cab at local(1,3,23), facingnorth; RMB toggles engine
server-authoritatively only at registered train's exact key position. Actual block
interaction uses normal Forge/VS reach pipeline, no new arbitrary-position action
packet. Item/model/8state variants/loot/creative entry and RU/EN messages included.
Existing trains get key only if slot is air; player replacements never overwritten.
New trains start off/cold, old saves default running to preserve behavior.

TrainSavedData persists EngineOn and TrainHeatUntil. Running requires train+keyon+
fuel. Off transition adds1200game ticks warmth, repeated off doesn't reset grace.
Start requires fuel, resets grace, throttle0+brakes on; stop also resets throttle0+
brakes on (existing smooth braking, no instant teleport/ship stop). Fuel exhaustion
shuts down. Restart does not restart media automatically.

TrainManager fuel/traction/exhaust/chug/firebox/flicker are gated by engine running.
Refuelling off train does not ignite it. Rolling wheel sounds can continue while
braking/coasting; engine chug/exhaust stop. TrainPower updates shipyard-local
built-in fixtures: lamps/desk lamps, head/tail lamps, exit signs, gauges, stove,
forge, samovar and tea steam, firebox. Lamps retain user's ENABLED state, POWERED
property makes even flicker-dim output zero when off. Existing decorative light
models keep shapes and now have LIT emission state; radio standby emission zero.

Radio/TV actions reject playback while aboard an off train (after normal reach and
player checks) and explicitly send a stop to cancel optimistic client playback.
Shutdown removes active train media entries/sends stops and turns theirLIT off.
Unrelated world radios/TVs unaffected. Loaded fixture enforcement once per second
handles reconnect/chunk arrival; toggle applies immediately to loaded fixtures.

WarmthDetector checks train-off before all geometric/heat-source checks, so closed
wagon walls/radiators cannot keep an off train warm forever. TRAIN_COOLING cozy
reason and live existing HUD timer pill reuse countdown field (name retained for
wire/source compatibility). After1200ticks reason NONE -> outdoor-equivalent cold.
Cold reason recomputed every tick while cooling, timer synced every5ticks. Old
mansion countdown behavior retained. Protocol25: update server+clients together.

Regression: all workflow Python checks locally. New Forge test61 covers full off
fixture emission, media not auto-restarting, key retrofit, exact1200tick deadline,
non-renewal, unchanged fuel on toggle, power restoration, NBT/reload and old-save
migration. Static checks gate fuel/smoke/chug/media and train-only electrical scope.
No graphical/VS2 client available; visual key/ship interaction still client-unverified.
No mansion/forest/Vasya/weapon changes.
