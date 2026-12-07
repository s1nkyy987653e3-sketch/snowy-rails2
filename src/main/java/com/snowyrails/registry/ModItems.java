package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.GunItem;
import com.snowyrails.item.MedkitItem;
import com.snowyrails.item.StationResourceItem;
import com.snowyrails.item.TrainCoalItem;
import com.snowyrails.item.TrainDeployerItem;
import com.snowyrails.item.WinterArmorItem;
import com.snowyrails.item.WinterMeleeItem;
import com.snowyrails.train.TrainConstants;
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

    // Stage 5: Station 1 Resources (Wooden cabins -> Tier 2 armor)
    public static final RegistryObject<Item> WOLF_PELT = registerResource("wolf_pelt", 1, "tooltip.snowyrails.res.wolf_pelt");
    public static final RegistryObject<Item> THICK_FABRIC = registerResource("thick_fabric", 1, "tooltip.snowyrails.res.thick_fabric");
    public static final RegistryObject<Item> SCRAP_METAL = registerResource("scrap_metal", 1, "tooltip.snowyrails.res.scrap_metal");

    // Stage 5: Station 2 Resources (Small khrushchevka buildings -> Tier 3 armor)
    public static final RegistryObject<Item> THERMAL_LINING = registerResource("thermal_lining", 2, "tooltip.snowyrails.res.thermal_lining");
    public static final RegistryObject<Item> REINFORCED_CLOTH = registerResource("reinforced_cloth", 2, "tooltip.snowyrails.res.reinforced_cloth");
    public static final RegistryObject<Item> COPPER_WIRING = registerResource("copper_wiring", 2, "tooltip.snowyrails.res.copper_wiring");

    // Stage 5: Station 3 Resources (Khrushchevka suburb -> Tier 4 armor)
    public static final RegistryObject<Item> POLAR_MEMBRANE = registerResource("polar_membrane", 3, "tooltip.snowyrails.res.polar_membrane");
    public static final RegistryObject<Item> HEATING_COIL = registerResource("heating_coil", 3, "tooltip.snowyrails.res.heating_coil");
    public static final RegistryObject<Item> CRYO_ALLOY = registerResource("cryo_alloy", 3, "tooltip.snowyrails.res.cryo_alloy");

    // Stage 5: Medical Supplies (Medkits & Bandage)
    public static final RegistryObject<Item> BANDAGE = ITEMS.register(
            "bandage",
            () -> new MedkitItem(4.0F, 0, 20, 40, 0, 0, 0, new Item.Properties().stacksTo(16))
    );
    public static final RegistryObject<Item> MEDKIT = ITEMS.register(
            "medkit",
            () -> new MedkitItem(10.0F, 15, 28, 100, 80, 0, 0, new Item.Properties().stacksTo(8))
    );
    public static final RegistryObject<Item> ARMY_MEDKIT = ITEMS.register(
            "army_medkit",
            () -> new MedkitItem(18.0F, 45, 32, 160, 100, 1, 300, new Item.Properties().stacksTo(4))
    );

    // Stage 5: High-grade Train Coal & Briquette
    public static final RegistryObject<Item> TRAIN_COAL = ITEMS.register(
            "train_coal",
            () -> new TrainCoalItem(TrainConstants.TRAIN_COAL_TICKS, 15, 4800, new Item.Properties().stacksTo(64))
    );
    public static final RegistryObject<Item> COAL_BRIQUETTE = ITEMS.register(
            "coal_briquette",
            () -> new TrainCoalItem(TrainConstants.COAL_BRIQUETTE_TICKS, 50, 16000, new Item.Properties().stacksTo(16))
    );

    // Stage 5: Weapons & Ammunition
    public static final RegistryObject<Item> CROWBAR = ITEMS.register(
            "crowbar",
            () -> new WinterMeleeItem(ModWeaponTiers.CROWBAR, 3, -2.3F, false,
                    "tooltip.snowyrails.weapon.crowbar", new Item.Properties().stacksTo(1))
    );
    public static final RegistryObject<Item> FIRE_AXE = ITEMS.register(
            "fire_axe",
            () -> new WinterMeleeItem(ModWeaponTiers.FIRE_AXE, 3, -2.9F, false,
                    "tooltip.snowyrails.weapon.fire_axe", new Item.Properties().stacksTo(1))
    );
    public static final RegistryObject<Item> ICE_PICK = ITEMS.register(
            "ice_pick",
            () -> new WinterMeleeItem(ModWeaponTiers.ICE_PICK, 3, -2.5F, true,
                    "tooltip.snowyrails.weapon.ice_pick", new Item.Properties().stacksTo(1))
    );
    public static final RegistryObject<Item> SCRAP_PISTOL = ITEMS.register(
            "scrap_pistol",
            () -> new GunItem(8.0F, 1.35F, 40.0, 11, 2.1F, 1.55F,
                    "tooltip.snowyrails.weapon.scrap_pistol", new Item.Properties().durability(260))
    );
    public static final RegistryObject<Item> HUNTING_RIFLE = ITEMS.register(
            "hunting_rifle",
            () -> new GunItem(15.0F, 1.45F, 68.0, 23, 3.8F, 0.92F,
                    "tooltip.snowyrails.weapon.hunting_rifle", new Item.Properties().durability(480))
    );
    public static final RegistryObject<Item> AMMO_BULLET = ITEMS.register(
            "ammo_bullet",
            () -> new Item(new Item.Properties().stacksTo(64))
    );

    private ModItems() {
    }

    private static RegistryObject<Item> registerArmor(String id, ModArmorMaterials material, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new WinterArmorItem(material, type, new Item.Properties()));
    }

    private static RegistryObject<Item> registerBlockItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static RegistryObject<Item> registerResource(String id, int stationTier, String descKey) {
        return ITEMS.register(id, () -> new StationResourceItem(stationTier, descKey, new Item.Properties().stacksTo(64)));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
