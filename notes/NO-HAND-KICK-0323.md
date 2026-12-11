# 0.32.3 — remove unwanted shot hand movement

User confirmed all muzzle flashes and mansion illumination work. Requests removing
ugly back/up hand movement, especially survival-only. Remove explicit shot Z
translation and X rotation from RenderHandEvent, keep aim/walking sway and camera.
Override GunItem.shouldCauseReequipAnimation: same gun durability sync does not
trigger vanilla lower/raise animation. Real hotbar slot/item switches still animate.
No ammo/durability/cooldown/fire/flash changes. Regression asserts no hand kick
and survival damage-only suppression. Video page at https://youtu.be/5v_RCYzffig
opened as metadata only: no playback/frame access; no visual analysis claimed.
Forest/path and Metro smoke deferred, not changed by this targeted fix.
