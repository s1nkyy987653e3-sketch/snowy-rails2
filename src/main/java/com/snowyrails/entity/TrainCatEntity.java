package com.snowyrails.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Custom cozy black train cat curled up asleep on the Kitchen (Wagon 2) sofa.
 * Features breathing, ear twitch & tail sway animations, periodic purring, and happy petting interaction.
 */
public class TrainCatEntity extends Mob {
    private static final EntityDataAccessor<Integer> HAPPY_TICKS =
            SynchedEntityData.defineId(TrainCatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BOUND_TO_TRAIN =
            SynchedEntityData.defineId(TrainCatEntity.class, EntityDataSerializers.BOOLEAN);

    private int purrCooldown = 80;

    public TrainCatEntity(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.noPhysics = false;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HAPPY_TICKS, 0);
        this.entityData.define(BOUND_TO_TRAIN, false);
    }

    @Override
    protected void registerGoals() {
        // Intentionally peaceful & permanently curled up sleeping
    }

    public int getHappyTicks() {
        return this.entityData.get(HAPPY_TICKS);
    }

    public void setHappyTicks(int ticks) {
        this.entityData.set(HAPPY_TICKS, Math.max(0, ticks));
    }

    public boolean isBoundToTrain() {
        return this.entityData.get(BOUND_TO_TRAIN);
    }

    public void setBoundToTrain(boolean bound) {
        this.entityData.set(BOUND_TO_TRAIN, bound);
    }

    @Override
    public void tick() {
        super.tick();

        // Only stay gravity-disabled when tethered to the moving train sofa;
        // spawned freely via spawn egg rests softly on the ground.
        this.setNoGravity(isBoundToTrain());
        if (isBoundToTrain()) {
            this.setDeltaMovement(0.0, 0.0, 0.0);
        }

        if (!this.level().isClientSide) {
            int happy = getHappyTicks();
            if (happy > 0) {
                setHappyTicks(happy - 1);
            }

            if (--purrCooldown <= 0) {
                purrCooldown = 95 + this.random.nextInt(110); // ~5-10 seconds
                this.playSound(SoundEvents.CAT_PURR, 0.52F, 0.92F + this.random.nextFloat() * 0.16F);
            }
        } else {
            // Subtle warm sleepy shimmer occasionally
            if (this.random.nextInt(70) == 0 && getHappyTicks() == 0) {
                this.level().addParticle(
                        ParticleTypes.MYCELIUM,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                        this.getY() + 0.36,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                        0.0, 0.01, 0.0
                );
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        setHappyTicks(60);
        purrCooldown = 55;
        this.playSound(SoundEvents.CAT_PURREOW, 0.72F, 0.95F + this.random.nextFloat() * 0.18F);

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.HEART,
                    this.getX(),
                    this.getY() + 0.48,
                    this.getZ(),
                    4, 0.22, 0.14, 0.22, 0.02
            );
        }

        player.displayClientMessage(
                Component.translatable("message.snowyrails.cat.pet").withStyle(ChatFormatting.GOLD),
                true
        );
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {
        // Stay peacefully curled up on the sofa
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("BoundToTrain", isBoundToTrain());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBoundToTrain(tag.getBoolean("BoundToTrain"));
    }
}
