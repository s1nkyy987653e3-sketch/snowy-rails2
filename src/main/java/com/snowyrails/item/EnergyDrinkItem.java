package com.snowyrails.item;

import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdData;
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
 * "Энергетик «Полярный»" — a canned energy drink.
 *
 * <p>Drinking it warms the body back up instantly and then keeps the heat gauge regenerating for a
 * while (ten seconds of continuous warmth), so it can be drunk in the middle of the blizzard. A
 * short speed boost helps to run away from the yeti's landing circle; the drink itself only
 * works once every ten seconds.</p>
 */
public class EnergyDrinkItem extends Item {

    public static final int DRINK_TICKS = 24;
    public static final int COOLDOWN_TICKS = 200;
    /** Seconds of warmth restored immediately. */
    public static final int INSTANT_WARMTH_SECONDS = 25;
    /** Ticks over which the body keeps recovering warmth (10 s). */
    public static final int REGEN_TICKS = 200;
    /** Extra warmth ticks granted per second while the drink works. */
    public static final int REGEN_WARMTH_PER_SECOND = 6;
    public static final int SPEED_TICKS = 160;

    public EnergyDrinkItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return DRINK_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(!ConsumableUse.canStart(player,level,stack,this))return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6F, 1.1F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if(!(entity instanceof Player user)||!ConsumableUse.canFinish(user,level,stack,this))return stack;
        if (!(entity instanceof Player player)) {
            return stack;
        }
        if (!level.isClientSide) {
            player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> warmUp(player, data));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPEED_TICKS, 1, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 120, 0, false, true, true));
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
                        12, 0.35, 0.45, 0.35, 0.02);
                server.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(),
                        10, 0.4, 0.3, 0.4, 0.05);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.5F);
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.energy_drink.used", INSTANT_WARMTH_SECONDS)
                            .withStyle(ChatFormatting.GOLD), true);
        }
        return stack;
    }

    /** Shared by the item and the tests: tops the gauge up and leaves a timed recovery. */
    public static void warmUp(Player player, PlayerColdData data) {
        int max = Math.max(data.getMaxColdTicks(), ColdEventHandler.calculateMaxColdTicks(player));
        data.setMaxColdTicks(max);
        int add = INSTANT_WARMTH_SECONDS * ColdConstants.TICKS_PER_SECOND;
        data.addWarmth(add);
        // Refresh the "warm" feeling so the HUD glow switches immediately. A drink never revives:
        // getting a knocked-down teammate up is still another player's job.
        data.setNeedsWarmthRecheck(true);
        // The can keeps working after it is drunk: the gauge keeps rising for ten seconds even
        // outdoors, which is what lets a player survive a run through the blizzard.
        data.startWarmthSource(REGEN_TICKS, REGEN_WARMTH_PER_SECOND * ColdConstants.TICKS_PER_SECOND);
        if (player instanceof ServerPlayer sp) {
            ColdEventHandler.syncPlayerToAll(sp, data);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.snowyrails.energy_drink.warmth", INSTANT_WARMTH_SECONDS)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.snowyrails.energy_drink.regen",
                REGEN_TICKS / ColdConstants.TICKS_PER_SECOND, REGEN_WARMTH_PER_SECOND)
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.snowyrails.energy_drink.speed", SPEED_TICKS / 20)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.snowyrails.energy_drink.hold",
                String.format("%.1f", DRINK_TICKS / 20.0F)).withStyle(ChatFormatting.GRAY));
    }
}
