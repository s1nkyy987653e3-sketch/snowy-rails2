# 0.38.2 — mounted left-window ignition and readable cooling HUD

Key moves from (1,3,23) to (2,3,24): left when looking forward along+Z,
under left windshield at(2,4,25), NORTH facing back into cab. Model's back
plane z16 now touches solid brass wall at(2,3,25). Builder uses full solid
HULL_BRASS_TRIM there. Retrofit converts only original HULL_CRIMSON/air backing,
checks NORTH face sturdy before installing into air. Other edited backing/slots
are not overwritten. Removes old(1,3,23) only if it remains ignition and new
mounted ignition exists. No engine-state/throttle/heat reset on relocation.
Directional hitbox matches key/panel footprint including backing edge.

Cooling HUD retains normal-size heat-fading title and countdown only; never
tries to squeeze secondary reason into remaining pixels, for both train and
mansion residual warmth. Other cozy-context reason labels unchanged.

Static tests cover new coords/sturdy support/old-slot relocation/HUD gate;
existing Forge ignition test now verifies mounted key+solid backing and legacy
key removal as well as lights/fuel/cooldown/NBT. Client screenshot unverified.
