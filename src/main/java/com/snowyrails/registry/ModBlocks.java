package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.CityShopSignBlock;
import com.snowyrails.block.CityCarWheelBlock;
import com.snowyrails.block.CityCarWindowBlock;
import com.snowyrails.block.CityFittingCurtainBlock;
import com.snowyrails.block.CityRoadFixtureBlock;
import com.snowyrails.block.CityRoadPostBlock;
import com.snowyrails.block.CityStreetLampBlock;
import com.snowyrails.block.DistrictBeaconPostBlock;
import com.snowyrails.block.DistrictTableBlock;
import com.snowyrails.block.FlickeringLampBlock;
import com.snowyrails.block.RoofBeaconBlock;
import com.snowyrails.block.StationElevatorDoorBlock;
import com.snowyrails.block.StationFloorPlaqueBlock;
import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TailorStationBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.block.TrainDecoBlock.InteractionKind;
import com.snowyrails.block.TrainDecoBlock.ParticleKind;
import com.snowyrails.block.TrainDecoBlock.ShapePreset;
import com.snowyrails.block.TrainDoorBlock;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.block.TrainLadderBlock;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.block.TrainTableBlock;
import com.snowyrails.block.TrainWorkbenchBlock;
import com.snowyrails.block.VillageBilliardTableBlock;
import com.snowyrails.block.VillageWallCarpetBlock;
import com.snowyrails.block.YetiSnowDriftBlock;
import com.snowyrails.block.ElectricSparkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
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

    // Station two only: weathered rural set. Never shared with city/depot builders.
    public static final RegistryObject<Block> RURAL_FLUE = BLOCKS.register("rural_flue", () -> new com.snowyrails.block.RuralFixtureBlock("flue",metalProps(MapColor.METAL,1.5F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_SHOP_SIGN = BLOCKS.register("rural_shop_sign", () -> new com.snowyrails.block.RuralFixtureBlock("shop_sign",woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final java.util.List<RegistryObject<Block>> RURAL_NOTICES = java.util.stream.IntStream.range(0,12).<RegistryObject<Block>>mapToObj(n->deco("rural_notice_"+n,ShapePreset.WALL_POSTER,woodProps(MapColor.WOOD,0.5F).noOcclusion().noCollission())).toList();
    public static final java.util.List<RegistryObject<Block>> RURAL_MARKINGS = java.util.stream.IntStream.range(0,10).<RegistryObject<Block>>mapToObj(n->BLOCKS.register("rural_message_"+n,()->new Block(woodProps(MapColor.WOOD,1.8F)))).toList();
    public static final java.util.List<RegistryObject<Block>> RURAL_PALETTES = java.util.stream.IntStream.range(0,3).<RegistryObject<Block>>mapToObj(n->BLOCKS.register("rural_finish_"+n,()->new Block(woodProps(MapColor.WOOD,1.8F)))).toList();
    public static final RegistryObject<Block> RURAL_TIMBER = BLOCKS.register("rural_timber", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_PLASTER = BLOCKS.register("rural_plaster", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_BOARDS = BLOCKS.register("rural_boards", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_FLOOR = BLOCKS.register("rural_floor", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_ROOF = BLOCKS.register("rural_roof", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_STONE = BLOCKS.register("rural_stone", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_ROAD = BLOCKS.register("rural_road", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_GRAFFITI_WELL = BLOCKS.register("rural_graffiti_well", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_GRAFFITI_HOME = BLOCKS.register("rural_graffiti_home", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> RURAL_GRAFFITI_SPRING = BLOCKS.register("rural_graffiti_spring", () -> new Block(woodProps(MapColor.WOOD, 1.8F)));
    public static final RegistryObject<Block> REFERENCE_STUCCO=BLOCKS.register("reference_stucco",()->new Block(BlockBehaviour.Properties.copy(Blocks.WHITE_CONCRETE)));
    public static final RegistryObject<Block> REFERENCE_SLATE=BLOCKS.register("reference_slate",()->new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILES)));
    public static final RegistryObject<Block> REFERENCE_TILE=BLOCKS.register("reference_roof_tile",()->new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILES)));
    public static final RegistryObject<Block> REFERENCE_PAVING=BLOCKS.register("reference_paving",()->new Block(BlockBehaviour.Properties.copy(Blocks.SMOOTH_STONE)));
    public static final RegistryObject<Block> REFERENCE_FRAME=BLOCKS.register("reference_frame",()->new Block(BlockBehaviour.Properties.copy(Blocks.BLACK_CONCRETE)));
    public static final RegistryObject<Block> REFERENCE_GARAGE=BLOCKS.register("reference_garage_panel",()->new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)));
    public static final RegistryObject<Block> REFERENCE_GLASS=BLOCKS.register("reference_glass",()->new net.minecraft.world.level.block.GlassBlock(BlockBehaviour.Properties.copy(Blocks.GLASS).noOcclusion()));
    public static final RegistryObject<Block> REFERENCE_ROOF_STAIRS=BLOCKS.register("reference_roof_stairs",()->new net.minecraft.world.level.block.StairBlock(()->REFERENCE_TILE.get().defaultBlockState(),BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILE_STAIRS)));
    public static final RegistryObject<Block> REFERENCE_WHITE_STAIRS=BLOCKS.register("reference_white_stairs",()->new net.minecraft.world.level.block.StairBlock(()->REFERENCE_STUCCO.get().defaultBlockState(),BlockBehaviour.Properties.copy(Blocks.QUARTZ_STAIRS)));
    public static final java.util.Map<String,RegistryObject<Block>> REFERENCE_DETAILS=registerReferenceDetails();
    private static java.util.Map<String,RegistryObject<Block>> registerReferenceDetails() {
        var result=new java.util.LinkedHashMap<String,RegistryObject<Block>>();
        for(String name:new String[]{"gutter","downpipe","rooflight","flue","flue_cap","wall_light"}) {
            RegistryObject<Block> block=BLOCKS.register("reference_"+name,()->new com.snowyrails.block.RuralFixtureBlock(name,
                    name.equals("rooflight")?BlockBehaviour.Properties.copy(Blocks.GLASS).noOcclusion():BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).noOcclusion().noCollission().lightLevel(state->name.equals("wall_light")&&state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?10:0)));
            result.put(name,block);
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    public static final java.util.Map<String,RegistryObject<Block>> HOUSE_DETAILS=registerHouseDetails();
    private static java.util.Map<String,RegistryObject<Block>> registerHouseDetails() {
        var result=new java.util.LinkedHashMap<String,RegistryObject<Block>>();
        for(String name:new String[]{"rug_red","rug_green","garland","wreath","stocking","place_setting","fir_bough","car_front","car_hood","car_cabin","car_seats","car_rear","gift_green","gift_gold","gift_red_small","gift_green_small","gift_gold_small","gift_red_medium","gift_green_medium","gift_gold_medium"}) {
            var props=BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion();
            if(!name.startsWith("car_")&&!name.startsWith("gift_"))props.noCollission();
            if(name.equals("garland")||name.equals("fir_bough"))props.lightLevel(state->state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?15:0);
            final var properties=props;
            result.put(name,BLOCKS.register("holiday_"+name,()->new com.snowyrails.block.HouseDetailBlock(name,properties)));
        }
        for(String color:new String[]{"red","green"}) {
            result.put("rug_"+color+"_block",BLOCKS.register("holiday_rug_"+color+"_block",()->
                    new com.snowyrails.block.CarpetFloorBlock(BlockBehaviour.Properties.copy(Blocks.RED_WOOL))));
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    public static final java.util.Map<String,RegistryObject<Block>> MANSION_FIXTURES=registerMansionFixtures();
    private static java.util.Map<String,RegistryObject<Block>> registerMansionFixtures() {
        var result=new java.util.LinkedHashMap<String,RegistryObject<Block>>();
        for(String name:new String[]{"sofa","armchair","coffee_table","bookcase","television","cabinet","console","mirror","planter","floor_lamp","sink","hob","hood","fridge","oven","kettle","dining_table","dining_chair","table_lamp","wardrobe","desk","toilet","paper_holder","shower","towels","ornament_red","ornament_gold","star","gift"}) {
            RegistryObject<Block> entry=BLOCKS.register("mansion_"+name,()-> {
                var props=woodProps(MapColor.QUARTZ,1.8F).noOcclusion();
                if(name.equals("sofa")||name.equals("armchair")||name.equals("dining_chair"))return new TrainChairBlock(props);
                if(name.equals("cabinet")||name.equals("wardrobe")||name.equals("fridge"))return new TrainStorageBlock(false,props);
                if(name.contains("lamp")||name.equals("star"))props.lightLevel(state->state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?12:0);
                return new com.snowyrails.block.RuralFixtureBlock(name,props);
            });result.put(name,entry);
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    public static final java.util.Map<String,RegistryObject<Block>> MANSION_LIGHTS=registerMansionLights();
    private static java.util.Map<String,RegistryObject<Block>> registerMansionLights() {
        var result=new java.util.LinkedHashMap<String,RegistryObject<Block>>();
        for(String kind:new String[]{"panel","pendant","hearth"})
            result.put(kind,BLOCKS.register("mansion_light_"+kind,()->new com.snowyrails.block.MansionLightBlock(kind,
                    BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().lightLevel(state->state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?15:0))));
        return java.util.Collections.unmodifiableMap(result);
    }
    public static final RegistryObject<Block> RURAL_FLUE_FLOOR=BLOCKS.register("rural_flue_floor",()->new com.snowyrails.block.RuralFixtureBlock("flue_sleeve",woodProps(MapColor.WOOD,1.8F)));
    public static final RegistryObject<Block> RURAL_FLUE_ROOF=BLOCKS.register("rural_flue_roof",()->new com.snowyrails.block.RuralFixtureBlock("flue_sleeve",woodProps(MapColor.WOOD,1.8F)));
    public static final java.util.List<RegistryObject<Block>> RURAL_EXTRAS=java.util.stream.Stream.of("bookcase","writing_desk","sideboard","rocking_chair","wood_basket","wall_clock").<RegistryObject<Block>>map(n->BLOCKS.register("rural_"+n,()->new com.snowyrails.block.RuralFixtureBlock(n,woodProps(MapColor.WOOD,1.2F).noOcclusion()))).toList();
    public static final RegistryObject<Block> CITY_TRADER_NOTICE=BLOCKS.register("city_trader_notice",()->new com.snowyrails.block.RuralFixtureBlock("shop_sign",woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_TABLE = BLOCKS.register("rural_table", () -> new com.snowyrails.block.RuralFixtureBlock("table", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_STOOL = BLOCKS.register("rural_stool", () -> new com.snowyrails.block.RuralChairBlock(woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_BENCH = BLOCKS.register("rural_bench", () -> new com.snowyrails.block.RuralChairBlock(woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_CUPBOARD = BLOCKS.register("rural_cupboard", () -> new com.snowyrails.block.RuralFixtureBlock("cupboard", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_STOVE = BLOCKS.register("rural_stove", () -> new com.snowyrails.block.RuralFixtureBlock("stove", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_WASHSTAND = BLOCKS.register("rural_washstand", () -> new com.snowyrails.block.RuralFixtureBlock("washstand", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_COAT_PEGS = deco("rural_coat_pegs", ShapePreset.WALL_POSTER, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> RURAL_SEWING_DESK = BLOCKS.register("rural_sewing_desk", () -> new com.snowyrails.block.RuralFixtureBlock("sewing_desk", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_COUNTER = BLOCKS.register("rural_counter", () -> new com.snowyrails.block.RuralFixtureBlock("counter", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_TILL = BLOCKS.register("rural_till", () -> new com.snowyrails.block.RuralFixtureBlock("till", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_SHELF_TINS = BLOCKS.register("rural_shelf_tins", () -> new com.snowyrails.block.RuralFixtureBlock("shelf_tins", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_SHELF_GRAIN = BLOCKS.register("rural_shelf_grain", () -> new com.snowyrails.block.RuralFixtureBlock("shelf_grain", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_SHELF_BREAD = BLOCKS.register("rural_shelf_bread", () -> new com.snowyrails.block.RuralFixtureBlock("shelf_bread", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_SHELF_DRINKS = BLOCKS.register("rural_shelf_drinks", () -> new com.snowyrails.block.RuralFixtureBlock("shelf_drinks", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_DRINK_FRIDGE = BLOCKS.register("rural_drink_fridge", () -> new com.snowyrails.block.RuralFixtureBlock("drink_fridge", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_FREEZER = BLOCKS.register("rural_freezer", () -> new com.snowyrails.block.RuralFixtureBlock("freezer", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_STOCK_CHIPS = BLOCKS.register("rural_stock_chips", () -> new com.snowyrails.block.RuralFixtureBlock("stock_chips", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_STOCK_DRINKS = BLOCKS.register("rural_stock_drinks", () -> new com.snowyrails.block.RuralFixtureBlock("stock_drinks", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_STOCK_GRAIN = BLOCKS.register("rural_stock_grain", () -> new com.snowyrails.block.RuralFixtureBlock("stock_grain", woodProps(MapColor.WOOD,1.2F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_POSTER_WELL = deco("rural_poster_well", ShapePreset.WALL_POSTER, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> RURAL_POSTER_HARVEST = deco("rural_poster_harvest", ShapePreset.WALL_POSTER, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> RURAL_POSTER_LETTERS = deco("rural_poster_letters", ShapePreset.WALL_POSTER, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> RURAL_POSTER_SHOP = deco("rural_poster_shop", ShapePreset.WALL_POSTER, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> RURAL_CHEST = BLOCKS.register("rural_chest", () -> new TrainStorageBlock(false, woodProps(MapColor.WOOD,1.5F).noOcclusion()));
    public static final RegistryObject<Block> RURAL_BED = BLOCKS.register("rural_bed", () -> new TrainBedBlock(woodProps(MapColor.WOOD,1.5F).noOcclusion()));
    public static final java.util.List<RegistryObject<Block>> RURAL_ADDRESSES = java.util.stream.IntStream.rangeClosed(1,35).<RegistryObject<Block>>mapToObj(n -> BLOCKS.register("rural_address_"+n, () -> new com.snowyrails.block.RuralFixtureBlock("address_"+n, woodProps(MapColor.WOOD,1.2F).noOcclusion()))).toList();

    // ==================== EXISTING INTERACTIVE TRAIN BLOCKS ====================

    public static final RegistryObject<Block> THROTTLE_LEVER = BLOCKS.register(
            "throttle_lever",
            () -> new ThrottleLeverBlock(metalProps(MapColor.METAL, 2.5F).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_IGNITION=BLOCKS.register("train_ignition",()->new com.snowyrails.block.TrainIgnitionBlock(metalProps(MapColor.METAL,2.5F).noOcclusion()));
    public static final RegistryObject<Block> BRAKE_LEVER = BLOCKS.register(
            "brake_lever",
            () -> new BrakeLeverBlock(metalProps(MapColor.METAL, 2.5F).noOcclusion())
    );
    public static final RegistryObject<Block> COFFEE_MUG = BLOCKS.register(
            "coffee_mug",
            () -> new CoffeeMugBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE).strength(0.4F)
                    .sound(SoundType.DECORATED_POT).noOcclusion())
    );
    public static final RegistryObject<Block> SPEEDOMETER = BLOCKS.register(
            "speedometer",
            () -> new TrainGaugeBlock(TrainGaugeBlock.GaugeKind.SPEED, metalProps(MapColor.GOLD, 2.0F)
                    .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?4:0).noOcclusion())
    );
    public static final RegistryObject<Block> COAL_GAUGE = BLOCKS.register(
            "coal_gauge",
            () -> new TrainGaugeBlock(TrainGaugeBlock.GaugeKind.COAL, metalProps(MapColor.GOLD, 2.0F)
                    .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?4:0).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_FIREBOX = BLOCKS.register(
            "train_firebox",
            () -> new TrainFireboxBlock(metalProps(MapColor.DEEPSLATE, 4.0F)
                    .lightLevel(s -> s.getValue(TrainFireboxBlock.LIT) ? 13 : 0))
    );
    public static final RegistryObject<Block> TRAIN_WORKBENCH = BLOCKS.register(
            "train_workbench",
            () -> new TrainWorkbenchBlock(woodProps(MapColor.WOOD, 3.0F))
    );
    public static final RegistryObject<Block> TAILOR_STATION = BLOCKS.register(
            "tailor_station",
            () -> new TailorStationBlock(woodProps(MapColor.WOOD, 2.5F))
    );
    public static final RegistryObject<Block> TRAIN_CHAIR = BLOCKS.register(
            "train_chair",
            () -> new TrainChairBlock(woodProps(MapColor.COLOR_RED, 1.8F).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_SOFA = BLOCKS.register(
            "train_sofa",
            () -> new TrainSofaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(1.6F, 4.0F)
                    .sound(SoundType.WOOL).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_TABLE = BLOCKS.register(
            "train_table",
            () -> new TrainTableBlock(woodProps(MapColor.WOOD, 2.0F).noOcclusion())
    );

    // ==================== HULL, WALLS, FLOORS & ROOF (ZERO VANILLA!) ====================

    public static final RegistryObject<Block> HULL_GREEN = deco("hull_green", ShapePreset.FULL, metalProps(MapColor.COLOR_GREEN, 3.5F));
    public static final RegistryObject<Block> HULL_GREEN_STRIPE = deco("hull_green_stripe", ShapePreset.FULL, metalProps(MapColor.COLOR_GREEN, 3.5F));
    public static final RegistryObject<Block> HULL_GREEN_SIGN = deco("hull_green_sign", ShapePreset.FULL, metalProps(MapColor.COLOR_GREEN, 3.5F).noOcclusion());
    public static final RegistryObject<Block> HULL_CRIMSON = deco("hull_crimson", ShapePreset.FULL, metalProps(MapColor.CRIMSON_NYLIUM, 3.5F));
    public static final RegistryObject<Block> HULL_CRIMSON_SIGN = deco("hull_crimson_sign", ShapePreset.FULL, metalProps(MapColor.CRIMSON_NYLIUM, 3.5F).noOcclusion());
    public static final RegistryObject<Block> HULL_PILLAR = solid("hull_pillar", metalProps(MapColor.DEEPSLATE, 3.8F));
    public static final RegistryObject<Block> HULL_WOOD_PANEL = solid("hull_wood_panel", woodProps(MapColor.PODZOL, 2.4F));
    public static final RegistryObject<Block> HULL_WOOD_BEAM = solid("hull_wood_beam", woodProps(MapColor.COLOR_BROWN, 2.8F));
    public static final RegistryObject<Block> HULL_BRASS_TRIM = solid("hull_brass_trim", metalProps(MapColor.GOLD, 3.5F));
    public static final RegistryObject<Block> HULL_CHASSIS = solid("hull_chassis", metalProps(MapColor.DEEPSLATE, 4.5F));
    public static final RegistryObject<Block> HULL_BOILER = solid("hull_boiler", metalProps(MapColor.COLOR_BLACK, 4.8F));
    public static final RegistryObject<Block> HULL_BOILER_BAND = solid("hull_boiler_band", metalProps(MapColor.GOLD, 4.8F));
    public static final RegistryObject<Block> HULL_BOILER_BULKHEAD = solid("hull_boiler_bulkhead", metalProps(MapColor.DEEPSLATE, 4.2F));
    public static final RegistryObject<Block> HULL_STAR_PLATE = deco("hull_star_plate", ShapePreset.FULL, metalProps(MapColor.CRIMSON_NYLIUM, 4.5F).noOcclusion());
    public static final RegistryObject<Block> HULL_BELLOWS = solid("hull_bellows", BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GRAY).strength(2.0F, 5.0F).sound(SoundType.WOOL));
    public static final RegistryObject<Block> HULL_FLOOR_WOOD = solid("hull_floor_wood", woodProps(MapColor.WOOD, 2.4F));
    public static final RegistryObject<Block> HULL_FLOOR_LINOLEUM = solid("hull_floor_linoleum", BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_WHITE).strength(2.2F, 5.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> HULL_FLOOR_WORKSHOP = solid("hull_floor_workshop", metalProps(MapColor.DEEPSLATE, 3.4F));
    public static final RegistryObject<Block> HULL_FLOOR_HEARTH = solid("hull_floor_hearth", metalProps(MapColor.COLOR_BLACK, 4.0F));
    public static final RegistryObject<Block> HULL_CEILING = solid("hull_ceiling", woodProps(MapColor.SAND, 2.2F));
    public static final RegistryObject<Block> HULL_CEILING_SLAB = deco("hull_ceiling_slab", ShapePreset.TOP_SLAB, woodProps(MapColor.SAND, 2.2F).noOcclusion());
    public static final RegistryObject<Block> HULL_ROOF = solid("hull_roof", metalProps(MapColor.DEEPSLATE, 3.6F));
    public static final RegistryObject<Block> HULL_ROOF_EAVE = deco("hull_roof_eave", ShapePreset.FULL, metalProps(MapColor.DEEPSLATE, 3.6F).noOcclusion());
    public static final RegistryObject<Block> HULL_ROOF_SNOW = deco("hull_roof_snow", ShapePreset.LOW_SLAB, BlockBehaviour.Properties.of()
            .mapColor(MapColor.SNOW).strength(2.5F, 6.0F).sound(SoundType.SNOW).noOcclusion());
    public static final RegistryObject<Block> HULL_RUNNER_CARPET = deco("hull_runner_carpet", ShapePreset.CARPET_THIN, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(0.5F).sound(SoundType.WOOL).noOcclusion().noCollission());
    public static final RegistryObject<Block> HULL_BEDSIDE_RUG = deco("hull_bedside_rug", ShapePreset.CARPET_THIN, BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.5F).sound(SoundType.WOOL).noOcclusion().noCollission());

    // ==================== WINDOWS & TAMBOUR DOOR ====================

    public static final RegistryObject<Block> TRAIN_WINDOW = deco("train_window", ShapePreset.WINDOW, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.6F, 4.0F).sound(SoundType.GLASS).noOcclusion());
    public static final RegistryObject<Block> TRAIN_WINDOW_CURTAIN = deco("train_window_curtain", ShapePreset.WINDOW, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED).strength(1.6F, 4.0F).sound(SoundType.GLASS).noOcclusion());
    public static final RegistryObject<Block> TRAIN_DOOR = BLOCKS.register(
            "train_door",
            () -> new TrainDoorBlock(metalProps(MapColor.COLOR_GREEN, 3.2F).noOcclusion())
    );

    // ==================== EXTERIOR LOCOMOTIVE & UNDERCARRIAGE ====================

    public static final RegistryObject<Block> TRAIN_WHEEL = deco("train_wheel", ShapePreset.WHEEL, metalProps(MapColor.COLOR_RED, 5.0F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_COUPLER = deco("train_coupler", ShapePreset.COUPLER, metalProps(MapColor.COLOR_BLACK, 4.5F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_SNOWPLOW = deco("train_snowplow", ShapePreset.SNOWPLOW, metalProps(MapColor.COLOR_RED, 5.0F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_HEADLIGHT = BLOCKS.register("train_headlight",()->new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.FULL, metalProps(MapColor.GOLD,3.5F).lightLevel(s->s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?15:0).noOcclusion()));
    public static final RegistryObject<Block> TRAIN_TAILLIGHT = BLOCKS.register("train_taillight",()->new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.TAILLIGHT, metalProps(MapColor.COLOR_RED,2.0F).lightLevel(s->s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?10:0).noOcclusion()));
    public static final RegistryObject<Block> TRAIN_SMOKESTACK = deco("train_smokestack", ShapePreset.SMOKESTACK, metalProps(MapColor.COLOR_BLACK, 4.0F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_WHISTLE = deco("train_whistle", ShapePreset.WHISTLE, metalProps(MapColor.GOLD, 2.5F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_VENT = deco("train_vent", ShapePreset.VENT, metalProps(MapColor.DEEPSLATE, 2.5F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_RAILING = deco("train_railing", ShapePreset.RAILING, metalProps(MapColor.DEEPSLATE, 3.0F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_RAILING_CORNER = deco("train_railing_corner", ShapePreset.RAILING_CORNER, metalProps(MapColor.DEEPSLATE, 3.0F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_ICICLES = deco("train_icicles", ShapePreset.ICICLES, BlockBehaviour.Properties.of()
            .mapColor(MapColor.ICE).strength(0.3F).sound(SoundType.GLASS).noOcclusion().noCollission());

    // ==================== FLICKERING SOVIET LIGHTING ====================

    public static final RegistryObject<Block> TRAIN_LAMP = BLOCKS.register(
            "train_lamp",
            () -> new FlickeringLampBlock(true, metalProps(MapColor.GOLD, 1.2F)
                    .noOcclusion()
                    .lightLevel(s -> (!s.getValue(FlickeringLampBlock.POWERED)||!s.getValue(FlickeringLampBlock.ENABLED)) ? 0
                            : (s.getValue(FlickeringLampBlock.LIT) ? 15 : 2)))
    );
    public static final RegistryObject<Block> TRAIN_DESK_LAMP = BLOCKS.register(
            "train_desk_lamp",
            () -> new FlickeringLampBlock(false, metalProps(MapColor.COLOR_GREEN, 1.0F)
                    .noOcclusion()
                    .lightLevel(s -> (s.getValue(FlickeringLampBlock.POWERED) && s.getValue(FlickeringLampBlock.ENABLED) && s.getValue(FlickeringLampBlock.LIT)) ? 12 : 0))
    );

    // ==================== BEDS & WORKING 27-SLOT STORAGE ====================

    public static final RegistryObject<Block> TRAIN_BED_RED = BLOCKS.register(
            "train_bed_red",
            () -> new TrainBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(1.2F, 3.0F).sound(SoundType.WOOL).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_BED_BLUE = BLOCKS.register(
            "train_bed_blue",
            () -> new TrainBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2F, 3.0F).sound(SoundType.WOOL).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_CRATE = BLOCKS.register(
            "train_crate",
            () -> new TrainStorageBlock(false, woodProps(MapColor.WOOD, 2.5F))
    );
    public static final RegistryObject<Block> TRAIN_LOCKER = BLOCKS.register(
            "train_locker",
            () -> new TrainStorageBlock(true, metalProps(MapColor.COLOR_CYAN, 3.0F))
    );
    public static final RegistryObject<Block> TRAIN_COAL_BIN = BLOCKS.register(
            "train_coal_bin",
            () -> new TrainStorageBlock(false, woodProps(MapColor.COLOR_BLACK, 3.0F))
    );
    public static final RegistryObject<Block> TRAIN_KITCHEN_CABINET = BLOCKS.register(
            "train_kitchen_cabinet",
            () -> new TrainStorageBlock(false, woodProps(MapColor.TERRACOTTA_WHITE, 2.2F))
    );

    // ==================== ICONIC 3x2 SOVIET WALL CARPET ====================

    public static final RegistryObject<Block> TRAIN_WALL_CARPET = BLOCKS.register(
            "train_wall_carpet",
            () -> new SovietCarpetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(2.8F, 7.0F).sound(SoundType.WOOL).noOcclusion())
    );

    // ==================== RUSSIAN SIGNS, PLAQUES & POSTERS ====================

    public static final RegistryObject<Block> SIGN_CAB_RULES = deco("sign_cab_rules", ShapePreset.WALL_PLAQUE, metalProps(MapColor.TERRACOTTA_WHITE, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_KITCHEN = deco("sign_kitchen", ShapePreset.WALL_PLAQUE, metalProps(MapColor.COLOR_RED, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_BEDROOM = deco("sign_bedroom", ShapePreset.WALL_PLAQUE, metalProps(MapColor.COLOR_BLUE, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_POSTER_WARMTH = deco("sign_poster_warmth", ShapePreset.WALL_POSTER, woodProps(MapColor.TERRACOTTA_ORANGE, 0.6F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_WORKSHOP = deco("sign_workshop", ShapePreset.WALL_PLAQUE, metalProps(MapColor.COLOR_YELLOW, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_ROUTE_MAP = deco("sign_route_map", ShapePreset.WALL_POSTER, woodProps(MapColor.SAND, 0.8F).noOcclusion().noCollission());
    public static final RegistryObject<Block> SIGN_EXIT = BLOCKS.register("sign_exit",()->new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.EXIT_SIGN, metalProps(MapColor.COLOR_GREEN,1).lightLevel(s->s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?7:0).noOcclusion().noCollission()));
    public static final RegistryObject<Block> SIGN_STOP_KRAN = BLOCKS.register(
            "sign_stop_kran",
            () -> new TrainDecoBlock(ShapePreset.STOP_KRAN, InteractionKind.STOP_KRAN, ParticleKind.NONE,
                    metalProps(MapColor.COLOR_RED, 1.4F).noOcclusion().noCollission())
    );

    // ==================== RUSSIAN-WINTER COZY INTERIOR PROPS ====================

    public static final RegistryObject<Block> TRAIN_SAMOVAR = BLOCKS.register(
            "train_samovar",
            () -> new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.SAMOVAR, InteractionKind.SAMOVAR, ParticleKind.STEAM,
                    metalProps(MapColor.GOLD, 1.5F).noOcclusion())
    );
    public static final RegistryObject<Block> PODSTAKANNIK = BLOCKS.register(
            "podstakannik",
            () -> new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.CUP, InteractionKind.PODSTAKANNIK, ParticleKind.STEAM,
                    metalProps(MapColor.METAL, 0.5F).noOcclusion().noCollission())
    );
    public static final RegistryObject<Block> TRAIN_STOVE = BLOCKS.register(
            "train_stove",
            () -> new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.FULL, InteractionKind.NONE, ParticleKind.STOVE_EMBER,
                    metalProps(MapColor.COLOR_BLACK, 3.8F).lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?11:0).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_SINK = deco("train_sink", ShapePreset.FULL, metalProps(MapColor.TERRACOTTA_WHITE, 2.5F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_COUNTER = deco("train_counter", ShapePreset.FULL, woodProps(MapColor.TERRACOTTA_WHITE, 2.4F));
    public static final RegistryObject<Block> TRAIN_BREAD_PLATE = deco("train_bread_plate", ShapePreset.BREAD_PLATE, woodProps(MapColor.WOOD, 0.4F).noOcclusion().noCollission());
    public static final RegistryObject<Block> BROKEN_RADIATOR = deco("broken_radiator", ShapePreset.RADIATOR, metalProps(MapColor.METAL, 2.8F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_RADIATOR = BLOCKS.register("train_radiator",()->new com.snowyrails.block.WarmRadiatorBlock(metalProps(MapColor.METAL, 2.8F).lightLevel(s->3).noOcclusion()));
    public static final RegistryObject<Block> TRAIN_CLOCK = deco("train_clock", ShapePreset.CLOCK, woodProps(MapColor.GOLD, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> TRAIN_RADIO = BLOCKS.register(
            "train_radio",
            () -> new TrainRadioBlock(
                    woodProps(MapColor.COLOR_BROWN, 1.4F)
                            .lightLevel(s -> s.getValue(TrainRadioBlock.LIT) ? 7 : 0)
                            .noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_TV = BLOCKS.register(
            "train_tv",
            () -> new TrainTvBlock(
                    woodProps(MapColor.COLOR_BROWN, 1.6F)
                            .lightLevel(s -> s.getValue(TrainTvBlock.LIT) ? 9 : 0)
                            .noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_BOOKSHELF = deco("train_bookshelf", ShapePreset.FULL, woodProps(MapColor.WOOD, 2.0F));
    public static final RegistryObject<Block> TRAIN_LUGGAGE_RACK = deco("train_luggage_rack", ShapePreset.LUGGAGE_RACK, woodProps(MapColor.COLOR_BROWN, 1.8F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_POTTED_PLANT = deco("train_potted_plant", ShapePreset.PLANT, BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).strength(0.5F).sound(SoundType.DECORATED_POT).noOcclusion().noCollission());
    public static final RegistryObject<Block> TRAIN_COAT_RACK = deco("train_coat_rack", ShapePreset.COAT_RACK, woodProps(MapColor.COLOR_BROWN, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> TRAIN_PARTITION = deco("train_partition", ShapePreset.PARTITION_POST, woodProps(MapColor.WOOD, 2.2F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_PARTITION_TOP = deco("train_partition_top", ShapePreset.PARTITION_TOP, woodProps(MapColor.WOOD, 2.2F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_FORGE = BLOCKS.register(
            "train_forge",
            () -> new com.snowyrails.block.PoweredTrainDecoBlock(ShapePreset.FULL, InteractionKind.NONE, ParticleKind.FORGE_EMBER,
                    metalProps(MapColor.DEEPSLATE, 4.2F).lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)?12:0).noOcclusion())
    );
    public static final RegistryObject<Block> TRAIN_VICE = deco("train_vice", ShapePreset.VICE, metalProps(MapColor.DEEPSLATE, 3.8F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_TOOLBOX = deco("train_toolbox", ShapePreset.TOOLBOX, metalProps(MapColor.COLOR_RED, 1.8F).noOcclusion());
    public static final RegistryObject<Block> TRAIN_TOOL_RACK = deco("train_tool_rack", ShapePreset.TOOL_RACK, woodProps(MapColor.WOOD, 1.2F).noOcclusion().noCollission());
    public static final RegistryObject<Block> TRAIN_COAL_PILE = deco("train_coal_pile", ShapePreset.COAL_PILE, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(2.5F, 5.0F).sound(SoundType.STONE).noOcclusion());

    public static final RegistryObject<Block> TRAIN_LADDER = BLOCKS.register(
            "train_ladder",
            () -> new TrainLadderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.8F, 4.0F)
                    .sound(SoundType.LADDER)
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.NORMAL))
    );

    // Weathered Station 1 materials. These are deliberately unlit; the lift is a
    // solid facade with no shaft, motor, redstone input or accidentally working door.
    // Village-specific variants keep the existing train carpet and its exterior untouched.
    public static final RegistryObject<Block> VILLAGE_LOG_WALL = BLOCKS.register("second_station_log_wall",
            () -> new RotatedPillarBlock(woodProps(MapColor.PODZOL, 2.2F)));
    public static final RegistryObject<Block> VILLAGE_WALL_CARPET = BLOCKS.register("second_station_wall_carpet",
            () -> new VillageWallCarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(0.8F).sound(SoundType.WOOL).noOcclusion().noCollission()));
    public static final RegistryObject<Block> VILLAGE_BILLIARD_TABLE = BLOCKS.register("second_station_billiard_table",
            () -> new VillageBilliardTableBlock(woodProps(MapColor.COLOR_GREEN, 2.0F).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> DISTRICT_PANEL = solid("district_panel",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.3F, 6.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PANEL_CRACKED = solid("district_panel_cracked",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 5.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PANEL_PLAIN = solid("district_panel_plain",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.3F, 6.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PANEL_STAINED = solid("district_panel_stained",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.3F, 6.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PANEL_SPALLED = solid("district_panel_spalled",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 5.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PANEL_RIBBED = solid("district_panel_ribbed",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.3F, 6.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PLASTER = solid("district_plaster",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(1.7F, 4.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PLASTER_PLAIN = solid("district_plaster_plain",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(1.7F, 4.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PLASTER_PEELING = solid("district_plaster_peeling",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(1.7F, 4.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_ASPHALT = solid("district_asphalt",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0F, 5.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_PARKING_LINE = solid("district_parking_line",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0F, 5.0F).sound(SoundType.STONE));
    public static final RegistryObject<Block> DISTRICT_BENCH = BLOCKS.register("district_bench",
            () -> new TrainChairBlock(woodProps(MapColor.PODZOL, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_SOFA = BLOCKS.register("district_sofa",
            () -> new TrainSofaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(1.5F, 3.0F).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_SOFA_GREEN = BLOCKS.register("district_sofa_green",
            () -> new TrainSofaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN)
                    .strength(1.5F, 3.0F).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_ARMCHAIR = BLOCKS.register("district_armchair",
            () -> new TrainChairBlock(woodProps(MapColor.TERRACOTTA_BROWN, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_TABLE = BLOCKS.register("district_table",
            () -> new DistrictTableBlock(woodProps(MapColor.PODZOL, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_BED = BLOCKS.register("district_bed",
            () -> new TrainBedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_BLUE)
                    .strength(1.2F, 3.0F).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_BED_RED = BLOCKS.register("district_bed_red",
            () -> new TrainBedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(1.2F, 3.0F).sound(SoundType.WOOL).noOcclusion()));
    // The old decorative fridge IDs and their facing property are retained. Old
    // blocks have no block entity; Minecraft creates an empty one on first use.
    // Both doors are independent compartments, including when generated anew.
    public static final RegistryObject<Block> DISTRICT_FRIDGE_LOWER = BLOCKS.register("district_fridge_lower",
            () -> new TrainStorageBlock(true, metalProps(MapColor.TERRACOTTA_WHITE, 2.2F)));
    public static final RegistryObject<Block> DISTRICT_FRIDGE_UPPER = BLOCKS.register("district_fridge_upper",
            () -> new TrainStorageBlock(true, metalProps(MapColor.TERRACOTTA_WHITE, 2.2F)));
    public static final RegistryObject<Block> DISTRICT_KITCHEN_DRAWER = BLOCKS.register("district_kitchen_drawer",
            () -> new TrainStorageBlock(false, woodProps(MapColor.TERRACOTTA_WHITE, 2.0F)));
    public static final RegistryObject<Block> DISTRICT_KITCHEN_CABINET = BLOCKS.register("district_kitchen_cabinet",
            () -> new TrainStorageBlock(false, woodProps(MapColor.TERRACOTTA_CYAN, 2.0F)));
    public static final RegistryObject<Block> DISTRICT_SINK = deco("district_sink", ShapePreset.FULL,
            metalProps(MapColor.TERRACOTTA_WHITE, 2.2F).noOcclusion());
    public static final RegistryObject<Block> DISTRICT_DRESSER = BLOCKS.register("district_dresser",
            () -> new TrainStorageBlock(false, woodProps(MapColor.PODZOL, 2.2F)));
    public static final RegistryObject<Block> DISTRICT_CABINET = BLOCKS.register("district_cabinet",
            () -> new TrainStorageBlock(false, woodProps(MapColor.PODZOL, 2.2F)));
    public static final RegistryObject<Block> DISTRICT_BEACON_POST = BLOCKS.register("district_beacon_post",
            () -> new DistrictBeaconPostBlock(metalProps(MapColor.METAL, 2.0F).noOcclusion()));
    public static final RegistryObject<Block> DISTRICT_ELEVATOR = BLOCKS.register("district_elevator",
            () -> new StationElevatorDoorBlock(metalProps(MapColor.METAL, 4.0F)));
    public static final RegistryObject<Block> DISTRICT_FLOOR_SIGN = BLOCKS.register("district_floor_sign",
            () -> new StationFloorPlaqueBlock(metalProps(MapColor.TERRACOTTA_BLUE, 1.0F).noOcclusion().noCollission()));
    public static final RegistryObject<Block> DISTRICT_STATION_SIGN = deco("district_station_sign", ShapePreset.WALL_PLAQUE,
            metalProps(MapColor.TERRACOTTA_BLUE, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> DISTRICT_ENTRY_SIGN = deco("district_entry_sign", ShapePreset.WALL_PLAQUE,
            metalProps(MapColor.TERRACOTTA_BLUE, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> DISTRICT_ELEVATOR_PANEL = deco("district_elevator_panel", ShapePreset.WALL_PLAQUE,
            metalProps(MapColor.METAL, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> DISTRICT_EXIT_SIGN = deco("district_exit_sign", ShapePreset.WALL_PLAQUE,
            metalProps(MapColor.TERRACOTTA_BLUE, 1.0F).noOcclusion().noCollission());

    // Station 3's purpose-made road signs and vehicle details. All lamps are
    // decorative and unlit: the abandoned city has no powered traffic system.
    public static final RegistryObject<Block> CITY_ROAD_LINE = cityRoad("third_station_road_line");
    public static final RegistryObject<Block> CITY_ROAD_ZEBRA = cityRoad("third_station_road_zebra");
    public static final RegistryObject<Block> CITY_CAR_WHEEL = BLOCKS.register("third_station_car_wheel",
            () -> new CityCarWheelBlock(metalProps(MapColor.COLOR_BLACK, 2.0F).noOcclusion()));
    public static final RegistryObject<Block> CITY_CAR_WINDOW = BLOCKS.register("third_station_car_window",
            () -> new CityCarWindowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.5F).sound(SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Block> CITY_CAR_GRILLE = cityPlaque("third_station_car_grille");
    public static final RegistryObject<Block> CITY_CAR_HEADLIGHT = cityPlaque("third_station_car_headlight");
    public static final RegistryObject<Block> CITY_CAR_TAILLIGHT = cityPlaque("third_station_car_taillight");
    public static final RegistryObject<Block> CITY_CAR_REAR = cityPlaque("third_station_car_rear");
    public static final RegistryObject<Block> CITY_CAR_DOOR_DETAIL = cityPlaque("third_station_car_door_detail");
    public static final RegistryObject<Block> CITY_AMBULANCE_CROSS = cityPlaque("third_station_ambulance_cross");
    public static final RegistryObject<Block> CITY_PEDESTRIAN_SIGN = cityRoadFixture("third_station_pedestrian_sign", false);
    public static final RegistryObject<Block> CITY_STOP_SIGN = cityRoadFixture("third_station_stop_sign", false);
    public static final RegistryObject<Block> CITY_MAIN_ROAD_SIGN = cityRoadFixture("third_station_main_road_sign", false);
    public static final RegistryObject<Block> CITY_TRAFFIC_LIGHT = cityRoadFixture("third_station_traffic_light", true);
    public static final RegistryObject<Block> CITY_ROAD_POST = BLOCKS.register("third_station_road_post",
            () -> new CityRoadPostBlock(metalProps(MapColor.METAL, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> CITY_STREET_LAMP = BLOCKS.register("third_station_street_lamp",
            () -> new CityStreetLampBlock(metalProps(MapColor.METAL, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> CITY_SIX_SIGN = BLOCKS.register("third_station_six_sign",
            () -> new CityShopSignBlock(metalProps(MapColor.COLOR_GREEN, 1.0F).noOcclusion().noCollission()));
    public static final RegistryObject<Block> CITY_YELLOW_BROWN_SIGN = BLOCKS.register("third_station_yellow_brown_sign",
            () -> new CityShopSignBlock(metalProps(MapColor.COLOR_YELLOW, 1.0F).noOcclusion().noCollission()));

    // Illustrated two-piece storefronts, posters and shop furnishings.
    public static final RegistryObject<Block> CITY_PHARMACY_SIGN = cityWideSign("third_station_pharmacy_sign");
    public static final RegistryObject<Block> CITY_GROCER_SIGN = cityWideSign("third_station_grocer_sign");
    public static final RegistryObject<Block> CITY_BREAD_SIGN = cityWideSign("third_station_bread_sign");
    public static final RegistryObject<Block> CITY_HARDWARE_SIGN = cityWideSign("third_station_hardware_sign");
    public static final RegistryObject<Block> CITY_NEWS_SIGN = cityWideSign("third_station_news_sign");
    public static final RegistryObject<Block> CITY_VEGETABLES_SIGN = cityWideSign("third_station_vegetables_sign");
    public static final RegistryObject<Block> CITY_BOOKS_SIGN = cityWideSign("third_station_books_sign");
    public static final RegistryObject<Block> CITY_CAFE_SIGN = cityWideSign("third_station_cafe_sign");
    public static final RegistryObject<Block> CITY_POST_SIGN = cityWideSign("third_station_post_sign");
    public static final RegistryObject<Block> CITY_FLOWERS_SIGN = cityWideSign("third_station_flowers_sign");
    public static final RegistryObject<Block> CITY_CLOTHES_SIGN = cityWideSign("third_station_clothes_sign");
    public static final RegistryObject<Block> CITY_TOYS_SIGN = cityWideSign("third_station_toys_sign");
    public static final RegistryObject<Block> CITY_RADIO_SIGN = cityWideSign("third_station_radio_sign");
    public static final RegistryObject<Block> CITY_BUTCHER_SIGN = cityWideSign("third_station_butcher_sign");
    public static final RegistryObject<Block> CITY_FISH_SIGN = cityWideSign("third_station_fish_sign");
    public static final RegistryObject<Block> CITY_WATCHES_SIGN = cityWideSign("third_station_watches_sign");
    public static final RegistryObject<Block> CITY_SCHOOL_SIGN = cityWideSign("third_station_school_sign");
    public static final RegistryObject<Block> CITY_HOSPITAL_SIGN = cityWideSign("third_station_hospital_sign");
    public static final RegistryObject<Block> CITY_ENTRY_SIGN = cityWideSign("third_station_entry_sign");
    public static final RegistryObject<Block> CITY_DELIVERY_SIGN = cityWideSign("third_station_delivery_sign");
    public static final RegistryObject<Block> CITY_GARAGE_SIGN = cityWideSign("third_station_garage_sign");
    public static final RegistryObject<Block> CITY_STATION_SIGN = cityWideSign("third_station_station_sign");
    public static final RegistryObject<Block> TOWER_POSTER_GAGARIN = cityPoster("tower_poster_gagarin");
    public static final RegistryObject<Block> TOWER_POSTER_SPUTNIK = cityPoster("tower_poster_sputnik");
    public static final RegistryObject<Block> TOWER_POSTER_MOON = cityPoster("tower_poster_moon");
    public static final RegistryObject<Block> TOWER_POSTER_COSMOS = cityPoster("tower_poster_cosmos");
    public static final RegistryObject<Block> CITY_POSTER_CINEMA = cityPoster("third_station_poster_cinema");
    public static final RegistryObject<Block> CITY_POSTER_CONCERT = cityPoster("third_station_poster_concert");
    public static final RegistryObject<Block> CITY_POSTER_MEDICAL = cityPoster("third_station_poster_medical");
    public static final RegistryObject<Block> CITY_POSTER_FOOD = cityPoster("third_station_poster_food");
    public static final RegistryObject<Block> CITY_POSTER_BREAD = cityPoster("third_station_poster_bread");
    public static final RegistryObject<Block> CITY_POSTER_VEGETABLES = cityPoster("third_station_poster_vegetables");
    public static final RegistryObject<Block> CITY_POSTER_CAFE = cityPoster("third_station_poster_cafe");
    public static final RegistryObject<Block> CITY_POSTER_MEAT = cityPoster("third_station_poster_meat");
    public static final RegistryObject<Block> CITY_POSTER_FISH = cityPoster("third_station_poster_fish");
    public static final RegistryObject<Block> CITY_POSTER_POST = cityPoster("third_station_poster_post");
    public static final RegistryObject<Block> CITY_POSTER_RAIL = cityPoster("third_station_poster_rail");
    public static final RegistryObject<Block> CITY_POSTER_SCHOOL = cityPoster("third_station_poster_school");
    public static final RegistryObject<Block> CITY_POSTER_TOOLS = cityPoster("third_station_poster_tools");
    public static final RegistryObject<Block> CITY_FOOD_SHELF = cityShelf("third_station_food_shelf");
    public static final RegistryObject<Block> CITY_MEDICINE_SHELF = cityShelf("third_station_medicine_shelf");
    public static final RegistryObject<Block> CITY_BOTTLE_SHELF = cityShelf("third_station_bottle_shelf");
    public static final RegistryObject<Block> CITY_CASH_REGISTER = deco("third_station_cash_register", ShapePreset.CASH_REGISTER,
            metalProps(MapColor.METAL, 1.5F).noOcclusion());

    public static final RegistryObject<Block> CITY_POSTER_FLOWERS = cityPoster("third_station_poster_flowers");
    public static final RegistryObject<Block> CITY_POSTER_CLOTHES = cityPoster("third_station_poster_clothes");
    public static final RegistryObject<Block> CITY_POSTER_TOYS = cityPoster("third_station_poster_toys");
    public static final RegistryObject<Block> CITY_POSTER_BOTTLES = cityPoster("third_station_poster_bottles");
    public static final RegistryObject<Block> CITY_POSTER_PARCELS = cityPoster("third_station_poster_parcels");
    public static final RegistryObject<Block> CITY_POSTER_WATCHES = cityPoster("third_station_poster_watches");

    // Purpose-built furniture: each fixture has an original 3D model and artwork.
    public static final RegistryObject<Block> CITY_DISPLAY_BREAD = cityShelf("third_station_display_bread");
    public static final RegistryObject<Block> CITY_DISPLAY_PRODUCE = cityShelf("third_station_display_produce");
    public static final RegistryObject<Block> CITY_DISPLAY_TOOLS = cityShelf("third_station_display_tools");
    public static final RegistryObject<Block> CITY_DISPLAY_MAGAZINES = cityShelf("third_station_display_magazines");
    public static final RegistryObject<Block> CITY_DISPLAY_BOOKS = cityShelf("third_station_display_books");
    public static final RegistryObject<Block> CITY_DISPLAY_FLOWERS = cityShelf("third_station_display_flowers");
    public static final RegistryObject<Block> CITY_DISPLAY_CLOTHES = cityShelf("third_station_display_clothes");
    public static final RegistryObject<Block> CITY_DISPLAY_TOYS = cityShelf("third_station_display_toys");
    public static final RegistryObject<Block> CITY_DISPLAY_ELECTRONICS = cityShelf("third_station_display_electronics");
    public static final RegistryObject<Block> CITY_DISPLAY_MEAT = cityShelf("third_station_display_meat");
    public static final RegistryObject<Block> CITY_DISPLAY_FISH = cityShelf("third_station_display_fish");
    public static final RegistryObject<Block> CITY_DISPLAY_WATCHES = cityShelf("third_station_display_watches");
    public static final RegistryObject<Block> CITY_DISPLAY_POST = cityShelf("third_station_display_post");
    public static final RegistryObject<Block> CITY_DISPLAY_CAFE = cityShelf("third_station_display_cafe");
    public static final RegistryObject<Block> CITY_DISPLAY_MEDICAL = cityShelf("third_station_display_medical");
    public static final RegistryObject<Block> CITY_DISPLAY_PARCELS = cityShelf("third_station_display_parcels");
    public static final RegistryObject<Block> CITY_DISPLAY_KITCHEN = cityShelf("third_station_display_kitchen");
    public static final RegistryObject<Block> CITY_SHOP_COUNTER = cityShelf("third_station_shop_counter");
    public static final RegistryObject<Block> CITY_PHARMACY_COUNTER = cityShelf("third_station_pharmacy_counter");
    public static final RegistryObject<Block> CITY_PICKUP_COUNTER = cityShelf("third_station_pickup_counter");
    public static final RegistryObject<Block> CITY_PICKUP_TERMINAL = deco("third_station_pickup_terminal", ShapePreset.PICKUP_TERMINAL, woodProps(MapColor.WOOD, 1.0F).noOcclusion());
    public static final RegistryObject<Block> CITY_PICKUP_PARCEL = deco("third_station_pickup_parcel", ShapePreset.PARCEL, woodProps(MapColor.WOOD, 1.0F).noOcclusion());
    public static final RegistryObject<Block> CITY_FIRST_AID_KIT = deco("third_station_first_aid_kit", ShapePreset.FIRST_AID_KIT, woodProps(MapColor.COLOR_RED, 1.0F).noOcclusion());
    public static final RegistryObject<Block> CITY_FLUORESCENT_FIXTURE = deco("third_station_fluorescent_fixture", ShapePreset.CEILING_FIXTURE, metalProps(MapColor.METAL, 1.0F).noOcclusion().noCollission());
    public static final RegistryObject<Block> CITY_FITTING_CURTAIN = BLOCKS.register("third_station_fitting_curtain",
            () -> new CityFittingCurtainBlock(woodProps(MapColor.COLOR_PURPLE, 0.7F).noOcclusion()));
    public static final RegistryObject<Block> CITY_FITTING_MIRROR = cityPoster("third_station_fitting_mirror");
    public static final RegistryObject<Block> CITY_SCHOOL_BLACKBOARD = cityPoster("third_station_school_blackboard");
    public static final RegistryObject<Block> CITY_SCHOOL_DESK = deco("third_station_school_desk", ShapePreset.SCHOOL_DESK, woodProps(MapColor.WOOD, 1.8F).noOcclusion());
    public static final RegistryObject<Block> CITY_SCHOOL_CHAIR = BLOCKS.register("third_station_school_chair", () -> new TrainChairBlock(woodProps(MapColor.WOOD, 1.8F).noOcclusion()));
    public static final RegistryObject<Block> CITY_RUG_RED = deco("third_station_rug_red", ShapePreset.CARPET_THIN, woodProps(MapColor.WOOD, 0.7F).noOcclusion().noCollission());
    public static final RegistryObject<Block> CITY_RUG_GREEN = deco("third_station_rug_green", ShapePreset.CARPET_THIN, woodProps(MapColor.WOOD, 0.7F).noOcclusion().noCollission());
    public static final RegistryObject<Block> CITY_RUG_BLUE = deco("third_station_rug_blue", ShapePreset.CARPET_THIN, woodProps(MapColor.WOOD, 0.7F).noOcclusion().noCollission());
    public static final RegistryObject<Block> CITY_WILD_BERRIES_SIGN = cityWideSign("third_station_wild_berries_sign");

    public static final RegistryObject<Block> CITY_PICKUP_WALL = cityShelf("third_station_pickup_wall");
    public static final RegistryObject<Block> CITY_PICKUP_TILE = cityShelf("third_station_pickup_tile");
    public static final RegistryObject<Block> CITY_PHARMACY_TILE = cityShelf("third_station_pharmacy_tile");

    private static RegistryObject<Block> cityWideSign(String id) {
        return BLOCKS.register(id, () -> new CityShopSignBlock(metalProps(MapColor.METAL, 1.0F).noOcclusion().noCollission()));
    }

    private static RegistryObject<Block> cityPoster(String id) {
        return deco(id, ShapePreset.WALL_POSTER, woodProps(MapColor.SAND, 0.6F).noOcclusion().noCollission());
    }

    private static RegistryObject<Block> cityShelf(String id) {
        return deco(id, ShapePreset.FULL, woodProps(MapColor.WOOD, 2.0F).noOcclusion());
    }

    private static RegistryObject<Block> cityRoad(String id) {
        return deco(id, ShapePreset.FULL, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .strength(2.0F, 5.0F).sound(SoundType.STONE));
    }

    private static RegistryObject<Block> cityPlaque(String id) {
        return deco(id, ShapePreset.WALL_PLAQUE, metalProps(MapColor.METAL, 1.0F).noOcclusion().noCollission());
    }

    private static RegistryObject<Block> cityRoadFixture(String id, boolean signal) {
        return BLOCKS.register(id, () -> new CityRoadFixtureBlock(signal,
                metalProps(MapColor.METAL, 1.0F).noOcclusion()));
    }

    // A small visible red lens, not a heat source. Minecraft's propagated block light
    // is monochrome; the lens itself supplies the red visual cue.
    public static final RegistryObject<Block> ROOF_RED_BEACON = BLOCKS.register(
            "roof_red_beacon",
            () -> new RoofBeaconBlock(metalProps(MapColor.COLOR_RED, 1.5F)
                    .lightLevel(state -> 8).noOcclusion())
    );

    /** Dead but still sparking electric fixture: the recipe hint in the yeti lair. */
    public static final RegistryObject<Block> ELECTRIC_SPARK = BLOCKS.register(
            "electric_spark",
            () -> new ElectricSparkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(1.8F, 6.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(ElectricSparkBlock.CHARGED) ? 7 : 1)
                    .noOcclusion())
    );

    /** Packed avalanche wall that blocks the line between stations 3 and 4. */
    public static final RegistryObject<Block> YETI_SNOW_DRIFT = BLOCKS.register(
            "yeti_snow_drift",
            () -> new YetiSnowDriftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.6F, 3.0F)
                    .sound(SoundType.SNOW)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false))
    );

    public static final RegistryObject<Block> STATION_CAMPFIRE = BLOCKS.register(
            "station_campfire",
            () -> new TimedCampfireBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(TimedCampfireBlock::lightLevelFor)
                    .noOcclusion())
    );

    // Static emissive apartment windows for the distant station-four skyline.
    public static final RegistryObject<Block> DEPOT_WINDOW_WARM = solid("depot_window_warm",
            BlockBehaviour.Properties.of().strength(1.5F).lightLevel(state -> 13));
    public static final RegistryObject<Block> DEPOT_WINDOW_VIOLET = solid("depot_window_violet",
            BlockBehaviour.Properties.of().strength(1.5F).lightLevel(state -> 11));
    public static final RegistryObject<Block> DEPOT_WINDOW_DARK = solid("depot_window_dark",
            BlockBehaviour.Properties.of().strength(1.5F));

    public static final RegistryObject<Block> DEPOT_COLUMN = BLOCKS.register("depot_column",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 0)));
    public static final RegistryObject<Block> DEPOT_TRUSS = BLOCKS.register("depot_truss",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 0)));
    public static final RegistryObject<Block> DEPOT_CLOCK = BLOCKS.register("depot_clock",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 0)));
    public static final RegistryObject<Block> DEPOT_TIMETABLE = BLOCKS.register("depot_timetable",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 5)));
    public static final RegistryObject<Block> DEPOT_SIGN = BLOCKS.register("depot_sign",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 5)));
    public static final RegistryObject<Block> DEPOT_KIOSK_FOOD = BLOCKS.register("depot_kiosk_food",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 4)));
    public static final RegistryObject<Block> DEPOT_KIOSK_NEWS = BLOCKS.register("depot_kiosk_news",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 4)));
    public static final RegistryObject<Block> DEPOT_GARLAND = BLOCKS.register("depot_garland",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 12)));
    public static final RegistryObject<Block> DEPOT_ORNAMENT_RED = BLOCKS.register("depot_ornament_red",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 5)));
    public static final RegistryObject<Block> DEPOT_ORNAMENT_GOLD = BLOCKS.register("depot_ornament_gold",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 7)));
    public static final RegistryObject<Block> DEPOT_TREE_STAR = BLOCKS.register("depot_tree_star",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().noCollission().lightLevel(state -> 14)));
    public static final RegistryObject<Block> DEPOT_WALL = BLOCKS.register("depot_wall",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 0)));
    public static final RegistryObject<Block> DEPOT_FLOOR = BLOCKS.register("depot_floor",
            () -> new com.snowyrails.block.DepotFixtureBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F).noOcclusion().lightLevel(state -> 0)));
    public static final RegistryObject<Block> DEPOT_BENCH = BLOCKS.register("depot_bench",
            () -> new com.snowyrails.block.TrainChairBlock(BlockBehaviour.Properties.of().strength(2.5F).noOcclusion()));

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties metalProps(MapColor color, float strength) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(strength, strength * 2.4F)
                .sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties woodProps(MapColor color, float strength) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(strength, strength * 2.0F)
                .sound(SoundType.WOOD);
    }

    private static RegistryObject<Block> solid(String id, BlockBehaviour.Properties props) {
        return BLOCKS.register(id, () -> new Block(props));
    }

    private static RegistryObject<Block> deco(String id, ShapePreset preset, BlockBehaviour.Properties props) {
        return BLOCKS.register(id, () -> new TrainDecoBlock(preset, props));
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
