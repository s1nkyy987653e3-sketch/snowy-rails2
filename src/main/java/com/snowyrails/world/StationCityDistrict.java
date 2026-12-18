package com.snowyrails.world;

import com.snowyrails.block.CityShopSignBlock;
import com.snowyrails.block.CityFittingCurtainBlock;
import com.snowyrails.block.CityCarWheelBlock;
import com.snowyrails.block.CityCarWindowBlock;
import com.snowyrails.block.CityRoadFixtureBlock;
import com.snowyrails.block.CityRoadPostBlock;
import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.world.CityLayout.Building;
import com.snowyrails.world.CityLayout.Kind;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.StationBuilder.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * The station-three city, entirely east of the railway and the western power
 * line. Buildings are cold ruins, not free warm shelters. RouteManager's saved
 * station flag deliberately decides whether this builder is ever invoked.
 */
final class StationCityDistrict {
    private static final int FAST = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private StationCityDistrict() { }

    static void build(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x3300C177L);
        clearNaturalSurface(c);
        c.supportDown(CityLayout.MIN_X, CityLayout.MIN_Z, CityLayout.CITY_MAX_X, CityLayout.MAX_Z,
                -1, 24, Blocks.STONE.defaultBlockState());
        c.supportDown(CityLayout.SCHOOL_APRON_MIN_X, CityLayout.SCHOOL_APRON_MIN_Z,
                CityLayout.SCHOOL_APRON_MAX_X, CityLayout.SCHOOL_APRON_MAX_Z,
                -1, 24, Blocks.STONE.defaultBlockState());
        buildStreets(c);
        for (Building building : CityLayout.buildings()) buildBuilding(c, building, coldRuins);
        buildGarageYard(c, coldRuins);
        buildStreetFurniture(c);
        // The white van by the hospital is an abandoned ambulance, with no
        // working lights or siren. Vehicles stay inside the one-sided city.
        for (CityLayout.Vehicle car : CityLayout.VEHICLES) {
            switch (car.kind()) {
                case SEDAN -> buildCar(c, car.x(), car.z(), car.palette());
                case VAN -> buildVan(c, car.x(), car.z(), car.palette());
                case TRUCK -> buildTruck(c, car.x(), car.z());
            }
        }
        for (int[] p : new int[][]{{18, -55}, {33, -33}, {49, -11}, {18, 11}, {33, 33}, {49, 55}}) {
            c.spawnBandit(p[0], 1, p[1], p[0], 1, p[1], 14, 3);
        }
        // Nothing in this builder touches x <= 8, including rails and cables.
    }

    private static void clearNaturalSurface(Canvas c) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = CityLayout.MIN_X; x <= CityLayout.MAX_X; x++) {
            for (int z = CityLayout.MIN_Z; z <= CityLayout.MAX_Z; z++) {
                if (!CityLayout.isCitySurface(x, z)) continue;
                int wx = c.ox + x, wz = c.oz + z;
                int top = Math.min(c.by + 21, c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz));
                for (int y = Math.max(c.by + 1, c.level.getMinBuildHeight() + 2);
                     y < top && y < c.level.getMaxBuildHeight() - 1; y++) {
                    pos.set(wx, y, wz);
                    BlockState old = c.level.getBlockState(pos);
                    // Do not wipe a pre-existing container when clearing a street.
                    // A previously built station is protected earlier by RouteManager.
                    if (!old.isAir() && !old.hasBlockEntity()) c.level.setBlock(pos, Blocks.AIR.defaultBlockState(), FAST);
                }
            }
        }
    }

    private static boolean nearAny(int value, List<Integer> centres, int halfWidth) {
        for (int centre : centres) if (Math.abs(value - centre) <= halfWidth) return true;
        return false;
    }

    private static void buildStreets(Canvas c) {
        for (int x = CityLayout.MIN_X; x <= CityLayout.MAX_X; x++) {
            for (int z = CityLayout.MIN_Z; z <= CityLayout.MAX_Z; z++) {
                if (!CityLayout.isCitySurface(x, z)) continue;
                boolean along = false, avenueKerb = false;
                for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                    int min = CityLayout.roadMinX(avenue), max = CityLayout.roadMaxX(avenue);
                    along |= x >= min && x <= max;
                    avenueKerb |= x == min - 1 || x == max + 1;
                }
                boolean across = nearAny(z, CityLayout.CROSS_STREETS, 1);
                boolean kerb = avenueKerb || nearAny(z, CityLayout.CROSS_STREETS, 2);
                Block surface;
                if (along || across) {
                    boolean centreLine = !across && CityLayout.LONGITUDINAL_ROADS.contains(x)
                            && Math.floorMod(z, 9) < 4;
                    boolean crossLine = !along && CityLayout.CROSS_STREETS.contains(z)
                            && Math.floorMod(x, 9) < 4;
                    if (centreLine || crossLine) {
                        c.set(x, 0, z, ModBlocks.CITY_ROAD_LINE.get().defaultBlockState()
                                .setValue(TrainDecoBlock.FACING, centreLine ? Direction.NORTH : Direction.EAST));
                        continue;
                    }
                    surface = ModBlocks.DISTRICT_ASPHALT.get();
                } else if (kerb) {
                    surface = Math.floorMod(x * 7 + z, 7) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE;
                } else {
                    surface = Math.floorMod(x * 11 + z * 7, 11) == 0 ? Blocks.GRAVEL : Blocks.ANDESITE;
                }
                c.set(x, 0, z, surface);
            }
        }
        // Zebra stripes cross the entire ten-block avenue, not just its centre.
        for (int street : CityLayout.CROSS_STREETS) {
            for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                int min = CityLayout.roadMinX(avenue), max = CityLayout.roadMaxX(avenue);
                for (int side : new int[]{-1, 1}) {
                    for (int x = min; x <= max; x++) {
                        c.set(x, 0, street + side * 3, ModBlocks.CITY_ROAD_ZEBRA.get().defaultBlockState()
                                .setValue(TrainDecoBlock.FACING, Direction.NORTH));
                    }
                    int acrossX = side < 0 ? Math.max(CityLayout.MIN_X, min - 1) : max + 1;
                    for (int lane = -1; lane <= 1; lane++) {
                        c.set(acrossX, 0, street + lane, ModBlocks.CITY_ROAD_ZEBRA.get().defaultBlockState()
                                .setValue(TrainDecoBlock.FACING, Direction.EAST));
                    }
                }
            }
        }
    }

    private static void buildBuilding(Canvas c, Building b, List<ShelterBox> coldRuins) {
        int x0 = b.minX(), x1 = b.maxX(), z0 = b.minZ(), z1 = b.maxZ();
        for (int floor = 0; floor < b.floors(); floor++) {
            int fy = floor * 4;
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                    c.set(x, fy, z, edge ? Blocks.STONE_BRICKS : floorMaterial(b, floor, x, z));
                }
            }
            for (int y = fy + 1; y <= fy + 3; y++) {
                for (int z = z0; z <= z1; z++) {
                    c.set(x0, y, z, exterior(b, floor, x0, y, z));
                    c.set(x1, y, z, exterior(b, floor, x1, y, z));
                }
                for (int x = x0 + 1; x < x1; x++) {
                    c.set(x, y, z0, exterior(b, floor, x, y, z0));
                    c.set(x, y, z1, exterior(b, floor, x, y, z1));
                }
            }
            // The shop/classroom/ward is separated from the shared stair hall.
            // The permanent opening at x1-2 connects every room to that stairwell.
            c.fill(x0 + 1, fy + 1, b.z(), x1 - 1, fy + 3, b.z(),
                    floor == 0 && b.shop() == CityLayout.Shop.WILD_BERRIES
                            ? ModBlocks.CITY_PICKUP_WALL.get() : ModBlocks.DISTRICT_PLASTER_PLAIN.get());
            c.clearAir(x1 - 2, fy + 1, b.z(), x1 - 2, fy + 2, b.z());
            for (int dz : new int[]{-5, -4, -2, -1, 1, 4, 5}) {
                if (floor == 0 && dz == 4) continue; // entry's wall remains recognisable
                window(c, b, floor, x0, b.z() + dz);
                window(c, b, floor, x1, b.z() + dz);
            }
            furnish(c, b, floor, fy);
            if (floor >= 2 && (b.number() + floor) % 2 == 0) balcony(c, b, fy);
        }
        roof(c, b);
        stairs(c, b);
        // Two unobstructed openings: one directly into the shop and one into the stairs.
        c.clearAir(x0, 1, b.shopDoorZ(), x0, 2, b.shopDoorZ());
        c.clearAir(x0, 1, b.entryZ(), x0, 2, b.entryZ());
        shopFront(c, b);
        coldRuins.add(c.box(x0, 1, z0, x1, b.roofY() + 1, z1));
    }

    private static Block floorMaterial(Building b, int floor, int x, int z) {
        if (floor == 0 && z < b.z() && b.shop() == CityLayout.Shop.WILD_BERRIES) return ModBlocks.CITY_PICKUP_TILE.get();
        if (floor == 0 && z < b.z() && (b.shop() == CityLayout.Shop.PHARMACY || b.kind() == Kind.HOSPITAL))
            return ModBlocks.CITY_PHARMACY_TILE.get();
        if (floor == 0 && b.kind() != Kind.RESIDENCE) return Blocks.SMOOTH_STONE;
        if (floor == 0 && z < b.z()) return (b.number() & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
        return switch (Math.floorMod(b.number() + floor, 3)) {
            case 0 -> Blocks.OAK_PLANKS;
            case 1 -> Blocks.SPRUCE_PLANKS;
            default -> Blocks.BIRCH_PLANKS;
        };
    }

    private static BlockState exterior(Building b, int floor, int x, int y, int z) {
        int weather = Math.floorMod(b.number() * 17 + floor * 23 + x * 11 + y * 7 + z * 5, 19);
        if (weather == 0) return ModBlocks.DISTRICT_PANEL_CRACKED.get().defaultBlockState();
        if (weather == 1) return ModBlocks.DISTRICT_PANEL_STAINED.get().defaultBlockState();
        if (y % 4 == 3 && weather < 6) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        return switch (b.facade()) {
            case PANEL -> (weather < 8 ? ModBlocks.DISTRICT_PANEL.get() : ModBlocks.DISTRICT_PANEL_PLAIN.get()).defaultBlockState();
            case RED_BRICK -> (weather < 5 ? Blocks.TERRACOTTA : Blocks.BRICKS).defaultBlockState();
            case SILICATE -> (weather < 5 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.QUARTZ_BRICKS).defaultBlockState();
            case BLUE_PLASTER -> (weather < 6 ? ModBlocks.DISTRICT_PLASTER_PEELING.get() : Blocks.LIGHT_BLUE_TERRACOTTA).defaultBlockState();
            case SAND_PLASTER -> (weather < 6 ? ModBlocks.DISTRICT_PLASTER_PEELING.get() : Blocks.SANDSTONE).defaultBlockState();
            case GREEN_PLASTER -> (weather < 6 ? ModBlocks.DISTRICT_PLASTER_PEELING.get() : Blocks.CYAN_TERRACOTTA).defaultBlockState();
        };
    }

    private static void window(Canvas c, Building b, int floor, int x, int z) {
        int y = floor * 4 + 2;
        c.clearAir(x, y, z, x, y + 1, z);
        int damage = Math.floorMod(b.number() * 13 + floor * 7 + x + z * 3, 11);
        if (damage != 0 && damage != 5) c.setConn(x, y, z, Blocks.GLASS_PANE);
        if (damage >= 3 && damage <= 8) c.setConn(x, y + 1, z, Blocks.GLASS_PANE);
    }

    private static void furnish(Canvas c, Building b, int floor, int fy) {
        int x0 = b.minX(), z = b.z();
        c.deco(x0 + 1, fy + 1, z + 1, ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST);
        c.deco(x0 + 3, fy + 3, z - 3, ModBlocks.CITY_FLUORESCENT_FIXTURE.get(), Direction.NORTH);
        if (b.kind() == Kind.SCHOOL) {
            c.deco(x0 + 9, fy + 3, z - 3, ModBlocks.CITY_FLUORESCENT_FIXTURE.get(), Direction.NORTH);
            furnishSchool(c, b, floor, fy);
        } else if (b.kind() == Kind.HOSPITAL) {
            furnishHospital(c, b, floor, fy);
        } else if (floor == 0) {
            furnishShop(c, b, fy);
        } else {
            furnishApartment(c, b, floor, fy);
        }
    }

    /** A real classroom in each floor of the separate, wider school. */
    private static void furnishSchool(Canvas c, Building b, int floor, int fy) {
        int x0 = b.minX(), x1 = b.maxX(), z = b.z(), y = fy + 1;
        c.lootBox(x1 - 1, y, z - 2, ModBlocks.DISTRICT_CABINET.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        c.deco(x1 - 1, y + 1, z - 5, ModBlocks.CITY_SCHOOL_BLACKBOARD.get(), Direction.WEST);
        c.deco(x1 - 1, y + 1, z - 4, ModBlocks.CITY_POSTER_SCHOOL.get(), Direction.WEST);
        c.deco(x1 - 1, y, z - 4, ModBlocks.CITY_DISPLAY_BOOKS.get(), Direction.WEST);
        c.deco(x0 + 2, y, z - 1, ModBlocks.CITY_DISPLAY_BOOKS.get(), Direction.NORTH);
        // Students face their desks and the board, with a two-block aisle at
        // z-2 leading to the classroom cabinet and the far end of the room.
        for (int dx : new int[]{3, 7, 11}) {
            for (int dz : new int[]{-5, -3}) {
                c.deco(x0 + dx, y, z + dz, ModBlocks.CITY_SCHOOL_DESK.get(), Direction.EAST);
                c.deco(x0 + dx - 1, y, z + dz, ModBlocks.CITY_SCHOOL_CHAIR.get(), Direction.EAST);
            }
        }
        if (floor == 1) c.deco(x0 + 6, y + 1, z - 1, ModBlocks.CITY_POSTER_RAIL.get(), Direction.NORTH);
    }

    /** Hospital rooms are wards, not random shops or apartment furniture. */
    private static void furnishHospital(Canvas c, Building b, int floor, int fy) {
        int x0 = b.minX(), x1 = b.maxX(), z = b.z(), y = fy + 1, back = b.minZ() + 1;
        c.lootBox(x1 - 1, y, z - 2, ModBlocks.DISTRICT_CABINET.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        c.deco(x0 + 2, y, back, ModBlocks.CITY_MEDICINE_SHELF.get(), Direction.SOUTH);
        c.deco(x0 + 4, y, back, ModBlocks.CITY_DISPLAY_MEDICAL.get(), Direction.SOUTH);
        bed(c, x1 - 2, y, z - 5, Direction.EAST);
        c.deco(x1 - 1, y, z - 4, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
        c.set(x0 + 2, y, z - 1, ModBlocks.DISTRICT_TABLE.get());
        c.deco(x0 + 2, y + 1, z - 1, ModBlocks.CITY_FIRST_AID_KIT.get(), Direction.NORTH);
        c.deco(x0 + 4, y + 1, z - 1, ModBlocks.CITY_POSTER_MEDICAL.get(), Direction.NORTH);
        c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_SCHOOL_CHAIR.get(), Direction.NORTH);
    }

    /** Purpose-built retail layouts. All stock is on a wall; only café tables
     *  occupy the middle of a room. The counter position depends on the trade. */
    private static void furnishShop(Canvas c, Building b, int fy) {
        int x0 = b.minX(), side = b.maxX() - 1, z = b.z(), y = fy + 1;
        int back = b.minZ() + 1;
        boolean changingRoom = b.shop() == CityLayout.Shop.CLOTHES || b.shop() == CityLayout.Shop.WILD_BERRIES;
        Block stock = switch (b.shop()) {
            case PHARMACY, BOOKS, POST, WATCHES -> ModBlocks.DISTRICT_CABINET.get();
            case YELLOW_BROWN, HARDWARE, RADIO -> ModBlocks.TRAIN_LOCKER.get();
            default -> ModBlocks.TRAIN_CRATE.get();
        };
        // Keep stock outside the changing cubicle and approachable from the aisle.
        c.lootBox(side, y, changingRoom ? z - 1 : back, stock, Direction.WEST, RouteConstants.LOOT_STATION_3);
        c.deco(x0 + (b.shop() == CityLayout.Shop.WILD_BERRIES ? 5 : 3), y + 1, z - 1,
                posterFor(b.shop()), Direction.NORTH);
        switch (b.shop()) {
            case SIX -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_FOOD_SHELF.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_FOOD_SHELF.get());
                fridge(c, side, y, z - 4, Direction.WEST, null);
                checkout(c, x0 + 2, y, z - 1, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.NORTH);
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_DISPLAY_PRODUCE.get(), Direction.NORTH);
                // A separate stockroom, not an apartment above this building.
                c.deco(side, y, b.maxZ() - 1, ModBlocks.CITY_FOOD_SHELF.get(), Direction.NORTH);
                c.lootBox(side, y, z + 3, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
                c.deco(x0 + 2, y, b.maxZ() - 1, ModBlocks.CITY_DISPLAY_PARCELS.get(), Direction.NORTH);
                c.set(x0 + 4, y, b.maxZ() - 1, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, b.maxZ() - 1, ModBlocks.CITY_PICKUP_PARCEL.get(), Direction.NORTH);
            }
            case PHARMACY -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_MEDICINE_SHELF.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_MEDICAL.get());
                c.deco(side, y, z - 4, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
                checkout(c, side, y, z - 2, ModBlocks.CITY_PHARMACY_COUNTER.get(), Direction.WEST);
                c.deco(x0 + 1, y, z - 4, ModBlocks.DISTRICT_BENCH.get(), Direction.EAST);
            }
            case YELLOW_BROWN -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_BOTTLE_SHELF.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_BOTTLE_SHELF.get());
                c.deco(x0 + 5, y, z - 1, ModBlocks.CITY_BOTTLE_SHELF.get(), Direction.NORTH);
                c.deco(side, y, z - 4, ModBlocks.CITY_BOTTLE_SHELF.get(), Direction.WEST);
                checkout(c, side, y, z - 2, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.WEST);
            }
            case GROCER -> {
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_FOOD_SHELF.get(), Direction.EAST);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_BREAD.get());
                c.deco(side, y, z - 4, ModBlocks.CITY_DISPLAY_PRODUCE.get(), Direction.WEST);
                fridge(c, side, y, z - 3, Direction.WEST, null);
                checkout(c, x0 + 2, y, z - 1, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.NORTH);
            }
            case BREAD -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_BREAD.get());
                c.deco(side, y, z - 4, ModBlocks.CITY_DISPLAY_KITCHEN.get(), Direction.WEST);
                c.deco(side, y, z - 2, ModBlocks.CITY_DISPLAY_BREAD.get(), Direction.WEST);
                c.set(x0 + 4, y, z - 1, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, z - 1, ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.NORTH);
            }
            case HARDWARE -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_TOOLS.get());
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_TOOLS.get(), Direction.EAST);
                c.deco(side, y, z - 4, ModBlocks.TRAIN_WORKBENCH.get(), Direction.WEST);
                c.set(x0 + 4, y, z - 1, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, z - 1, ModBlocks.TRAIN_TOOLBOX.get(), Direction.NORTH);
            }
            case NEWS -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_MAGAZINES.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_BOOKS.get());
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_MAGAZINES.get(), Direction.EAST);
                checkout(c, side, y, z - 2, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.WEST);
            }
            case VEGETABLES -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_PRODUCE.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_PRODUCE.get());
                c.deco(side, y, z - 4, ModBlocks.CITY_DISPLAY_PRODUCE.get(), Direction.WEST);
                c.set(x0 + 1, y, z - 5, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 1, y + 1, z - 5, ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST);
                checkout(c, x0 + 2, y, z - 1, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.NORTH);
            }
            case BOOKS -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_BOOKS.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_BOOKS.get());
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_DISPLAY_MAGAZINES.get(), Direction.NORTH);
                checkout(c, side, y, z - 2, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.WEST);
                // A small reading nook, with the chair facing its wall-side table.
                c.set(x0 + 1, y, z - 2, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 1, y + 1, z - 2, ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST);
                c.deco(x0 + 2, y, z - 2, ModBlocks.CITY_SCHOOL_CHAIR.get(), Direction.WEST);
            }
            case CAFE -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_CAFE.get());
                c.deco(side, y, z - 4, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_DISPLAY_KITCHEN.get(), Direction.NORTH);
                c.set(x0 + 4, y, z - 3, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, z - 3, ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.SOUTH);
                c.deco(x0 + 4, y, z - 4, ModBlocks.CITY_SCHOOL_CHAIR.get(), Direction.SOUTH);
                c.set(x0 + 1, y, z - 4, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 1, y + 1, z - 4, ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.EAST);
                c.deco(x0 + 2, y, z - 4, ModBlocks.CITY_SCHOOL_CHAIR.get(), Direction.WEST);
            }
            case POST -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_PARCELS.get());
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_POST.get(), Direction.EAST);
                c.set(x0 + 4, y, z - 1, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, z - 1, ModBlocks.CITY_PICKUP_PARCEL.get(), Direction.NORTH);
            }
            case FLOWERS -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_FLOWERS.get());
                c.deco(side, y, z - 4, ModBlocks.CITY_DISPLAY_FLOWERS.get(), Direction.WEST);
                c.set(x0 + 1, y, z - 4, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 1, y + 1, z - 4, ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST);
                checkout(c, x0 + 2, y, z - 1, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.NORTH);
            }
            case CLOTHES -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_CLOTHES.get());
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_CLOTHES.get(), Direction.EAST);
                c.deco(x0 + 4, y, z - 1, ModBlocks.TAILOR_STATION.get(), Direction.NORTH);
                fittingRoom(c, b, y, false);
            }
            case TOYS -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_TOYS.get());
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_TOYS.get(), Direction.EAST);
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_DISPLAY_TOYS.get(), Direction.NORTH);
                checkout(c, side, y, z - 2, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.WEST);
            }
            case RADIO -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_ELECTRONICS.get());
                c.set(x0 + 4, y, back, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, back, ModBlocks.TRAIN_RADIO.get(), Direction.SOUTH);
                c.deco(side, y, z - 4, ModBlocks.CITY_DISPLAY_ELECTRONICS.get(), Direction.WEST);
                c.deco(x0 + 1, y, z - 4, ModBlocks.TRAIN_WORKBENCH.get(), Direction.EAST);
                checkout(c, side, y, z - 2, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.WEST);
            }
            case BUTCHER -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_MEAT.get());
                fridge(c, side, y, z - 4, Direction.WEST, null);
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_DISPLAY_MEAT.get(), Direction.NORTH);
            }
            case FISH -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_FISH.get());
                fridge(c, side, y, z - 4, Direction.WEST, null);
                c.deco(side, y, z - 3, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
                c.deco(x0 + 1, y, z - 5, ModBlocks.CITY_DISPLAY_FISH.get(), Direction.EAST);
            }
            case WATCHES -> {
                checkout(c, x0 + 2, y, back, ModBlocks.CITY_SHOP_COUNTER.get(), Direction.SOUTH);
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_WATCHES.get());
                c.deco(x0 + 1, y, z - 4, ModBlocks.CITY_DISPLAY_WATCHES.get(), Direction.EAST);
                c.deco(side, y, z - 4, ModBlocks.TRAIN_WORKBENCH.get(), Direction.WEST);
                c.set(x0 + 4, y, z - 1, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x0 + 4, y + 1, z - 1, ModBlocks.TRAIN_TOOLBOX.get(), Direction.NORTH);
            }
            case WILD_BERRIES -> {
                shelf(c, x0 + 2, y, back, ModBlocks.CITY_DISPLAY_PARCELS.get());
                shelf(c, x0 + 4, y, back, ModBlocks.CITY_DISPLAY_PARCELS.get());
                c.deco(x0 + 2, y, z - 1, ModBlocks.CITY_PICKUP_COUNTER.get(), Direction.NORTH);
                c.deco(x0 + 2, y + 1, z - 1, ModBlocks.CITY_PICKUP_TERMINAL.get(), Direction.NORTH);
                checkout(c, x0 + 3, y, z - 1, ModBlocks.CITY_PICKUP_COUNTER.get(), Direction.NORTH);
                c.deco(x0 + 4, y, z - 1, ModBlocks.CITY_PICKUP_COUNTER.get(), Direction.NORTH);
                c.deco(x0 + 4, y + 1, z - 1, ModBlocks.CITY_PICKUP_PARCEL.get(), Direction.NORTH);
                fittingRoom(c, b, y, true);
            }
            case NONE -> throw new IllegalStateException("cannot furnish a shop without a type: " + b);
        }
    }

    /** A screened corner with an actual two-block interactive curtain and mirror. */
    private static void fittingRoom(Canvas c, Building b, int y, boolean pickup) {
        int side = b.maxX() - 1, z = b.z();
        Block wall = pickup ? ModBlocks.CITY_PICKUP_WALL.get() : ModBlocks.DISTRICT_PANEL_PLAIN.get();
        // Three opaque sides and the existing exterior wall surround a private
        // one-block changing space; the only entrance is through the curtain.
        c.fill(side - 1, y, z - 5, side, y + 2, z - 5, wall);
        c.fill(side - 1, y, z - 3, side, y + 2, z - 3, wall);
        c.fill(side + 1, y, z - 4, side + 1, y + 2, z - 4, wall); // cover the exterior window
        BlockState curtain = ModBlocks.CITY_FITTING_CURTAIN.get().defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.OPEN, false)
                .setValue(CityFittingCurtainBlock.LEGACY, false).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        c.set(side - 1, y, z - 4, curtain);
        c.set(side - 1, y + 1, z - 4, curtain.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        c.deco(side, y, z - 4, pickup ? ModBlocks.CITY_RUG_BLUE.get() : ModBlocks.CITY_RUG_GREEN.get(), Direction.NORTH);
        c.deco(side, y + 1, z - 4, ModBlocks.CITY_FITTING_MIRROR.get(), Direction.WEST);
    }

    private static void shelf(Canvas c, int x, int y, int z, Block block) {
        c.deco(x, y, z, block, Direction.SOUTH);
    }

    /** Counter fronts and tills face a free customer aisle, not the wall. */
    private static void checkout(Canvas c, int x, int y, int z, Block counter, Direction facing) {
        c.deco(x, y, z, counter, facing);
        c.deco(x, y + 1, z, ModBlocks.CITY_CASH_REGISTER.get(), facing);
    }

    private static void fridge(Canvas c, int x, int y, int z, Direction facing, net.minecraft.resources.ResourceLocation loot) {
        c.lootBox(x, y, z, ModBlocks.DISTRICT_FRIDGE_LOWER.get(), facing, loot);
        c.lootBox(x, y + 1, z, ModBlocks.DISTRICT_FRIDGE_UPPER.get(), facing, null);
    }

    private static Block posterFor(CityLayout.Shop shop) {
        return switch (shop) {
            case SIX, GROCER -> ModBlocks.CITY_POSTER_FOOD.get();
            case BREAD -> ModBlocks.CITY_POSTER_BREAD.get();
            case VEGETABLES -> ModBlocks.CITY_POSTER_VEGETABLES.get();
            case CAFE -> ModBlocks.CITY_POSTER_CAFE.get();
            case BUTCHER -> ModBlocks.CITY_POSTER_MEAT.get();
            case FISH -> ModBlocks.CITY_POSTER_FISH.get();
            case PHARMACY -> ModBlocks.CITY_POSTER_MEDICAL.get();
            case POST -> ModBlocks.CITY_POSTER_POST.get();
            case NEWS -> ModBlocks.CITY_POSTER_CINEMA.get();
            case BOOKS -> ModBlocks.CITY_POSTER_SCHOOL.get();
            case HARDWARE -> ModBlocks.CITY_POSTER_TOOLS.get();
            case WATCHES -> ModBlocks.CITY_POSTER_WATCHES.get();
            case RADIO -> ModBlocks.CITY_POSTER_CONCERT.get();
            case TOYS -> ModBlocks.CITY_POSTER_TOYS.get();
            case CLOTHES -> ModBlocks.CITY_POSTER_CLOTHES.get();
            case YELLOW_BROWN -> ModBlocks.CITY_POSTER_BOTTLES.get();
            case FLOWERS -> ModBlocks.CITY_POSTER_FLOWERS.get();
            case WILD_BERRIES -> ModBlocks.CITY_POSTER_PARCELS.get();
            case NONE -> ModBlocks.CITY_POSTER_RAIL.get();
        };
    }

    /** Each residence has its own arrangement, not just a recoloured copy. */
    private static void furnishApartment(Canvas c, Building b, int floor, int fy) {
        int y = fy + 1, x0 = b.minX(), z = b.z();
        CityLayout.ApartmentPlan plan = CityLayout.apartmentPlan(b, floor);
        CityLayout.Furniture sleeper = plan.bed(), kitchen = plan.fridge(), sink = plan.sink();
        CityLayout.Furniture table = plan.table(), chair = plan.chair(), storage = plan.storage(), hobby = plan.hobby();
        Block bedBlock = Math.floorMod(b.number() + floor, 2) == 0
                ? ModBlocks.DISTRICT_BED.get() : ModBlocks.DISTRICT_BED_RED.get();
        bed(c, bedBlock, sleeper.x(), y, sleeper.z(), heading(sleeper.heading()));
        fridge(c, kitchen.x(), y, kitchen.z(), heading(kitchen.heading()), null);
        c.deco(sink.x(), y, sink.z(), ModBlocks.DISTRICT_SINK.get(), heading(sink.heading()));
        c.set(table.x(), y, table.z(), ModBlocks.DISTRICT_TABLE.get());
        c.deco(chair.x(), y, chair.z(), ModBlocks.DISTRICT_ARMCHAIR.get(), heading(chair.heading()));
        tableDetail(c, table.x(), y + 1, table.z(), b.number() + floor, heading(table.heading()));

        Block chest = switch (Math.floorMod(b.number(), 3)) {
            case 0 -> ModBlocks.DISTRICT_CABINET.get();
            case 1 -> ModBlocks.TRAIN_LOCKER.get();
            default -> ModBlocks.DISTRICT_DRESSER.get();
        };
        if (floor == b.floors() - 1 && b.number() % 9 == 0) {
            c.bonusCrate(storage.x(), y, storage.z(), chest, heading(storage.heading()),
                    StationBuilder.buildBonusCacheForTier(3, false));
        } else {
            c.lootBox(storage.x(), y, storage.z(), chest, heading(storage.heading()),
                    floor == 1 || (floor + b.number()) % 3 == 0 ? RouteConstants.LOOT_STATION_3 : null);
        }
        furnishApartmentHobby(c, hobby.x(), y, hobby.z(), b.number() + floor, heading(hobby.heading()));
        furnishApartmentHall(c, b, y, plan.variant());

        // Rugs are flat and never overwrite a bed, seat, container or table.
        for (int[] candidate : new int[][]{{x0 + 3, z - 3}, {x0 + 2, z - 3}, {x0 + 5, z - 2},
                                           {x0 + 4, z - 3}, {x0 + 2, z - 2}, {x0 + 5, z - 4}}) {
            BlockPos pos = new BlockPos(c.ox + candidate[0], c.by + y, c.oz + candidate[1]);
            if (c.level.getBlockState(pos).isAir()) {
                c.deco(candidate[0], y, candidate[1], rugFor(b.number() + floor), Direction.NORTH);
                break;
            }
        }
        if (Math.floorMod(b.number() + floor, 2) == 0) {
            Block roomPoster = switch (Math.floorMod(b.number() * 3 + floor * 5, 8)) {
                case 0 -> ModBlocks.CITY_POSTER_CINEMA.get();
                case 1 -> ModBlocks.CITY_POSTER_CONCERT.get();
                case 2 -> ModBlocks.CITY_POSTER_RAIL.get();
                case 3 -> ModBlocks.CITY_POSTER_SCHOOL.get();
                case 4 -> ModBlocks.CITY_POSTER_FLOWERS.get();
                case 5 -> ModBlocks.CITY_POSTER_TOYS.get();
                case 6 -> ModBlocks.CITY_POSTER_POST.get();
                default -> ModBlocks.CITY_POSTER_TOOLS.get();
            };
            // Never replace a tabletop object or the upper compartment of a fridge.
            for (int dx : new int[]{4, 5, 2, 3}) {
                BlockPos pos = new BlockPos(c.ox + x0 + dx, c.by + y + 1, c.oz + z - 1);
                if (c.level.getBlockState(pos).isAir()) {
                    c.deco(x0 + dx, y + 1, z - 1, roomPoster, Direction.NORTH);
                    break;
                }
            }
        }
        if ((b.number() + floor) % 3 == 0) wallCarpet(c, b, fy);
        // This part of the partition is solid; leave existing furniture intact.
        if ((b.number() + floor) % 4 == 0) {
            BlockPos clock = new BlockPos(c.ox + b.maxX() - 1, c.by + y + 1, c.oz + z - 1);
            if (c.level.getBlockState(clock).isAir())
                c.deco(b.maxX() - 1, y + 1, z - 1, ModBlocks.TRAIN_CLOCK.get(), Direction.NORTH);
        }
    }

    private static Direction heading(CityLayout.Heading heading) {
        return switch (heading) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    /** Seats against either the side or rear wall; stair flights and landings remain clear. */
    private static void furnishApartmentHall(Canvas c, Building b, int y, int plan) {
        int east = b.maxX() - 1, z = b.z();
        if ((plan & 1) == 0) {
            Block sofa = b.number() % 3 == 0 ? ModBlocks.DISTRICT_SOFA_GREEN.get() : ModBlocks.DISTRICT_SOFA.get();
            if (plan == 4 && b.depth() == 15) {
                BlockState state = sofa.defaultBlockState().setValue(TrainSofaBlock.FACING, Direction.NORTH);
                c.set(east - 1, y, b.maxZ() - 1, state.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.LEFT));
                c.set(east, y, b.maxZ() - 1, state.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.RIGHT));
            } else {
                int firstZ = z + (plan == 0 ? 3 : plan == 2 ? 4 : 2);
                BlockState state = sofa.defaultBlockState().setValue(TrainSofaBlock.FACING, Direction.WEST);
                c.set(east, y, firstZ + 1, state.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.LEFT));
                c.set(east, y, firstZ, state.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.RIGHT));
            }
        } else {
            int benchZ = z + (plan == 1 ? 2 : plan == 3 ? 3 : plan == 5 ? 4 : 5);
            c.deco(east, y, benchZ, ModBlocks.DISTRICT_BENCH.get(), Direction.WEST);
            if (plan == 1 || plan == 3) {
                c.set(east, y, z + 5, ModBlocks.DISTRICT_TABLE.get());
                tableDetail(c, east, y + 1, z + 5, b.number() + plan, Direction.WEST);
            }
        }
    }

    private static void furnishApartmentHobby(Canvas c, int x, int y, int z, int variant, Direction facing) {
        switch (Math.floorMod(variant, 6)) {
            case 0 -> c.deco(x, y, z, ModBlocks.CITY_DISPLAY_BOOKS.get(), facing);
            case 1 -> c.deco(x, y, z, ModBlocks.CITY_DISPLAY_TOYS.get(), facing);
            case 2 -> {
                c.set(x, y, z, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x, y + 1, z, ModBlocks.TRAIN_RADIO.get(), facing);
            }
            case 3 -> c.deco(x, y, z, ModBlocks.TAILOR_STATION.get(), facing);
            case 4 -> c.deco(x, y, z, ModBlocks.TRAIN_WORKBENCH.get(), facing);
            default -> {
                c.set(x, y, z, ModBlocks.DISTRICT_TABLE.get());
                c.deco(x, y + 1, z, ModBlocks.TRAIN_POTTED_PLANT.get(), facing);
            }
        }
    }

    private static void tableDetail(Canvas c, int x, int y, int z, int variant, Direction facing) {
        switch (Math.floorMod(variant, 4)) {
            case 0 -> c.deco(x, y, z, ModBlocks.TRAIN_POTTED_PLANT.get(), facing);
            case 1 -> c.deco(x, y, z, ModBlocks.TRAIN_BREAD_PLATE.get(), facing);
            case 2 -> c.deco(x, y, z, ModBlocks.CITY_PICKUP_PARCEL.get(), facing);
            default -> c.deco(x, y, z, ModBlocks.CITY_FIRST_AID_KIT.get(), facing);
        }
    }

    private static Block rugFor(int variant) {
        return switch (Math.floorMod(variant, 3)) {
            case 0 -> ModBlocks.CITY_RUG_RED.get();
            case 1 -> ModBlocks.CITY_RUG_GREEN.get();
            default -> ModBlocks.CITY_RUG_BLUE.get();
        };
    }

    private static void wallCarpet(Canvas c, Building b, int fy) {
        // Shallow rooms can put a fridge or tabletop against this wall. Never
        // replace furniture (especially a block entity) with a decorative tile.
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                BlockPos pos = new BlockPos(c.ox + b.minX() + 1 + col, c.by + fy + 2 + row,
                        c.oz + b.minZ() + 1);
                if (!c.level.getBlockState(pos).isAir()) return;
            }
        }
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                c.set(b.minX() + 1 + col, fy + 2 + row, b.minZ() + 1,
                        ModBlocks.VILLAGE_WALL_CARPET.get().defaultBlockState()
                                .setValue(SovietCarpetBlock.FACING, Direction.SOUTH)
                                .setValue(SovietCarpetBlock.COL, col).setValue(SovietCarpetBlock.ROW, row));
            }
        }
    }

    private static void bed(Canvas c, int x, int y, int z, Direction facing) {
        bed(c, ModBlocks.DISTRICT_BED.get(), x, y, z, facing);
    }

    private static void bed(Canvas c, Block block, int x, int y, int z, Direction facing) {
        BlockState foot = block.defaultBlockState()
                .setValue(TrainBedBlock.FACING, facing).setValue(TrainBedBlock.PART, BedPart.FOOT)
                .setValue(TrainBedBlock.OCCUPIED, false);
        c.set(x, y, z, foot);
        c.set(x + facing.getStepX(), y, z + facing.getStepZ(), foot.setValue(TrainBedBlock.PART, BedPart.HEAD));
    }

    private static void stairs(Canvas c, Building b) {
        int x0 = b.minX(), z = b.z();
        for (int floor = 0; floor < b.floors() - 1; floor++) {
            int fy = floor * 4;
            for (int step = 0; step < 4; step++) {
                int x = x0 + 2 + step, y = fy + 1 + step;
                for (int dz : new int[]{3, 4}) {
                    c.clearAir(x, y, z + dz, x, y + 3, z + dz);
                    c.stair(x, y, z + dz, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
                }
            }
            c.fill(x0 + 6, fy + 4, z + 3, x0 + 6, fy + 4, z + 5, Blocks.SMOOTH_STONE);
            for (int x = x0 + 1; x <= x0 + 6; x++) {
                c.set(x, fy + 4, z + 5, Blocks.SMOOTH_STONE);
                c.clearAir(x, fy + 5, z + 5, x, fy + 6, z + 5);
            }
            c.clearAir(x0 + 1, fy + 5, z + 3, x0 + 1, fy + 6, z + 4);
        }
    }

    private static void balcony(Canvas c, Building b, int fy) {
        int x = b.minX() - 1;
        for (int z = b.z() - 5; z <= b.z() - 3; z++) {
            c.slab(x, fy, z, Blocks.STONE_BRICK_SLAB, true);
            if (z != b.z() - 4 || (b.number() & 1) == 0) c.setConn(x, fy + 1, z, Blocks.IRON_BARS);
        }
    }

    private static void roof(Canvas c, Building b) {
        int roof = b.roofY();
        for (int x = b.minX(); x <= b.maxX(); x++) {
            for (int z = b.minZ(); z <= b.maxZ(); z++) {
                boolean edge = x == b.minX() || x == b.maxX() || z == b.minZ() || z == b.maxZ();
                c.set(x, roof, z, edge ? Blocks.STONE_BRICKS : Blocks.ANDESITE);
                if (edge) c.set(x, roof + 1, z, Blocks.GRAY_CONCRETE);
                else if (Math.floorMod(x * 3 + z * 7 + b.number(), 5) < 2) c.snow(x, roof + 1, z, 1);
            }
        }
        c.set(b.maxX() - 2, roof + 1, b.minZ() + 2, Blocks.STONE_BRICKS);
        c.set(b.maxX() - 2, roof + 2, b.minZ() + 2, Blocks.IRON_BARS);
        if (b.number() % 3 == 0) {
            // A battered rooftop utility housing, distinct from the antenna roofs.
            c.fill(b.maxX() - 4, roof + 1, b.z() - 1, b.maxX() - 3, roof + 2, b.z(), Blocks.GRAY_CONCRETE);
            c.slab(b.maxX() - 4, roof + 3, b.z() - 1, Blocks.STONE_BRICK_SLAB, true);
        } else if (b.number() % 3 == 1) {
            for (int y = roof + 1; y <= roof + 4; y++) c.setConn(b.maxX() - 2, y, b.z() + 1, Blocks.IRON_BARS);
            c.setConn(b.maxX() - 3, roof + 4, b.z() + 1, Blocks.IRON_BARS);
        }
        if (b.floors() == 4 && b.number() % 2 == 0) c.roofBeacon(b.minX() + 1, roof + 1, b.minZ() + 1);
    }

    private static Block shopBoard(Building b) {
        if (b.kind() == Kind.SCHOOL) return ModBlocks.CITY_SCHOOL_SIGN.get();
        if (b.kind() == Kind.HOSPITAL) return ModBlocks.CITY_HOSPITAL_SIGN.get();
        return switch (b.shop()) {
            case SIX -> ModBlocks.CITY_SIX_SIGN.get();
            case PHARMACY -> ModBlocks.CITY_PHARMACY_SIGN.get();
            case YELLOW_BROWN -> ModBlocks.CITY_YELLOW_BROWN_SIGN.get();
            case GROCER -> ModBlocks.CITY_GROCER_SIGN.get();
            case BREAD -> ModBlocks.CITY_BREAD_SIGN.get();
            case HARDWARE -> ModBlocks.CITY_HARDWARE_SIGN.get();
            case NEWS -> ModBlocks.CITY_NEWS_SIGN.get();
            case VEGETABLES -> ModBlocks.CITY_VEGETABLES_SIGN.get();
            case BOOKS -> ModBlocks.CITY_BOOKS_SIGN.get();
            case CAFE -> ModBlocks.CITY_CAFE_SIGN.get();
            case POST -> ModBlocks.CITY_POST_SIGN.get();
            case FLOWERS -> ModBlocks.CITY_FLOWERS_SIGN.get();
            case CLOTHES -> ModBlocks.CITY_CLOTHES_SIGN.get();
            case TOYS -> ModBlocks.CITY_TOYS_SIGN.get();
            case RADIO -> ModBlocks.CITY_RADIO_SIGN.get();
            case BUTCHER -> ModBlocks.CITY_BUTCHER_SIGN.get();
            case FISH -> ModBlocks.CITY_FISH_SIGN.get();
            case WATCHES -> ModBlocks.CITY_WATCHES_SIGN.get();
            case WILD_BERRIES -> ModBlocks.CITY_WILD_BERRIES_SIGN.get();
            case NONE -> throw new IllegalStateException("shop without a storefront: " + b);
        };
    }

    /** Left and right are relative to a person looking at the illustrated face. */
    private static void wideSign(Canvas c, int x, int y, int z, Direction facing, Block sign) {
        Direction across = facing.getCounterClockWise();
        for (int part = 0; part < 2; part++) {
            c.set(x + part * across.getStepX(), y, z + part * across.getStepZ(), sign.defaultBlockState()
                    .setValue(TrainDecoBlock.FACING, facing).setValue(CityShopSignBlock.RIGHT, part == 1));
        }
    }

    private static void shopFront(Canvas c, Building b) {
        int x = b.minX(), signZ = b.shopDoorZ();
        Block trim = switch (b.kind()) {
            case SCHOOL -> Blocks.BLUE_TERRACOTTA;
            case HOSPITAL -> Blocks.WHITE_CONCRETE;
            case STORE, RESIDENCE -> switch (b.shop()) {
                case SIX, VEGETABLES, FLOWERS -> Blocks.GREEN_TERRACOTTA;
                case PHARMACY -> Blocks.GREEN_CONCRETE;
                case YELLOW_BROWN -> Blocks.YELLOW_CONCRETE;
                case GROCER, BREAD, CAFE, BUTCHER -> Blocks.RED_TERRACOTTA;
                case HARDWARE, WATCHES -> Blocks.ORANGE_TERRACOTTA;
                case CLOTHES, BOOKS, WILD_BERRIES -> Blocks.PURPLE_TERRACOTTA;
                default -> Blocks.BLUE_TERRACOTTA;
            };
        };
        for (int z = signZ - 1; z <= signZ + 1; z++) {
            c.set(x, 3, z, trim);
            // The awning is ABOVE the board and does not hide its face.
            c.slab(x - 1, 4, z, Blocks.SPRUCE_SLAB, false);
        }
        // Directly above the two-block-high entrance, beneath the canopy.
        wideSign(c, x - 1, 3, signZ - 1, Direction.WEST, shopBoard(b));
        Block entry = b.kind() == Kind.RESIDENCE ? ModBlocks.CITY_ENTRY_SIGN.get()
                : b.kind() == Kind.STORE ? ModBlocks.CITY_DELIVERY_SIGN.get() : shopBoard(b);
        wideSign(c, x - 1, 3, b.entryZ() - 1, Direction.WEST, entry);
        if (b.kind() == Kind.HOSPITAL) {
            for (int dz = -1; dz <= 1; dz++) c.set(x, 7, signZ + dz, Blocks.RED_CONCRETE);
            c.set(x, 6, signZ, Blocks.RED_CONCRETE);
            c.set(x, 8, signZ, Blocks.RED_CONCRETE);
        }
    }

    private static void buildGarageYard(Canvas c, List<ShelterBox> coldRuins) {
        int x0 = CityLayout.YARD_MIN_X, x1 = CityLayout.YARD_MAX_X, z0 = CityLayout.YARD_MIN_Z, z1 = 0;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                c.set(x, 0, z, Blocks.STONE_BRICKS);
                c.set(x, 4, z, Blocks.SMOOTH_STONE);
                if (Math.floorMod(x + z, 4) == 0) c.snow(x, 5, z, 1);
                if (x == x0 || x == 55 || x == x1 || z == z0 || z == z1) {
                    c.fill(x, 1, z, x, 3, z, (x + z) % 3 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                }
            }
        }
        c.clearAir(51, 1, 0, 54, 2, 0);
        c.clearAir(56, 1, 0, 59, 2, 0);
        // One open bay and one partly rusted gate; both still have a walkable opening.
        c.setConn(58, 1, 0, Blocks.IRON_BARS);
        c.setConn(58, 2, 0, Blocks.IRON_BARS);
        c.deco(51, 1, -6, ModBlocks.CITY_DISPLAY_TOOLS.get(), Direction.SOUTH);
        c.deco(53, 1, -6, ModBlocks.TRAIN_WORKBENCH.get(), Direction.SOUTH);
        c.deco(53, 2, -6, ModBlocks.TRAIN_TOOLBOX.get(), Direction.SOUTH);
        c.lootBox(59, 1, -6, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootBox(56, 1, -6, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, null);
        wideSign(c, 51, 3, 1, Direction.SOUTH, ModBlocks.CITY_GARAGE_SIGN.get());
        wideSign(c, 56, 3, 1, Direction.SOUTH, ModBlocks.CITY_GARAGE_SIGN.get());
        coldRuins.add(c.box(x0, 1, z0, x1, 4, z1));
        buildKiosk(c, 50, 53, 4, 6, Direction.WEST, Blocks.BLUE_TERRACOTTA,
                ModBlocks.CITY_NEWS_SIGN.get(), coldRuins);
        buildKiosk(c, 56, 59, 4, 6, Direction.SOUTH, Blocks.GREEN_TERRACOTTA,
                ModBlocks.CITY_VEGETABLES_SIGN.get(), coldRuins);
        c.set(60, 1, 4, Blocks.CAULDRON);
        c.snow(60, 2, 4, 1);
    }

    private static void buildKiosk(Canvas c, int x0, int x1, int z0, int z1, Direction face,
                                   Block colour, Block sign, List<ShelterBox> coldRuins) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                c.set(x, 0, z, Blocks.STONE_BRICKS);
                c.set(x, 4, z, Blocks.SMOOTH_STONE);
                if (Math.floorMod(x + z, 3) == 0) c.snow(x, 5, z, 1);
                if (x == x0 || x == x1 || z == z0 || z == z1) {
                    for (int y = 1; y <= 3; y++) c.set(x, y, z, colour);
                }
            }
        }
        if (face == Direction.WEST) {
            c.clearAir(x0, 1, z0 + 1, x0, 2, z0 + 1);
            wideSign(c, x0 - 1, 3, z0, face, sign);
            c.lootBox(x1 - 1, 1, z0 + 1, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
            c.deco(x1 - 1, 2, z0 + 1, ModBlocks.CITY_CASH_REGISTER.get(), Direction.WEST);
            c.deco(x0, 1, z0, ModBlocks.CITY_DISPLAY_MAGAZINES.get(), Direction.WEST);
            c.setConn(x0 + 1, 2, z0, Blocks.GLASS_PANE);
        } else {
            c.clearAir(x0 + 1, 1, z1, x0 + 1, 2, z1);
            wideSign(c, x0 + 1, 3, z1 + 1, face, sign);
            c.lootBox(x1 - 1, 1, z0 + 1, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
            c.deco(x1 - 1, 2, z0 + 1, ModBlocks.CITY_CASH_REGISTER.get(), Direction.WEST);
            c.deco(x1 - 1, 1, z1, ModBlocks.CITY_DISPLAY_PRODUCE.get(), Direction.SOUTH);
            c.setConn(x1, 2, z0 + 1, Blocks.GLASS_PANE);
        }
        coldRuins.add(c.box(x0, 1, z0, x1, 4, z1));
    }

    private static void buildStreetFurniture(Canvas c) {
        for (CityLayout.StreetFixture fixture : CityLayout.streetFurniture()) placeRoadFixture(c, fixture);
        for (CityLayout.StreetLamp lamp : CityLayout.streetLamps()) placeStreetLamp(c, lamp);
        for (int row = 0; row < 7; row++) {
            int z = -66 + row * 22;
            c.set(19, 1, z - 6, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
            if (row % 2 == 0) {
                c.set(19, 1, z + 5, Blocks.CAULDRON);
                c.snow(19, 2, z + 5, 1);
            } else {
                c.barrel(19, 1, z - 5, Direction.UP);
            }
            // Do not place even decorative snow on the zebra's pavement approach.
            c.snow(19, 1, z + 1, 1 + row % 2);
        }
        wideSign(c, 19, 3, -1, Direction.WEST, ModBlocks.CITY_STATION_SIGN.get());
        c.coldCampfire(19, 1, 1, Direction.WEST);
        c.coldCampfire(29, 1, 19, Direction.EAST);
    }

    /** A slender five-block lamp with the same bent metal posts as the road signs. */
    static void placeStreetLamp(Canvas c, CityLayout.StreetLamp lamp) {
        int x = lamp.x(), z = lamp.z();
        BlockState pole = ModBlocks.CITY_ROAD_POST.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, Direction.NORTH)
                .setValue(CityRoadFixtureBlock.VARIANT, lamp.variant());
        c.set(x, 1, z, pole.setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.BASE));
        for (int y = 2; y <= 4; y++)
            c.set(x, y, z, pole.setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.SHAFT));
        c.set(x, 5, z, ModBlocks.CITY_STREET_LAMP.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, Direction.NORTH)
                .setValue(CityRoadFixtureBlock.VARIANT, lamp.variant())
                .setValue(CityRoadFixtureBlock.MIRROR, lamp.mirrorArm()));
    }

    static Block roadFixtureBlock(CityLayout.StreetFixtureKind kind) {
        return switch (kind) {
            case CROSSING -> ModBlocks.CITY_PEDESTRIAN_SIGN.get();
            case STOP -> ModBlocks.CITY_STOP_SIGN.get();
            case PRIORITY -> ModBlocks.CITY_MAIN_ROAD_SIGN.get();
            case SIGNAL, FALLEN_SIGNAL -> ModBlocks.CITY_TRAFFIC_LIGHT.get();
        };
    }

    /** Modelled metal posts, hardware and heads: no cobblestone, bars or iron-block backings. */
    static void placeRoadFixture(Canvas c, CityLayout.StreetFixture fixture) {
        int x = fixture.x(), z = fixture.z();
        Direction facing = heading(fixture.facing());
        BlockState head = roadFixtureBlock(fixture.kind()).defaultBlockState()
                .setValue(TrainDecoBlock.FACING, facing)
                .setValue(CityRoadFixtureBlock.VARIANT, fixture.variant())
                .setValue(CityRoadFixtureBlock.MIRROR, fixture.mirrorArm());
        if (fixture.kind() == CityLayout.StreetFixtureKind.FALLEN_SIGNAL) {
            c.set(x, 1, z, head);
            return;
        }
        BlockState pole = ModBlocks.CITY_ROAD_POST.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, facing)
                .setValue(CityRoadFixtureBlock.VARIANT, fixture.variant());
        c.set(x, 1, z, pole.setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.BASE));
        c.set(x, 2, z, pole.setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.SHAFT));
        if (fixture.kind() == CityLayout.StreetFixtureKind.SIGNAL) {
            c.set(x, 3, z, pole.setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.SHAFT));
            c.set(x, 4, z, head);
        } else {
            c.set(x, 3, z, head);
        }
    }

    private static Block carPaint(int palette) {
        return switch (palette) {
            case 0 -> Blocks.LIGHT_BLUE_TERRACOTTA;
            case 1 -> Blocks.WHITE_TERRACOTTA;
            case 2 -> Blocks.RED_TERRACOTTA;
            case 3 -> Blocks.GREEN_TERRACOTTA;
            default -> Blocks.YELLOW_TERRACOTTA;
        };
    }

    /** The paint continues behind each real tyre instead of ending in a hole. */
    private static void carWheel(Canvas c, int x, int z, Direction outward, int palette) {
        c.set(x, 1, z, ModBlocks.CITY_CAR_WHEEL.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, outward)
                .setValue(CityCarWheelBlock.PAINT, Math.max(0, Math.min(5, palette))));
    }

    /** Fixed full-cell glazing: it cannot become half a pane on a block update. */
    private static void carWindow(Canvas c, int x, int z, Direction outward, int corner) {
        c.set(x, 2, z, ModBlocks.CITY_CAR_WINDOW.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, outward).setValue(CityCarWindowBlock.CORNER, corner));
    }

    /** A three-by-five abandoned sedan with dimensional tyres and complete windows. */
    private static void buildCar(Canvas c, int cx, int cz, int palette) {
        Block body = carPaint(palette);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                    carWheel(c, cx + dx, cz + dz, dx < 0 ? Direction.WEST : Direction.EAST, palette);
                } else {
                    c.set(cx + dx, 1, cz + dz, body);
                }
                if (Math.abs(dz) <= 1) {
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1) c.set(cx + dx, 2, cz + dz, body);
                    else if (dx == 0 && dz == 0) c.set(cx, 2, cz, Blocks.GRAY_CARPET);
                    c.slab(cx + dx, 3, cz + dz, Blocks.SMOOTH_STONE_SLAB, false);
                }
            }
        }
        for (int side : new int[]{-1, 1})
            carWindow(c, cx + side, cz, side < 0 ? Direction.WEST : Direction.EAST, 0);
        carWindow(c, cx, cz - 1, Direction.NORTH, 0);
        carWindow(c, cx, cz + 1, Direction.SOUTH, 0);
        c.snow(cx, 2, cz - 2, 1);
        c.snow(cx, 2, cz + 2, 1);
        c.deco(cx, 1, cz - 3, ModBlocks.CITY_CAR_GRILLE.get(), Direction.NORTH);
        c.deco(cx, 1, cz + 3, ModBlocks.CITY_CAR_REAR.get(), Direction.SOUTH);
        for (int side : new int[]{-1, 1}) {
            c.deco(cx + side, 1, cz - 3, ModBlocks.CITY_CAR_HEADLIGHT.get(), Direction.NORTH);
            c.deco(cx + side, 1, cz + 3, ModBlocks.CITY_CAR_TAILLIGHT.get(), Direction.SOUTH);
            c.deco(cx + side * 2, 1, cz, ModBlocks.CITY_CAR_DOOR_DETAIL.get(),
                    side < 0 ? Direction.WEST : Direction.EAST);
        }
    }

    /** Taller box van and ambulance use the same hand-drawn wheels and fittings. */
    private static void buildVan(Canvas c, int cx, int cz, int palette) {
        buildCar(c, cx, cz, palette);
        Block body = carPaint(palette);
        c.clearAir(cx - 1, 3, cz - 1, cx + 1, 5, cz + 2);
        c.fill(cx - 1, 2, cz - 1, cx + 1, 3, cz + 2, body);
        c.clearAir(cx, 2, cz, cx, 3, cz + 1);
        for (int side : new int[]{-1, 1}) {
            Direction outward = side < 0 ? Direction.WEST : Direction.EAST;
            // The forward end bends across the front edge, closing the full
            // three-block windscreen instead of leaving empty corner halves.
            carWindow(c, cx + side, cz - 1, outward, side < 0 ? 2 : 1);
            carWindow(c, cx + side, cz, outward, 0);
            if (palette == 1) {
                // A painted insignia, not an emissive emergency beacon.
                c.deco(cx + side * 2, 2, cz + 1, ModBlocks.CITY_AMBULANCE_CROSS.get(),
                        side < 0 ? Direction.WEST : Direction.EAST);
            }
        }
        carWindow(c, cx, cz - 1, Direction.NORTH, 0);
        carWindow(c, cx, cz + 2, Direction.SOUTH, 0);
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 2; z++) {
                c.slab(x, 4, z, Blocks.SMOOTH_STONE_SLAB, false);
            }
        }
    }

    /** An unpowered flatbed truck with a reachable supply crate in its wooden bed. */
    private static void buildTruck(Canvas c, int cx, int cz) {
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                boolean wheel = Math.abs(dx) == 1 && Math.abs(dz) == 2;
                if (wheel) carWheel(c, cx + dx, cz + dz, dx < 0 ? Direction.WEST : Direction.EAST, dz > 0 ? 5 : 3);
                else c.set(cx + dx, 1, cz + dz, dz <= 0 ? Blocks.GREEN_TERRACOTTA : Blocks.SPRUCE_PLANKS);
                if (dz >= 1 && Math.abs(dx) == 1) c.set(cx + dx, 2, cz + dz, Blocks.SPRUCE_PLANKS);
                if (dz >= -2 && dz <= 0) {
                    if (Math.abs(dx) == 1 && dz != -1) c.set(cx + dx, 2, cz + dz, Blocks.GREEN_TERRACOTTA);
                    c.slab(cx + dx, 3, cz + dz, Blocks.SMOOTH_STONE_SLAB, false);
                }
            }
        }
        carWindow(c, cx, cz - 2, Direction.NORTH, 0);
        carWindow(c, cx, cz, Direction.SOUTH, 0);
        for (int side : new int[]{-1, 1})
            carWindow(c, cx + side, cz - 1, side < 0 ? Direction.WEST : Direction.EAST, 0);
        c.snow(cx, 2, cz - 3, 1);
        c.lootBox(cx, 2, cz + 2, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.barrel(cx, 2, cz + 1, Direction.UP);
        c.deco(cx, 1, cz - 4, ModBlocks.CITY_CAR_GRILLE.get(), Direction.NORTH);
        c.deco(cx, 1, cz + 4, ModBlocks.CITY_CAR_REAR.get(), Direction.SOUTH);
        for (int side : new int[]{-1, 1}) {
            c.deco(cx + side, 1, cz - 4, ModBlocks.CITY_CAR_HEADLIGHT.get(), Direction.NORTH);
            c.deco(cx + side, 1, cz + 4, ModBlocks.CITY_CAR_TAILLIGHT.get(), Direction.SOUTH);
            c.deco(cx + side * 2, 1, cz - 1, ModBlocks.CITY_CAR_DOOR_DETAIL.get(),
                    side < 0 ? Direction.WEST : Direction.EAST);
        }
    }
}
