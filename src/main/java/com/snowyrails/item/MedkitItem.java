package com.snowyrails.item;

import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Medical item (Bandage / Field Medkit / Arctic Medkit) restoring health,
 * optional regeneration/absorption, and emergency body warmth.
 */
public class MedkitItem extends Item {
    private final float healAmount;
    private final int warmthSeconds;
    private final int useTicks;
    private final int cooldownTicks;
    private final int regenTicks;
    private final int regenAmp;
    private final int absorptionTicks;

    public MedkitItem(float healAmount, int warmthSeconds, int useTicks, int cooldownTicks,
                      int regenTicks, int regenAmp, int absorptionTicks, Properties properties) {
        super(properties);
        this.healAmount = healAmount;
        this.warmthSeconds = warmthSeconds;
        this.useTicks = useTicks;
        this.cooldownTicks = cooldownTicks;
        this.regenTicks = regenTicks;
        this.regenAmp = regenAmp;
        this.absorptionTicks = absorptionTicks;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return useTicks;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(!ConsumableUse.canStart(player,level,stack,this))return InteractionResultHolder.fail(stack);
        boolean needsHeal = player.getHealth() < player.getMaxHealth() - 0.05F;
        boolean needsWarmth = false;
        if (warmthSeconds > 0) {
            needsWarmth = player.getCapability(PlayerColdProvider.PLAYER_COLD)
                    .map(d -> d.getColdTimerTicks() < d.getMaxColdTicks())
                    .orElse(false);
        }
        if (!needsHeal && !needsWarmth && absorptionTicks <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.medkit.full").withStyle(ChatFormatting.GRAY),
                        true
                );
            }
            return InteractionResultHolder.fail(stack);
        }

        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.55F, 1.2F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if(!(entity instanceof Player user)||!ConsumableUse.canFinish(user,level,stack,this))return stack;
        if (entity instanceof Player player && !level.isClientSide) {
            player.heal(healAmount);
            if (regenTicks > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenTicks, regenAmp));
            }
            if (absorptionTicks > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absorptionTicks, 0));
            }
            if (warmthSeconds > 0 && player instanceof ServerPlayer sp) {
                sp.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
                    int add = warmthSeconds * ColdConstants.TICKS_PER_SECOND;
                    data.addWarmth(add);
                    ColdEventHandler.syncPlayerToAll(sp, data);
                });
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65F, 1.15F);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART,
                        player.getX(), player.getY() + 1.2, player.getZ(),
                        5, 0.35, 0.25, 0.35, 0.02);
                if (warmthSeconds > 0) {
                    sl.sendParticles(ParticleTypes.FLAME,
                            player.getX(), player.getY() + 0.9, player.getZ(),
                            6, 0.3, 0.2, 0.3, 0.015);
                }
            }

            player.getCooldowns().addCooldown(this, cooldownTicks);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.displayClientMessage(
                    warmthSeconds > 0
                            ? Component.translatable("message.snowyrails.medkit.used_warm",
                                    String.format("%.0f", healAmount / 2.0F), warmthSeconds).withStyle(ChatFormatting.GREEN)
                            : Component.translatable("message.snowyrails.medkit.used",
                                    String.format("%.0f", healAmount / 2.0F)).withStyle(ChatFormatting.GREEN),
                    true
            );
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.snowyrails.medkit.heal",
                String.format("%.0f", healAmount / 2.0F)).withStyle(ChatFormatting.GREEN));
        if (warmthSeconds > 0) {
            tooltip.add(Component.translatable("tooltip.snowyrails.medkit.warmth", warmthSeconds)
                    .withStyle(ChatFormatting.GOLD));
        }
        if (regenTicks > 0) {
            tooltip.add(Component.translatable("tooltip.snowyrails.medkit.regen", regenAmp + 1, regenTicks / 20)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip.snowyrails.medkit.hold",
                String.format("%.1f", useTicks / 20.0F)).withStyle(ChatFormatting.GRAY));
    }
}
