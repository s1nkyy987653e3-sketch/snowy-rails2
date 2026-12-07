package com.snowyrails.registry;

import com.mojang.serialization.Codec;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registers custom world generation codecs (independent "Snowy Rails" flat winter world type).
 */
public final class ModWorldGen {
    public static final DeferredRegister<Codec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<Codec<SnowyPlainsChunkGenerator>> SNOWY_PLAINS =
            CHUNK_GENERATORS.register("snowy_plains", () -> SnowyPlainsChunkGenerator.CODEC);

    private ModWorldGen() {
    }

    public static void register(IEventBus modEventBus) {
        CHUNK_GENERATORS.register(modEventBus);
    }
}
