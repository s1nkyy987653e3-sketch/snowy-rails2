package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.blockentity.TimedCampfireBlockEntity;
import com.snowyrails.blockentity.TrainGaugeBlockEntity;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.blockentity.TrainTvBlockEntity;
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

    public static final RegistryObject<BlockEntityType<TrainStorageBlockEntity>> TRAIN_STORAGE =
            BLOCK_ENTITIES.register(
                    "train_storage",
                    () -> BlockEntityType.Builder.of(
                            TrainStorageBlockEntity::new,
                            ModBlocks.TRAIN_CRATE.get(),
                            ModBlocks.RURAL_CHEST.get(),
                            ModBlocks.TRAIN_LOCKER.get(),
                            ModBlocks.TRAIN_COAL_BIN.get(),
                            ModBlocks.TRAIN_KITCHEN_CABINET.get(),
                            ModBlocks.DISTRICT_FRIDGE_LOWER.get(),
                            ModBlocks.DISTRICT_FRIDGE_UPPER.get(),
                            ModBlocks.DISTRICT_KITCHEN_DRAWER.get(),
                            ModBlocks.DISTRICT_KITCHEN_CABINET.get(),
                            ModBlocks.DISTRICT_DRESSER.get(),
                            ModBlocks.DISTRICT_CABINET.get(),
                            ModBlocks.MANSION_FIXTURES.get("cabinet").get(),
                            ModBlocks.MANSION_FIXTURES.get("wardrobe").get(),
                            ModBlocks.MANSION_FIXTURES.get("fridge").get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<TrainTvBlockEntity>> TRAIN_TV =
            BLOCK_ENTITIES.register(
                    "train_tv",
                    () -> BlockEntityType.Builder.of(
                            TrainTvBlockEntity::new,
                            ModBlocks.TRAIN_TV.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<TimedCampfireBlockEntity>> STATION_CAMPFIRE =
            BLOCK_ENTITIES.register(
                    "station_campfire",
                    () -> BlockEntityType.Builder.of(
                            TimedCampfireBlockEntity::new,
                            ModBlocks.STATION_CAMPFIRE.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
