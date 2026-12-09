package com.snowyrails.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A huge packed snow boulder hurled by the yeti boss.
 *
 * <p>It flies on a shallow arc, bursts into a snow cloud on impact and freezes a hit player
 * in place for exactly three seconds. It never destroys terrain.</p>
 */
public class YetiSnowball extends ThrowableItemProjectile {

    /** Freeze duration applied to a player that is hit (3 seconds). */
    public static final int FREEZE_TICKS = 3 * 20;
    public static final float IMPACT_DAMAGE = 5.0F;

    public YetiSnowball(EntityType<? extends YetiSnowball> type, Level level) {
        super(type, level);
        this.setNoGravity(false);
    }

    public YetiSnowball(Level level, LivingEntity thrower) {
        super(com.snowyrails.registry.ModEntities.YETI_SNOWBALL.get(), thrower, level);
    }

    public YetiSnowball(Level level, double x, double y, double z) {
        super(com.snowyrails.registry.ModEntities.YETI_SNOWBALL.get(), x, y, z, level);
    }

    @Override
    protected float getGravity() {
        return 0.035F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            this.level().addParticle(ParticleTypes.SNOWFLAKE,
                    this.getX() - motion.x * 0.4, this.getY() - motion.y * 0.4, this.getZ() - motion.z * 0.4,
                    0.02, 0.01, 0.02);
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.POOF, this.getX(), this.getY(), this.getZ(), 0.02, 0.02, 0.02);
            }
        }
        if (!this.level().isClientSide && (this.tickCount > 120 || this.isInWaterOrBubble())) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Entity target = hit.getEntity();
        Entity owner = this.getOwner();
        if (target instanceof LivingEntity living) {
            if (owner instanceof YetiBossEntity yeti) {
                target.hurt(this.damageSources().mobProjectile(this, yeti), IMPACT_DAMAGE);
            } else {
                target.hurt(this.damageSources().thrown(this, owner), IMPACT_DAMAGE);
            }
            if (target instanceof net.minecraft.server.level.ServerPlayer player) {
                YetiFreeze.freeze(player, FREEZE_TICKS);
            } else if (living.canFreeze()) {
                living.setTicksFrozen(Math.max(living.getTicksFrozen(), FREEZE_TICKS));
            }
        }
        this.burst();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (hit.getType() != HitResult.Type.ENTITY) {
            this.burst();
        }
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    private void burst() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        ParticleOptions snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        server.sendParticles(snow, this.getX(), this.getY(), this.getZ(), 42, 1.4, 0.7, 1.4, 0.14);
        server.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.3, this.getZ(),
                26, 1.6, 0.9, 1.6, 0.05);
        server.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 1.6F, 0.72F);
        server.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.7F, 0.55F);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    /** The renderer draws a whole block of packed snow, not a hand-sized snowball. */
    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.SNOW_BLOCK);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        // The boulder only hurts players: the yeti must never freeze its own summons or the train.
        return target instanceof net.minecraft.world.entity.player.Player player
                && !player.isCreative() && !player.isSpectator() && !player.isSpectator()
                && super.canHitEntity(target);
    }

}
