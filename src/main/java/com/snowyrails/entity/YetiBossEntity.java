package com.snowyrails.entity;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.PlayerColdData;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The four-block-tall scoliotic yeti that blocks the line between stations 3 and 4.
 *
 * <p>Movement is deliberately unusual: it lumbers forward slowly, then winds up a scream and
 * charges in a dead-straight line for a couple of seconds. Every few seconds it leaps at the
 * nearest player (a clear telegraph, so the players can run out of the landing circle), and at
 * range it hurls huge snow boulders that freeze whoever they hit for three seconds.</p>
 *
 * <p>All three attack visuals are driven by synchronized animation states, so every client sees
 * the same scream, the same wind-up, the same aerial pose and the same ground slam.</p>
 */
public class YetiBossEntity extends Monster {

    // ---------------------------------------------------------------- animation states
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_WALK = 1;
    public static final int ANIM_ROAR = 2;
    public static final int ANIM_CHARGE_WINDUP = 3;
    public static final int ANIM_CHARGING = 4;
    public static final int ANIM_SLAM_WINDUP = 5;
    public static final int ANIM_SLAM = 6;
    public static final int ANIM_THROW = 7;
    public static final int ANIM_LEAP = 8;
    public static final int ANIM_STUNNED = 9;

    private static final EntityDataAccessor<Integer> DATA_ANIM =
            SynchedEntityData.defineId(YetiBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_TICKS =
            SynchedEntityData.defineId(YetiBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ENRAGED =
            SynchedEntityData.defineId(YetiBossEntity.class, EntityDataSerializers.BOOLEAN);

    /** Lumbering walk: slow, heavy, always looking for the players. */
    public static final double WALK_SPEED = 0.22;
    /** Straight-line charge speed. */
    public static final double CHARGE_SPEED = 0.44;

    public static final int CHARGE_WINDUP_TICKS = 34;
    public static final int CHARGE_TICKS = 46;
    public static final int CHARGE_COOLDOWN_TICKS = 210;
    public static final int CHARGE_STUN_TICKS = 40;

    public static final int SLAM_WINDUP_TICKS = 15;
    public static final int THROW_TICKS = 12;
    public static final int LEAP_WINDUP_TICKS = 26;
    public static final int LEAP_AIR_TICKS = 20;
    public static final int LEAP_COOLDOWN_TICKS = 260;

    /** Ground slam hurts everyone inside this radius around the yeti. */
    public static final double SLAM_RADIUS = 6.4;
    public static final float SLAM_DAMAGE = 9.0F;
    /** Landing circle of the leap: every player still inside it takes a heavy hit. */
    public static final double LEAP_RADIUS = 5.2;
    public static final float LEAP_DAMAGE = 13.0F;
    /** Dismissing the boss bar is done through this shared static so a reload never leaks a bar. */
    private static final java.util.Map<java.util.UUID, ServerBossEvent> LIVE_BARS = new java.util.concurrent.ConcurrentHashMap<>();
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.snowyrails.yeti"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    /** Set by the route manager: this boss guards the drift between stations 3 and 4. */
    private boolean routeGuardian = false;
    private int chargeCooldown = 120;
    private int combatCycle,waveTicks,waveCooldown=160,phaseMask;
    private long lastPlayerHit=-100;
    public boolean hasIceArmor(){return getTarget()!=null&&combatCycle%200<120&&waveTicks==0;}
    @Override public boolean hurt(DamageSource source,float amount) {
        if(source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return super.hurt(source,amount);
        if(source.getEntity() instanceof Player)return hurtPlayer(source,amount,4);
        return super.hurt(source,hasIceArmor()?amount*0.5F:amount);
    }
    /** Called only by server-authorized GunItem hits; melee keeps its four-tick gate. */
    public boolean hurtByGun(DamageSource source,float amount) {
        if(!(source.getEntity() instanceof Player)||source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return hurt(source,amount);
        return hurtPlayer(source,amount,com.snowyrails.item.AutomaticRifleItem.SHOT_INTERVAL);
    }
    private boolean hurtPlayer(DamageSource source,float amount,int interval) {
        long now=level().getGameTime();
        if(now-lastPlayerHit<interval)return false;
        boolean hit=super.hurt(source,Math.min(18,amount)*(hasIceArmor()?0.35F:1));
        if(hit)lastPlayerHit=now;
        return hit;
    }
    private int leapCooldown = 150;
    private int throwCooldown = 50;
    /** Game time before which the yeti refuses to start another leap (never leap-locks a target). */
    private long leapQuietUntil = 0L;
    private int chargeTicksLeft = 0;
    private int stunTicksLeft = 0;
    private double chargeDirX = 0.0;
    private double chargeDirZ = 1.0;
    private boolean slamHitDone = false;
    private boolean leapLaunched = false;
    private boolean leapImpactSent = false;
    private int leapAirTicks = 0;
    @Nullable private LivingEntity leapVictim;
    private Vec3 leapStart = Vec3.ZERO;
    private Vec3 leapTarget = Vec3.ZERO;

    public YetiBossEntity(EntityType<? extends YetiBossEntity> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.setPersistenceRequired();
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setPlayBossMusic(false);
        this.bossEvent.setCreateWorldFog(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 700.0)
                .add(Attributes.MOVEMENT_SPEED, WALK_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ANIM, ANIM_IDLE);
        this.entityData.define(DATA_ANIM_TICKS, 0);
        this.entityData.define(DATA_ENRAGED, false);
    }

    // ---------------------------------------------------------------- data accessors
    public int getAnimation() {
        return this.entityData.get(DATA_ANIM);
    }

    public int getAnimationTicks() {
        return this.entityData.get(DATA_ANIM_TICKS);
    }

    public boolean isEnraged() {
        return this.entityData.get(DATA_ENRAGED);
    }

    public boolean isRouteGuardian() {
        return routeGuardian;
    }

    public void setRouteGuardian(boolean guardian) {
        this.routeGuardian = guardian;
    }

    /** Exposed for GameTests and the HUD. */
    public ServerBossEvent getBossEvent() {
        return bossEvent;
    }

    private void setAnimation(int anim, int ticks) {
        this.entityData.set(DATA_ANIM, anim);
        this.entityData.set(DATA_ANIM_TICKS, Math.max(0, ticks));
    }

    public boolean isBusy() {
        int anim = getAnimation();
        return anim == ANIM_ROAR || anim == ANIM_CHARGE_WINDUP || anim == ANIM_CHARGING
                || anim == ANIM_SLAM_WINDUP || anim == ANIM_SLAM || anim == ANIM_THROW
                || anim == ANIM_LEAP || anim == ANIM_STUNNED;
    }

    private boolean isMidAir() {
        int anim = getAnimation();
        return anim == ANIM_LEAP && leapLaunched;
    }

    // ---------------------------------------------------------------- goals
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new YetiSlamGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return !isBusy() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isBusy() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(3, new YetiLumberGoal(this));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 32, true, false,
                target -> target instanceof Player p && isValidTarget(p)));
    }

    private static boolean isValidTarget(Player player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        return !player.getCapability(PlayerColdProvider.PLAYER_COLD)
                .map(PlayerColdData::isKnockedDown)
                .orElse(false);
    }

    // ---------------------------------------------------------------- persistence / boss bar
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CombatCycle",combatCycle);tag.putInt("WaveCooldown",waveCooldown);tag.putInt("PhaseMask",phaseMask);
        tag.putBoolean("RouteGuardian", routeGuardian);
        tag.putInt("ChargeCooldown", chargeCooldown);
        tag.putInt("LeapCooldown", leapCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        combatCycle=Math.max(0,tag.getInt("CombatCycle"));waveCooldown=tag.contains("WaveCooldown")?Math.max(40,tag.getInt("WaveCooldown")):160;
        phaseMask=tag.getInt("PhaseMask");
        routeGuardian = tag.getBoolean("RouteGuardian");
        chargeCooldown = Math.max(40, tag.getInt("ChargeCooldown"));
        leapCooldown = Math.max(40, tag.getInt("LeapCooldown"));
        var movement=getAttribute(Attributes.MOVEMENT_SPEED);
        if(movement!=null)movement.setBaseValue(WALK_SPEED);
        var hp=getAttribute(Attributes.MAX_HEALTH);
        if(hp!=null&&hp.getBaseValue()<700) {
            float fraction=getHealth()/getMaxHealth();hp.setBaseValue(700);
            setHealth(Math.max(0,Math.min(700,700*fraction)));
        }
        setHealth(getHealth());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        this.setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
        LIVE_BARS.put(this.getUUID(), this.bossEvent);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(getDisplayName());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
            if(getTarget()!=null&&getTarget().isAlive()&&!isNoAi()) {
                combatCycle++;
                if(hasIceArmor()&&tickCount%5==0&&level() instanceof ServerLevel server)
                    server.sendParticles(ParticleTypes.SNOWFLAKE,getX(),getY()+2,getZ(),8,1.1,1.7,1.1,0.01);
                int phase=getHealth()<getMaxHealth()*0.35F?2:getHealth()<getMaxHealth()*0.7F?1:0;
                if(phase>0&&(phaseMask&(1<<phase))==0) {phaseMask|=1<<phase;waveCooldown=0;}
                if(waveTicks>0) {
                    waveTicks--;
                    if(waveTicks==30||waveTicks==20||waveTicks==10)frostRing((40-waveTicks)/10*4);
                } else if(--waveCooldown<=0&&!isBusy()&&onGround()) {
                    waveTicks=72;waveCooldown=isEnraged()?180:260;
                    screamSound(1.4F);
                    for(Player p:playersInCircle(18))p.displayClientMessage(Component.translatable("message.snowyrails.yeti.frost_wave"),true);
                }
                if(waveTicks>30&&tickCount%4==0&&level() instanceof ServerLevel server)
                    for(int n=0;n<32;n++) {
                        double angle=n*Math.PI/16;
                        server.sendParticles(ParticleTypes.SNOWFLAKE,getX()+Math.cos(angle)*12,getY()+0.2,getZ()+Math.sin(angle)*12,1,0,0,0,0);
                    }
            }

            if (!isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
                this.entityData.set(DATA_ENRAGED, true);
                screamSound(1.35F);
                this.chargeCooldown = Math.min(this.chargeCooldown, 40);
                this.leapCooldown = Math.min(this.leapCooldown, 60);
            }
        }
    }

    private void frostRing(double radius) {
        if(!(level() instanceof ServerLevel server))return;
        for(int i=0;i<64;i++) {
            double angle=i*Math.PI/32;
            server.sendParticles(ParticleTypes.POOF,getX()+Math.cos(angle)*radius,getY()+0.25,getZ()+Math.sin(angle)*radius,2,0.1,0.15,0.1,0.03);
        }
        for(Player player:playersInCircle(radius+1.5)) {
            if(Math.abs(distanceTo(player)-radius)>1.8||player.getY()>getY()+0.8||!getSensing().hasLineOfSight(player))continue;
            hurtFromBoss(player,7,0.65);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if(level() instanceof ServerLevel server)
            com.snowyrails.world.YetiEncounter.handleRemoval(server,this,reason);
        this.bossEvent.removeAllPlayers();
        LIVE_BARS.remove(this.getUUID());
        super.remove(reason);
    }

    /** Clears every registered boss bar (used on death, /reload and test teardown). */
    public static void dismissAllBars() {
        for (ServerBossEvent bar : LIVE_BARS.values()) {
            bar.removeAllPlayers();
        }
        LIVE_BARS.clear();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isMidAir();
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose,
                                         net.minecraft.world.entity.EntityDimensions dimensions) {
        return dimensions.height * 0.72F;
    }

    @Override
    public void travel(Vec3 input) {
        if (isMidAir()) {
            moveTowardsLanding();
            return;
        }
        if (getAnimation() == ANIM_CHARGING) {
            // Straight line, no steering, for the whole charge.
            this.setDeltaMovement(chargeDirX * CHARGE_SPEED, this.getDeltaMovement().y, chargeDirZ * CHARGE_SPEED);
            this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
            return;
        }
        if (getAnimation() == ANIM_SLAM_WINDUP || getAnimation() == ANIM_STUNNED
                || getAnimation() == ANIM_CHARGE_WINDUP || getAnimation() == ANIM_ROAR) {
            super.travel(new Vec3(0.0, input.y, 0.0));
            return;
        }
        super.travel(input);
    }

    // ---------------------------------------------------------------- custom AI
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isMidAir()) {
            leapAirTicks--;
            if (leapAirTicks <= 0) {
                landLeap();
            }
            return;
        }
        if (getAnimation() == ANIM_STUNNED) {
            stunTicksLeft--;
            if (stunTicksLeft <= 0) {
                setAnimation(ANIM_IDLE, 0);
            }
            return;
        }
        if (getAnimation() == ANIM_CHARGING) {
            chargeTicksLeft--;
            if (chargeTicksLeft <= 0 || this.horizontalCollision) {
                finishCharge();
            }
            return;
        }
        if (getAnimation() == ANIM_SLAM_WINDUP) {
            int next = getAnimationTicks() - 1;
            if (next <= 0) {
                performSlam();
            } else {
                setAnimation(ANIM_SLAM_WINDUP, next);
            }
            return;
        }
        if (getAnimation() == ANIM_SLAM) {
            int next = getAnimationTicks() - 1;
            if (next <= 0) {
                setAnimation(ANIM_IDLE, 0);
            } else {
                setAnimation(ANIM_SLAM, next);
            }
            return;
        }
        if (getAnimation() == ANIM_CHARGE_WINDUP) {
            int next = getAnimationTicks() - 1;
            LivingEntity target = getTarget();
            if (target != null) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            if (next <= 0) {
                startCharge();
            } else {
                setAnimation(ANIM_CHARGE_WINDUP, next);
                if (next == CHARGE_WINDUP_TICKS - 10) {
                    screamSound(isEnraged() ? 1.25F : 1.0F);
                }
            }
            return;
        }
        if (getAnimation() == ANIM_ROAR) {
            int next = getAnimationTicks() - 1;
            if (next <= 0) {
                setAnimation(ANIM_IDLE, 0);
            } else {
                setAnimation(ANIM_ROAR, next);
            }
            return;
        }
        if (getAnimation() == ANIM_THROW) {
            int next = getAnimationTicks() - 1;
            if (next <= 0) {
                setAnimation(ANIM_IDLE, 0);
            } else {
                setAnimation(ANIM_THROW, next);
            }
            return;
        }
        if (getAnimation() == ANIM_LEAP) {
            // Wind-up finished: take off towards the stored spot.
            if (!leapLaunched) {
                if(leapVictim==null||!leapVictim.isAlive()||isLeapProtected(leapVictim)) {
                    leapVictim=null;setAnimation(ANIM_IDLE,0);leapCooldown=Math.max(leapCooldown,40);
                    return;
                }
                if(getAnimationTicks()>LEAP_AIR_TICKS+4) {
                    setAnimation(ANIM_LEAP,getAnimationTicks()-1);
                    return;
                }
                launchLeap();
            }
            return;
        }

        LivingEntity target = getTarget();
        if (!(target instanceof Player playerTarget) || !isValidTarget(playerTarget)) {
            if (getAnimation() != ANIM_IDLE) {
                setAnimation(ANIM_IDLE, 0);
            }
            return;
        }

        if (chargeCooldown > 0) chargeCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (throwCooldown > 0) throwCooldown--;

        double distSqr = distanceToSqr(playerTarget);

        // 1. A leap has the highest priority: a loud roar and a visible landing circle first.
        if (leapCooldown <= 0 && distSqr > 12.0 && distSqr < 34.0 * 34.0 && this.onGround()
                && this.level().getGameTime() > leapQuietUntil && !isLeapProtected(playerTarget)) {
            beginLeap(playerTarget);
            return;
        }

        // 2. A straight-line charge covers long distances fast (once every ~10 seconds).
        if (chargeCooldown <= 0 && distSqr > 14.0 * 14.0 && distSqr < 46.0 * 46.0) {
            beginChargeWindup(playerTarget);
            return;
        }

        // 3. At range it throws packed snow boulders that freeze players for three seconds.
        if (distSqr > 8.0 * 8.0 && throwCooldown <= 0) {
            throwSnowball(playerTarget);
            return;
        }

        // 4. Otherwise it just lumbers slowly towards the nearest player.
        if (distSqr > 3.0 * 3.0) {
            this.getNavigation().moveTo(playerTarget, 1.0);
            if (getAnimation() != ANIM_WALK) {
                setAnimation(ANIM_WALK, 0);
            }
        } else if (getAnimation() == ANIM_WALK) {
            setAnimation(ANIM_IDLE, 0);
        }
    }

    // ---------------------------------------------------------------- attacks
    private void beginChargeWindup(LivingEntity target) {
        this.getNavigation().stop();
        this.setAnimation(ANIM_CHARGE_WINDUP, CHARGE_WINDUP_TICKS);
        Vec3 dir = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
        if (dir.lengthSqr() > 1.0E-4) {
            dir = dir.normalize();
            chargeDirX = dir.x;
            chargeDirZ = dir.z;
        }
        setYRot((float) (Mth.atan2(chargeDirZ, chargeDirX) * (180.0 / Math.PI)) - 90.0F);
    }

    private void startCharge() {
        setAnimation(ANIM_CHARGING, CHARGE_TICKS);
        chargeTicksLeft = CHARGE_TICKS;
        chargeCooldown = isEnraged() ? CHARGE_COOLDOWN_TICKS - 60 : CHARGE_COOLDOWN_TICKS;
        screamSound(0.85F);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(),
                    40, 1.2, 0.4, 1.2, 0.15);
        }
    }

    private void finishCharge() {
        setAnimation(ANIM_STUNNED, CHARGE_STUN_TICKS);
        stunTicksLeft = CHARGE_STUN_TICKS;
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel level) {
            BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
            level.sendParticles(snow, this.getX(), this.getY() + 0.4, this.getZ(), 36, 1.6, 0.3, 1.6, 0.16);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
    }

    private void throwSnowball(LivingEntity target) {
        throwCooldown = isEnraged() ? 55 : 85;
        setAnimation(ANIM_THROW, THROW_TICKS);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.level() instanceof ServerLevel level) {
            Vec3 origin = new Vec3(this.getX(), this.getY() + 2.6, this.getZ());
            YetiSnowball ball = new YetiSnowball(level, this);
            ball.setPos(origin.x, origin.y, origin.z);
            double dx = target.getX() - origin.x;
            double dz = target.getZ() - origin.z;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            double dy = target.getY(0.4) - origin.y + horizontal * 0.16;
            ball.shoot(dx, dy, dz, 1.05F, 0.6F);
            level.addFreshEntity(ball);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 1.8F, 0.55F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.1F, 0.7F);
            level.sendParticles(ParticleTypes.POOF, origin.x, origin.y, origin.z, 10, 0.5, 0.2, 0.5, 0.05);
        }
    }

    public static boolean isLeapProtected(LivingEntity target) {
        return target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)
                ||target.hasEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get())
                ||(target instanceof ServerPlayer sp&&YetiFreeze.isFrozen(sp));
    }

    private void beginLeap(LivingEntity target) {
        if(isLeapProtected(target))return;
        leapVictim=target;
        this.getNavigation().stop();
        setAnimation(ANIM_LEAP, LEAP_WINDUP_TICKS + LEAP_AIR_TICKS + 4);
        leapLaunched = false;
        leapStart = position();
        // Land slightly beyond the player so a sprinting target is still caught by the circle.
        Vec3 dir = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
        if (dir.lengthSqr() < 1.0E-4) {
            dir = new Vec3(0.0, 0.0, 1.0);
        }
        leapTarget = position().add(dir.normalize().scale(Math.min(12.0, dir.length())));
        leapTarget = new Vec3(leapTarget.x, Math.max(this.getY(), target.getY()), leapTarget.z);
        leapCooldown = isEnraged() ? LEAP_COOLDOWN_TICKS - 80 : LEAP_COOLDOWN_TICKS;
        // On the platform the landing circle is easy to dodge, so the yeti leaps more often;
        // in the open world it must not hammer the players, and it never leaps again while
        // somebody is still frozen from the previous landing.
        leapQuietUntil = this.level().getGameTime() + (routeGuardian ? 40L : 160L);
        if (this.level() instanceof ServerLevel level) {
            screamSound(1.6F);
            level.sendParticles(ParticleTypes.POOF, leapTarget.x, leapTarget.y + 0.2, leapTarget.z,
                    24, LEAP_RADIUS * 0.6, 0.1, LEAP_RADIUS * 0.6, 0.01);
        }
        displayLandingWarning();
    }

    /** Runs once the wind-up ends: the yeti leaves the ground in a visible arc. */
    private void launchLeap() {
        leapLaunched = true;
        leapImpactSent = false;
        leapAirTicks = LEAP_AIR_TICKS;
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel level) {
            BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
            level.sendParticles(snow, this.getX(), this.getY() + 0.2, this.getZ(), 30, 1.4, 0.2, 1.4, 0.2);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.55F);
        }
    }

    private void moveTowardsLanding() {
        double t = 1.0 - Math.max(0, leapAirTicks) / (double) LEAP_AIR_TICKS;
        double x = Mth.lerp(t, leapStart.x, leapTarget.x);
        double z = Mth.lerp(t, leapStart.z, leapTarget.z);
        double arc = Math.sin(Math.PI * t) * 4.2;
        double y = Mth.lerp(t, leapStart.y, leapTarget.y) + arc;
        if (!leapImpactSent && t > 0.6) {
            // The yeti slams down before the arc ends: whoever stayed in the circle is caught.
            leapImpactSent = true;
            performLeapImpact();
        }
        this.setPos(x, y, z);
        this.setDeltaMovement(0.0, 0.0, 0.0);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.4, z, 3, 0.5, 0.3, 0.5, 0.02);
        }
    }

    private void landLeap() {
        leapLaunched = false;
        leapAirTicks = 0;
        setAnimation(ANIM_SLAM, 10);
        this.setPos(leapTarget.x, findLandingY(leapTarget), leapTarget.z);
        this.setDeltaMovement(0.0, 0.0, 0.0);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        level.sendParticles(snow, this.getX(), this.getY() + 0.4, this.getZ(), 80, 2.6, 0.35, 2.6, 0.28);
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 2.0, this.getZ(), 50, 2.8, 1.2, 2.8, 0.12);
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.8F, 0.5F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 2.0F, 0.55F);
        performLeapImpact();
    }

    /**
     * Landing height: drops the yeti onto the first solid surface under the landing circle, so a
     * leap never leaves the boss hanging in the air or buried in a snow drift.
     */
    private double findLandingY(Vec3 target) {
        net.minecraft.core.BlockPos landing = net.minecraft.core.BlockPos.containing(target.x, target.y, target.z);
        if (this.level().isEmptyBlock(landing)
                && this.level().getBlockState(landing.below()).isSolid()) {
            return target.y;
        }
        for (int i = 0; i <= 6; i++) {
            net.minecraft.core.BlockPos floor = landing.below(i);
            if (!this.level().isEmptyBlock(floor)) {
                return floor.getY() + 1.0;
            }
        }
        return Math.min(leapStart.y, target.y);
    }

    private void displayLandingWarning() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer sp : level.players()) {
            if (sp.level() == this.level() && sp.distanceToSqr(this) < 48.0 * 48.0) {
                sp.displayClientMessage(Component.translatable("message.snowyrails.yeti.leap_warning")
                        .withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        }
        // Standing still is exactly what the landing circle punishes: particles mark the spot.
        level.sendParticles(ParticleTypes.SNOWFLAKE, leapTarget.x, leapTarget.y + 0.2, leapTarget.z,
                40, LEAP_RADIUS * 0.7, 0.15, LEAP_RADIUS * 0.7, 0.02);
    }

    private void performSlam() {
        setAnimation(ANIM_SLAM, 14);
        if (this.level() instanceof ServerLevel level) {
            BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
            level.sendParticles(snow, this.getX(), this.getY() + 0.5, this.getZ(), 60, SLAM_RADIUS * 0.45, 0.3,
                    SLAM_RADIUS * 0.45, 0.22);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.35F, 0.6F);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.8F, 0.5F);
            for (Player player : playersInCircle(SLAM_RADIUS)) {
                hurtFromBoss(player, SLAM_DAMAGE, 1.1);
                Vec3 push = player.position().subtract(position());
                if (push.lengthSqr() > 1.0E-4) {
                    push = push.normalize().scale(0.75);
                    player.push(push.x, 0.45, push.z);
                    player.hurtMarked = true;
                }
            }
        }
        // Ask the slam goal to step back so it has to re-approach before the next slam.
        this.getNavigation().stop();
    }

    private List<Player> playersInCircle(double radius) {
        List<Player> out = new ArrayList<>();
        AABB area = new AABB(this.getX() - radius, this.getY() - 3.0, this.getZ() - radius,
                this.getX() + radius, this.getY() + 3.5, this.getZ() + radius);
        for (Player player : this.level().getEntitiesOfClass(Player.class, area)) {
            if (isValidTarget(player) && distanceTo(player) <= radius) {
                out.add(player);
            }
        }
        return out;
    }

    private void hurtFromBoss(Player player, float damage, double upward) {
        player.hurt(this.level().damageSources().mobAttack(this), damage);
        Vec3 push = player.position().subtract(position());
        if (push.lengthSqr() > 1.0E-4) {
            push = push.normalize().scale(upward * 0.4);
            player.push(push.x, upward, push.z);
            player.hurtMarked = true;
        }
    }

    /** Jumps on the spot for the jump-slam: every player inside the circle takes the hit. */
    private void performLeapImpact() {
        if (this.level() instanceof ServerLevel level) {
            BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
            level.sendParticles(snow, this.getX(), this.getY() + 0.4, this.getZ(), 80, 2.6, 0.35, 2.6, 0.28);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.8F, 0.5F);
        }
        for (Player player : playersInCircle(LEAP_RADIUS)) {
            if(isLeapProtected(player))continue;
            hurtFromBoss(player, LEAP_DAMAGE, 1.5);
        }
        if (this.random.nextFloat() < 0.35F) {
            // "Кувырок" — a small chance the landing also kicks up freezing debris.
            for (Player player : playersInCircle(LEAP_RADIUS * 0.55)) {
                if (player instanceof ServerPlayer sp&&!isLeapProtected(player)) {
                    YetiFreeze.freeze(sp, 40);
                }
            }
        }
    }

    private void screamSound(float pitchMultiplier) {
        this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.2F, 0.55F * pitchMultiplier);
        this.level().playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                SoundEvents.POLAR_BEAR_WARNING, SoundSource.HOSTILE, 1.9F, 0.6F * pitchMultiplier);
    }

    // ---------------------------------------------------------------- loot
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // Guaranteed engine fuel: the players need it to reach the final station.
        this.spawnAtLocation(new ItemStack(ModItems.YETI_COAL.get(), 4 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(net.minecraft.world.item.Items.COAL, 8 + this.random.nextInt(9)));
        this.spawnAtLocation(new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2));
        this.spawnAtLocation(new ItemStack(ModItems.ARMY_MEDKIT.get(), 2));
        this.spawnAtLocation(new ItemStack(ModItems.AMMO_BULLET.get(), 16));
        this.spawnAtLocation(new ItemStack(net.minecraft.world.item.Items.LEATHER, 6));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player player && this.level() instanceof ServerLevel level) {
            Vec3 push = player.position().subtract(position());
            if (push.lengthSqr() > 1.0E-4) {
                push = push.normalize().scale(0.9);
                player.push(push.x, 0.35, push.z);
                player.hurtMarked = true;
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        return hit;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // The boss is part of the route, not the environment: freezing or falling out of the world
        // must not silently delete it.
        return super.isInvulnerableTo(source) || source.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING);
    }

    // ---------------------------------------------------------------- goals
    /** Close-range ground slam with a visible wind-up, so players can back off. */
    private static final class YetiSlamGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final YetiBossEntity yeti;
        private int cooldown = 60;

        YetiSlamGoal(YetiBossEntity yeti) {
            this.yeti = yeti;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) cooldown--;
            LivingEntity target = yeti.getTarget();
            return cooldown <= 0 && !yeti.isBusy() && yeti.onGround()
                    && target != null && yeti.distanceToSqr(target) < SLAM_RADIUS * SLAM_RADIUS
                    && target instanceof Player p && isValidTarget(p);
        }

        @Override
        public void start() {
            cooldown = yeti.isEnraged() ? 80 : 115;
            yeti.getNavigation().stop();
            yeti.setAnimation(ANIM_SLAM_WINDUP, SLAM_WINDUP_TICKS);
            if (yeti.level() instanceof ServerLevel level) {
                level.playSound(null, yeti.getX(), yeti.getY(), yeti.getZ(),
                        SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.8F, 0.55F);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    /** Slow, relentless pursuit that keeps the yeti walking instead of standing around. */
    private static final class YetiLumberGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final YetiBossEntity yeti;
        private int repath;

        YetiLumberGoal(YetiBossEntity yeti) {
            this.yeti = yeti;
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = yeti.getTarget();
            return !yeti.isBusy() && target != null && target.isAlive() && yeti.distanceToSqr(target) > 3.0 * 3.0;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override
        public void tick() {
            LivingEntity target = yeti.getTarget();
            if(target!=null&&(--repath<=0||yeti.getNavigation().isDone())) {
                repath=10;
                yeti.getNavigation().moveTo(target,1.0);
            }
            if (yeti.getAnimation() != ANIM_WALK) {
                yeti.setAnimation(ANIM_WALK, 0);
            }
        }

        @Override
        public void stop() {
            yeti.getNavigation().stop();
            if (yeti.getAnimation() == ANIM_WALK) {
                yeti.setAnimation(ANIM_IDLE, 0);
            }
        }
    }

    /** Death handling: dismiss the bar, open the line and report the kill to the route manager. */
    @Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Handler {
        private Handler() {
        }

        @SubscribeEvent
        public static void onDeath(LivingDeathEvent event) {
            if (!(event.getEntity() instanceof YetiBossEntity yeti)) {
                return;
            }
            yeti.getBossEvent().removeAllPlayers();
            if (yeti.level() instanceof ServerLevel level) {
                com.snowyrails.world.YetiEncounter.handleDeath(level, yeti);
            }
        }

        @SubscribeEvent
        public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
            dismissAllBars();
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        // Direct lifecycle hook also covers worlds where event-only handling was missed.
        if(isDeadOrDying()&&level() instanceof ServerLevel server)
            com.snowyrails.world.YetiEncounter.handleDeath(server,this);
    }

    public void beginLairRush(LivingEntity target) {
        Vec3 dir=target.position().subtract(position()).multiply(1,0,1).normalize();
        chargeDirX=dir.x;chargeDirZ=dir.z;chargeTicksLeft=30;
        setAnimation(ANIM_CHARGING,30);getNavigation().stop();
        level().playSound(null,blockPosition(),SoundEvents.RAVAGER_ROAR,SoundSource.HOSTILE,2.5F,0.65F);
    }

    /** Spawn helper used by the route manager and the command. */
    @Nullable
    public static YetiBossEntity spawn(ServerLevel level, Vec3 pos, float yaw, boolean guardian) {
        YetiBossEntity yeti = ModEntities.YETI.get().create(level);
        if (yeti == null) {
            return null;
        }
        yeti.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        yeti.setRouteGuardian(guardian);
        yeti.setPersistenceRequired();
        if(!level.addFreshEntity(yeti))return null;
        SnowyRailsMod.LOGGER.info("Spawned yeti boss at {} (guardian={})", pos, guardian);
        return yeti;
    }
}
