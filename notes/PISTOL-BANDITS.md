# 0.20.1 — pistol bandits

Pistol loadout roll: tiers 1/2/3/4 = 15/20/25/30 percent. Applies at existing
bandit spawn sites, not a new unlimited mob spawner. Existing saved bandits get
one migration roll when ticking; FirearmRolled prevents reload rerolls. Equipment
and remaining firing cooldown persist. Existing melee loadouts otherwise stay.

Armed bandits use a separate ranged goal: approach if out of sight or beyond 16
blocks, retreat when closer than 5, aim at the target and fire only with sight
and within 24 blocks. First shot delay 24 ticks; subsequent shots 28–40 ticks.
Damage 4, intentional random aim deviation, server block/entity raycast. Walls
stop bullets; intervening living entities can catch them, including other mobs.
No targeting creative, spectator, dead or knocked-down players. Melee bandits
retain existing AI. Pistol bandits have unlimited NPC ammunition but fire slowly;
player inventory ammunition is not used by NPCs. Player-attributed kills drop
2–6 bullets in addition to existing loot; pistol uses existing 8% equipment drop.

GameTest covers blocked/visible shots, cooldown, saved equipment/cooldown,
melee refusal and tier probabilities. Visual appearance not manually verified.
