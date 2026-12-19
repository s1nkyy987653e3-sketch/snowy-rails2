# 0.46.27 — contextual survival pass

- Tutorial choice before creating a named campaign; vanilla create-world entry rerouted to themed difficulty/name/tutorial flow. Existing saves get a one-time choice. POI cards are server proximity-checked, only for built interiors, suppressed aboard the train, persisted per player and fade in/out. Mansion cooling warnings remain safety information even when tutorial is skipped.
- One additional torch, only at first starter-gear grant. Existing players are not repeatedly granted items on respawn.
- Apartment leftovers/fridges now roll 1–3 small junk/food entries and one guaranteed useful pool. Previously generated containers retain their inventory.
- Workbench has noninteractive hidden mirrors for all inventory slots, so the active container synchronizes consumed materials/results; affordability already reads that inventory live.
- Functional radiator blocks have faint red full-bright halos plus level-3 local light; broken radiators are unchanged. Fresh unlit campfires have subtle amber markers without emitting heat or affecting fuel; spent ones do not.
- Survival campaign mining cancelled, creative editing remains available. Bullet impact destroys vanilla glass/panes (including stained), without drops; custom machines/lamps are not glass targets.
- G (rebindable) requests a six-second left/right exercise when cold is below 75%, outdoors/non-cozy. Twelve alternating movements, minimum four server ticks apart; success restores a third of maximum warmth (at least ten seconds). Fixed one-minute persisted cooldown from starting, including cancelled attempts. Server cold timer pauses only during the bounded session; damage/enemies continue. Esc, expiry, incapacitation, disconnect/dimension travel end the session. Random periodic hotbar reminders use the actual bound key.

Protocol 30: clients and server must update together. Source checks and CI/headless GameTests cannot establish client visual quality, VS2 particle attachment or real co-op acceptance. Protected house schematic unchanged; no existing saves are deleted or regenerated.
