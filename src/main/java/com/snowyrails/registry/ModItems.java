package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.TrainDeployerItem;
import com.snowyrails.item.WinterArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SnowyRailsMod.MOD_ID);

    // Stage 1 test item
    public static final RegistryObject<Item> TEST_TICKET = ITEMS.register(
            "test_ticket",
            () -> new Item(new Item.Properties().stacksTo(1))
    );

    // Stage 2: Tier 1 — Starter Winter Clothing (Full set: 30s)
    public static final RegistryObject<Item> STARTER_HAT = registerArmor("starter_hat", ModArmorMaterials.STARTER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> STARTER_COAT = registerArmor("starter_coat", ModArmorMaterials.STARTER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> STARTER_PANTS = registerArmor("starter_pants", ModArmorMaterials.STARTER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> STARTER_BOOTS = registerArmor("starter_boots", ModArmorMaterials.STARTER, ArmorItem.Type.BOOTS);

    // Stage 2: Tier 2 — Insulated Clothing (Full set: 1:00 / 60s)
    public static final RegistryObject<Item> INSULATED_HAT = registerArmor("insulated_hat", ModArmorMaterials.INSULATED, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> INSULATED_COAT = registerArmor("insulated_coat", ModArmorMaterials.INSULATED, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> INSULATED_PANTS = registerArmor("insulated_pants", ModArmorMaterials.INSULATED, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> INSULATED_BOOTS = registerArmor("insulated_boots", ModArmorMaterials.INSULATED, ArmorItem.Type.BOOTS);

    // Stage 2: Tier 3 — Arctic Suit (Full set: 2:30 / 150s)
    public static final RegistryObject<Item> ARCTIC_HOOD = registerArmor("arctic_hood", ModArmorMaterials.ARCTIC, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ARCTIC_PARKA = registerArmor("arctic_parka", ModArmorMaterials.ARCTIC, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ARCTIC_PANTS = registerArmor("arctic_pants", ModArmorMaterials.ARCTIC, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ARCTIC_BOOTS = registerArmor("arctic_boots", ModArmorMaterials.ARCTIC, ArmorItem.Type.BOOTS);

    // Stage 2: Tier 4 — Polar Expedition Suit (Full set: 5:00 / 300s - max protection)
    public static final RegistryObject<Item> EXPEDITION_HELMET = registerArmor("expedition_helmet", ModArmorMaterials.EXPEDITION, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> EXPEDITION_SUIT = registerArmor("expedition_suit", ModArmorMaterials.EXPEDITION, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> EXPEDITION_PANTS = registerArmor("expedition_pants", ModArmorMaterials.EXPEDITION, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> EXPEDITION_BOOTS = registerArmor("expedition_boots", ModArmorMaterials.EXPEDITION, ArmorItem.Type.BOOTS);

    // Stage 4: Train deployer tool, cat spawn egg, and interactive train blocks
    public static final RegistryObject<Item> TRAIN_DEPLOYER = ITEMS.register(
            "train_deployer",
            () -> new TrainDeployerItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> TRAIN_CAT_SPAWN_EGG = ITEMS.register(
            "train_cat_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TRAIN_CAT, 0x171820, 0xE8B94A, new Item.Properties())
    );

    public static final RegistryObject<Item> THROTTLE_LEVER = registerBlockItem("throttle_lever", ModBlocks.THROTTLE_LEVER);
    public static final RegistryObject<Item> BRAKE_LEVER = registerBlockItem("brake_lever", ModBlocks.BRAKE_LEVER);
    public static final RegistryObject<Item> COFFEE_MUG = registerBlockItem("coffee_mug", ModBlocks.COFFEE_MUG);
    public static final RegistryObject<Item> SPEEDOMETER = registerBlockItem("speedometer", ModBlocks.SPEEDOMETER);
    public static final RegistryObject<Item> COAL_GAUGE = registerBlockItem("coal_gauge", ModBlocks.COAL_GAUGE);
    public static final RegistryObject<Item> TRAIN_FIREBOX = registerBlockItem("train_firebox", ModBlocks.TRAIN_FIREBOX);
    public static final RegistryObject<Item> TRAIN_WORKBENCH = registerBlockItem("train_workbench", ModBlocks.TRAIN_WORKBENCH);
    public static final RegistryObject<Item> TAILOR_STATION = registerBlockItem("tailor_station", ModBlocks.TAILOR_STATION);
    public static final RegistryObject<Item> TRAIN_CHAIR = registerBlockItem("train_chair", ModBlocks.TRAIN_CHAIR);
    public static final RegistryObject<Item> TRAIN_SOFA = registerBlockItem("train_sofa", ModBlocks.TRAIN_SOFA);
    public static final RegistryObject<Item> TRAIN_TABLE = registerBlockItem("train_table", ModBlocks.TRAIN_TABLE);

    private ModItems() {
    }

    private static RegistryObject<Item> registerArmor(String id, ModArmorMaterials material, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new WinterArmorItem(material, type, new Item.Properties()));
    }

    private static RegistryObject<Item> registerBlockItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
