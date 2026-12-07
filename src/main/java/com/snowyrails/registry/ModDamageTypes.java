package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;

public final class ModDamageTypes {
    public static final ResourceKey<DamageType> FREEZING = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            new ResourceLocation(SnowyRailsMod.MOD_ID, "freezing")
    );

    private ModDamageTypes() {
    }
}
