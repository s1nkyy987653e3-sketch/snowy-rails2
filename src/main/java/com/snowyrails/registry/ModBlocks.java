package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.TailorStationBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainTableBlock;
import com.snowyrails.block.TrainWorkbenchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<Block> THROTTLE_LEVER = BLOCKS.register(
            "throttle_lever",
            () -> new ThrottleLeverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> BRAKE_LEVER = BLOCKS.register(
            "brake_lever",
            () -> new BrakeLeverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> COFFEE_MUG = BLOCKS.register(
            "coffee_mug",
            () -> new CoffeeMugBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(0.4F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> SPEEDOMETER = BLOCKS.register(
            "speedometer",
            () -> new TrainGaugeBlock(TrainGaugeBlock.GaugeKind.SPEED, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> COAL_GAUGE = BLOCKS.register(
            "coal_gauge",
            () -> new TrainGaugeBlock(TrainGaugeBlock.GaugeKind.COAL, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> TRAIN_FIREBOX = BLOCKS.register(
            "train_firebox",
            () -> new TrainFireboxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(4.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(TrainFireboxBlock.LIT) ? 13 : 0))
    );

    public static final RegistryObject<Block> TRAIN_WORKBENCH = BLOCKS.register(
            "train_workbench",
            () -> new TrainWorkbenchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.WOOD))
    );

    public static final RegistryObject<Block> TAILOR_STATION = BLOCKS.register(
            "tailor_station",
            () -> new TailorStationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 5.0F)
                    .sound(SoundType.WOOD))
    );

    public static final RegistryObject<Block> TRAIN_CHAIR = BLOCKS.register(
            "train_chair",
            () -> new TrainChairBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(1.8F, 4.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> TRAIN_SOFA = BLOCKS.register(
            "train_sofa",
            () -> new TrainSofaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(1.6F, 4.0F)
                    .sound(SoundType.WOOL)
                    .noOcclusion())
    );

    public static final RegistryObject<Block> TRAIN_TABLE = BLOCKS.register(
            "train_table",
            () -> new TrainTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 4.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion())
    );

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
