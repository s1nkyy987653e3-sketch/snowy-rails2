from pathlib import Path
r=Path('src/main/java/com/snowyrails')
y=(r/'entity/YetiBossEntity.java').read_text();g=(r/'item/GunItem.java').read_text()
for text in ['hurtPlayer(source,amount,4)','public boolean hurtByGun','AutomaticRifleItem.SHOT_INTERVAL','now-lastPlayerHit<interval','Math.min(18,amount)*(hasIceArmor()?0.35F:1)','if(hit)lastPlayerHit=now']:
 assert text in y,text
for text in ['hitTarget instanceof com.snowyrails.entity.YetiBossEntity yeti','yeti.hurtByGun(source, dmg) : hitTarget.hurt(source, dmg)','hitTarget.invulnerableTime = Math.min(hitTarget.invulnerableTime, 3)']:
 assert text in g,text
assert g.index('getCooldowns().isOnCooldown')<g.index('ammoStack.shrink(1)')<g.index('yeti.hurtByGun')
assert 'Attributes.MAX_HEALTH, 700.0' in y and 'Attributes.ARMOR, 6.0' in y
print('Yeti firearm cadence: dedicated server-gun path, shared damage cap/ice/armor, melee gate and ammo/cooldown unchanged')
