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

    public float recoilPitch(){return recoilPitch;}

    /** A shot changes durability in survival, not the weapon being equipped.
     * Keep real item/slot switches animated but don't lower/re-equip on damage sync. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand)); // RMB is client-side aim only.
    }

    public InteractionResultHolder<ItemStack> fire(Level level, Player player, InteractionHand hand) {
        if(!(level instanceof ServerLevel)||level != player.level()||!player.isAlive()||player.isRemoved()
                ||player.isSpectator()||player.isUsingItem()||hand!=InteractionHand.MAIN_HAND
                ||player.containerMenu!=player.inventoryMenu
                ||com.snowyrails.cold.PlayerActionState.isIncapacitated(player)
                ||!player.getItemInHand(hand).is(this))
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        ItemStack gun = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(gun);
        }

        WeaponRay ray=WeaponRay.create(player.getEyePosition(),player.getLookAngle(),range);
        if(ray==null)return InteractionResultHolder.fail(gun);

        boolean creative = player.getAbilities().instabuild;
        ItemStack ammoStack = creative ? ItemStack.EMPTY : findAmmo(player);
        if (!creative && ammoStack.isEmpty()) {
            if (!level.isClientSide) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        com.snowyrails.registry.ModSounds.WEAPON_DRY.get(), SoundSource.PLAYERS, 0.7F, 1.4F);
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.gun.no_ammo").withStyle(ChatFormatting.RED),
                        true
                );
            }
            player.getCooldowns().addCooldown(this, 8);
            return InteractionResultHolder.fail(gun);
        }

        if (!creative) {
            ammoStack.shrink(1);
            gun.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.getCooldowns().addCooldown(this, cooldownTicks);

        if(player instanceof net.minecraft.server.level.ServerPlayer shooter)
            com.snowyrails.network.ModNetwork.sendToTrackingAndSelf(shooter,new com.snowyrails.network.WeaponShotS2CPacket(shooter.getId()));
        ServerLevel serverLevel = (ServerLevel) level;
        boolean rapid=cooldownTicks<=2;
        Vec3 eye = ray.eye();
        Vec3 look = ray.look();
        Vec3 maxEnd = ray.end();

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

        // Muzzle effects are attached item-model geometry, never free world particles.
        serverLevel.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.GENERIC_EXPLODE,SoundSource.PLAYERS,rapid?.28F:.55F,soundPitch);
        serverLevel.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.FIREWORK_ROCKET_BLAST,SoundSource.PLAYERS,rapid?.35F:.75F,soundPitch*.9F);

        // 5. Apply damage / impact
        if (hitTarget != null && entityHitPoint != null) {
            boolean headshot = entityHitPoint.y >= hitTarget.getEyeY() - 0.18;
            float dmg = headshot ? baseDamage * headshotMultiplier : baseDamage;
            int previousImmunity=hitTarget.invulnerableTime;
            hitTarget.invulnerableTime = Math.min(hitTarget.invulnerableTime, 3);
            int submittedImmunity=hitTarget.invulnerableTime;
            var source = player.damageSources().playerAttack(player);
            boolean hurt = hitTarget instanceof com.snowyrails.entity.YetiBossEntity yeti
                    ? yeti.hurtByGun(source, dmg) : hitTarget.hurt(source, dmg);
            // A declined hit must not weaken later melee immunity. Restore only our own
            // unchanged value: do not overwrite a protection hook's replacement timer.
            if(!hurt&&hitTarget.invulnerableTime==submittedImmunity)hitTarget.invulnerableTime=previousImmunity;
            if (hurt) {
                hitTarget.knockback(0.32, -look.x, -look.z);
                // No arcade hit-confirm particles or XP/arrow-hit chime.

            }
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            var glassPos=blockHit.getBlockPos();
            if(com.snowyrails.world.CampaignBlockRules.bulletGlass(serverLevel.getBlockState(glassPos))
                    &&serverLevel.mayInteract(player,glassPos))serverLevel.destroyBlock(glassPos,false,player);
            serverLevel.sendParticles(com.snowyrails.registry.ModWeaponParticles.DUST.get(),hitPos.x,hitPos.y,hitPos.z,3,.025,.025,.025,.025);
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
