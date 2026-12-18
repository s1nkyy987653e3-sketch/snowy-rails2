"""Audited scenario arithmetic, not a VS2 drive or a guaranteed combat budget."""
from pathlib import Path
import math
r=Path('src/main/java/com/snowyrails')
c=(r/'train/TrainConstants.java').read_text()
for t in ['3.5,','7.0,','10.5,','14.0','ACCEL_PER_TICK = 0.08','STARTER_COAL_TICKS = 12 * COAL_ITEM_TICKS','TRAIN_COAL_TICKS = 3600','COAL_BRIQUETTE_TICKS = 12000','MAX_COAL_TICKS = MAX_COAL_UNITS * COAL_ITEM_TICKS']:
 assert t in c,t
for t in ['(p5 == 0 || p5 == 2)','(p5 != 1 && p5 != 3)','(p20 != 3 && p20 != 10 && p20 != 16)','(p20 == 0 || p20 == 7 || p20 == 14)']:
 assert t in c,t
m=(r/'train/TrainManager.java').read_text()
assert 'TrainConstants.coalBurnForTick(throttle, tickCounter)' in m
assert 'data.isEngineRunning() && hasCoal && !level.players().isEmpty()' in m
# Copies the discrete public schedule; source contracts above fail closed on changes.
def burn(step,t):
 p=t%20;q=p%5
 return int(q in (0,2)) if step==1 else int(q not in (1,3)) if step==2 else int(p not in (3,10,16)) if step==3 else 2 if p in (0,7,14) else 1
print('5000m model: speed update .08/tick then distance speed/20, no VS2 drag, stops or detours.')
for step,speed in enumerate([3.5,7,10.5,14],1):
 fuels=[];times=[]
 for phase in range(20):
  distance=velocity=fuel=t=0
  while distance<5000:
   velocity=min(speed,velocity+.08);distance+=velocity/20
   fuel+=burn(step,t+phase);t+=1
  fuels.append(fuel);times.append(t)
 assert max(fuels)<14400
 print(f'  T{step}: {times[0]} ticks; fuel={min(fuels)}..{max(fuels)} / 14400 starter; idle margin >= {(14400-max(fuels))/5:.1f}s at 5 fuel/s')
assert [sum(burn(s,t) for t in range(20)) for s in range(1,5)]==[8,12,17,23]
y=(r/'entity/YetiBossEntity.java').read_text()
for t in ['Attributes.MAX_HEALTH, 700.0','Attributes.ARMOR, 6.0','Math.min(18,amount)','hasIceArmor()?0.35F:1','hurtPlayer(source,amount,4)']:
 assert t in y,t
assert 'SHOT_INTERVAL=2' in (r/'item/AutomaticRifleItem.java').read_text()
g=(r/'item/GunItem.java').read_text()
assert g.index('ammoStack.shrink(1)')<g.index('yeti.hurtByGun(')
print('700HP/6armor/0toughness model, no other modifiers, all accepted body hits:')
for name,raw in [('pistol',8),('rifle',15),('automatic',6)]:
 values=[]
 for ice in [False,True]:
  amount=min(18,raw)*(.35 if ice else 1)
  armor_reduction=max(6*.2,min(20,6-amount/2))
  damage=amount*(1-armor_reduction/25)
  values.append(math.ceil(700/damage))
 print(f'  {name}: ice-off={values[0]}, ice-on={values[1]} accepted body hits (not rounds guaranteed)')
print('0.43.2: dedicated server gun path accepts two-tick cadence; ordinary player attacks retain four-tick gate.')
print('Scenario regression OK; actual route/fight/loot accessibility remain unverified.')
