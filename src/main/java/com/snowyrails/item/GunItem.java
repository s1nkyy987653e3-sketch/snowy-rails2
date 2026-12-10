package com.snowyrails.item;

import com.snowyrails.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Reliable raycast firearm with tracer particles, muzzle flash, headshot multiplier,
 * and Valkyrien Skies 2-safe ballistics (no projectile tunneling on moving trains).
 */
public class GunItem extends Item {
    private final float baseDamage;
    private final float headshotMultiplier;
    private final double range;
    private final int cooldownTicks;
    private final float recoilPitch;
    private final float soundPitch;
    private final String loreKey;

    public GunItem(float baseDamage, float headshotMultiplier, double range,
                   int cooldownTicks, float recoilPitch, float soundPitch,
                   String loreKey, Properties properties) {
        super(properties);
        this.baseDamage = baseDamage;
        this.headshotMultiplier = headshotMultiplier;
        this.range = range;
        this.cooldownTicks = cooldownTicks;
        this.recoilPitch = recoilPitch;
        this.soundPitch = soundPitch;
        this.loreKey = loreKey;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(gun);
        }

        boolean creative = player.getAbilities().instabuild;
        ItemStack ammoStack = creative ? ItemStack.EMPTY : findAmmo(player);
        if (!creative && ammoStack.isEmpty()) {
            if (!level.isClientSide) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7F, 1.4F);
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.gun.no_ammo").withStyle(ChatFormatting.RED),
                        true
                );
            }
            player.getCooldowns().addCooldown(this, 8);
            return InteractionResultHolder.fail(gun);
        }

        if (level.isClientSide) {
            // Subtle tactile visual recoil kick
            player.setXRot(Math.max(-90.0F, player.getXRot() - recoilPitch));
            return InteractionResultHolder.consume(gun);
        }

        if (!creative) {
            ammoStack.shrink(1);
            gun.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.getCooldowns().addCooldown(this, cooldownTicks);

        ServerLevel serverLevel = (ServerLevel) level;
        boolean rapid=cooldownTicks<=2;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(range));

        // 1. Block hit raycast
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;
        double closestDistSq = eye.distanceToSqr(hitPos);

        // 2. Entity sweep along ray
        LivingEntity hitTarget = null;
        Vec3 entityHitPoint = null;
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.25);
        for (Entity candidate : serverLevel.getEntities(player, searchBox,
                e -> e instanceof LivingEntity le && le.isAlive() && e.isPickable() && !e.isSpectator())) {
            AABB box = candidate.getBoundingBox().inflate(0.18);
            Optional<Vec3> clip = box.clip(eye, hitPos);
            if (clip.isPresent()) {
                double dSq = eye.distanceToSqr(clip.get());
                if (dSq < closestDistSq) {
                    closestDistSq = dSq;
                    hitTarget = (LivingEntity) candidate;
                    entityHitPoint = clip.get();
                }
            }
        }

        Vec3 tracerEnd = entityHitPoint != null ? entityHitPoint : hitPos;

        // 3. Muzzle flash & crisp gunshot sound
        Vec3 muzzle = eye.add(look.scale(0.85)).add(0.0, -0.08, 0.0);
        serverLevel.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, rapid?1:4, 0.04, 0.04, 0.04, 0.01);
        serverLevel.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, rapid?1:6, 0.08, 0.08, 0.08, 0.02);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, rapid?0.28F:0.55F, soundPitch);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, rapid?0.35F:0.75F, soundPitch * 0.9F);

        // 4. Visible tracer trail along bullet path
        double totalDist = eye.distanceTo(tracerEnd);
        int steps = Math.min(rapid?12:36, Math.max(2, (int) (totalDist / (rapid?4.0:1.8))));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = muzzle.lerp(tracerEnd, t);
            serverLevel.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0.0);
            if (i % (rapid?4:2) == 0) {
                serverLevel.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        // 5. Apply damage / impact
        if (hitTarget != null && entityHitPoint != null) {
            boolean headshot = entityHitPoint.y >= hitTarget.getEyeY() - 0.18;
            float dmg = headshot ? baseDamage * headshotMultiplier : baseDamage;
            hitTarget.invulnerableTime = Math.min(hitTarget.invulnerableTime, 3);
            boolean hurt = hitTarget.hurt(player.damageSources().playerAttack(player), dmg);
            if (hurt) {
                hitTarget.knockback(0.32, -look.x, -look.z);
                serverLevel.sendParticles(headshot ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT,
                        entityHitPoint.x, entityHitPoint.y, entityHitPoint.z,
                        headshot ? 14 : 7, 0.15, 0.15, 0.15, 0.08);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        headshot ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.ARROW_HIT_PLAYER,
                        SoundSource.PLAYERS, 0.55F, headshot ? 1.55F : 1.1F);
            }
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    hitPos.x, hitPos.y, hitPos.z, 5, 0.08, 0.08, 0.08, 0.02);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    hitPos.x, hitPos.y, hitPos.z, 4, 0.06, 0.06, 0.06, 0.04);
            serverLevel.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                    SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.6F, 1.35F);
        }

        return InteractionResultHolder.consume(gun);
    }

    private static ItemStack findAmmo(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(ModItems.AMMO_BULLET.get()) && !st.isEmpty()) {
                return st;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.snowyrails.gun.damage",
                String.format("%.1f", baseDamage), (int) range).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.snowyrails.gun.ammo").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable(loreKey).withStyle(ChatFormatting.GRAY));
    }
}
