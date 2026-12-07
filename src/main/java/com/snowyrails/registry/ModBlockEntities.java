package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.blockentity.TrainGaugeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<TrainGaugeBlockEntity>> TRAIN_GAUGE =
            BLOCK_ENTITIES.register(
                    "train_gauge",
                    () -> BlockEntityType.Builder.of(
                            TrainGaugeBlockEntity::new,
                            ModBlocks.SPEEDOMETER.get(),
                            ModBlocks.COAL_GAUGE.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
