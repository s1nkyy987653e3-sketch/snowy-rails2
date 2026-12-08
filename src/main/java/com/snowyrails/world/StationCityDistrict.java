package com.snowyrails.world;

import com.snowyrails.block.CityShopSignBlock;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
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
        c.supportDown(CityLayout.MIN_X, CityLayout.MIN_Z, CityLayout.MAX_X, CityLayout.MAX_Z,
                -1, 24, Blocks.STONE.defaultBlockState());
        buildStreets(c);
        for (Building building : CityLayout.buildings()) buildBuilding(c, building, coldRuins);
        buildGarageYard(c, coldRuins);
        buildStreetFurniture(c);
        // type 0: sedan, 1: van, 2: cargo truck. The white van by the
        // hospital is an abandoned ambulance, with no working lights or siren.
        for (int[] car : new int[][]{
                {13, -64, 0, 0}, {13, -42, 1, 0}, {13, -20, 2, 0}, {13, 4, 3, 1},
                {13, 26, 4, 0}, {13, 48, 1, 0}, {31, -62, 3, 0}, {31, -18, 0, 0},
                {31, 26, 2, 2}, {47, 48, 1, 1}}) {
            if (car[3] == 1) buildVan(c, car[0], car[1], car[2]);
            else if (car[3] == 2) buildTruck(c, car[0], car[1]);
            else buildCar(c, car[0], car[1], car[2]);
        }
        for (int[] p : new int[][]{{16, -55}, {33, -33}, {49, -11}, {16, 11}, {33, 33}, {49, 55}}) {
            c.spawnBandit(p[0], 1, p[1], p[0], 1, p[1], 14, 3);
        }
        // Nothing in this builder touches x <= 8, including rails and cables.
    }

    private static void clearNaturalSurface(Canvas c) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = CityLayout.MIN_X; x <= CityLayout.MAX_X; x++) {
            for (int z = CityLayout.MIN_Z; z <= CityLayout.MAX_Z; z++) {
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
                boolean along = nearAny(x, CityLayout.LONGITUDINAL_ROADS, 1);
                boolean across = nearAny(z, CityLayout.CROSS_STREETS, 1);
                boolean kerb = nearAny(x, CityLayout.LONGITUDINAL_ROADS, 2)
                        || nearAny(z, CityLayout.CROSS_STREETS, 2);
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
        // Zebra stripes are flush with the road, not collision-obstructing snow or carpets.
        for (int street : CityLayout.CROSS_STREETS) {
            for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                for (int side : new int[]{-1, 1}) {
                    for (int lane = -1; lane <= 1; lane++) {
                        c.set(avenue + lane, 0, street + side * 3, ModBlocks.CITY_ROAD_ZEBRA.get().defaultBlockState()
                                .setValue(TrainDecoBlock.FACING, Direction.NORTH));
                        c.set(avenue + side * 3, 0, street + lane, ModBlocks.CITY_ROAD_ZEBRA.get().defaultBlockState()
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
            c.fill(x0 + 1, fy + 1, b.z(), x1 - 1, fy + 3, b.z(), ModBlocks.DISTRICT_PLASTER_PLAIN.get());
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
        int x0 = b.minX(), x1 = b.maxX(), z = b.z();
        c.deco(x0 + 1, fy + 1, z + 1, ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST);
        if (floor == 0 && b.kind() == Kind.SCHOOL) {
            // Blackboard, pupils' desks and an accessible teacher's cabinet.
            c.fill(x1, fy + 2, z - 5, x1, fy + 3, z - 3, Blocks.GREEN_TERRACOTTA);
            c.set(x0 + 3, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            c.set(x0 + 3, fy + 1, z - 4, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.EAST));
            c.set(x0 + 5, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            c.lootBox(x1 - 1, fy + 1, z - 2, ModBlocks.DISTRICT_CABINET.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        } else if (floor == 0 && b.kind() == Kind.HOSPITAL) {
            bed(c, x1 - 2, fy + 1, z - 5, Direction.EAST);
            c.set(x0 + 3, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            c.deco(x1 - 1, fy + 1, z - 4, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
            c.lootBox(x1 - 1, fy + 1, z - 2, ModBlocks.DISTRICT_CABINET.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        } else if (floor == 0) {
            // Counter and stock sit along the walls; the whole middle aisle is open.
            c.set(x0 + 2, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            c.deco(x1 - 1, fy + 1, z - 4, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST);
            c.lootBox(x1 - 1, fy + 1, z - 5, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
            if (b.shop() == CityLayout.Shop.PHARMACY) c.set(x1 - 1, fy + 1, z - 2, Blocks.CAULDRON);
            else if (b.shop() == CityLayout.Shop.BREAD) c.deco(x0 + 2, fy + 2, z - 5, ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.EAST);
            else if (b.shop() == CityLayout.Shop.HARDWARE) c.deco(x0 + 2, fy + 2, z - 5, ModBlocks.TRAIN_TOOLBOX.get(), Direction.EAST);
        } else {
            // The school has an upstairs classroom/library; other upper floors
            // are apartments or a hospital ward. All retain a clear route to storage.
            if (b.kind() == Kind.SCHOOL) c.set(x0 + 4, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            else bed(c, x1 - 2, fy + 1, z - 5, Direction.EAST);
            c.set(x0 + 2, fy + 1, z - 5, ModBlocks.DISTRICT_TABLE.get());
            c.set(x0 + 2, fy + 1, z - 4, ModBlocks.DISTRICT_ARMCHAIR.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.EAST));
            if (floor == b.floors() - 1 && b.number() % 9 == 0) {
                c.bonusCrate(x1 - 1, fy + 1, z - 2, ModBlocks.DISTRICT_DRESSER.get(), Direction.WEST,
                        StationBuilder.buildBonusCacheForTier(3, false));
            } else {
                c.lootBox(x1 - 1, fy + 1, z - 2, ModBlocks.DISTRICT_DRESSER.get(), Direction.WEST,
                        floor == 1 || (floor + b.number()) % 3 == 0 ? RouteConstants.LOOT_STATION_3 : null);
            }
            if (b.kind() == Kind.SCHOOL) {
                c.deco(x1 - 1, fy + 1, z - 4, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST);
            } else if (b.kind() == Kind.HOSPITAL) {
                c.deco(x1 - 1, fy + 1, z - 4, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
            } else {
                // A small lived-in kitchen, not a stack of industrial loot crates.
                c.lootBox(x1 - 1, fy + 1, z - 4, ModBlocks.DISTRICT_FRIDGE_LOWER.get(), Direction.WEST, null);
                c.lootBox(x1 - 1, fy + 2, z - 4, ModBlocks.DISTRICT_FRIDGE_UPPER.get(), Direction.WEST, null);
                c.deco(x1 - 1, fy + 1, z - 3, ModBlocks.DISTRICT_SINK.get(), Direction.WEST);
                if (Math.floorMod(b.number() + floor, 2) == 0) {
                    Block sofa = b.number() % 3 == 0 ? ModBlocks.DISTRICT_SOFA_GREEN.get() : ModBlocks.DISTRICT_SOFA.get();
                    BlockState sofaState = sofa.defaultBlockState().setValue(TrainSofaBlock.FACING, Direction.WEST);
                    c.set(x1 - 1, fy + 1, z + 2, sofaState.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.LEFT));
                    c.set(x1 - 1, fy + 1, z + 1, sofaState.setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.RIGHT));
                }
                if (Math.floorMod(b.number() + floor, 3) == 0) wallCarpet(c, b, fy);
                if (Math.floorMod(b.number() * 3 + floor, 5) == 0) c.set(x0 + 1, fy + 3, z - 4, Blocks.COBWEB);
            }
        }
    }

    private static void wallCarpet(Canvas c, Building b, int fy) {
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
        BlockState foot = ModBlocks.DISTRICT_BED.get().defaultBlockState()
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

    private static void shopFront(Canvas c, Building b) {
        int x = b.minX(), signZ = b.shopDoorZ();
        Block trim = switch (b.kind()) {
            case SCHOOL -> Blocks.BLUE_TERRACOTTA;
            case HOSPITAL -> Blocks.WHITE_CONCRETE;
            case RESIDENCE -> switch (b.shop()) {
                case SIX, VEGETABLES -> Blocks.GREEN_TERRACOTTA;
                case PHARMACY -> Blocks.GREEN_CONCRETE;
                case YELLOW_BROWN -> Blocks.YELLOW_CONCRETE;
                case GROCER, BREAD -> Blocks.RED_TERRACOTTA;
                case HARDWARE -> Blocks.ORANGE_TERRACOTTA;
                default -> Blocks.BLUE_TERRACOTTA;
            };
        };
        for (int z = signZ - 1; z <= signZ + 1; z++) {
            c.set(x, 3, z, trim);
            c.slab(x - 1, 4, z, Blocks.SPRUCE_SLAB, true);
        }
        String[] name = switch (b.kind()) {
            case SCHOOL -> new String[]{"ШКОЛА № 3", "", "", ""};
            case HOSPITAL -> new String[]{"БОЛЬНИЦА", "ПРИЁМ", "", ""};
            case RESIDENCE -> switch (b.shop()) {
                case SIX -> new String[]{"ШЕСТЁРОЧКА", "ПРОДУКТЫ", "", ""};
                case PHARMACY -> new String[]{"АПТЕКА", "ЛЕКАРСТВА", "", ""};
                case YELLOW_BROWN -> new String[]{"ЖЁЛТОЕ", "КОРИЧНЕВОЕ", "", ""};
                case GROCER -> new String[]{"ГАСТРОНОМ", "ПРОДУКТЫ", "", ""};
                case BREAD -> new String[]{"ХЛЕБ", "ВЫПЕЧКА", "", ""};
                case HARDWARE -> new String[]{"ХОЗТОВАРЫ", "", "", ""};
                case NEWS -> new String[]{"КИОСК", "ГАЗЕТЫ", "", ""};
                case VEGETABLES -> new String[]{"ОВОЩИ", "ФРУКТЫ", "", ""};
                case NONE -> new String[]{"МАГАЗИН", "", "", ""};
            };
        };
        wallSign(c, x - 1, 3, signZ, Direction.WEST, name);
        // The two original fictional brands also have a larger illustrated,
        // two-piece board over the canopy. The real sign below stays readable.
        Block branded = b.shop() == CityLayout.Shop.SIX ? ModBlocks.CITY_SIX_SIGN.get()
                : b.shop() == CityLayout.Shop.YELLOW_BROWN ? ModBlocks.CITY_YELLOW_BROWN_SIGN.get() : null;
        if (branded != null) {
            for (int part = 0; part < 2; part++) {
                c.set(x - 1, 5, signZ - 1 + part, branded.defaultBlockState()
                        .setValue(TrainDecoBlock.FACING, Direction.WEST)
                        .setValue(CityShopSignBlock.RIGHT, part == 1));
            }
        }
        String[] entrance = switch (b.kind()) {
            case SCHOOL -> new String[]{"ШКОЛА № 3", "ГЛАВНЫЙ", "ВХОД", ""};
            case HOSPITAL -> new String[]{"БОЛЬНИЦА", "ПРИЁМНЫЙ", "ПОКОЙ", ""};
            case RESIDENCE -> new String[]{"ВОКЗАЛЬНАЯ", "ДОМ № " + b.number(), "ПОДЪЕЗД", ""};
        };
        wallSign(c, x - 1, 3, b.entryZ(), Direction.WEST, entrance);
        if (b.kind() == Kind.HOSPITAL) {
            // The cross remains readable on the light upper facade from the avenue.
            for (int dz = -1; dz <= 1; dz++) c.set(x, 7, signZ + dz, Blocks.RED_CONCRETE);
            c.set(x, 6, signZ, Blocks.RED_CONCRETE);
            c.set(x, 8, signZ, Blocks.RED_CONCRETE);
        }
    }

    private static void wallSign(Canvas c, int x, int y, int z, Direction facing, String[] lines) {
        BlockPos pos = new BlockPos(c.ox + x, c.by + y, c.oz + z);
        c.set(x, y, z, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing));
        if (c.level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = sign.getFrontText().setColor(DyeColor.WHITE);
            for (int i = 0; i < 4; i++) text = text.setMessage(i, Component.literal(lines[i]));
            sign.setText(text, true);
            sign.setChanged();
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
        c.deco(51, 1, -6, ModBlocks.TRAIN_TOOLBOX.get(), Direction.SOUTH);
        c.set(53, 1, -6, Blocks.CRAFTING_TABLE);
        c.lootBox(59, 1, -6, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.barrel(56, 1, -6, Direction.UP);
        wallSign(c, 52, 3, 1, Direction.SOUTH, new String[]{"ГСК", "ГАРАЖ № 1", "", ""});
        wallSign(c, 57, 3, 1, Direction.SOUTH, new String[]{"ГСК", "ГАРАЖ № 2", "", ""});
        coldRuins.add(c.box(x0, 1, z0, x1, 4, z1));
        buildKiosk(c, 50, 53, 4, 6, Direction.WEST, Blocks.BLUE_TERRACOTTA,
                new String[]{"КИОСК", "ПРЕССА", "", ""}, coldRuins);
        buildKiosk(c, 56, 59, 4, 6, Direction.SOUTH, Blocks.GREEN_TERRACOTTA,
                new String[]{"ОВОЩИ", "ФРУКТЫ", "", ""}, coldRuins);
        c.set(60, 1, 4, Blocks.CAULDRON);
        c.snow(60, 2, 4, 1);
    }

    private static void buildKiosk(Canvas c, int x0, int x1, int z0, int z1, Direction face,
                                   Block colour, String[] name, List<ShelterBox> coldRuins) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                c.set(x, 0, z, Blocks.STONE_BRICKS);
                c.slab(x, 4, z, Blocks.SMOOTH_STONE_SLAB, true);
                if (Math.floorMod(x + z, 3) == 0) c.snow(x, 5, z, 1);
                if (x == x0 || x == x1 || z == z0 || z == z1) {
                    for (int y = 1; y <= 3; y++) c.set(x, y, z, colour);
                }
            }
        }
        if (face == Direction.WEST) {
            c.clearAir(x0, 1, z0 + 1, x0, 2, z0 + 1);
            wallSign(c, x0 - 1, 3, z0 + 1, face, name);
            c.lootBox(x1 - 1, 1, z0 + 1, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
            c.setConn(x0 + 1, 2, z0, Blocks.GLASS_PANE);
        } else {
            c.clearAir(x0 + 1, 1, z1, x0 + 1, 2, z1);
            wallSign(c, x0 + 1, 3, z1 + 1, face, name);
            c.lootBox(x1 - 1, 1, z0 + 1, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
            c.setConn(x1, 2, z0 + 1, Blocks.GLASS_PANE);
        }
        coldRuins.add(c.box(x0, 1, z0, x1, 4, z1));
    }

    private static void buildStreetFurniture(Canvas c) {
        for (int street : CityLayout.CROSS_STREETS) {
            for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                // Signs face the direction of approaching traffic, not the house wall.
                roadSign(c, avenue + 2, street - 2, Direction.NORTH, ModBlocks.CITY_PEDESTRIAN_SIGN.get());
                if (Math.floorMod(street + avenue, 3) == 0) {
                    trafficSignal(c, avenue - 2, street + 2);
                } else {
                    roadSign(c, avenue - 2, street + 2, Direction.SOUTH, ModBlocks.CITY_STOP_SIGN.get());
                }
                if (Math.floorMod(street + avenue, 2) == 0) {
                    roadSign(c, avenue + 2, street + 2, Direction.SOUTH, ModBlocks.CITY_MAIN_ROAD_SIGN.get());
                }
            }
        }
        for (int row = 0; row < 7; row++) {
            int z = -66 + row * 22;
            streetLamp(c, 16, z + 6);
            if (row % 2 == 0) streetLamp(c, 45, z + 6);
            c.set(16, 1, z - 6, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
            if (row % 2 == 0) {
                c.set(17, 1, z + 6, Blocks.CAULDRON);
                c.snow(17, 2, z + 6, 1);
            } else {
                c.barrel(17, 1, z - 6, Direction.UP);
            }
            // Windswept snow remains at the kerbs, never in the building entrances.
            c.snow(17, 1, z + 8, 1 + row % 2);
        }
        c.set(10, 1, 0, Blocks.COBBLESTONE_WALL);
        c.set(10, 2, 0, Blocks.COBBLESTONE_WALL);
        wallSign(c, 9, 2, 0, Direction.WEST, new String[]{"СТАНЦИЯ 3", "ГОРОД", "", ""});
        c.coldCampfire(10, 1, -8, Direction.WEST);
        c.coldCampfire(29, 1, 19, Direction.EAST);
    }

    private static void streetLamp(Canvas c, int x, int z) {
        c.set(x, 1, z, Blocks.COBBLESTONE_WALL);
        for (int y = 2; y <= 5; y++) c.setConn(x, y, z, Blocks.IRON_BARS);
        c.slab(x + 1, 5, z, Blocks.POLISHED_BLACKSTONE_SLAB, true);
        c.set(x + 1, 4, z, Blocks.IRON_TRAPDOOR);
    }

    private static void roadSign(Canvas c, int x, int z, Direction facing, Block sign) {
        c.set(x, 1, z, Blocks.COBBLESTONE_WALL);
        c.setConn(x, 2, z, Blocks.IRON_BARS);
        c.set(x, 3, z, Blocks.IRON_BLOCK);
        c.deco(x + facing.getStepX(), 3, z + facing.getStepZ(), sign, facing);
    }

    private static void trafficSignal(Canvas c, int x, int z) {
        c.set(x, 1, z, Blocks.COBBLESTONE_WALL);
        for (int y = 2; y <= 3; y++) c.setConn(x, y, z, Blocks.IRON_BARS);
        c.set(x, 4, z, Blocks.BLACK_CONCRETE);
        c.slab(x, 5, z, Blocks.POLISHED_BLACKSTONE_SLAB, true);
        c.deco(x, 4, z + 1, ModBlocks.CITY_TRAFFIC_LIGHT.get(), Direction.SOUTH);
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

    /** A three-by-five abandoned sedan with dedicated tyre, lights, grille and door artwork. */
    private static void buildCar(Canvas c, int cx, int cz, int palette) {
        Block body = carPaint(palette);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean wheel = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                if (wheel) {
                    c.deco(cx + dx, 1, cz + dz, ModBlocks.CITY_CAR_WHEEL.get(), dx < 0 ? Direction.WEST : Direction.EAST);
                } else {
                    c.set(cx + dx, 1, cz + dz, body);
                }
                if (Math.abs(dz) <= 1) {
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1) c.set(cx + dx, 2, cz + dz, body);
                    else if (dx != 0 || dz != 0) c.setConn(cx + dx, 2, cz + dz, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
                    else c.set(cx, 2, cz, Blocks.GRAY_CARPET);
                    c.slab(cx + dx, 3, cz + dz, Blocks.SMOOTH_STONE_SLAB, true);
                    if (Math.floorMod(cx + cz + dx + dz, 3) == 0) c.snow(cx + dx, 4, cz + dz, 1);
                }
            }
        }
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
            c.setConn(cx + side, 2, cz - 1, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
            c.setConn(cx + side, 2, cz, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
            if (palette == 1) {
                // A painted insignia, not an emissive emergency beacon.
                c.deco(cx + side * 2, 2, cz + 1, ModBlocks.CITY_AMBULANCE_CROSS.get(),
                        side < 0 ? Direction.WEST : Direction.EAST);
            }
        }
        c.setConn(cx, 2, cz - 1, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
        c.setConn(cx, 2, cz + 2, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 2; z++) {
                c.slab(x, 4, z, Blocks.SMOOTH_STONE_SLAB, true);
                if (Math.floorMod(x + z, 3) == 0) c.snow(x, 5, z, 1);
            }
        }
    }

    /** An unpowered flatbed truck with a reachable supply crate in its wooden bed. */
    private static void buildTruck(Canvas c, int cx, int cz) {
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                boolean wheel = Math.abs(dx) == 1 && Math.abs(dz) == 2;
                if (wheel) c.deco(cx + dx, 1, cz + dz, ModBlocks.CITY_CAR_WHEEL.get(),
                        dx < 0 ? Direction.WEST : Direction.EAST);
                else c.set(cx + dx, 1, cz + dz, dz <= 0 ? Blocks.GREEN_TERRACOTTA : Blocks.SPRUCE_PLANKS);
                if (dz >= 1 && Math.abs(dx) == 1) c.set(cx + dx, 2, cz + dz, Blocks.SPRUCE_PLANKS);
                if (dz >= -2 && dz <= 0) {
                    if (Math.abs(dx) == 1 && dz != 0) c.set(cx + dx, 2, cz + dz, Blocks.GREEN_TERRACOTTA);
                    else if (dx != 0 || dz == -2) c.setConn(cx + dx, 2, cz + dz, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
                    c.slab(cx + dx, 3, cz + dz, Blocks.SMOOTH_STONE_SLAB, true);
                    if (Math.floorMod(dx + dz, 3) == 0) c.snow(cx + dx, 4, cz + dz, 1);
                }
            }
        }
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
