# 0.43.2 — legitimate firearm hits no longer rejected by melee cadence

## Narrow defect/fix

GunItem authorizes automatic shots every2ticks and spends one round+durability
before hitscan. YetiBossEntity previously shared a4tick accepted-player-hit gate
for all sources. GunItem already lowers vanilla invulnerableTime to<=3. Therefore
an equal-damage automatic bullet at t+2 was rejected solely by the custom4tick
gate even after the previous successful shot. Not an accuracy or recoil issue.

GunItem now routes actual server hits on YetiBossEntity through hurtByGun.
That path shares the existing Math.min(18,amount), ice multiplier.35, super.hurt
vanilla armor/effects and successful-hit timestamp; only interval is the existing
AutomaticRifleItem.SHOT_INTERVAL(2). Ordinary hurt/player attacks retain4ticks,
non-player sources and bypass-invulnerability behavior retain previous handling.
No item-hand detection hack that also relaxes melee while a gun is merely held.
Other mobs retain their original hurt path. No ammo refund on misses or rejection
by armor/events/other player simultaneous hits. Global lastPlayerHit still means
simultaneous teammates can interfere; no claim of perfect per-shooter coop cadence.

No changes to700HP,6armor,ice phases, ammo consumption, gun damage/range/cooldown,
recoil, muzzle FX, sounds or network protocol. Firearm damage at intended cadence
increases relative to the buggy state, but no new damage/stat tuning is applied.

## Actual regression, not only arithmetic

Forge test70 uses real boss hurt pipeline and vanilla armor: first hit damages,
same tick/t+1reject, t+2equal firearm hit damages equally after same iframe reset
as GunItem, ordinary hurt still rejects then recovers at4ticks,100raw firearm hit
has same loss as18raw (cap preserved), ice target receives less than unarmored
phase, maxHP700. Fixture entities not added to world; no route/guardian death or
player save effects. Static CI checks production GunItem->hurtByGun wiring,
server ammo/cooldown ordering and shared reduction pipeline. Fuel/ammo scenario
test now reports the new cadence; historical0.43.1audit remains historical.
No graphical or full server-gun raycast/client-auto test claimed from this unit.

## Weapon availability / melee audit (not accepted as guaranteed loadout)

- Firearms in mansion_supplies are weighted alternatives, not a mandatory weapon
  pool. Hunt rifle recipe stage2 requires5cryo alloy,4wiring,6scrap. Automatic stage2
  requires12scrap,4wiring,3reinforced cloth,8iron. Stage is available before guardian,
  but recipe existence does not guarantee those resources.
- Crowbar recipe stage0:4scrap+2iron. ModWeaponTiers.CROWBAR durability320,
  base weapon tier bonus2.5 plus SwordItem modifier3 plus player base attack1,
  nominal6.5fully charged damage before effects/crit/armor. It can hurt the boss;
  boss does not require bullets. Fire axe stage1 requires5scrap+4iron+2wiring,
  nominal10damage; ice pick stage2 requires4alloy+2coils+3scrap, nominal11.5.
- These are theoretical melee options, not safe/achievable fight acceptance.
  In particular clothing reserves close clothing deficits only. Station1 guaranteed
  scrap6minus suit4leaves2, not enough for crowbar4; guaranteed iron not established.
  Higher-tier clothing consumes the guaranteed alloy/wiring budget, so cannot also
  count the same materials toward a guaranteed firearm/icepick. Do not double count.
- Thus guaranteed pre-guardian weapon availability remains OPEN. Next bounded
  balance decision: ensure one reachable, nonduplicating starter melee weapon or
  weapon-material reserve without consuming the clothing guarantee, then test its
  delivery/old-world behavior. Do not issue hundreds of bullets or weaken boss
  based only on simplified damage estimates. Fuel remains unchanged.
