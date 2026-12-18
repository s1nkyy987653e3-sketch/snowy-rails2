package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.EnergyDrinkItem;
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
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SnowyRailsMod.MOD_ID);

    // Stage 1 test item
    public static final RegistryObject<Item> TEST_TICKET = ITEMS.register(
            "test_ticket",
            () -> new Item(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> DUBLES_100 = ITEMS.register("dubles_100",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> DUBLES_500 = ITEMS.register("dubles_500",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> DUBLES_1000 = ITEMS.register("dubles_1000",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> DUBLES_5000 = ITEMS.register("dubles_5000",()->new Item(new Item.Properties()));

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
    public static final RegistryObject<Item> TRAIN_IGNITION = registerBlockItem("train_ignition", ModBlocks.TRAIN_IGNITION);
    public static final RegistryObject<Item> BRAKE_LEVER = registerBlockItem("brake_lever", ModBlocks.BRAKE_LEVER);
    public static final RegistryObject<Item> COFFEE_MUG = registerBlockItem("coffee_mug", ModBlocks.COFFEE_MUG);
    public static final RegistryObject<Item> SPEEDOMETER = registerBlockItem("speedometer", ModBlocks.SPEEDOMETER);
    public static final RegistryObject<Item> COAL_GAUGE = registerBlockItem("coal_gauge", ModBlocks.COAL_GAUGE);
    public static final RegistryObject<Item> TRAIN_FIREBOX = registerBlockItem("train_firebox", ModBlocks.TRAIN_FIREBOX);
    public static final RegistryObject<Item> TRAIN_WORKBENCH = registerBlockItem("train_workbench", ModBlocks.TRAIN_WORKBENCH);
    public static final RegistryObject<Item> TAILOR_STATION = registerBlockItem("tailor_station", ModBlocks.TAILOR_STATION);
    public static final RegistryObject<Item> TRAIN_CHAIR = registerBlockItem("train_chair", ModBlocks.TRAIN_CHAIR);
    public static final RegistryObject<Item> TRAIN_SOFA = registerBlockItem("train_sofa", ModBlocks.TRAIN_SOFA);
    public static final java.util.List<RegistryObject<Item>> REFERENCE_HOUSE_ITEMS=ModBlocks.BLOCKS.getEntries().stream().filter(block->block.getId().getPath().startsWith("reference_")).map(block->registerBlockItem(block.getId().getPath(),block)).toList();
    public static final java.util.List<RegistryObject<Item>> HOUSE_DETAIL_ITEMS=ModBlocks.HOUSE_DETAILS.values().stream().map(block->registerBlockItem(block.getId().getPath(),block)).toList();
    public static final java.util.List<RegistryObject<Item>> MANSION_LIGHT_ITEMS=ModBlocks.MANSION_LIGHTS.values().stream().map(block->registerBlockItem(block.getId().getPath(),block)).toList();
    public static final java.util.List<RegistryObject<Item>> MANSION_ITEMS=ModBlocks.MANSION_FIXTURES.values().stream().map(block->registerBlockItem(block.getId().getPath(),block)).toList();
    public static final RegistryObject<Item> CITY_TRADER_NOTICE=registerBlockItem("city_trader_notice",ModBlocks.CITY_TRADER_NOTICE);
    public static final java.util.List<RegistryObject<Item>> RURAL_ITEMS = ModBlocks.BLOCKS.getEntries().stream()
            .filter(block -> block.getId().getPath().startsWith("rural_"))
            .map(block -> registerBlockItem(block.getId().getPath(), block)).toList();
    public static final RegistryObject<Item> VILLAGE_LOG_WALL = registerBlockItem("second_station_log_wall", ModBlocks.VILLAGE_LOG_WALL);
    public static final RegistryObject<Item> VILLAGE_WALL_CARPET = registerBlockItem("second_station_wall_carpet", ModBlocks.VILLAGE_WALL_CARPET);
    public static final RegistryObject<Item> VILLAGE_BILLIARD_TABLE = registerBlockItem("second_station_billiard_table", ModBlocks.VILLAGE_BILLIARD_TABLE);
    public static final RegistryObject<Item> DISTRICT_BENCH = registerBlockItem("district_bench", ModBlocks.DISTRICT_BENCH);
    public static final RegistryObject<Item> DISTRICT_SOFA = registerBlockItem("district_sofa", ModBlocks.DISTRICT_SOFA);
    public static final RegistryObject<Item> DISTRICT_SOFA_GREEN = registerBlockItem("district_sofa_green", ModBlocks.DISTRICT_SOFA_GREEN);
    public static final RegistryObject<Item> DISTRICT_ARMCHAIR = registerBlockItem("district_armchair", ModBlocks.DISTRICT_ARMCHAIR);
    public static final RegistryObject<Item> DISTRICT_TABLE = registerBlockItem("district_table", ModBlocks.DISTRICT_TABLE);
    public static final RegistryObject<Item> DISTRICT_BED = registerBlockItem("district_bed", ModBlocks.DISTRICT_BED);
    public static final RegistryObject<Item> DISTRICT_BED_RED = registerBlockItem("district_bed_red", ModBlocks.DISTRICT_BED_RED);
    public static final RegistryObject<Item> DISTRICT_FRIDGE_LOWER = registerBlockItem("district_fridge_lower", ModBlocks.DISTRICT_FRIDGE_LOWER);
    public static final RegistryObject<Item> DISTRICT_FRIDGE_UPPER = registerBlockItem("district_fridge_upper", ModBlocks.DISTRICT_FRIDGE_UPPER);
    public static final RegistryObject<Item> DISTRICT_KITCHEN_DRAWER = registerBlockItem("district_kitchen_drawer", ModBlocks.DISTRICT_KITCHEN_DRAWER);
    public static final RegistryObject<Item> DISTRICT_KITCHEN_CABINET = registerBlockItem("district_kitchen_cabinet", ModBlocks.DISTRICT_KITCHEN_CABINET);
    public static final RegistryObject<Item> DISTRICT_SINK = registerBlockItem("district_sink", ModBlocks.DISTRICT_SINK);
    public static final RegistryObject<Item> DISTRICT_DRESSER = registerBlockItem("district_dresser", ModBlocks.DISTRICT_DRESSER);
    public static final RegistryObject<Item> DISTRICT_CABINET = registerBlockItem("district_cabinet", ModBlocks.DISTRICT_CABINET);
    public static final RegistryObject<Item> DISTRICT_BEACON_POST = registerBlockItem("district_beacon_post", ModBlocks.DISTRICT_BEACON_POST);
    public static final RegistryObject<Item> DISTRICT_PANEL_PLAIN = registerBlockItem("district_panel_plain", ModBlocks.DISTRICT_PANEL_PLAIN);
    public static final RegistryObject<Item> DISTRICT_PANEL_STAINED = registerBlockItem("district_panel_stained", ModBlocks.DISTRICT_PANEL_STAINED);
    public static final RegistryObject<Item> DISTRICT_PANEL_SPALLED = registerBlockItem("district_panel_spalled", ModBlocks.DISTRICT_PANEL_SPALLED);
    public static final RegistryObject<Item> DISTRICT_PANEL_RIBBED = registerBlockItem("district_panel_ribbed", ModBlocks.DISTRICT_PANEL_RIBBED);
    public static final RegistryObject<Item> DISTRICT_PLASTER_PLAIN = registerBlockItem("district_plaster_plain", ModBlocks.DISTRICT_PLASTER_PLAIN);
    public static final RegistryObject<Item> DISTRICT_PLASTER_PEELING = registerBlockItem("district_plaster_peeling", ModBlocks.DISTRICT_PLASTER_PEELING);
    public static final RegistryObject<Item> TRAIN_TABLE = registerBlockItem("train_table", ModBlocks.TRAIN_TABLE);
    public static final RegistryObject<Item> CITY_ROAD_LINE = registerBlockItem("third_station_road_line", ModBlocks.CITY_ROAD_LINE);
    public static final RegistryObject<Item> CITY_ROAD_ZEBRA = registerBlockItem("third_station_road_zebra", ModBlocks.CITY_ROAD_ZEBRA);
    public static final RegistryObject<Item> CITY_CAR_WHEEL = registerBlockItem("third_station_car_wheel", ModBlocks.CITY_CAR_WHEEL);
    public static final RegistryObject<Item> CITY_CAR_WINDOW = registerBlockItem("third_station_car_window", ModBlocks.CITY_CAR_WINDOW);
    public static final RegistryObject<Item> CITY_CAR_GRILLE = registerBlockItem("third_station_car_grille", ModBlocks.CITY_CAR_GRILLE);
    public static final RegistryObject<Item> CITY_CAR_HEADLIGHT = registerBlockItem("third_station_car_headlight", ModBlocks.CITY_CAR_HEADLIGHT);
    public static final RegistryObject<Item> CITY_CAR_TAILLIGHT = registerBlockItem("third_station_car_taillight", ModBlocks.CITY_CAR_TAILLIGHT);
    public static final RegistryObject<Item> CITY_CAR_REAR = registerBlockItem("third_station_car_rear", ModBlocks.CITY_CAR_REAR);
    public static final RegistryObject<Item> CITY_CAR_DOOR_DETAIL = registerBlockItem("third_station_car_door_detail", ModBlocks.CITY_CAR_DOOR_DETAIL);
    public static final RegistryObject<Item> CITY_AMBULANCE_CROSS = registerBlockItem("third_station_ambulance_cross", ModBlocks.CITY_AMBULANCE_CROSS);
    public static final RegistryObject<Item> CITY_PEDESTRIAN_SIGN = registerBlockItem("third_station_pedestrian_sign", ModBlocks.CITY_PEDESTRIAN_SIGN);
    public static final RegistryObject<Item> CITY_STOP_SIGN = registerBlockItem("third_station_stop_sign", ModBlocks.CITY_STOP_SIGN);
    public static final RegistryObject<Item> CITY_MAIN_ROAD_SIGN = registerBlockItem("third_station_main_road_sign", ModBlocks.CITY_MAIN_ROAD_SIGN);
    public static final RegistryObject<Item> CITY_TRAFFIC_LIGHT = registerBlockItem("third_station_traffic_light", ModBlocks.CITY_TRAFFIC_LIGHT);
    public static final RegistryObject<Item> CITY_ROAD_POST = registerBlockItem("third_station_road_post", ModBlocks.CITY_ROAD_POST);
    public static final RegistryObject<Item> CITY_STREET_LAMP = registerBlockItem("third_station_street_lamp", ModBlocks.CITY_STREET_LAMP);
    public static final RegistryObject<Item> CITY_SIX_SIGN = registerBlockItem("third_station_six_sign", ModBlocks.CITY_SIX_SIGN);
    public static final RegistryObject<Item> CITY_YELLOW_BROWN_SIGN = registerBlockItem("third_station_yellow_brown_sign", ModBlocks.CITY_YELLOW_BROWN_SIGN);

    // Illustrated station-three signage and interior details.
    public static final RegistryObject<Item> CITY_PHARMACY_SIGN = registerBlockItem("third_station_pharmacy_sign", ModBlocks.CITY_PHARMACY_SIGN);
    public static final RegistryObject<Item> CITY_GROCER_SIGN = registerBlockItem("third_station_grocer_sign", ModBlocks.CITY_GROCER_SIGN);
    public static final RegistryObject<Item> CITY_BREAD_SIGN = registerBlockItem("third_station_bread_sign", ModBlocks.CITY_BREAD_SIGN);
    public static final RegistryObject<Item> CITY_HARDWARE_SIGN = registerBlockItem("third_station_hardware_sign", ModBlocks.CITY_HARDWARE_SIGN);
    public static final RegistryObject<Item> CITY_NEWS_SIGN = registerBlockItem("third_station_news_sign", ModBlocks.CITY_NEWS_SIGN);
    public static final RegistryObject<Item> CITY_VEGETABLES_SIGN = registerBlockItem("third_station_vegetables_sign", ModBlocks.CITY_VEGETABLES_SIGN);
    public static final RegistryObject<Item> CITY_BOOKS_SIGN = registerBlockItem("third_station_books_sign", ModBlocks.CITY_BOOKS_SIGN);
    public static final RegistryObject<Item> CITY_CAFE_SIGN = registerBlockItem("third_station_cafe_sign", ModBlocks.CITY_CAFE_SIGN);
    public static final RegistryObject<Item> CITY_POST_SIGN = registerBlockItem("third_station_post_sign", ModBlocks.CITY_POST_SIGN);
    public static final RegistryObject<Item> CITY_FLOWERS_SIGN = registerBlockItem("third_station_flowers_sign", ModBlocks.CITY_FLOWERS_SIGN);
    public static final RegistryObject<Item> CITY_CLOTHES_SIGN = registerBlockItem("third_station_clothes_sign", ModBlocks.CITY_CLOTHES_SIGN);
    public static final RegistryObject<Item> CITY_TOYS_SIGN = registerBlockItem("third_station_toys_sign", ModBlocks.CITY_TOYS_SIGN);
    public static final RegistryObject<Item> CITY_RADIO_SIGN = registerBlockItem("third_station_radio_sign", ModBlocks.CITY_RADIO_SIGN);
    public static final RegistryObject<Item> CITY_BUTCHER_SIGN = registerBlockItem("third_station_butcher_sign", ModBlocks.CITY_BUTCHER_SIGN);
    public static final RegistryObject<Item> CITY_FISH_SIGN = registerBlockItem("third_station_fish_sign", ModBlocks.CITY_FISH_SIGN);
    public static final RegistryObject<Item> CITY_WATCHES_SIGN = registerBlockItem("third_station_watches_sign", ModBlocks.CITY_WATCHES_SIGN);
    public static final RegistryObject<Item> CITY_SCHOOL_SIGN = registerBlockItem("third_station_school_sign", ModBlocks.CITY_SCHOOL_SIGN);
    public static final RegistryObject<Item> CITY_HOSPITAL_SIGN = registerBlockItem("third_station_hospital_sign", ModBlocks.CITY_HOSPITAL_SIGN);
    public static final RegistryObject<Item> CITY_ENTRY_SIGN = registerBlockItem("third_station_entry_sign", ModBlocks.CITY_ENTRY_SIGN);
    public static final RegistryObject<Item> CITY_DELIVERY_SIGN = registerBlockItem("third_station_delivery_sign", ModBlocks.CITY_DELIVERY_SIGN);
    public static final RegistryObject<Item> CITY_GARAGE_SIGN = registerBlockItem("third_station_garage_sign", ModBlocks.CITY_GARAGE_SIGN);
    public static final RegistryObject<Item> CITY_STATION_SIGN = registerBlockItem("third_station_station_sign", ModBlocks.CITY_STATION_SIGN);
    public static final RegistryObject<Item> CITY_POSTER_CINEMA = registerBlockItem("third_station_poster_cinema", ModBlocks.CITY_POSTER_CINEMA);
    public static final RegistryObject<Item> CITY_POSTER_CONCERT = registerBlockItem("third_station_poster_concert", ModBlocks.CITY_POSTER_CONCERT);
    public static final RegistryObject<Item> CITY_POSTER_MEDICAL = registerBlockItem("third_station_poster_medical", ModBlocks.CITY_POSTER_MEDICAL);
    public static final RegistryObject<Item> CITY_POSTER_FOOD = registerBlockItem("third_station_poster_food", ModBlocks.CITY_POSTER_FOOD);
    public static final RegistryObject<Item> CITY_POSTER_BREAD = registerBlockItem("third_station_poster_bread", ModBlocks.CITY_POSTER_BREAD);
    public static final RegistryObject<Item> CITY_POSTER_VEGETABLES = registerBlockItem("third_station_poster_vegetables", ModBlocks.CITY_POSTER_VEGETABLES);
    public static final RegistryObject<Item> CITY_POSTER_CAFE = registerBlockItem("third_station_poster_cafe", ModBlocks.CITY_POSTER_CAFE);
    public static final RegistryObject<Item> CITY_POSTER_MEAT = registerBlockItem("third_station_poster_meat", ModBlocks.CITY_POSTER_MEAT);
    public static final RegistryObject<Item> CITY_POSTER_FISH = registerBlockItem("third_station_poster_fish", ModBlocks.CITY_POSTER_FISH);
    public static final RegistryObject<Item> CITY_POSTER_POST = registerBlockItem("third_station_poster_post", ModBlocks.CITY_POSTER_POST);
    public static final RegistryObject<Item> CITY_POSTER_RAIL = registerBlockItem("third_station_poster_rail", ModBlocks.CITY_POSTER_RAIL);
    public static final RegistryObject<Item> CITY_POSTER_SCHOOL = registerBlockItem("third_station_poster_school", ModBlocks.CITY_POSTER_SCHOOL);
    public static final RegistryObject<Item> CITY_POSTER_TOOLS = registerBlockItem("third_station_poster_tools", ModBlocks.CITY_POSTER_TOOLS);
    public static final RegistryObject<Item> CITY_FOOD_SHELF = registerBlockItem("third_station_food_shelf", ModBlocks.CITY_FOOD_SHELF);
    public static final RegistryObject<Item> CITY_MEDICINE_SHELF = registerBlockItem("third_station_medicine_shelf", ModBlocks.CITY_MEDICINE_SHELF);
    public static final RegistryObject<Item> CITY_BOTTLE_SHELF = registerBlockItem("third_station_bottle_shelf", ModBlocks.CITY_BOTTLE_SHELF);
    public static final RegistryObject<Item> CITY_CASH_REGISTER = registerBlockItem("third_station_cash_register", ModBlocks.CITY_CASH_REGISTER);

    public static final RegistryObject<Item> CITY_POSTER_FLOWERS = registerBlockItem("third_station_poster_flowers", ModBlocks.CITY_POSTER_FLOWERS);
    public static final RegistryObject<Item> CITY_POSTER_CLOTHES = registerBlockItem("third_station_poster_clothes", ModBlocks.CITY_POSTER_CLOTHES);
    public static final RegistryObject<Item> CITY_POSTER_TOYS = registerBlockItem("third_station_poster_toys", ModBlocks.CITY_POSTER_TOYS);
    public static final RegistryObject<Item> CITY_POSTER_BOTTLES = registerBlockItem("third_station_poster_bottles", ModBlocks.CITY_POSTER_BOTTLES);
    public static final RegistryObject<Item> CITY_POSTER_PARCELS = registerBlockItem("third_station_poster_parcels", ModBlocks.CITY_POSTER_PARCELS);
    public static final RegistryObject<Item> CITY_POSTER_WATCHES = registerBlockItem("third_station_poster_watches", ModBlocks.CITY_POSTER_WATCHES);

    // Purpose-built station-three furniture and pickup-point sign.
    public static final RegistryObject<Item> CITY_DISPLAY_BREAD = registerBlockItem("third_station_display_bread", ModBlocks.CITY_DISPLAY_BREAD);
    public static final RegistryObject<Item> CITY_DISPLAY_PRODUCE = registerBlockItem("third_station_display_produce", ModBlocks.CITY_DISPLAY_PRODUCE);
    public static final RegistryObject<Item> CITY_DISPLAY_TOOLS = registerBlockItem("third_station_display_tools", ModBlocks.CITY_DISPLAY_TOOLS);
    public static final RegistryObject<Item> CITY_DISPLAY_MAGAZINES = registerBlockItem("third_station_display_magazines", ModBlocks.CITY_DISPLAY_MAGAZINES);
    public static final RegistryObject<Item> CITY_DISPLAY_BOOKS = registerBlockItem("third_station_display_books", ModBlocks.CITY_DISPLAY_BOOKS);
    public static final RegistryObject<Item> CITY_DISPLAY_FLOWERS = registerBlockItem("third_station_display_flowers", ModBlocks.CITY_DISPLAY_FLOWERS);
    public static final RegistryObject<Item> CITY_DISPLAY_CLOTHES = registerBlockItem("third_station_display_clothes", ModBlocks.CITY_DISPLAY_CLOTHES);
    public static final RegistryObject<Item> CITY_DISPLAY_TOYS = registerBlockItem("third_station_display_toys", ModBlocks.CITY_DISPLAY_TOYS);
    public static final RegistryObject<Item> CITY_DISPLAY_ELECTRONICS = registerBlockItem("third_station_display_electronics", ModBlocks.CITY_DISPLAY_ELECTRONICS);
    public static final RegistryObject<Item> CITY_DISPLAY_MEAT = registerBlockItem("third_station_display_meat", ModBlocks.CITY_DISPLAY_MEAT);
    public static final RegistryObject<Item> CITY_DISPLAY_FISH = registerBlockItem("third_station_display_fish", ModBlocks.CITY_DISPLAY_FISH);
    public static final RegistryObject<Item> CITY_DISPLAY_WATCHES = registerBlockItem("third_station_display_watches", ModBlocks.CITY_DISPLAY_WATCHES);
    public static final RegistryObject<Item> CITY_DISPLAY_POST = registerBlockItem("third_station_display_post", ModBlocks.CITY_DISPLAY_POST);
    public static final RegistryObject<Item> CITY_DISPLAY_CAFE = registerBlockItem("third_station_display_cafe", ModBlocks.CITY_DISPLAY_CAFE);
    public static final RegistryObject<Item> CITY_DISPLAY_MEDICAL = registerBlockItem("third_station_display_medical", ModBlocks.CITY_DISPLAY_MEDICAL);
    public static final RegistryObject<Item> CITY_DISPLAY_PARCELS = registerBlockItem("third_station_display_parcels", ModBlocks.CITY_DISPLAY_PARCELS);
    public static final RegistryObject<Item> CITY_DISPLAY_KITCHEN = registerBlockItem("third_station_display_kitchen", ModBlocks.CITY_DISPLAY_KITCHEN);
    public static final RegistryObject<Item> CITY_SHOP_COUNTER = registerBlockItem("third_station_shop_counter", ModBlocks.CITY_SHOP_COUNTER);
    public static final RegistryObject<Item> CITY_PHARMACY_COUNTER = registerBlockItem("third_station_pharmacy_counter", ModBlocks.CITY_PHARMACY_COUNTER);
    public static final RegistryObject<Item> CITY_PICKUP_COUNTER = registerBlockItem("third_station_pickup_counter", ModBlocks.CITY_PICKUP_COUNTER);
    public static final RegistryObject<Item> CITY_PICKUP_TERMINAL = registerBlockItem("third_station_pickup_terminal", ModBlocks.CITY_PICKUP_TERMINAL);
    public static final RegistryObject<Item> CITY_PICKUP_PARCEL = registerBlockItem("third_station_pickup_parcel", ModBlocks.CITY_PICKUP_PARCEL);
    public static final RegistryObject<Item> CITY_FIRST_AID_KIT = registerBlockItem("third_station_first_aid_kit", ModBlocks.CITY_FIRST_AID_KIT);
    public static final RegistryObject<Item> CITY_FLUORESCENT_FIXTURE = registerBlockItem("third_station_fluorescent_fixture", ModBlocks.CITY_FLUORESCENT_FIXTURE);
    public static final RegistryObject<Item> CITY_FITTING_CURTAIN = registerDoubleBlockItem("third_station_fitting_curtain", ModBlocks.CITY_FITTING_CURTAIN);
    public static final RegistryObject<Item> CITY_FITTING_MIRROR = registerBlockItem("third_station_fitting_mirror", ModBlocks.CITY_FITTING_MIRROR);
    public static final RegistryObject<Item> CITY_SCHOOL_BLACKBOARD = registerBlockItem("third_station_school_blackboard", ModBlocks.CITY_SCHOOL_BLACKBOARD);
    public static final RegistryObject<Item> CITY_SCHOOL_DESK = registerBlockItem("third_station_school_desk", ModBlocks.CITY_SCHOOL_DESK);
    public static final RegistryObject<Item> CITY_SCHOOL_CHAIR = registerBlockItem("third_station_school_chair", ModBlocks.CITY_SCHOOL_CHAIR);
    public static final RegistryObject<Item> CITY_RUG_RED = registerBlockItem("third_station_rug_red", ModBlocks.CITY_RUG_RED);
    public static final RegistryObject<Item> CITY_RUG_GREEN = registerBlockItem("third_station_rug_green", ModBlocks.CITY_RUG_GREEN);
    public static final RegistryObject<Item> CITY_RUG_BLUE = registerBlockItem("third_station_rug_blue", ModBlocks.CITY_RUG_BLUE);
    public static final RegistryObject<Item> CITY_WILD_BERRIES_SIGN = registerBlockItem("third_station_wild_berries_sign", ModBlocks.CITY_WILD_BERRIES_SIGN);

    public static final RegistryObject<Item> CITY_PICKUP_WALL = registerBlockItem("third_station_pickup_wall", ModBlocks.CITY_PICKUP_WALL);
    public static final RegistryObject<Item> CITY_PICKUP_TILE = registerBlockItem("third_station_pickup_tile", ModBlocks.CITY_PICKUP_TILE);
    public static final RegistryObject<Item> CITY_PHARMACY_TILE = registerBlockItem("third_station_pharmacy_tile", ModBlocks.CITY_PHARMACY_TILE);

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
    public static final RegistryObject<Item> AUTOMATIC_RIFLE = ITEMS.register(
            "automatic_rifle",()->new com.snowyrails.item.AutomaticRifleItem(new Item.Properties().durability(900)));
    public static final RegistryObject<Item> AMMO_BULLET = ITEMS.register(
            "ammo_bullet",
            () -> new Item(new Item.Properties().stacksTo(64))
    );

    // Russian-Winter Custom Train Architecture & Decor BlockItems (dedicated creative tab)
    private static final List<RegistryObject<Item>> TRAIN_DECOR_ITEMS = new ArrayList<>();

    public static final RegistryObject<Item> HULL_GREEN = registerTrainBlockItem("hull_green", ModBlocks.HULL_GREEN);
    public static final RegistryObject<Item> HULL_GREEN_STRIPE = registerTrainBlockItem("hull_green_stripe", ModBlocks.HULL_GREEN_STRIPE);
    public static final RegistryObject<Item> HULL_GREEN_SIGN = registerTrainBlockItem("hull_green_sign", ModBlocks.HULL_GREEN_SIGN);
    public static final RegistryObject<Item> HULL_CRIMSON = registerTrainBlockItem("hull_crimson", ModBlocks.HULL_CRIMSON);
    public static final RegistryObject<Item> HULL_CRIMSON_SIGN = registerTrainBlockItem("hull_crimson_sign", ModBlocks.HULL_CRIMSON_SIGN);
    public static final RegistryObject<Item> HULL_PILLAR = registerTrainBlockItem("hull_pillar", ModBlocks.HULL_PILLAR);
    public static final RegistryObject<Item> HULL_WOOD_PANEL = registerTrainBlockItem("hull_wood_panel", ModBlocks.HULL_WOOD_PANEL);
    public static final RegistryObject<Item> HULL_WOOD_BEAM = registerTrainBlockItem("hull_wood_beam", ModBlocks.HULL_WOOD_BEAM);
    public static final RegistryObject<Item> HULL_BRASS_TRIM = registerTrainBlockItem("hull_brass_trim", ModBlocks.HULL_BRASS_TRIM);
    public static final RegistryObject<Item> HULL_CHASSIS = registerTrainBlockItem("hull_chassis", ModBlocks.HULL_CHASSIS);
    public static final RegistryObject<Item> HULL_BOILER = registerTrainBlockItem("hull_boiler", ModBlocks.HULL_BOILER);
    public static final RegistryObject<Item> HULL_BOILER_BAND = registerTrainBlockItem("hull_boiler_band", ModBlocks.HULL_BOILER_BAND);
    public static final RegistryObject<Item> HULL_BOILER_BULKHEAD = registerTrainBlockItem("hull_boiler_bulkhead", ModBlocks.HULL_BOILER_BULKHEAD);
    public static final RegistryObject<Item> HULL_STAR_PLATE = registerTrainBlockItem("hull_star_plate", ModBlocks.HULL_STAR_PLATE);
    public static final RegistryObject<Item> HULL_BELLOWS = registerTrainBlockItem("hull_bellows", ModBlocks.HULL_BELLOWS);
    public static final RegistryObject<Item> HULL_FLOOR_WOOD = registerTrainBlockItem("hull_floor_wood", ModBlocks.HULL_FLOOR_WOOD);
    public static final RegistryObject<Item> HULL_FLOOR_LINOLEUM = registerTrainBlockItem("hull_floor_linoleum", ModBlocks.HULL_FLOOR_LINOLEUM);
    public static final RegistryObject<Item> HULL_FLOOR_WORKSHOP = registerTrainBlockItem("hull_floor_workshop", ModBlocks.HULL_FLOOR_WORKSHOP);
    public static final RegistryObject<Item> HULL_FLOOR_HEARTH = registerTrainBlockItem("hull_floor_hearth", ModBlocks.HULL_FLOOR_HEARTH);
    public static final RegistryObject<Item> HULL_CEILING = registerTrainBlockItem("hull_ceiling", ModBlocks.HULL_CEILING);
    public static final RegistryObject<Item> HULL_CEILING_SLAB = registerTrainBlockItem("hull_ceiling_slab", ModBlocks.HULL_CEILING_SLAB);
    public static final RegistryObject<Item> HULL_ROOF = registerTrainBlockItem("hull_roof", ModBlocks.HULL_ROOF);
    public static final RegistryObject<Item> HULL_ROOF_EAVE = registerTrainBlockItem("hull_roof_eave", ModBlocks.HULL_ROOF_EAVE);
    public static final RegistryObject<Item> HULL_ROOF_SNOW = registerTrainBlockItem("hull_roof_snow", ModBlocks.HULL_ROOF_SNOW);
    public static final RegistryObject<Item> HULL_RUNNER_CARPET = registerTrainBlockItem("hull_runner_carpet", ModBlocks.HULL_RUNNER_CARPET);
    public static final RegistryObject<Item> HULL_BEDSIDE_RUG = registerTrainBlockItem("hull_bedside_rug", ModBlocks.HULL_BEDSIDE_RUG);
    public static final RegistryObject<Item> TRAIN_WINDOW = registerTrainBlockItem("train_window", ModBlocks.TRAIN_WINDOW);
    public static final RegistryObject<Item> TRAIN_WINDOW_CURTAIN = registerTrainBlockItem("train_window_curtain", ModBlocks.TRAIN_WINDOW_CURTAIN);
    public static final RegistryObject<Item> TRAIN_DOOR = registerDoubleTrainBlockItem("train_door", ModBlocks.TRAIN_DOOR);
    public static final RegistryObject<Item> TRAIN_WHEEL = registerTrainBlockItem("train_wheel", ModBlocks.TRAIN_WHEEL);
    public static final RegistryObject<Item> TRAIN_COUPLER = registerTrainBlockItem("train_coupler", ModBlocks.TRAIN_COUPLER);
    public static final RegistryObject<Item> TRAIN_SNOWPLOW = registerTrainBlockItem("train_snowplow", ModBlocks.TRAIN_SNOWPLOW);
    public static final RegistryObject<Item> TRAIN_HEADLIGHT = registerTrainBlockItem("train_headlight", ModBlocks.TRAIN_HEADLIGHT);
    public static final RegistryObject<Item> TRAIN_TAILLIGHT = registerTrainBlockItem("train_taillight", ModBlocks.TRAIN_TAILLIGHT);
    public static final RegistryObject<Item> TRAIN_SMOKESTACK = registerTrainBlockItem("train_smokestack", ModBlocks.TRAIN_SMOKESTACK);
    public static final RegistryObject<Item> TRAIN_WHISTLE = registerTrainBlockItem("train_whistle", ModBlocks.TRAIN_WHISTLE);
    public static final RegistryObject<Item> TRAIN_VENT = registerTrainBlockItem("train_vent", ModBlocks.TRAIN_VENT);
    public static final RegistryObject<Item> TRAIN_RAILING = registerTrainBlockItem("train_railing", ModBlocks.TRAIN_RAILING);
    public static final RegistryObject<Item> TRAIN_RAILING_CORNER = registerTrainBlockItem("train_railing_corner", ModBlocks.TRAIN_RAILING_CORNER);
    public static final RegistryObject<Item> TRAIN_ICICLES = registerTrainBlockItem("train_icicles", ModBlocks.TRAIN_ICICLES);
    public static final RegistryObject<Item> TRAIN_LAMP = registerTrainBlockItem("train_lamp", ModBlocks.TRAIN_LAMP);
    public static final RegistryObject<Item> TRAIN_DESK_LAMP = registerTrainBlockItem("train_desk_lamp", ModBlocks.TRAIN_DESK_LAMP);
    public static final RegistryObject<Item> TRAIN_BED_RED = registerTrainBlockItem("train_bed_red", ModBlocks.TRAIN_BED_RED);
    public static final RegistryObject<Item> TRAIN_BED_BLUE = registerTrainBlockItem("train_bed_blue", ModBlocks.TRAIN_BED_BLUE);
    public static final RegistryObject<Item> TRAIN_CRATE = registerTrainBlockItem("train_crate", ModBlocks.TRAIN_CRATE);
    public static final RegistryObject<Item> TRAIN_LOCKER = registerTrainBlockItem("train_locker", ModBlocks.TRAIN_LOCKER);
    public static final RegistryObject<Item> TRAIN_COAL_BIN = registerTrainBlockItem("train_coal_bin", ModBlocks.TRAIN_COAL_BIN);
    public static final RegistryObject<Item> TRAIN_KITCHEN_CABINET = registerTrainBlockItem("train_kitchen_cabinet", ModBlocks.TRAIN_KITCHEN_CABINET);
    public static final RegistryObject<Item> TRAIN_WALL_CARPET = registerTrainBlockItem("train_wall_carpet", ModBlocks.TRAIN_WALL_CARPET);
    public static final RegistryObject<Item> SIGN_CAB_RULES = registerTrainBlockItem("sign_cab_rules", ModBlocks.SIGN_CAB_RULES);
    public static final RegistryObject<Item> SIGN_KITCHEN = registerTrainBlockItem("sign_kitchen", ModBlocks.SIGN_KITCHEN);
    public static final RegistryObject<Item> SIGN_BEDROOM = registerTrainBlockItem("sign_bedroom", ModBlocks.SIGN_BEDROOM);
    public static final RegistryObject<Item> SIGN_POSTER_WARMTH = registerTrainBlockItem("sign_poster_warmth", ModBlocks.SIGN_POSTER_WARMTH);
    public static final RegistryObject<Item> SIGN_WORKSHOP = registerTrainBlockItem("sign_workshop", ModBlocks.SIGN_WORKSHOP);
    public static final RegistryObject<Item> SIGN_ROUTE_MAP = registerTrainBlockItem("sign_route_map", ModBlocks.SIGN_ROUTE_MAP);
    public static final RegistryObject<Item> SIGN_EXIT = registerTrainBlockItem("sign_exit", ModBlocks.SIGN_EXIT);
    public static final RegistryObject<Item> SIGN_STOP_KRAN = registerTrainBlockItem("sign_stop_kran", ModBlocks.SIGN_STOP_KRAN);
    public static final RegistryObject<Item> TRAIN_SAMOVAR = registerTrainBlockItem("train_samovar", ModBlocks.TRAIN_SAMOVAR);
    public static final RegistryObject<Item> PODSTAKANNIK = registerTrainBlockItem("podstakannik", ModBlocks.PODSTAKANNIK);
    public static final RegistryObject<Item> TRAIN_STOVE = registerTrainBlockItem("train_stove", ModBlocks.TRAIN_STOVE);
    public static final RegistryObject<Item> TRAIN_SINK = registerTrainBlockItem("train_sink", ModBlocks.TRAIN_SINK);
    public static final RegistryObject<Item> TRAIN_COUNTER = registerTrainBlockItem("train_counter", ModBlocks.TRAIN_COUNTER);
    public static final RegistryObject<Item> TRAIN_BREAD_PLATE = registerTrainBlockItem("train_bread_plate", ModBlocks.TRAIN_BREAD_PLATE);
    public static final RegistryObject<Item> BROKEN_RADIATOR = registerTrainBlockItem("broken_radiator", ModBlocks.BROKEN_RADIATOR);
    public static final RegistryObject<Item> TRAIN_RADIATOR = registerTrainBlockItem("train_radiator", ModBlocks.TRAIN_RADIATOR);
    public static final RegistryObject<Item> TRAIN_CLOCK = registerTrainBlockItem("train_clock", ModBlocks.TRAIN_CLOCK);
    public static final RegistryObject<Item> TRAIN_RADIO = registerTrainBlockItem("train_radio", ModBlocks.TRAIN_RADIO);
    public static final RegistryObject<Item> TRAIN_TV = registerTrainBlockItem("train_tv", ModBlocks.TRAIN_TV);
    public static final RegistryObject<Item> TRAIN_BOOKSHELF = registerTrainBlockItem("train_bookshelf", ModBlocks.TRAIN_BOOKSHELF);
    public static final RegistryObject<Item> TRAIN_LUGGAGE_RACK = registerTrainBlockItem("train_luggage_rack", ModBlocks.TRAIN_LUGGAGE_RACK);
    public static final RegistryObject<Item> TRAIN_POTTED_PLANT = registerTrainBlockItem("train_potted_plant", ModBlocks.TRAIN_POTTED_PLANT);
    public static final RegistryObject<Item> TRAIN_COAT_RACK = registerTrainBlockItem("train_coat_rack", ModBlocks.TRAIN_COAT_RACK);
    public static final RegistryObject<Item> TRAIN_PARTITION = registerTrainBlockItem("train_partition", ModBlocks.TRAIN_PARTITION);
    public static final RegistryObject<Item> TRAIN_PARTITION_TOP = registerTrainBlockItem("train_partition_top", ModBlocks.TRAIN_PARTITION_TOP);
    public static final RegistryObject<Item> TRAIN_FORGE = registerTrainBlockItem("train_forge", ModBlocks.TRAIN_FORGE);
    public static final RegistryObject<Item> TRAIN_VICE = registerTrainBlockItem("train_vice", ModBlocks.TRAIN_VICE);
    public static final RegistryObject<Item> TRAIN_TOOLBOX = registerTrainBlockItem("train_toolbox", ModBlocks.TRAIN_TOOLBOX);
    public static final RegistryObject<Item> TRAIN_TOOL_RACK = registerTrainBlockItem("train_tool_rack", ModBlocks.TRAIN_TOOL_RACK);
    public static final RegistryObject<Item> TRAIN_COAL_PILE = registerTrainBlockItem("train_coal_pile", ModBlocks.TRAIN_COAL_PILE);
    public static final RegistryObject<Item> TRAIN_LADDER = registerTrainBlockItem("train_ladder", ModBlocks.TRAIN_LADDER);
    public static final RegistryObject<Item> STATION_CAMPFIRE = registerTrainBlockItem("station_campfire", ModBlocks.STATION_CAMPFIRE);
    // 0.13.0: yeti boss fuel and the warming energy drink
    public static final RegistryObject<Item> YETI_COAL = ITEMS.register(
            "yeti_coal",
            () -> new TrainCoalItem(6000, 25, 8000, new Item.Properties().stacksTo(64))
    );

    public static final java.util.Map<String,RegistryObject<Item>> VILLAGE_DRINKS=registerVillageDrinks();
    private static java.util.Map<String,RegistryObject<Item>> registerVillageDrinks() {
        var drinks=new java.util.LinkedHashMap<String,RegistryObject<Item>>();
        for(String name:new String[]{"berry_mors","village_kvass","lemonade","apple_juice","black_tea","milk_coffee"})
            drinks.put(name,ITEMS.register(name,()->new com.snowyrails.item.VillageDrinkItem(new Item.Properties().stacksTo(16)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(.3F).alwaysEat().build()))));
        return java.util.Collections.unmodifiableMap(drinks);
    }

    public static final RegistryObject<Item> ENERGY_DRINK = ITEMS.register(
            "energy_drink",
            () -> new EnergyDrinkItem(new Item.Properties().stacksTo(16))
    );

    public static final RegistryObject<Item> ELECTRIC_SPARK = registerBlockItem("electric_spark", ModBlocks.ELECTRIC_SPARK);

    public static final RegistryObject<Item> YETI_SPAWN_EGG = ITEMS.register(
            "yeti_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.YETI, 0x8FA9B8, 0x2A2F38, new Item.Properties())
    );

    public static final RegistryObject<Item> BANDIT_SPAWN_EGG = ITEMS.register(
            "bandit_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BANDIT, 0x2A2D32, 0x7A3634, new Item.Properties())
    );
    public static final RegistryObject<Item> SURVIVOR_SPAWN_EGG = ITEMS.register(
            "survivor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SURVIVOR, 0x764E30, 0xD8B888, new Item.Properties())
    );

    public static List<RegistryObject<Item>> getTrainDecorItems() {
        return Collections.unmodifiableList(TRAIN_DECOR_ITEMS);
    }

    private ModItems() {
    }

    private static RegistryObject<Item> registerArmor(String id, ModArmorMaterials material, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new WinterArmorItem(material, type, new Item.Properties()));
    }

    private static RegistryObject<Item> registerBlockItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static RegistryObject<Item> registerDoubleBlockItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new DoubleHighBlockItem(block.get(), new Item.Properties()));
    }

    private static RegistryObject<Item> registerTrainBlockItem(String id, RegistryObject<Block> block) {
        RegistryObject<Item> reg = ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        TRAIN_DECOR_ITEMS.add(reg);
        return reg;
    }

    private static RegistryObject<Item> registerDoubleTrainBlockItem(String id, RegistryObject<Block> block) {
        RegistryObject<Item> reg = ITEMS.register(id, () -> new DoubleHighBlockItem(block.get(), new Item.Properties()));
        TRAIN_DECOR_ITEMS.add(reg);
        return reg;
    }

    private static RegistryObject<Item> registerResource(String id, int stationTier, String descKey) {
        return ITEMS.register(id, () -> new StationResourceItem(stationTier, descKey, new Item.Properties().stacksTo(64)));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
