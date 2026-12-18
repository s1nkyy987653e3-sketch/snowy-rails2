package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SNOWY_RAILS_TAB = CREATIVE_MODE_TABS.register(
            "snowy_rails_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.snowyrails.main"))
                    .icon(() -> new ItemStack(ModItems.TEST_TICKET.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.DUBLES_100.get());
                        output.accept(ModItems.DUBLES_500.get());
                        output.accept(ModItems.DUBLES_1000.get());
                        output.accept(ModItems.DUBLES_5000.get());
                        // Train tools & interactive blocks (Stage 4)
                        output.accept(ModItems.TRAIN_DEPLOYER.get());
                        output.accept(ModItems.TRAIN_IGNITION.get());
                        output.accept(ModItems.THROTTLE_LEVER.get());
                        output.accept(ModItems.BRAKE_LEVER.get());
                        output.accept(ModItems.SPEEDOMETER.get());
                        output.accept(ModItems.COAL_GAUGE.get());
                        output.accept(ModItems.TRAIN_FIREBOX.get());
                        output.accept(ModItems.COFFEE_MUG.get());
                        output.accept(ModItems.TRAIN_CHAIR.get());
                        output.accept(ModItems.TRAIN_SOFA.get());
                        output.accept(ModItems.VILLAGE_LOG_WALL.get());
                        ModItems.RURAL_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.HOUSE_DETAIL_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.MANSION_LIGHT_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.MANSION_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.REFERENCE_HOUSE_ITEMS.forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.VILLAGE_WALL_CARPET.get());
                        output.accept(ModItems.VILLAGE_BILLIARD_TABLE.get());
                        output.accept(ModItems.DISTRICT_BENCH.get());
                        output.accept(ModItems.DISTRICT_SOFA.get());
                        output.accept(ModItems.DISTRICT_SOFA_GREEN.get());
                        output.accept(ModItems.DISTRICT_ARMCHAIR.get());
                        output.accept(ModItems.DISTRICT_TABLE.get());
                        output.accept(ModItems.DISTRICT_BED.get());
                        output.accept(ModItems.DISTRICT_BED_RED.get());
                        output.accept(ModItems.DISTRICT_FRIDGE_LOWER.get());
                        output.accept(ModItems.DISTRICT_FRIDGE_UPPER.get());
                        output.accept(ModItems.DISTRICT_KITCHEN_DRAWER.get());
                        output.accept(ModItems.DISTRICT_KITCHEN_CABINET.get());
                        output.accept(ModItems.DISTRICT_SINK.get());
                        output.accept(ModItems.DISTRICT_DRESSER.get());
                        output.accept(ModItems.DISTRICT_CABINET.get());
                        output.accept(ModItems.DISTRICT_BEACON_POST.get());
                        output.accept(ModItems.DISTRICT_PANEL_PLAIN.get());
                        output.accept(ModItems.DISTRICT_PANEL_STAINED.get());
                        output.accept(ModItems.DISTRICT_PANEL_SPALLED.get());
                        output.accept(ModItems.DISTRICT_PANEL_RIBBED.get());
                        output.accept(ModItems.DISTRICT_PLASTER_PLAIN.get());
                        output.accept(ModItems.DISTRICT_PLASTER_PEELING.get());
                        output.accept(ModItems.CITY_ROAD_LINE.get());
                        output.accept(ModItems.CITY_ROAD_ZEBRA.get());
                        output.accept(ModItems.CITY_CAR_WHEEL.get());
                        output.accept(ModItems.CITY_CAR_WINDOW.get());
                        output.accept(ModItems.CITY_CAR_GRILLE.get());
                        output.accept(ModItems.CITY_CAR_HEADLIGHT.get());
                        output.accept(ModItems.CITY_CAR_TAILLIGHT.get());
                        output.accept(ModItems.CITY_CAR_REAR.get());
                        output.accept(ModItems.CITY_CAR_DOOR_DETAIL.get());
                        output.accept(ModItems.CITY_AMBULANCE_CROSS.get());
                        output.accept(ModItems.CITY_PEDESTRIAN_SIGN.get());
                        output.accept(ModItems.CITY_STOP_SIGN.get());
                        output.accept(ModItems.CITY_MAIN_ROAD_SIGN.get());
                        output.accept(ModItems.CITY_TRAFFIC_LIGHT.get());
                        output.accept(ModItems.CITY_ROAD_POST.get());
                        output.accept(ModItems.CITY_STREET_LAMP.get());
                        output.accept(ModItems.CITY_SIX_SIGN.get());
                        output.accept(ModItems.CITY_YELLOW_BROWN_SIGN.get());
                        output.accept(ModItems.CITY_PHARMACY_SIGN.get());
                        output.accept(ModItems.CITY_GROCER_SIGN.get());
                        output.accept(ModItems.CITY_BREAD_SIGN.get());
                        output.accept(ModItems.CITY_HARDWARE_SIGN.get());
                        output.accept(ModItems.CITY_NEWS_SIGN.get());
                        output.accept(ModItems.CITY_VEGETABLES_SIGN.get());
                        output.accept(ModItems.CITY_BOOKS_SIGN.get());
                        output.accept(ModItems.CITY_CAFE_SIGN.get());
                        output.accept(ModItems.CITY_POST_SIGN.get());
                        output.accept(ModItems.CITY_FLOWERS_SIGN.get());
                        output.accept(ModItems.CITY_CLOTHES_SIGN.get());
                        output.accept(ModItems.CITY_TOYS_SIGN.get());
                        output.accept(ModItems.CITY_RADIO_SIGN.get());
                        output.accept(ModItems.CITY_BUTCHER_SIGN.get());
                        output.accept(ModItems.CITY_FISH_SIGN.get());
                        output.accept(ModItems.CITY_WATCHES_SIGN.get());
                        output.accept(ModItems.CITY_SCHOOL_SIGN.get());
                        output.accept(ModItems.CITY_HOSPITAL_SIGN.get());
                        output.accept(ModItems.CITY_ENTRY_SIGN.get());
                        output.accept(ModItems.CITY_DELIVERY_SIGN.get());
                        output.accept(ModItems.CITY_GARAGE_SIGN.get());
                        output.accept(ModItems.CITY_STATION_SIGN.get());
                        output.accept(ModItems.CITY_POSTER_CINEMA.get());
                        output.accept(ModItems.CITY_POSTER_CONCERT.get());
                        output.accept(ModItems.CITY_POSTER_MEDICAL.get());
                        output.accept(ModItems.CITY_POSTER_FOOD.get());
                        output.accept(ModItems.CITY_POSTER_BREAD.get());
                        output.accept(ModItems.CITY_POSTER_VEGETABLES.get());
                        output.accept(ModItems.CITY_POSTER_CAFE.get());
                        output.accept(ModItems.CITY_POSTER_MEAT.get());
                        output.accept(ModItems.CITY_POSTER_FISH.get());
                        output.accept(ModItems.CITY_POSTER_POST.get());
                        output.accept(ModItems.CITY_POSTER_RAIL.get());
                        output.accept(ModItems.CITY_POSTER_SCHOOL.get());
                        output.accept(ModItems.CITY_POSTER_TOOLS.get());
                        output.accept(ModItems.CITY_FOOD_SHELF.get());
                        output.accept(ModItems.CITY_MEDICINE_SHELF.get());
                        output.accept(ModItems.CITY_BOTTLE_SHELF.get());
                        output.accept(ModItems.CITY_CASH_REGISTER.get());
                        output.accept(ModItems.CITY_POSTER_FLOWERS.get());
                        output.accept(ModItems.CITY_POSTER_CLOTHES.get());
                        output.accept(ModItems.CITY_POSTER_TOYS.get());
                        output.accept(ModItems.CITY_POSTER_BOTTLES.get());
                        output.accept(ModItems.CITY_POSTER_PARCELS.get());
                        output.accept(ModItems.CITY_POSTER_WATCHES.get());
                        output.accept(ModItems.CITY_DISPLAY_BREAD.get());
                        output.accept(ModItems.CITY_DISPLAY_PRODUCE.get());
                        output.accept(ModItems.CITY_DISPLAY_TOOLS.get());
                        output.accept(ModItems.CITY_DISPLAY_MAGAZINES.get());
                        output.accept(ModItems.CITY_DISPLAY_BOOKS.get());
                        output.accept(ModItems.CITY_DISPLAY_FLOWERS.get());
                        output.accept(ModItems.CITY_DISPLAY_CLOTHES.get());
                        output.accept(ModItems.CITY_DISPLAY_TOYS.get());
                        output.accept(ModItems.CITY_DISPLAY_ELECTRONICS.get());
                        output.accept(ModItems.CITY_DISPLAY_MEAT.get());
                        output.accept(ModItems.CITY_DISPLAY_FISH.get());
                        output.accept(ModItems.CITY_DISPLAY_WATCHES.get());
                        output.accept(ModItems.CITY_DISPLAY_POST.get());
                        output.accept(ModItems.CITY_DISPLAY_CAFE.get());
                        output.accept(ModItems.CITY_DISPLAY_MEDICAL.get());
                        output.accept(ModItems.CITY_DISPLAY_PARCELS.get());
                        output.accept(ModItems.CITY_DISPLAY_KITCHEN.get());
                        output.accept(ModItems.CITY_SHOP_COUNTER.get());
                        output.accept(ModItems.CITY_PHARMACY_COUNTER.get());
                        output.accept(ModItems.CITY_PICKUP_COUNTER.get());
                        output.accept(ModItems.CITY_PICKUP_TERMINAL.get());
                        output.accept(ModItems.CITY_PICKUP_PARCEL.get());
                        output.accept(ModItems.CITY_FIRST_AID_KIT.get());
                        output.accept(ModItems.CITY_FLUORESCENT_FIXTURE.get());
                        output.accept(ModItems.CITY_FITTING_CURTAIN.get());
                        output.accept(ModItems.CITY_FITTING_MIRROR.get());
                        output.accept(ModItems.CITY_SCHOOL_BLACKBOARD.get());
                        output.accept(ModItems.CITY_SCHOOL_DESK.get());
                        output.accept(ModItems.CITY_SCHOOL_CHAIR.get());
                        output.accept(ModItems.CITY_RUG_RED.get());
                        output.accept(ModItems.CITY_RUG_GREEN.get());
                        output.accept(ModItems.CITY_RUG_BLUE.get());
                        output.accept(ModItems.CITY_WILD_BERRIES_SIGN.get());
                        output.accept(ModItems.CITY_PICKUP_WALL.get());
                        output.accept(ModItems.CITY_PICKUP_TILE.get());
                        output.accept(ModItems.CITY_PHARMACY_TILE.get());
                        output.accept(ModItems.TRAIN_TABLE.get());
                        output.accept(ModItems.TRAIN_WORKBENCH.get());
                        output.accept(ModItems.TAILOR_STATION.get());
                        output.accept(ModItems.TRAIN_CAT_SPAWN_EGG.get());
                        output.accept(ModItems.ENERGY_DRINK.get());
                        ModItems.VILLAGE_DRINKS.values().forEach(item->output.accept(item.get()));
                        output.accept(ModItems.ELECTRIC_SPARK.get());
                        output.accept(ModItems.YETI_COAL.get());
                        output.accept(ModItems.YETI_SPAWN_EGG.get());
                        output.accept(ModItems.BANDIT_SPAWN_EGG.get());
                        output.accept(ModItems.SURVIVOR_SPAWN_EGG.get());
                        output.accept(ModItems.STATION_CAMPFIRE.get());
                        output.accept(ModItems.TRAIN_LADDER.get());

                        // Stage 5: Station Resources (Stations 1, 2, 3)
                        output.accept(ModItems.WOLF_PELT.get());
                        output.accept(ModItems.THICK_FABRIC.get());
                        output.accept(ModItems.SCRAP_METAL.get());
                        output.accept(ModItems.THERMAL_LINING.get());
                        output.accept(ModItems.REINFORCED_CLOTH.get());
                        output.accept(ModItems.COPPER_WIRING.get());
                        output.accept(ModItems.POLAR_MEMBRANE.get());
                        output.accept(ModItems.HEATING_COIL.get());
                        output.accept(ModItems.CRYO_ALLOY.get());

                        // Stage 5: Extra Loot — Coal, Medkits, Weapons & Ammo
                        output.accept(ModItems.TRAIN_COAL.get());
                        output.accept(ModItems.COAL_BRIQUETTE.get());
                        output.accept(ModItems.BANDAGE.get());
                        output.accept(ModItems.MEDKIT.get());
                        output.accept(ModItems.ARMY_MEDKIT.get());
                        output.accept(ModItems.CROWBAR.get());
                        output.accept(ModItems.FIRE_AXE.get());
                        output.accept(ModItems.ICE_PICK.get());
                        output.accept(ModItems.SCRAP_PISTOL.get());
                        output.accept(ModItems.HUNTING_RIFLE.get());
                        output.accept(ModItems.AUTOMATIC_RIFLE.get());
                        output.accept(ModItems.AMMO_BULLET.get());

                        // Tier 1 (30s)
                        output.accept(ModItems.STARTER_HAT.get());
                        output.accept(ModItems.STARTER_COAT.get());
                        output.accept(ModItems.STARTER_PANTS.get());
                        output.accept(ModItems.STARTER_BOOTS.get());
                        // Tier 2 (1:00)
                        output.accept(ModItems.INSULATED_HAT.get());
                        output.accept(ModItems.INSULATED_COAT.get());
                        output.accept(ModItems.INSULATED_PANTS.get());
                        output.accept(ModItems.INSULATED_BOOTS.get());
                        // Tier 3 (2:30)
                        output.accept(ModItems.ARCTIC_HOOD.get());
                        output.accept(ModItems.ARCTIC_PARKA.get());
                        output.accept(ModItems.ARCTIC_PANTS.get());
                        output.accept(ModItems.ARCTIC_BOOTS.get());
                        // Tier 4 (5:00)
                        output.accept(ModItems.EXPEDITION_HELMET.get());
                        output.accept(ModItems.EXPEDITION_SUIT.get());
                        output.accept(ModItems.EXPEDITION_PANTS.get());
                        output.accept(ModItems.EXPEDITION_BOOTS.get());

                        // Test item
                        output.accept(ModItems.TEST_TICKET.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> SNOWY_RAILS_TRAIN_TAB = CREATIVE_MODE_TABS.register(
            "snowy_rails_train_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.snowyrails.train"))
                    .icon(() -> new ItemStack(ModItems.TRAIN_SAMOVAR.get()))
                    .displayItems((parameters, output) -> {
                        for (RegistryObject<net.minecraft.world.item.Item> item : ModItems.getTrainDecorItems()) {
                            output.accept(item.get());
                        }
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
