package com.snowyrails.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Ordinary peaceful winter survivor living inside intact, lit houses scattered far across the snowy plain.
 * Survivors never attack players, let travelers step inside to thaw out by the stove,
 * speak brief calm lines on RMB, keep their own storage crates locked, and drop zero loot.
 */
public class SurvivorEntity extends PathfinderMob {
    public static final int VARIANT_COUNT = 3;
    private static final int DIALOGUE_COUNT = 5;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SurvivorEntity.class, EntityDataSerializers.INT);

    @Nullable
    private BlockPos homePos;
    private int homeRadius = 4;
    private long lastTalkTick = -200L;

    public SurvivorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new StayInWarmHouseGoal(this, 0.55));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(DATA_VARIANT), VARIANT_COUNT);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, Math.floorMod(variant, VARIANT_COUNT));
    }

    public void configureForHouse(BlockPos home, int radius, int variant) {
        this.homePos = home.immutable();
        this.homeRadius = Mth.clamp(radius, 2, 10);
        this.setVariant(variant);
        this.setPersistenceRequired();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        if (this.homePos == null) {
            this.homePos = this.blockPosition();
            this.setVariant(level.getRandom().nextInt(VARIANT_COUNT));
        }
        return data;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            long now = this.level().getGameTime();
            if (now - lastTalkTick >= 35L) {
                lastTalkTick = now;
                RandomSource rng = this.getRandom();
                int line = 1 + rng.nextInt(DIALOGUE_COUNT);
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.survivor.talk_" + line)
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false; // Zero loot incentive to harm peaceful survivors
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putInt("HomeRadius", homeRadius);
        if (homePos != null) {
            tag.putInt("HomeX", homePos.getX());
            tag.putInt("HomeY", homePos.getY());
            tag.putInt("HomeZ", homePos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        homeRadius = Mth.clamp(tag.contains("HomeRadius") ? tag.getInt("HomeRadius") : 4, 2, 10);
        if (tag.contains("HomeX")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null; // Quiet peaceful folks staying warm indoors
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.14F, 0.96F + random.nextFloat() * 0.08F);
    }

    /**
     * Keeps survivors calmly wandering within their cozy heated house and walking back inside
     * if they ever get nudged near the doorway.
     */
    private static final class StayInWarmHouseGoal extends Goal {
        private final SurvivorEntity mob;
        private final double speed;
        private double tx, ty, tz;
        private int cooldown = 40;

        StayInWarmHouseGoal(SurvivorEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            BlockPos home = mob.homePos != null ? mob.homePos : mob.blockPosition();
            double distSqr = mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
            Vec3 dest;
            if (distSqr > (double) (mob.homeRadius * mob.homeRadius)) {
                dest = DefaultRandomPos.getPosTowards(mob, 6, 2, Vec3.atBottomCenterOf(home), Math.PI / 2.0);
                if (dest == null) {
                    tx = home.getX() + 0.5;
                    ty = home.getY();
                    tz = home.getZ() + 0.5;
                    return true;
                }
            } else {
                dest = DefaultRandomPos.getPos(mob, Math.max(2, mob.homeRadius - 1), 1);
                if (dest != null && dest.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5)
                        > (double) (mob.homeRadius * mob.homeRadius)) {
                    dest = null;
                }
            }
            if (dest == null) {
                cooldown = 50;
                return false;
            }
            tx = dest.x;
            ty = dest.y;
            tz = dest.z;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(tx, ty, tz, speed);
        }

        @Override
        public void stop() {
            cooldown = 80 + mob.getRandom().nextInt(120);
        }
    }
}
