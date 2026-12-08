package com.snowyrails.world;

import com.snowyrails.block.StationElevatorDoorBlock;
import com.snowyrails.block.StationFloorPlaqueBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.StationBuilder.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Station 1's station-to-street-to-home sequence. Coordinates are relative to the
 * rail bed and station centre, so the power line and both rails remain untouched.
 * The old four-storey station remains intact in worlds where it was already built.
 */
final class StationOneDistrict {
    static final int FLOORS = 14;
    static final int FLOOR_HEIGHT = 4;
    static final int BASE = -3;
    static final int ROOF = BASE + FLOORS * FLOOR_HEIGHT;
    static final int X_FRONT = 36, X_BACK = 57, Z_FRONT = -20, Z_BACK = 20;
    private static final int[] APARTMENT_CENTRES = {-15, -5, 5, 15};
    private static final int FAST = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private StationOneDistrict() { }

    static void build(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x141A5701L);
        // Clear only the actual construction footprint and only up to the existing
        // surface. In particular, never level the hills behind the building.
        clearOccupied(c, 5, -25, 58, 25, BASE + 1, ROOF + 7);
        c.supportDown(5, -24, 10, 24, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        c.supportDown(11, -24, 35, 24, BASE - 1, 24, Blocks.COBBLESTONE.defaultBlockState());
        c.supportDown(X_FRONT, Z_FRONT, X_BACK, Z_BACK, BASE - 1, 32, Blocks.COBBLESTONE.defaultBlockState());
        buildPlatform(c);
        buildRampAndParking(c);
        buildApartmentBlock(c);
        coldRuins.add(c.box(X_FRONT, BASE + 1, Z_FRONT, X_BACK, ROOF + 3, Z_BACK));
        // A moderate encounter count across the 14 floors, not one enemy per apartment.
        for (int fl : new int[]{0, 1, 3, 5, 7, 9, 11, 13}) {
            int fy = BASE + fl * FLOOR_HEIGHT;
            c.spawnBandit(43, fy + 1, fl % 2 == 0 ? 10 : -17,
                    43, fy + 1, fl % 2 == 0 ? 8 : -15, 10, fl == 13 ? 2 : 1);
        }
        // Do not erase rails when construction finishes, including old worlds where
        // a rail was already missing before a not-yet-built station is streamed.
        c.ensureTrackCorridorClear(-34, 34);
    }

    private static void clearOccupied(Canvas c, int x0, int z0, int x1, int z1, int minDy, int maxDy) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int wx = c.ox + x, wz = c.oz + z;
                int top = Math.min(c.by + maxDy + 1, c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz));
                for (int y = Math.max(c.level.getMinBuildHeight() + 2, c.by + minDy);
                     y < top && y < c.level.getMaxBuildHeight() - 1; y++) {
                    p.set(wx, y, wz);
                    if (!c.level.getBlockState(p).isAir()) c.level.setBlock(p, Blocks.AIR.defaultBlockState(), FAST);
                }
            }
        }
    }

    private static void buildPlatform(Canvas c) {
        for (int z = -24; z <= 24; z++) {
            for (int x = 5; x <= 10; x++) {
                BlockState surface = x == 5 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                        : (c.rng.nextFloat() < 0.2F ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : c.grimeFloor());
                c.set(x, 0, z, surface);
                if (x == 10 && Math.abs(z) > 5 && c.rng.nextFloat() < 0.16F) c.snow(x, 1, z, 1);
            }
        }
        // Two three-seat timber benches; every individual segment is right-click sittable.
        for (int z : new int[]{-17, -16, -15, 14, 15, 16}) {
            c.set(8, 1, z, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
        }
        c.set(7, 1, -6, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        c.slab(6, 1, -7, Blocks.COBBLESTONE_SLAB, false);
        c.slab(8, 1, -7, Blocks.COBBLESTONE_SLAB, false);
        c.barrel(9, 1, -19, Direction.UP);
        // A real weathered station name board faces the arriving train.
        c.set(10, 1, 9, Blocks.COBBLESTONE_WALL);
        c.set(10, 2, 9, Blocks.COBBLESTONE_WALL);
        c.deco(9, 2, 9, ModBlocks.DISTRICT_STATION_SIGN.get(), Direction.WEST);
        c.snow(10, 3, 9, 1);
    }

    private static void buildRampAndParking(Canvas c) {
        // Retaining wall and a broad, unobstructed four-step descent toward the house.
        for (int x = 11; x <= 14; x++) {
            for (int z = -24; z <= 24; z++) {
                if (Math.abs(z) <= 3) continue;
                for (int y = BASE; y <= 0; y++) {
                    c.set(x, y, z, (Math.floorMod(x + z + y, 11) == 0)
                            ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                }
                if (Math.floorMod(z + x, 9) == 0) c.snow(x, 1, z, 1);
            }
        }
        for (int step = 0; step < 4; step++) {
            int x = 11 + step, dy = -step;
            for (int z = -2; z <= 2; z++) {
                for (int y = BASE; y < dy; y++) c.set(x, y, z, Blocks.STONE_BRICKS);
                c.stair(x, dy, z, Blocks.STONE_BRICK_STAIRS, Direction.WEST, false);
                c.clearAir(x, dy + 1, z, x, 3, z);
            }
            for (int z : new int[]{-3, 3}) {
                for (int y = BASE; y < dy; y++) c.set(x, y, z, Blocks.STONE_BRICKS);
                c.set(x, dy, z, Blocks.STONE_BRICKS);
                c.setConn(x, dy + 1, z, Blocks.IRON_BARS);
            }
        }

        for (int x = 15; x <= 34; x++) {
            for (int z = -24; z <= 24; z++) {
                // Thin stripes are part of the asphalt top texture, with some missing
                // sections and snow, rather than solid white blocks or raised carpet.
                boolean bayLine = (x >= 16 && x <= 23 || x >= 26 && x <= 33)
                        && (z == -21 || z == -15 || z == -9 || z == 9 || z == 15 || z == 21);
                float r = c.rng.nextFloat();
                if (bayLine && r < 0.83F) {
                    c.set(x, BASE, z, ModBlocks.DISTRICT_PARKING_LINE.get());
                } else if (Math.abs(z) > 4 && r > 0.97F) {
                    c.set(x, BASE, z, Blocks.PACKED_ICE);
                } else {
                    c.set(x, BASE, z, ModBlocks.DISTRICT_ASPHALT.get());
                }
                if (Math.abs(z) > 4 && c.rng.nextFloat() < 0.07F) c.snow(x, BASE + 1, z, 1);
            }
        }
        // An open, snow-free route from the steps across the car park to the entry.
        for (int x = 15; x <= 35; x++) {
            for (int z = -2; z <= 2; z++) {
                c.set(x, BASE, z, x == 35 ? Blocks.CRACKED_STONE_BRICKS : ModBlocks.DISTRICT_ASPHALT.get());
                c.clearAir(x, BASE + 1, z, x, BASE + 2, z);
            }
        }
        // Cars face across the bays; all are outside the central pedestrian route.
        car(c, 19, -18, Blocks.LIGHT_BLUE_TERRACOTTA, true);
        car(c, 29, -18, Blocks.WHITE_TERRACOTTA, false);
        car(c, 19, -12, Blocks.BROWN_TERRACOTTA, true);
        car(c, 29, 12, Blocks.RED_TERRACOTTA, false);
        car(c, 19, 18, Blocks.LIGHT_GRAY_TERRACOTTA, false);
        car(c, 29, 18, Blocks.YELLOW_TERRACOTTA, true);
        c.lootBox(23, BASE + 1, 22, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_RUINED_HOUSE);
        c.set(25, BASE + 1, -22, Blocks.CAULDRON);
        c.snow(25, BASE + 2, -22, 1);
    }

    private static void car(Canvas c, int x, int z, Block body, boolean damaged) {
        StationSetpieces.buildAbandonedCar(c, x, BASE, z, false, body);
        if (damaged) {
            // Missing side glass, a lost wheel and a rusted-through panel.
            c.set(x, BASE + 2, z - 1, Blocks.AIR);
            c.set(x - 1, BASE + 1, z + 1, Blocks.AIR);
            c.set(x + 1, BASE + 1, z, Blocks.BROWN_TERRACOTTA);
            c.snow(x + 1, BASE + 2, z, 1);
        }
    }

    private static void buildApartmentBlock(Canvas c) {
        for (int floor = 0; floor < FLOORS; floor++) {
            int fy = BASE + floor * FLOOR_HEIGHT;
            buildFloor(c, floor, fy);
        }
        buildRoof(c);
        // Install stairs after all floors and roof so no later slab can seal a flight.
        buildStairwell(c);
        addCollapsedCeilings(c);
        buildEntrance(c);
    }

    private static void buildFloor(Canvas c, int floor, int fy) {
        for (int x = X_FRONT; x <= X_BACK; x++) {
            for (int z = Z_FRONT; z <= Z_BACK; z++) {
                boolean edge = x == X_FRONT || x == X_BACK || z == Z_FRONT || z == Z_BACK;
                BlockState material = edge ? ModBlocks.DISTRICT_PANEL.get().defaultBlockState()
                        : x >= 46 && (Math.floorMod(z + floor, 13) != 0)
                                ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
                c.set(x, fy, z, material);
            }
        }
        // Repeating horizontal floor bands, panel seams and irregular frost damage.
        for (int y = fy + 1; y <= fy + 3; y++) {
            for (int z = Z_FRONT; z <= Z_BACK; z++) {
                c.set(X_FRONT, y, z, exterior(c, floor, z, y - fy));
                c.set(X_BACK, y, z, exterior(c, floor, z + 3, y - fy));
            }
            for (int x = X_FRONT + 1; x < X_BACK; x++) {
                c.set(x, y, Z_FRONT, exterior(c, floor, x, y - fy));
                c.set(x, y, Z_BACK, exterior(c, floor, x + 2, y - fy));
            }
        }
        for (int z = -17; z <= 16; z += 6) {
            if (!(floor == 0 && Math.abs(z) <= 2)) brokenWindow(c, X_FRONT, fy + 2, z, true);
            brokenWindow(c, X_BACK, fy + 2, z, true);
        }
        for (int x = 39; x <= 54; x += 5) {
            brokenWindow(c, x, fy + 2, Z_FRONT, false);
            brokenWindow(c, x, fy + 2, Z_BACK, false);
        }
        if (floor > 0) buildBalconies(c, floor, fy);

        // A 3-wide longitudinal corridor. The open left portion contains the
        // switchback landing; the right side is split into four apartments.
        for (int z = -19; z <= 19; z++) {
            boolean stair = z >= -13 && z <= -9;
            boolean entry = Math.abs(z) <= 2;
            for (int y = fy + 1; y <= fy + 3; y++) {
                if (!stair && !entry) c.set(41, y, z, ModBlocks.DISTRICT_PLASTER.get());
                c.set(45, y, z, ModBlocks.DISTRICT_PLASTER.get());
            }
        }
        for (int z : new int[]{-16, -6, 6, 14}) c.clearAir(41, fy + 1, z, 41, fy + 2, z);
        for (int z : new int[]{-10, 0, 10}) {
            for (int x = 46; x <= 56; x++) {
                for (int y = fy + 1; y <= fy + 3; y++) {
                    c.set(x, y, z, (x + floor) % 6 == 0 ? Blocks.CRACKED_STONE_BRICKS : ModBlocks.DISTRICT_PLASTER.get());
                }
            }
        }
        for (int room = 0; room < APARTMENT_CENTRES.length; room++) {
            int zc = APARTMENT_CENTRES[room];
            c.clearAir(45, fy + 1, zc, 45, fy + 2, zc);
            // Within each apartment, a kitchen and a living/sleeping room are
            // divided by a wall with a permanently accessible opening.
            for (int z = zc - 4; z <= zc + 4; z++) {
                for (int y = fy + 1; y <= fy + 3; y++) c.set(51, y, z, ModBlocks.DISTRICT_PLASTER.get());
            }
            c.clearAir(51, fy + 1, zc, 51, fy + 2, zc);
            furnishApartment(c, floor, room, fy, zc);
        }
        // A full 2x2 rusted lift face: no moving door, open shaft, button or redstone.
        for (int i = 0; i < 2; i++) {
            for (int up = 0; up < 2; up++) {
                c.set(45, fy + 1 + up, -2 + i, ModBlocks.DISTRICT_ELEVATOR.get().defaultBlockState()
                        .setValue(StationElevatorDoorBlock.FACING, Direction.WEST)
                        .setValue(StationElevatorDoorBlock.RIGHT, i != 0)
                        .setValue(StationElevatorDoorBlock.UPPER, up != 0));
            }
        }
        c.deco(44, fy + 2, -3, ModBlocks.DISTRICT_ELEVATOR_PANEL.get(), Direction.WEST);
        c.set(44, fy + 2, 3, ModBlocks.DISTRICT_FLOOR_SIGN.get().defaultBlockState()
                .setValue(StationFloorPlaqueBlock.FACING, Direction.WEST)
                .setValue(StationFloorPlaqueBlock.FLOOR, floor + 1));
        c.deco(42, fy + 2, 4, ModBlocks.DISTRICT_EXIT_SIGN.get(), Direction.EAST);
        if ((floor % 4) == 0) {
            // Warm orange fires in a side room, never in the main stair path.
            c.set(38, fy + 1, 6, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        } else if (floor == 2 || floor == 7 || floor == 11) {
            // Other fires are the existing one-use, initially unlit station campfires.
            c.coldCampfire(39, fy + 1, 14, Direction.NORTH);
        }
        if (floor % 3 == 0) {
            c.deco(35, fy + 3, -18, ModBlocks.TRAIN_ICICLES.get(), Direction.WEST);
            c.deco(58, fy + 3, 18, ModBlocks.TRAIN_ICICLES.get(), Direction.EAST);
        }
    }

    private static BlockState exterior(Canvas c, int floor, int along, int y) {
        if (Math.floorMod(along + floor * 3, 13) == 0 || c.rng.nextFloat() < 0.10F) {
            return ModBlocks.DISTRICT_PANEL_CRACKED.get().defaultBlockState();
        }
        return Math.floorMod(along, 6) == 0 || y == 1 && floor % 4 == 0
                ? Blocks.GRAY_CONCRETE.defaultBlockState() : ModBlocks.DISTRICT_PANEL.get().defaultBlockState();
    }

    private static void brokenWindow(Canvas c, int x, int y, int z, boolean alongZ) {
        int x2 = x + (alongZ ? 0 : 1), z2 = z + (alongZ ? 1 : 0);
        c.clearAir(x, y, z, x2, y + 1, z2);
        if (c.rng.nextFloat() < 0.75F) c.setConn(x, y, z, Blocks.GLASS_PANE);
        if (c.rng.nextFloat() < 0.47F) c.setConn(x2, y + 1, z2, Blocks.GLASS_PANE);
        if (c.rng.nextFloat() < 0.12F) c.set(x2, y, z2, Blocks.SPRUCE_SLAB);
    }

    private static void buildBalconies(Canvas c, int floor, int fy) {
        // Shallow, broken iron-railed balconies make the track-facing panel block
        // recognisable from a distance; the entry canopy and path remain below them.
        for (int z : new int[]{-5, 13}) {
            for (int dz = -1; dz <= 2; dz++) {
                for (int x = 34; x <= 35; x++) c.slab(x, fy, z + dz, Blocks.STONE_BRICK_SLAB, true);
                if (Math.floorMod(floor + dz + z, 5) != 0) c.setConn(34, fy + 1, z + dz, Blocks.IRON_BARS);
            }
            c.setConn(35, fy + 1, z - 1, Blocks.IRON_BARS);
            c.setConn(35, fy + 1, z + 2, Blocks.IRON_BARS);
            c.clearAir(X_FRONT, fy + 1, z, X_FRONT, fy + 2, z);
            if (floor % 3 == 0) c.snow(35, fy + 1, z + 1, 1);
        }
    }

    private static void furnishApartment(Canvas c, int floor, int room, int fy, int z) {
        // Scuffed enamel refrigerator and counters in every kitchen.
        c.deco(49, fy + 1, z - 2, ModBlocks.DISTRICT_FRIDGE_LOWER.get(), Direction.WEST);
        c.deco(49, fy + 2, z - 2, ModBlocks.DISTRICT_FRIDGE_UPPER.get(), Direction.WEST);
        c.deco(48, fy + 1, z - 2, ModBlocks.TRAIN_COUNTER.get(), Direction.WEST);
        c.deco(47, fy + 1, z - 2, ModBlocks.TRAIN_SINK.get(), Direction.WEST);
        if ((floor + room) % 2 == 0) {
            c.set(50, fy + 1, z - 2, Blocks.FURNACE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.WEST));
        } else {
            c.set(50, fy + 1, z - 2, Blocks.BARREL);
        }
        c.set(48, fy + 1, z + 2, ModBlocks.TRAIN_TABLE.get());
        if (!(floor == FLOORS - 1 && room == 3)) {
            c.set(49, fy + 1, z + 2, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
        }
        // Faded, functional modular sofa and two-part bed in the living room.
        c.set(56, fy + 1, z - 2, ModBlocks.DISTRICT_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST).setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.RIGHT));
        c.set(56, fy + 1, z - 1, ModBlocks.DISTRICT_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST).setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.LEFT));
        BlockState foot = ModBlocks.DISTRICT_BED.get().defaultBlockState()
                .setValue(TrainBedBlock.FACING, Direction.EAST).setValue(TrainBedBlock.PART, BedPart.FOOT)
                .setValue(TrainBedBlock.OCCUPIED, false);
        c.set(54, fy + 1, z + 2, foot);
        c.set(55, fy + 1, z + 2, foot.setValue(TrainBedBlock.PART, BedPart.HEAD));
        if ((floor + room) % 2 == 0) c.set(53, fy + 1, z - 3, ModBlocks.TRAIN_TABLE.get());
        else c.deco(56, fy + 1, z + 3, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST);
        if ((floor + room) % 3 == 0) c.set(52, fy + 3, z + 3, Blocks.COBWEB);
        if ((floor + room) % 4 == 0) c.snow(55, fy + 1, z + 3, 1);
        // One station-tier container per floor, plus occasional extra finds.
        if (room == Math.floorMod(floor, 4) || (room == 0 && floor % 2 == 0)) {
            c.lootBox(47, fy + 1, z + 2, (floor % 3 == 0 ? ModBlocks.TRAIN_LOCKER : ModBlocks.TRAIN_CRATE).get(),
                    Direction.EAST, RouteConstants.LOOT_STATION_1);
        }
        if (floor == FLOORS - 1 && room == 3) {
            c.bonusCrate(49, fy + 1, z + 2, ModBlocks.TRAIN_CRATE.get(), Direction.EAST,
                    StationBuilder.buildBonusCacheForTier(1, true));
        }
    }

    private static void buildRoof(Canvas c) {
        for (int x = X_FRONT; x <= X_BACK; x++) {
            for (int z = Z_FRONT; z <= Z_BACK; z++) {
                boolean edge = x == X_FRONT || x == X_BACK || z == Z_FRONT || z == Z_BACK;
                c.set(x, ROOF, z, edge ? ModBlocks.DISTRICT_PANEL.get() : Blocks.ANDESITE);
                if (edge) c.set(x, ROOF + 1, z, ModBlocks.DISTRICT_PANEL_CRACKED.get());
                else if (x > 45 && c.rng.nextFloat() < 0.40F) c.snow(x, ROOF + 1, z, 1);
            }
        }
        c.roofBeacon(37, ROOF + 1, -19);
        c.roofBeacon(37, ROOF + 1, 19);
        for (int z : new int[]{-2, 12}) {
            c.fill(51, ROOF + 1, z, 52, ROOF + 2, z + 1, Blocks.STONE_BRICKS);
            c.slab(51, ROOF + 3, z, Blocks.STONE_BRICK_SLAB, false);
        }
        for (int dy = 1; dy <= 5; dy++) c.setConn(55, ROOF + dy, -15, Blocks.IRON_BARS);
        c.set(55, ROOF + 6, -15, Blocks.LIGHTNING_ROD);
    }

    private static void buildStairwell(Canvas c) {
        for (int floor = 0; floor < FLOORS; floor++) {
            int fy = BASE + floor * FLOOR_HEIGHT;
            // 2-wide straight flight, upper landing at x=42, return lane z=-10.
            for (int step = 0; step < FLOOR_HEIGHT; step++) {
                int x = 38 + step, y = fy + 1 + step;
                for (int z = -12; z <= -11; z++) {
                    c.clearAir(x, y, z, x, y + 3, z);
                    c.stair(x, y, z, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
                }
            }
            c.fill(42, fy + FLOOR_HEIGHT, -12, 42, fy + FLOOR_HEIGHT, -10, Blocks.SMOOTH_STONE);
            for (int x = 37; x <= 42; x++) {
                c.set(x, fy + FLOOR_HEIGHT, -10, Blocks.SMOOTH_STONE);
                c.clearAir(x, fy + FLOOR_HEIGHT + 1, -10, x, fy + FLOOR_HEIGHT + 2, -10);
            }
            c.set(37, fy + FLOOR_HEIGHT, -11, Blocks.SMOOTH_STONE);
            c.set(37, fy + FLOOR_HEIGHT, -12, Blocks.SMOOTH_STONE);
            c.clearAir(37, fy + FLOOR_HEIGHT + 1, -12, 37, fy + FLOOR_HEIGHT + 2, -11);
        }
    }

    private static void addCollapsedCeilings(Canvas c) {
        for (int floor : new int[]{2, 5, 8, 11}) {
            int fy = BASE + floor * FLOOR_HEIGHT;
            // Damage is confined to the rear rooms, away from doors and staircase.
            c.clearAir(52, fy + 4, -12, 53, fy + 4, -12);
            c.slab(52, fy + 1, -12, Blocks.COBBLESTONE_SLAB, false);
            c.slab(53, fy + 1, -12, Blocks.ANDESITE_SLAB, false);
            c.set(54, fy + 3, -11, Blocks.COBWEB);
        }
    }

    private static void buildEntrance(Canvas c) {
        // The two leaves are already open, making the station -> parking -> lobby
        // route legible even in low light and never sealing the entrance.
        c.clearAir(X_FRONT, BASE + 1, -1, X_FRONT, BASE + 2, 0);
        c.doubleDoorOpen(X_FRONT, BASE + 1, -1, Direction.EAST, Blocks.SPRUCE_DOOR, true, true);
        for (int z = -3; z <= 3; z++) {
            c.slab(35, 1, z, Blocks.STONE_BRICK_SLAB, true);
            c.slab(34, 1, z, Blocks.STONE_BRICK_SLAB, true);
            if (Math.floorMod(z, 2) == 0) c.snow(34, 2, z, 1);
        }
        for (int z : new int[]{-3, 3}) {
            for (int y = BASE + 1; y <= 0; y++) c.setConn(34, y, z, Blocks.IRON_BARS);
        }
        c.deco(35, 0, 3, ModBlocks.DISTRICT_ENTRY_SIGN.get(), Direction.WEST);
    }
}
