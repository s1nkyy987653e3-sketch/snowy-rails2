# 0.40.0 — upward aim recoil + subtle camera shake

User now requests aim to climb upward with slight screen shake; supersedes old
cosmetic-only camera policy, NOT the standing no weapon/hand backward-up kick.

Server-authorized WeaponShotS2CPacket -> existing local-shooter check -> onShot
queues bounded impulse using existing per-gun recoilPitch field (automatic .65deg,
pistol2.1deg, hunting3.8deg), .75multiplier when RMB/rebindable aim held. No
recoil on dry fire/cooldown rejection/other players. First-person local player only.

Pure WeaponRecoil accumulator consumes65%remaining impulse once per client tick;
final <.001deg remainder consumed exactly then zero. Actual player pitch rises,
clamped[-90,90], subsequent aim/raycast follows normal look packets. No forced
recenter: mouse can compensate. At most8deg pending in delayed packet burst.
Per-gun impulses bounded4deg; nonfinite inputs ignored. Item/slot/player changes,
menu/thirdperson/death/spectator/inactive world reset queued impulses and shake.
Pause excluded. No render-frame-dependent gameplay angle writes.

Additional bounded pitch/yaw/roll oscillation .08/.10/.07deg max with existing
kick envelope (.62decay/tick): small short shake, no zoom pulses. Render camera
changes additive to other viewport effects. Hands/model transforms untouched;
no hand kick/durability re-equip, no changes to damage/ammo/cadence/audio/models.
No network format change. GunItem only exposes its existing recoilPitch getter.

Forge test verifies all3magnitudes, aimed reduction, finite upwardsteps, exact
settling, auto burst climb, reset, nonfinite ignore, bounded backlog and pitch
limits. Static controls/presentation tests updated for requested real pitch and
smallroll while retaining no hand-kick/authoritative shot checks. No client visual
or network-play feel assessment available; values may need user feedback.
