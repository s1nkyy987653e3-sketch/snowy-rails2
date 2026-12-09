package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.YetiFreezeMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SnowyRailsMod.MOD_ID);

    /** The yeti's three-second freeze. Harmful, non-damaging, purely movement + visuals. */
    public static final RegistryObject<MobEffect> YETI_FREEZE = MOB_EFFECTS.register(
            "yeti_freeze",
            () -> new YetiFreezeMobEffect(0x9FD8F5)
    );

    private ModEffects() {
    }

    public static void register(IEventBus modEventBus) {
        MOB_EFFECTS.register(modEventBus);
    }
}
