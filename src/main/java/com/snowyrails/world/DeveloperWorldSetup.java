package com.snowyrails.world;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

/** Shared/testable world recipe. Only the explicit title-menu developer action uses it. */
public final class DeveloperWorldSetup {
    public static final ResourceKey<WorldPreset> PRESET=ResourceKey.create(Registries.WORLD_PRESET,new ResourceLocation("snowyrails","snowy_rails"));
    private DeveloperWorldSetup(){}
    public static LevelSettings settings(String name){
        return new LevelSettings(name,GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
    }
    public static WorldDimensions dimensions(RegistryAccess registries){
        // Fail clearly if pack/preset is missing; never silently create a vanilla world.
        return registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(PRESET).value().createWorldDimensions();
    }
}
