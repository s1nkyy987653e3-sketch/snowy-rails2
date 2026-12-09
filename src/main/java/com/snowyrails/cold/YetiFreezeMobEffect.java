package com.snowyrails.cold;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.YetiFreeze;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/**
 * "Ледяная хватка" — the yeti's three-second freeze, exposed as a real potion effect so the
 * player can see the timer and HUD mods can show it.
 *
 * <p>The freeze state itself lives in {@link YetiFreeze} (a server-side timer that pins the
 * player); this registered effect mirrors it in the HUD, applies the movement penalty and cannot
 * deal damage, so a frozen player is never killed by the effect itself.</p>
 */
public final class YetiFreezeMobEffect extends MobEffect {

    private static final UUID SPEED_ID = UUID.fromString("8a3d0a9e-4c62-4d1b-9f12-2a6f0e8c1c11");
    private static final String MODIFIER_NAME = SnowyRailsMod.MOD_ID + ":yeti_freeze";

    public YetiFreezeMobEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, SPEED_ID.toString(), -1.0D,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public String getDescriptionId() {
        return "effect.snowyrails.yeti_freeze";
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 4 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                entity.getX(), entity.getY() + 0.8, entity.getZ(), 2, 0.35, 0.7, 0.35, 0.01);
        if (entity instanceof Player player && player instanceof net.minecraft.server.level.ServerPlayer sp
                && !YetiFreeze.isFrozen(sp)) {
            // Keep the visual effect honest: if the freeze tracker ended, drop the potion too.
            player.removeEffect(this);
        }
    }

    /** Convenience factory used by the boss. */
    public static MobEffectInstance instance(int ticks) {
        return new MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(), ticks, 0,
                false, false, true);
    }
}
