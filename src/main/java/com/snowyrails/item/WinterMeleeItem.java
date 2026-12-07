package com.snowyrails.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tiered melee weapon; when frostEffect is true (Polar Ice Pick), chills struck targets.
 */
public class WinterMeleeItem extends SwordItem {
    private final boolean frostEffect;
    private final String loreKey;

    public WinterMeleeItem(Tier tier, int attackDamageMod, float attackSpeedMod,
                           boolean frostEffect, String loreKey, Properties properties) {
        super(tier, attackDamageMod, attackSpeedMod, properties);
        this.frostEffect = frostEffect;
        this.loreKey = loreKey;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (frostEffect && !attacker.level().isClientSide) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 1));
            target.setTicksFrozen(Math.min(300, target.getTicksFrozen() + 70));
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE,
                        target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                        10, 0.3, 0.3, 0.3, 0.04);
            }
            attacker.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.32F, 1.7F);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(loreKey).withStyle(frostEffect ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }
}
