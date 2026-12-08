package com.snowyrails.world;

import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.StationBuilder.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Large handcrafted procedural setpieces introduced in Snowy Rails 0.9.0:
 * <ul>
 *   <li>Station 1 — <b>Four-Story Block</b> («Четырёхэтажка», Z=5000): branching corridors, ~32 rooms,
 *       2 stairwells to rooftop, bandits &amp; medium-tier loot right beside the tracks.</li>
 *   <li>Station 2 — <b>Abandoned Village</b> («Заброшенная деревня», Z=10000): 10 ruined houses
 *       (5 left, 5 right) placed chaotically (non-grid) with mixed headings &amp; 4 true 45° diagonal houses.</li>
 *   <li>Station 3 — <b>Dead City</b> («Мёртвый город», Z=15000): railway slicing through a ruined Soviet city
 *       with asphalt avenues, 2 rail crossings, crosswalk zebras, traffic lights, road signs, 9 abandoned cars/trucks,
 *       5 varied panel/brick Khrushchyovkas, and 2 garage cooperatives.</li>
 *   <li>Station 4 — <b>Covered Safe Depot</b> («Депо», Z=20000): huge heated roofed railway depot that the
 *       entire 4-car train drives inside! Barricades, guard towers, 3 diesel generators with lighting,
 *       lit campfires, survivor tents &amp; canteen, 7 peaceful residents, and 3 interactive barter traders.</li>
 *   <li>4 roadside Plains micro-structures (shacks, derailed minecarts, rubble+fences, abandoned cars).</li>
 * </ul>
 */
final class StationSetpieces {
    private StationSetpieces() {
    }

    // ==================== STATION 1: «ЧЕТЫРЁХЭТАЖКА» (Z = 5000, DANGEROUS ZONE) ====================

    static void buildStation1FourStory(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x11004F01L);

        // Prepare the platform and building separately, not a wide surrounding rectangle.
        // Leave the snow behind and beyond the four-story block undisturbed.
        c.clearAir(5, 1, -22, 8, 12, 22);
        c.clearAir(9, 1, -17, 26, 24, 17);
        c.supportDown(5, -22, 8, 22, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        c.supportDown(9, -16, 25, 16, -2, 24, Blocks.COBBLESTONE.defaultBlockState());
        for (int z = -22; z <= 22; z++) {
            for (int x = 5; x <= 8; x++) {
                c.set(x, 0, z, x == 5 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : c.grimeFloor());
                if (x >= 7 && c.rng.nextFloat() < 0.35F) {
                    c.snow(x, 1, z, 1 + c.rng.nextInt(2));
                }
            }
        }
        // Subtle cracked platform benches & barrels
        c.stair(6, 1, -18, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.stair(6, 1, 18, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.barrel(7, 1, -19, Direction.UP);
        c.barrel(7, 1, 19, Direction.UP);
        c.coldCampfire(7, 1, 0, Direction.WEST);

        // Large 4-story abandoned Soviet building right next to the tracks (17 deep x 33 long x 4 stories!)
        int x0 = 9;
        int x1 = 25;
        int z0 = -16;
        int z1 = 16;
        int floors = 4;
        int floorH = 4;
        int roofY = floors * floorH; // dy = 16

        // Solid foundation
        c.fill(x0, -1, z0, x1, 0, z1, Blocks.STONE_BRICKS);

        int[] stairZs = {-10, 10}; // Two full stairwells (North & South entrances!)
        int corrX0 = 16;           // Long central corridor running North-South on every floor
        int corrX1 = 18;

        for (int fl = 0; fl < floors; fl++) {
            int fy = fl * floorH;

            // Floor slab
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    boolean border = (x == x0 || x == x1 || z == z0 || z == z1);
                    if (border) {
                        c.set(x, fy, z, Blocks.GRAY_CONCRETE);
                    } else {
                        c.set(x, fy, z, fl == 0 ? c.grimeFloor() : Blocks.ANDESITE.defaultBlockState());
                    }
                }
            }

            // Perimeter walls (prefab grey concrete panels + vertical joint stripes + dark brick trim)
            for (int y = fy + 1; y <= fy + floorH - 1; y++) {
                for (int z = z0; z <= z1; z++) {
                    boolean joint = (z == z0 || z == z1 || Math.floorMod(z - z0, 4) == 0);
                    BlockState wst = joint ? Blocks.GRAY_CONCRETE.defaultBlockState() : c.panelBlock();
                    c.set(x0, y, z, wst);
                    c.set(x1, y, z, wst);
                }
                for (int x = x0 + 1; x < x1; x++) {
                    boolean joint = Math.floorMod(x - x0, 4) == 0;
                    BlockState sst = joint ? Blocks.GRAY_CONCRETE.defaultBlockState() : c.panelBlock();
                    c.set(x, y, z0, sst);
                    c.set(x, y, z1, sst);
                }
            }

            // Broken / boarded exterior windows on all 4 facades
            for (int z = z0 + 2; z <= z1 - 2; z += 4) {
                boolean isEntryZ = (fl == 0 && (Math.abs(z - stairZs[0]) <= 1 || Math.abs(z - stairZs[1]) <= 1));
                if (!isEntryZ) {
                    carveBleakWindow(c, x0, fy + 2, z, false);
                }
                carveBleakWindow(c, x1, fy + 2, z, false);
            }
            for (int x = x0 + 2; x <= x1 - 2; x += 4) {
                if (x >= corrX0 && x <= corrX1) {
                    carveBleakWindow(c, x, fy + 2, z0, true);
                    carveBleakWindow(c, x, fy + 2, z1, true);
                } else {
                    carveBleakWindow(c, x, fy + 2, z0, true);
                    carveBleakWindow(c, x, fy + 2, z1, true);
                }
            }

            // Central corridor walls (x = corrX0 - 1 = 15 and x = corrX1 + 1 = 19)
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                boolean inNorthHall = (z >= -12 && z <= -9);
                boolean inSouthHall = (z >= 9 && z <= 12);
                for (int y = fy + 1; y <= fy + 3; y++) {
                    if (!inNorthHall && !inSouthHall) {
                        c.set(corrX0 - 1, y, z, c.panelBlock());
                    }
                    c.set(corrX1 + 1, y, z, c.panelBlock());
                }
            }

            // West wing cross-partitions -> 4 distinct rooms/apartments beside the 2 stairwells
            int[] westSplits = {-13, -8, -2, 3, 8, 13};
            for (int wz : westSplits) {
                for (int x = x0 + 1; x <= corrX0 - 2; x++) {
                    for (int y = fy + 1; y <= fy + 3; y++) {
                        c.set(x, y, wz, Blocks.LIGHT_GRAY_CONCRETE);
                    }
                }
            }
            // Doorways & blasted wall breaches into West wing rooms
            int[] westRoomCenters = {-14, -5, 0, 5, 14};
            for (int rz : westRoomCenters) {
                if (rz > z0 && rz < z1) {
                    c.clearAir(corrX0 - 1, fy + 1, rz, corrX0 - 1, fy + 2, rz);
                }
            }
            // Connecting breach between middle rooms for flanking routes!
            c.clearAir(12, fy + 1, -2, 13, fy + 2, -2);
            c.clearAir(11, fy + 1, 3, 12, fy + 2, 3);
            if (fl % 2 == 1) {
                c.clearAir(13, fy + 1, -13, 13, fy + 2, -13);
            }

            // East wing cross-partitions -> 6 distinct branching rooms on every floor!
            int[] eastSplits = {-11, -6, -1, 4, 10};
            for (int ez : eastSplits) {
                for (int x = corrX1 + 2; x <= x1 - 1; x++) {
                    for (int y = fy + 1; y <= fy + 3; y++) {
                        c.set(x, y, ez, Blocks.LIGHT_GRAY_CONCRETE);
                    }
                }
            }
            // Doorways from central corridor into East wing rooms + internal apartment loops
            int[] eastDoorZs = {-14, -9, -4, 1, 7, 13};
            for (int dz : eastDoorZs) {
                c.clearAir(corrX1 + 1, fy + 1, dz, corrX1 + 1, fy + 2, dz);
            }
            // Secondary interior connecting doorways between adjacent East rooms (makes maze-like layout!)
            for (int ez : eastSplits) {
                if (c.rng.nextFloat() < 0.72F) {
                    int bx = 21 + c.rng.nextInt(3);
                    c.clearAir(bx, fy + 1, ez, bx, fy + 2, ez);
                }
            }
            // Partial sub-room bathroom/closet dividers in larger East rooms
            for (int y = fy + 1; y <= fy + 3; y++) {
                c.set(22, y, 6, Blocks.STONE_BRICKS);
                c.set(22, y, 8, Blocks.STONE_BRICKS);
                c.set(22, y, -9, Blocks.STONE_BRICKS);
            }

            // Occasional collapsed ceiling hole on upper floors (adds vertical tension without blocking stairs!)
            if (fl >= 2) {
                int hx = fl == 2 ? 21 : 12;
                int hz = fl == 2 ? -3 : 6;
                c.clearAir(hx, fy, hz, hx + 1, fy, hz + 1);
                c.set(hx, fy - floorH + 1, hz, c.rubbleBlock());
                c.set(hx + 1, fy - floorH + 1, hz + 1, Blocks.GRAVEL);
            }

            // Bleak weathered balconies on Floors 2..4 (west & east sides)
            if (fl >= 1) {
                for (int bz : new int[]{-5, 5}) {
                    for (int dz = -1; dz <= 1; dz++) {
                        c.set(x0 - 1, fy, bz + dz, Blocks.GRAY_CONCRETE);
                        c.setConn(x0 - 1, fy + 1, bz + dz, Blocks.IRON_BARS);
                        if (c.rng.nextFloat() < 0.55F) c.snow(x0 - 1, fy + 1, bz + dz, 1);

                        c.set(x1 + 1, fy, bz + dz, Blocks.GRAY_CONCRETE);
                        c.setConn(x1 + 1, fy + 1, bz + dz, Blocks.IRON_BARS);
                    }
                    c.clearAir(x0, fy + 1, bz, x0, fy + 2, bz);
                    c.clearAir(x1, fy + 1, bz, x1, fy + 2, bz);
                }
            }

            // Clutter, drifted snow near broken windows, broken furniture & cobwebs
            for (int z = z0 + 1; z <= z1 - 1; z += 2) {
                if (c.rng.nextFloat() < 0.35F) c.snow(x0 + 1, fy + 1, z, 1 + c.rng.nextInt(2));
                if (c.rng.nextFloat() < 0.35F) c.snow(x1 - 1, fy + 1, z, 1 + c.rng.nextInt(2));
                if (c.rng.nextFloat() < 0.14F) c.set(corrX0 + c.rng.nextInt(3), fy + 1, z, c.rubbleBlock());
                if (c.rng.nextFloat() < 0.14F) c.set(corrX0, fy + 3, z, Blocks.COBWEB);
            }
            // Apartment furniture remnants
            c.set(11, fy + 1, -5, ModBlocks.TRAIN_TABLE.get());
            c.stair(12, fy + 1, -5, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
            c.set(24, fy + 1, -13, Blocks.GRAY_WOOL);
            c.set(23, fy + 1, -13, Blocks.WHITE_WOOL);
            c.barrel(24, fy + 1, 2, Direction.UP);
            c.deco(24, fy + 1, 13, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST);
            c.set(11, fy + 1, 1, Blocks.CAULDRON);
            c.set(14, fy + 3, 6, Blocks.COBWEB);
            c.set(20, fy + 3, -4, Blocks.COBWEB);

            // Corridor barricade debris on floors 2 & 3 (gives combat cover against bandits!)
            if (fl == 1 || fl == 2) {
                int barZ = fl == 1 ? -1 : 3;
                c.set(corrX0, fy + 1, barZ, Blocks.SPRUCE_PLANKS);
                c.slab(corrX0 + 1, fy + 1, barZ, Blocks.COBBLESTONE_SLAB, false);
            }
        }

        // Ground-floor symmetric double entrance doors + concrete entry canopies for BOTH stairwells
        for (int szEntry : stairZs) {
            c.clearAir(x0, 1, szEntry, x0, 2, szEntry + 1);
            c.door(x0, 1, szEntry, Direction.EAST, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, false);
            c.door(x0, 1, szEntry + 1, Direction.EAST, DoorHingeSide.RIGHT, Blocks.SPRUCE_DOOR, false);
            for (int dz = -1; dz <= 2; dz++) {
                c.slab(x0 - 1, 3, szEntry + dz, Blocks.STONE_BRICK_SLAB, true);
                c.slab(x0 - 2, 3, szEntry + dz, Blocks.STONE_BRICK_SLAB, true);
                c.snow(x0 - 1, 4, szEntry + dz, 1);
            }
            c.setConn(x0 - 2, 1, szEntry - 1, Blocks.IRON_BARS);
            c.setConn(x0 - 2, 2, szEntry - 1, Blocks.IRON_BARS);
            c.setConn(x0 - 2, 1, szEntry + 2, Blocks.IRON_BARS);
            c.setConn(x0 - 2, 2, szEntry + 2, Blocks.IRON_BARS);
        }

        // Build BOTH full-height staircases (floors 0 -> 1 -> 2 -> 3 -> Roof!)
        for (int szBase : stairZs) {
            for (int fl = 0; fl < floors; fl++) {
                int fy = fl * floorH;
                // Carve stairwell shaft cleanly in ceiling above
                c.clearAir(11, fy + 1, szBase - 1, 14, fy + floorH, szBase + 1);
                // 4 straight stone-brick steps rising eastward (x=11..14) up to next floor landing (x=15)
                for (int s = 0; s < floorH; s++) {
                    int sx = 11 + s;
                    int sy = fy + 1 + s;
                    c.stair(sx, sy, szBase, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
                    c.stair(sx, sy, szBase + 1, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
                    c.clearAir(sx, sy + 1, szBase, sx, sy + 3, szBase + 1);
                }
                // Safe floor landing next to corridor & entry
                c.fill(15, fy + floorH, szBase - 1, 15, fy + floorH, szBase + 2, Blocks.SMOOTH_STONE);
                c.setConn(11, fy + floorH + 1, szBase - 1, Blocks.IRON_BARS);
                c.setConn(12, fy + floorH + 1, szBase - 1, Blocks.IRON_BARS);
                c.setConn(13, fy + floorH + 1, szBase - 1, Blocks.IRON_BARS);
            }
        }

        // Flat drifted snowy roof + parapet walls + stairwell exit huts + vents + old TV antennas
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                // Loose gravel here has no support underneath and falls into the top floor.
                c.set(x, roofY, z, edge ? Blocks.GRAY_CONCRETE : Blocks.ANDESITE);
                if (edge) {
                    if (c.rng.nextFloat() < 0.88F) {
                        c.set(x, roofY + 1, z, Blocks.GRAY_CONCRETE);
                        c.snow(x, roofY + 2, z, 1);
                    }
                } else if (c.rng.nextFloat() < 0.62F) {
                    c.snow(x, roofY + 1, z, 1 + c.rng.nextInt(3));
                }
            }
        }
        // Re-open staircase shafts through roof + place rooftop access kiosks
        for (int szBase : stairZs) {
            c.clearAir(11, roofY, szBase, 13, roofY, szBase + 1);
            // The roof pass overwrote the last stair; restore it instead of leaving a
            // two-block gap between the flight and the landing at x=15.
            c.stair(14, roofY, szBase, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
            c.stair(14, roofY, szBase + 1, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
            c.fill(10, roofY + 1, szBase - 1, 15, roofY + 3, szBase + 2, Blocks.GRAY_CONCRETE);
            c.clearAir(11, roofY + 1, szBase, 16, roofY + 2, szBase + 1);
            c.fill(10, roofY + 4, szBase - 1, 15, roofY + 4, szBase + 2,
                    Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            c.snow(12, roofY + 5, szBase, 1);
        }
        // Rooftop vents & crooked Soviet TV antennas
        for (int vz : new int[]{-4, 4}) {
            c.fill(21, roofY + 1, vz, 22, roofY + 2, vz + 1, Blocks.STONE_BRICKS);
            c.slab(21, roofY + 3, vz, Blocks.STONE_BRICK_SLAB, false);
        }
        for (int az : new int[]{-13, 0, 13}) {
            for (int dy = 1; dy <= 5; dy++) c.setConn(23, roofY + dy, az, Blocks.IRON_BARS);
            c.setConn(23, roofY + 4, az - 1, Blocks.IRON_BARS);
            c.setConn(23, roofY + 4, az + 1, Blocks.IRON_BARS);
            c.set(23, roofY + 6, az, Blocks.LIGHTNING_ROD);
        }

        // One red warning lens on the track-facing roof edge, away from both exits.
        c.roofBeacon(x0 + 1, roofY + 1, z0 + 1);

        // Extinguished 30s campfires inside for tactical warming during the raid
        c.coldCampfire(17, 1, 0, Direction.NORTH);
        c.coldCampfire(17, 5, -5, Direction.SOUTH);
        c.coldCampfire(17, 13, 2, Direction.NORTH);

        // Medium-value loot distributed across all 4 floors (16 containers + 1 guaranteed Tier 1 supply cache!)
        ResourceLocation medLoot = RouteConstants.LOOT_STATION_1;
        ResourceLocation richLoot = RouteConstants.LOOT_KHRUSHCHYOVKA_RICH;
        int[][] lootSpots = {
                // Floor 1
                {11, 1, -14, 0}, {24, 1, -8, 1}, {24, 1, 6, 0}, {11, 1, 14, 2},
                // Floor 2
                {11, 5, -6, 1}, {24, 5, -14, 0}, {24, 5, 1, 2}, {11, 5, 5, 0},
                // Floor 3
                {11, 9, 0, 1}, {24, 9, -4, 0}, {24, 9, 12, 1}, {12, 9, 14, 2},
                // Floor 4 (top-floor reward!)
                {11, 13, -14, 1}, {24, 13, -13, 3}, {24, 13, 8, 3}, {12, 13, 5, 0}
        };
        for (int[] sp : lootSpots) {
            Block b = switch (sp[3]) {
                case 1 -> ModBlocks.TRAIN_LOCKER.get();
                case 2 -> ModBlocks.TRAIN_COAL_BIN.get();
                default -> ModBlocks.TRAIN_CRATE.get();
            };
            Direction face = sp[0] < corrX0 ? Direction.EAST : Direction.WEST;
            c.lootBox(sp[0], sp[1], sp[2], b, face, sp[3] == 3 ? richLoot : medLoot);
        }
        // Guaranteed Tier 1/2 bonus cache on Floor 4 end room
        c.bonusCrate(23, 13, 14, ModBlocks.TRAIN_CRATE.get(), Direction.WEST,
                StationBuilder.buildBonusCacheForTier(1, true));

        coldRuins.add(c.box(x0, 1, z0, x1, roofY + 3, z1));

        // Dangerous zone: 8 masked bandits spread across entrance + all 4 floors!
        c.spawnBandit(7, 1, -10, 7, 1, -6, 14, 1);
        c.spawnBandit(17, 1, -4, 17, 1, 0, 14, 1);
        c.spawnBandit(22, 1, 12, 17, 1, 10, 14, 1);
        c.spawnBandit(17, 5, 2, 17, 5, 0, 14, 1);
        c.spawnBandit(21, 5, -9, 20, 5, -6, 14, 1);
        c.spawnBandit(17, 9, -6, 17, 9, 0, 14, 1);
        c.spawnBandit(22, 9, 7, 18, 9, 5, 14, 1);
        c.spawnBandit(18, 13, 12, 18, 13, 4, 14, 2); // Top-floor veteran raider guarding rich cache!

        c.ensureTrackCorridorClear(-34, 34);
    }

    private static void carveBleakWindow(Canvas c, int x, int y, int z, boolean alongX) {
        int x2 = alongX ? x + 1 : x;
        int z2 = alongX ? z : z + 1;
        c.clearAir(x, y, z, x2, y + 1, z2);
        if (c.rng.nextFloat() < 0.30F) c.setConn(x, y, z, Blocks.GLASS_PANE);
        if (c.rng.nextFloat() < 0.22F) c.setConn(x2, y + 1, z2, Blocks.GLASS_PANE);
        if (c.rng.nextFloat() < 0.10F) c.set(x, y, z, Blocks.SPRUCE_SLAB); // sagging plank board
    }

    // ==================== STATION 2: «ЗАБРОШЕННАЯ ДЕРЕВНЯ» (Z = 10000, ~10 CHAOTIC HOUSES) ====================

    static void buildStation2AbandonedVillage(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x2200A802L);
        // Prepare the individual houses, landmarks and winding paths below rather than
        // bulldozing a 101-by-133 rectangle. Existing snow hills between them remain.

        // Simple low snowy wooden halt plank crossing near center (flush at Y = by)
        for (int z = -12; z <= 12; z++) {
            for (int x = 5; x <= 7; x++) {
                prepareVillagePathColumn(c, x, z);
                c.set(x, 0, z, Blocks.GRAVEL);
            }
            for (int x = -7; x <= -5; x++) {
                prepareVillagePathColumn(c, x, z);
                c.set(x, 0, z, Blocks.GRAVEL);
            }
        }

        // Winding non-grid dirt/gravel country tracks branching into both sides of the village
        paintWindingPath(c, -6, 0, -15, -44);
        paintWindingPath(c, -12, -16, -32, -24);
        paintWindingPath(c, -6, 2, -18, 46);
        paintWindingPath(c, -15, 18, -34, 22);
        paintWindingPath(c, 6, 0, 18, -48);
        paintWindingPath(c, 12, -14, 33, -21);
        paintWindingPath(c, 6, 3, 16, 50);
        paintWindingPath(c, 15, 22, 35, 29);

        ResourceLocation loot2 = RouteConstants.LOOT_STATION_2;
        ResourceLocation lootBasic = RouteConstants.LOOT_RUINED_HOUSE;

        // 5 ruined houses on the LEFT (-X) — chaotic distances, sizes, facing directions + 2 rotated 45° diagonal houses!
        buildOrientedRuinedHut(c, -17, -46, 8, 9, Direction.EAST, loot2, coldRuins);
        buildDiagonalRuinedHouse(c, -33, -24, 4, 1, 1, loot2, coldRuins);
        buildOrientedRuinedHut(c, -16, -4, 8, 11, Direction.SOUTH, loot2, coldRuins);
        buildOrientedRuinedHut(c, -36, 22, 9, 8, Direction.NORTH, lootBasic, coldRuins);
        buildDiagonalRuinedHouse(c, -20, 47, 4, 1, -1, loot2, coldRuins);

        // 5 ruined houses on the RIGHT (+X) — chaotic distances, sizes, facing directions + 2 rotated 45° diagonal houses!
        buildDiagonalRuinedHouse(c, 20, -49, 4, -1, 1, loot2, coldRuins);
        buildOrientedRuinedHut(c, 35, -21, 9, 9, Direction.WEST, loot2, coldRuins);
        buildOrientedRuinedHut(c, 17, 6, 8, 10, Direction.NORTH, loot2, coldRuins);
        buildDiagonalRuinedHouse(c, 36, 29, 4, -1, -1, lootBasic, coldRuins);
        buildOrientedRuinedHut(c, 17, 51, 8, 8, Direction.WEST, loot2, coldRuins);

        // Guaranteed Tier 2 progression supply cache tucked inside the central East & West village houses
        c.bonusCrate(18, 1, 8, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH,
                StationBuilder.buildBonusCacheForTier(2, true));
        c.bonusCrate(-17, 1, -6, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH,
                new ItemStack(ModItems.TRAIN_COAL.get(), 6),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                new ItemStack(ModItems.MEDKIT.get(), 2),
                new ItemStack(ModItems.AMMO_BULLET.get(), 24));

        // Village landmarks: frozen stone well, burnt barn shell, broken wagon, crooked fences & dead trees
        buildVillageWell(c, 16, -15);
        buildBurntShed(c, -23, 14);
        buildBrokenWagon(c, -12, -26);
        buildBrokenWagon(c, 24, 19);

        // Scattered broken zigzag village fences
        for (int i = 0; i < 8; i++) {
            int fx = -10 - c.rng.nextInt(32);
            int fz = -56 + i * 15 + c.rng.nextInt(5);
            for (int k = 0; k < 4; k++) {
                if (c.rng.nextFloat() < 0.72F) placeVillageFence(c, fx - k, fz + (k % 2));
            }
            int rx = 10 + c.rng.nextInt(32);
            int rz = -52 + i * 14 + c.rng.nextInt(5);
            for (int k = 0; k < 4; k++) {
                if (c.rng.nextFloat() < 0.72F) placeVillageFence(c, rx + (k % 2), rz + k);
            }
        }

        // Outdoor extinguished 30s campfires at village crossroads
        c.coldCampfire(12, 1, -15, Direction.WEST);
        c.coldCampfire(-12, 1, 10, Direction.EAST);

        // Moderate bandit presence (5 Tier 2 raiders patrolling between the 10 houses)
        spawnVillageBandit(c, -15, -24, -18, -24, 18);
        spawnVillageBandit(c, -22, 20, -24, 20, 18);
        spawnVillageBandit(c, 18, -18, 20, -18, 18);
        spawnVillageBandit(c, 19, 16, 20, 14, 18);
        spawnVillageBandit(c, 18, 42, 18, 44, 16);

        c.ensureTrackCorridorClear(-70, 70);
    }

    private static void placeVillageFence(Canvas c, int x, int z) {
        int wx = c.ox + x, wz = c.oz + z;
        int top = c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
        BlockPos pos = new BlockPos(wx, top, wz);
        BlockState ground = c.level.getBlockState(pos);
        // Do not put random fence posts on top of a house or a roof.
        if (!(ground.is(Blocks.SNOW) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.DIRT)
                || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.COARSE_DIRT)
                || ground.is(Blocks.GRAVEL) || ground.is(Blocks.STONE))) return;
        int y = ground.is(Blocks.SNOW) ? top : top + 1;
        if (y >= c.by - 2 && y <= c.by + 5) c.set(x, y - c.by, z, Blocks.SPRUCE_FENCE);
    }

    private static void spawnVillageBandit(Canvas c, int x, int z, int homeX, int homeZ, int radius) {
        int y = c.level.getHeight(Heightmap.Types.WORLD_SURFACE, c.ox + x, c.oz + z) - c.by;
        int homeY = c.level.getHeight(Heightmap.Types.WORLD_SURFACE, c.ox + homeX, c.oz + homeZ) - c.by;
        c.spawnBandit(x, Math.max(1, y), z, homeX, Math.max(1, homeY), homeZ, radius, 2);
    }

    private static void paintWindingPath(Canvas c, int x0, int z0, int x1, int z1) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) * 2 + 1;
        Set<Long> prepared = new HashSet<>();
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            double wobble = Math.sin(t * Math.PI * 2.5) * 1.6;
            int px = (int) Math.round(x0 + (x1 - x0) * t + wobble);
            int pz = (int) Math.round(z0 + (z1 - z0) * t);
            if (Math.abs(px) <= 4) continue;
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = px + dx, z = pz + dz;
                    if (Math.abs(x) <= 4) continue;
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && c.rng.nextFloat() < 0.65F) continue;
                    long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
                    if (prepared.add(key)) prepareVillagePathColumn(c, x, z);
                    if (c.rng.nextFloat() < 0.72F) {
                        c.set(x, 0, z, c.rng.nextFloat() < 0.65F ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
                    }
                }
            }
        }
    }

    private static void prepareVillagePathColumn(Canvas c, int x, int z) {
        int wx = c.ox + x, wz = c.oz + z;
        int top = Math.min(c.by + 17, c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz));
        // No terrain is raised in the power corridor. Keep its conductors overhead.
        if (x >= -12 && x <= 8) top = Math.min(top, c.by + 6);
        for (int y = c.by + 1; y < top; y++) {
            c.cursor.set(wx, y, wz);
            BlockState state = c.level.getBlockState(c.cursor);
            if (!state.isAir() && !state.hasBlockEntity()) {
                c.level.setBlock(c.cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        c.supportDown(x, z, x, z, -1, 24, Blocks.STONE.defaultBlockState());
    }

    /** Arbitrary-facing weathered wooden/stone village hut with collapsed roof, snowdrifts &amp; 2-3 loot crates. */
    private static void buildOrientedRuinedHut(Canvas c, int cx, int cz, int sizeX, int sizeZ,
                                               Direction doorSide, ResourceLocation lootTable,
                                               List<ShelterBox> coldRuins) {
        int x0 = cx - sizeX / 2;
        int x1 = x0 + sizeX - 1;
        int z0 = cz - sizeZ / 2;
        int z1 = z0 + sizeZ - 1;
        c.clearAir(x0 - 1, 1, z0 - 1, x1 + 1, 12, z1 + 1);
        c.supportDown(x0, z0, x1, z1, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        c.fill(x0, 0, z0, x1, 0, z1, Blocks.COBBLESTONE);
        c.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, Blocks.SPRUCE_PLANKS);

        boolean brickStyle = c.rng.nextFloat() < 0.28F;
        BlockState logV = (brickStyle ? Blocks.STONE_BRICKS : Blocks.ACACIA_LOG).defaultBlockState();
        BlockState logX = brickStyle ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState logZ = brickStyle ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

        for (int y = 1; y <= 4; y++) {
            for (int z = z0; z <= z1; z++) {
                boolean corner = (z == z0 || z == z1);
                if (y == 4 && !corner && c.rng.nextFloat() < 0.24F) continue;
                c.set(x0, y, z, corner ? logV : (c.rng.nextFloat() < 0.22F ? Blocks.SPRUCE_PLANKS.defaultBlockState() : logZ));
                c.set(x1, y, z, corner ? logV : (c.rng.nextFloat() < 0.22F ? Blocks.SPRUCE_PLANKS.defaultBlockState() : logZ));
            }
            for (int x = x0 + 1; x < x1; x++) {
                if (y == 4 && c.rng.nextFloat() < 0.24F) continue;
                c.set(x, y, z0, c.rng.nextFloat() < 0.22F ? Blocks.SPRUCE_PLANKS.defaultBlockState() : logX);
                c.set(x, y, z1, c.rng.nextFloat() < 0.22F ? Blocks.SPRUCE_PLANKS.defaultBlockState() : logX);
            }
        }

        // Broken windows
        c.clearAir(x0, 2, cz, x0, 3, cz);
        c.clearAir(x1, 2, cz, x1, 3, cz);
        c.clearAir(cx, 2, z0, cx, 3, z0);
        c.clearAir(cx, 2, z1, cx, 3, z1);
        if (c.rng.nextFloat() < 0.45F) c.setConn(x0, 2, cz, Blocks.GLASS_PANE);
        if (c.rng.nextFloat() < 0.45F) c.setConn(x1, 2, cz, Blocks.GLASS_PANE);

        // Door on requested cardinal side
        int dxDoor = doorSide == Direction.EAST ? x1 : (doorSide == Direction.WEST ? x0 : cx);
        int dzDoor = doorSide == Direction.SOUTH ? z1 : (doorSide == Direction.NORTH ? z0 : cz);
        c.clearAir(dxDoor, 1, dzDoor, dxDoor, 2, dzDoor);
        c.door(dxDoor, 1, dzDoor, doorSide.getOpposite(), DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, c.rng.nextBoolean());

        // Broken snowy pitched gable roof (ridge along longer axis!)
        boolean ridgeAlongZ = sizeZ >= sizeX;
        int span = (ridgeAlongZ ? sizeX : sizeZ) / 2 + 1;
        for (int step = 0; step <= span; step++) {
            int ry = 4 + step;
            if (ridgeAlongZ) {
                int lx = x0 - 1 + step, rx = x1 + 1 - step;
                if (lx > rx) break;
                for (int z = z0 - 1; z <= z1 + 1; z++) {
                    if (c.rng.nextFloat() < 0.22F) continue; // caved-in hole!
                    if (lx < rx) {
                        c.stair(lx, ry, z, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
                        c.stair(rx, ry, z, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
                        if (c.rng.nextFloat() < 0.72F) c.snow(lx, ry + 1, z, 1);
                        if (c.rng.nextFloat() < 0.72F) c.snow(rx, ry + 1, z, 1);
                    } else {
                        c.slab(lx, ry, z, Blocks.SPRUCE_SLAB, false);
                    }
                }
            } else {
                int nz = z0 - 1 + step, sz2 = z1 + 1 - step;
                if (nz > sz2) break;
                for (int x = x0 - 1; x <= x1 + 1; x++) {
                    if (c.rng.nextFloat() < 0.22F) continue;
                    if (nz < sz2) {
                        c.stair(x, ry, nz, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
                        c.stair(x, ry, sz2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
                        if (c.rng.nextFloat() < 0.72F) c.snow(x, ry + 1, nz, 1);
                        if (c.rng.nextFloat() < 0.72F) c.snow(x, ry + 1, sz2, 1);
                    } else {
                        c.slab(x, ry, nz, Blocks.SPRUCE_SLAB, false);
                    }
                }
            }
        }

        // Fix a tiny solid patch at the roof ridge even when its randomized tiles
        // collapsed, then put the marker above the highest point of this hut.
        int ridgeY = 4 + (Math.min(sizeX, sizeZ) + 1) / 2;
        int ridgeX = (x0 + x1) / 2, ridgeZ = (z0 + z1) / 2;
        c.set(ridgeX, ridgeY, ridgeZ, Blocks.SPRUCE_PLANKS);
        c.roofBeacon(ridgeX, ridgeY + 1, ridgeZ);

        // Ruined brick chimney + indoor snow + clutter + cobwebs
        for (int y = 1; y <= 6; y++) c.set(x1 - 1, y, z0 + 1, Blocks.BRICKS);
        c.snow(cx, 1, cz, 1);
        c.set(x0 + 1, 3, z0 + 1, Blocks.COBWEB);
        c.barrel(x0 + 1, 1, z1 - 1, Direction.UP);
        if (c.rng.nextFloat() < 0.45F) c.coldCampfire(cx, 1, cz, doorSide);

        // 2-3 loot crates!
        c.lootBox(x0 + 1, 1, z0 + 1, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, lootTable);
        c.lootBox(x1 - 1, 1, z1 - 1, ModBlocks.TRAIN_LOCKER.get(), Direction.WEST, lootTable);
        if (c.rng.nextFloat() < 0.65F) {
            c.lootBox(cx, 1, z0 + 1, ModBlocks.TRAIN_COAL_BIN.get(), Direction.SOUTH, lootTable);
        }
        coldRuins.add(c.box(x0, 1, z0, x1, 6, z1));
    }

    /**
     * Truly rotated (~45°) diagonal ruined wooden cabin breaking any square-grid appearance!
     * Uses rotated diamond coordinates {@code u = dx + dz}, {@code v = dx - dz}.
     */
    private static void buildDiagonalRuinedHouse(Canvas c, int cx, int cz, int halfU,
                                                 int doorSignX, int doorSignZ,
                                                 ResourceLocation lootTable, List<ShelterBox> coldRuins) {
        int r = halfU; // e.g. 4 -> 9x9 diamond footprint rotated 45°!
        int halfV = r + 1;
        c.clearAir(cx - r - 1, 1, cz - r - 1, cx + r + 1, 12, cz + r + 1);
        c.supportDown(cx - r, cz - r, cx + r, cz + r, -2, 24, Blocks.COBBLESTONE.defaultBlockState());
        BlockState logV = Blocks.ACACIA_LOG.defaultBlockState();
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();

        for (int dz = -r - 2; dz <= r + 2; dz++) {
            for (int dx = -r - 2; dx <= r + 2; dx++) {
                int u = dx + dz;
                int v = dx - dz;
                if (Math.abs(u) > r || Math.abs(v) > halfV) continue;

                int x = cx + dx, z = cz + dz;
                boolean onWallU = Math.abs(u) == r || Math.abs(u) == r - 1 && Math.abs(v) == halfV;
                boolean onWallV = Math.abs(v) == halfV;
                boolean isCorner = Math.abs(u) >= r - 1 && Math.abs(v) >= halfV - 1;
                boolean isWall = Math.abs(u) == r || Math.abs(v) == halfV;

                c.set(x, -1, z, Blocks.COBBLESTONE);
                c.set(x, 0, z, isWall ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS);

                if (isWall) {
                    boolean isDoor = (doorSignX * dx > 0 && doorSignZ * dz > 0 && Math.abs(dx - doorSignX * (r / 2)) <= 1 && Math.abs(v) <= 1);
                    boolean isWin = (!isCorner && !isDoor && (Math.abs(u) == 0 || Math.abs(v) == 0));
                    for (int y = 1; y <= 4; y++) {
                        if (isDoor && y <= 2) continue;
                        if (isWin && y == 2) {
                            if (c.rng.nextFloat() < 0.35F) c.setConn(x, y, z, Blocks.GLASS_PANE);
                            continue;
                        }
                        if (y == 4 && !isCorner && c.rng.nextFloat() < 0.28F) continue;
                        c.set(x, y, z, (isCorner || y == 1) ? logV : (c.rng.nextFloat() < 0.55F ? plank : Blocks.GRAY_TERRACOTTA.defaultBlockState()));
                    }
                } else {
                    if (c.rng.nextFloat() < 0.32F) c.snow(x, 1, z, 1 + c.rng.nextInt(2));
                }

                // Stepped diagonal pitched roof sloping away from central ridge v=0
                int ry = 5 + Math.max(0, (r - Math.abs(u)) / 2);
                if (c.rng.nextFloat() < 0.78F) {
                    c.slab(x, ry, z, (Math.abs(u) % 2 == 0) ? Blocks.SPRUCE_SLAB : Blocks.DARK_OAK_SLAB, true);
                    if (c.rng.nextFloat() < 0.65F) c.snow(x, ry + 1, z, 1);
                }
            }
        }

        // A solid ridge mount survives even if the surrounding roof has collapsed.
        int ridgeY = 5 + r / 2;
        c.set(cx, ridgeY, cz, Blocks.SPRUCE_PLANKS);
        c.roofBeacon(cx, ridgeY + 1, cz);

        // Chimney corner + indoor loot crates
        for (int y = 1; y <= 7; y++) c.set(cx - doorSignX, y, cz - doorSignZ, Blocks.BRICKS);
        c.lootBox(cx - doorSignX * 2, 1, cz, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, lootTable);
        c.lootBox(cx, 1, cz - doorSignZ * 2, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, lootTable);
        if (c.rng.nextFloat() < 0.65F) {
            c.barrel(cx + doorSignX, 1, cz - doorSignZ, Direction.UP);
        }
        c.coldCampfire(cx, 1, cz, Direction.NORTH);
        coldRuins.add(c.box(cx - r, 1, cz - r, cx + r, 6, cz + r));
    }

    private static void buildVillageWell(Canvas c, int cx, int cz) {
        c.clearAir(cx - 2, 1, cz - 2, cx + 2, 8, cz + 2);
        c.supportDown(cx - 1, cz - 1, cx + 1, cz + 1, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                boolean center = dx == 0 && dz == 0;
                c.set(cx + dx, 0, cz + dz, center ? Blocks.ICE : Blocks.COBBLESTONE);
                if (!center) c.set(cx + dx, 1, cz + dz, Blocks.COBBLESTONE_WALL);
            }
        }
        c.set(cx - 1, 2, cz, Blocks.SPRUCE_FENCE);
        c.set(cx - 1, 3, cz, Blocks.SPRUCE_FENCE);
        c.set(cx + 1, 2, cz, Blocks.SPRUCE_FENCE);
        c.set(cx + 1, 3, cz, Blocks.SPRUCE_FENCE);
        c.set(cx, 2, cz, Blocks.CHAIN);
        c.set(cx, 3, cz, Blocks.CHAIN);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                c.slab(cx + dx, 4, cz + dz, Blocks.SPRUCE_SLAB, true);
                c.snow(cx + dx, 5, cz + dz, 1);
            }
        }
    }

    private static void buildBurntShed(Canvas c, int cx, int cz) {
        c.clearAir(cx - 3, 1, cz - 3, cx + 3, 8, cz + 3);
        c.supportDown(cx - 3, cz - 3, cx + 3, cz + 3, -1, 24, Blocks.STONE.defaultBlockState());
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -3; dx <= 3; dx++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                c.set(cx + dx, 0, cz + dz, c.rng.nextFloat() < 0.5F ? Blocks.BASALT : Blocks.GRAVEL);
                if (wall && c.rng.nextFloat() < 0.65F) {
                    int h = (Math.abs(dx) == 3 && Math.abs(dz) == 3) ? 3 : (1 + c.rng.nextInt(2));
                    for (int y = 1; y <= h; y++) {
                        c.set(cx + dx, y, cz + dz, c.rng.nextFloat() < 0.45F ? Blocks.COAL_BLOCK : Blocks.DARK_OAK_LOG);
                    }
                }
            }
        }
        c.lootBox(cx - 1, 1, cz - 1, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
    }

    private static void buildBrokenWagon(Canvas c, int cx, int cz) {
        c.clearAir(cx - 2, 1, cz - 2, cx + 2, 6, cz + 3);
        c.supportDown(cx - 1, cz - 1, cx + 1, cz + 2, 0, 24, Blocks.STONE.defaultBlockState());
        for (int dz = -1; dz <= 2; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                c.slab(cx + dx, 1, cz + dz, Blocks.SPRUCE_SLAB, true);
            }
        }
        c.set(cx - 1, 1, cz - 1, Blocks.DARK_OAK_FENCE);
        c.set(cx + 1, 1, cz - 1, Blocks.DARK_OAK_FENCE);
        c.set(cx - 1, 1, cz + 2, Blocks.DARK_OAK_FENCE);
        c.barrel(cx, 2, cz, Direction.UP);
        c.snow(cx, 2, cz + 1, 2);
    }

    // ==================== STATION 3: «МЁРТВЫЙ ГОРОД» (Z = 15000, URBAN SECTOR) ====================

    static void buildStation3DeadCity(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x3300C177L);
        c.clearAir(-60, 1, -76, 60, 24, 76);
        c.supportDown(-58, -74, 58, 74, -1, 8, Blocks.STONE.defaultBlockState());

        // Snow-dusted urban concrete base in block yards
        for (int z = -72; z <= 72; z++) {
            for (int x = -58; x <= 58; x++) {
                if (Math.abs(x) <= 4) continue;
                float r = c.rng.nextFloat();
                c.set(x, 0, z, r < 0.42F ? Blocks.SNOW_BLOCK.defaultBlockState()
                        : (r < 0.78F ? c.grimeFloor() : Blocks.GRAVEL.defaultBlockState()));
                if (r < 0.36F) c.snow(x, 1, z, 1 + c.rng.nextInt(2));
            }
        }

        // Two wide transverse ASPHALT AVENUES crossing directly over the railway tracks (Z = -25 and Z = +27)!
        int[] crossZs = {-25, 27};
        for (int czRoad : crossZs) {
            buildAsphaltRoadX(c, -58, 58, czRoad, 3);
            buildRailCrossing(c, czRoad);
        }

        // Two longitudinal ASPHALT SIDE STREETS running parallel to the railway (X = -17 and X = +17)
        buildAsphaltRoadZ(c, -17, -72, 72, 3);
        buildAsphaltRoadZ(c, 17, -72, 72, 3);

        // Clean intersection asphalt squares + pedestrian crosswalk ZEBRAS!
        for (int czRoad : crossZs) {
            for (int sx : new int[]{-17, 17}) {
                c.fill(sx - 3, 0, czRoad - 3, sx + 3, 0, czRoad + 3, Blocks.GRAY_CONCRETE);
                buildCrosswalkX(c, sx - 3, sx + 3, czRoad - 5);
                buildCrosswalkX(c, sx - 3, sx + 3, czRoad + 5);
                buildCrosswalkZ(c, sx - 5, czRoad - 3, czRoad + 3);
                buildCrosswalkZ(c, sx + 5, czRoad - 3, czRoad + 3);

                // Dead (unlit!) traffic lights on opposing corners of every intersection
                buildTrafficLight(c, sx - 4, czRoad - 4, Direction.EAST);
                buildTrafficLight(c, sx + 4, czRoad + 4, Direction.WEST);
                // Road signs (blue crosswalk / yellow main road / red stop)
                buildRoadSign(c, sx + 4, czRoad - 4, Blocks.BLUE_CONCRETE);
                buildRoadSign(c, sx - 4, czRoad + 4, Blocks.YELLOW_CONCRETE);
            }
            // Extra crosswalk zebras right beside each railway crossing
            buildCrosswalkZ(c, -9, czRoad - 3, czRoad + 3);
            buildCrosswalkZ(c, 9, czRoad - 3, czRoad + 3);
            buildRoadSign(c, -8, czRoad - 4, Blocks.RED_CONCRETE);
            buildRoadSign(c, 8, czRoad + 4, Blocks.RED_CONCRETE);
        }

        // Crossing guard kiosk beside the North rail crossing
        buildTinyGuardKiosk(c, 9, -18);

        // Dead unlit Soviet avenue streetlamp poles along both side streets (ZERO light!)
        for (int lz : new int[]{-58, -42, -8, 8, 42, 58}) {
            // The west lamp sits beyond the X=-12 conductor; it must not cut a wire at full sag.
            for (int lx : new int[]{-13, 12}) {
                c.set(lx, 1, lz, Blocks.COBBLESTONE_WALL);
                for (int y = 2; y <= 6; y++) c.setConn(lx, y, lz, Blocks.IRON_BARS);
                int arm = lx < 0 ? -1 : 1;
                c.set(lx + arm, 6, lz, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
            }
        }

        // 9 ABANDONED VEHICLES (Soviet sedans, "Bukhanka" van, & 2 ZIL cargo trucks with loot inside!)
        // Every vehicle strictly outside |X| <= 8 so the train glides cleanly through the city!
        buildAbandonedCar(c, -18, -36, true, Blocks.RED_TERRACOTTA);
        buildAbandonedCar(c, -11, -24, false, Blocks.CYAN_TERRACOTTA);   // stopped before North rail crossing!
        buildAbandonedCar(c, 16, -12, true, Blocks.WHITE_CONCRETE);
        buildAbandonedCar(c, 28, -26, false, Blocks.YELLOW_TERRACOTTA);
        buildAbandonedCar(c, -16, 14, true, Blocks.LIGHT_BLUE_TERRACOTTA);
        buildAbandonedCar(c, 11, 28, false, Blocks.GREEN_TERRACOTTA);   // stopped before South rail crossing!
        buildAbandonedCar(c, 18, 44, true, Blocks.ORANGE_TERRACOTTA);
        buildAbandonedTruck(c, -30, 26, false, Blocks.GREEN_CONCRETE, RouteConstants.LOOT_STATION_3);
        buildAbandonedTruck(c, 16, 6, true, Blocks.LIGHT_GRAY_CONCRETE, RouteConstants.LOOT_KHRUSHCHYOVKA_RICH);

        // 5 VARIED PANEL & BRICK KHRUSHCHYOVKAS framing the city boulevards (both sides of the rails!)
        ResourceLocation loot3 = RouteConstants.LOOT_STATION_3;
        ResourceLocation richLoot = RouteConstants.LOOT_KHRUSHCHYOVKA_RICH;
        ItemStack[] bonus3 = StationBuilder.buildBonusCacheForTier(3, true);

        // NW: 3-story grey concrete panel block
        StationBuilder.buildKhrushchyovka3Story(c, -24, -1, -52, 12, 23, 0, false,
                loot3, 6, 2, 3, coldRuins, null);
        // NE: 4-story brick-and-panel Soviet apartment block (distinct silhouette + color!)
        buildBrickKhrushchyovka4Story(c, 24, 1, -52, 12, 21, richLoot, bonus3, coldRuins);
        // Mid-West: wide 3-story panel block with ground-floor smashed-glass storefront ("ГАСТРОНОМ")
        StationBuilder.buildKhrushchyovka3Story(c, -24, -1, 1, 13, 27, 0, false,
                loot3, 7, 2, 3, coldRuins, null);
        // Widen ground-floor storefront windows facing avenue
        for (int wz = -9; wz <= 11; wz += 4) {
            if (Math.abs(wz - 1) <= 2) continue;
            c.clearAir(-24, 1, wz, -24, 3, wz + 2);
            c.setConn(-24, 1, wz, Blocks.GLASS_PANE);
            c.setConn(-24, 3, wz + 2, Blocks.GLASS_PANE);
        }
        // Mid-East: 3-story grey panel block
        StationBuilder.buildKhrushchyovka3Story(c, 24, 1, 1, 12, 25, 0, false,
                richLoot, 7, 2, 3, coldRuins, null);
        // SW: 4-story brick-and-panel Soviet apartment block
        buildBrickKhrushchyovka4Story(c, -24, -1, 54, 12, 21, loot3, bonus3, coldRuins);

        // 2 GARAGE COOPERATIVES (ГСК) — classic rows of metal/concrete Soviet garages with loot & parked wreck!
        buildGarageRow(c, 24, 1, 53, 5, richLoot, coldRuins);
        buildGarageRow(c, -45, -1, 2, 4, loot3, coldRuins);

        // Extinguished 30s tactical campfires on city avenues
        c.coldCampfire(-11, 1, -14, Direction.EAST);
        c.coldCampfire(11, 1, 14, Direction.WEST);
        c.coldCampfire(21, 1, 52, Direction.WEST);
        c.coldCampfire(-21, 1, -36, Direction.EAST);

        // Extra street-patrolling Tier 3 bandits (combined with block spawns -> ~9–10 total dangerous raiders!)
        c.spawnBandit(-17, 1, -24, -17, 1, -20, 20, 3);
        c.spawnBandit(17, 1, 26, 17, 1, 22, 20, 3);
        c.spawnBandit(22, 1, 50, 24, 1, 53, 16, 3);

        c.ensureTrackCorridorClear(-78, 78);
    }

    private static void buildAsphaltRoadX(Canvas c, int x0, int x1, int cz, int halfW) {
        for (int x = x0; x <= x1; x++) {
            for (int dz = -halfW - 1; dz <= halfW + 1; dz++) {
                int z = cz + dz;
                if (Math.abs(x) <= 4) continue; // handled neatly by buildRailCrossing
                if (Math.abs(dz) == halfW + 1) {
                    c.set(x, 0, z, Blocks.POLISHED_ANDESITE); // curb / sidewalk rim
                    c.clearAir(x, 1, z, x, 2, z);
                } else if (dz == 0 && Math.floorMod(x, 6) < 3) {
                    c.set(x, 0, z, Blocks.WHITE_CONCRETE);    // dashed centerline
                    c.clearAir(x, 1, z, x, 2, z);
                } else {
                    float r = c.rng.nextFloat();
                    BlockState st = r < 0.70F ? Blocks.GRAY_CONCRETE.defaultBlockState()
                            : (r < 0.88F ? Blocks.BLACK_CONCRETE.defaultBlockState()
                            : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                    c.set(x, 0, z, st);
                    c.clearAir(x, 1, z, x, 2, z);
                    if (c.rng.nextFloat() < 0.22F) c.snow(x, 1, z, 1);
                }
            }
        }
    }

    private static void buildAsphaltRoadZ(Canvas c, int cx, int z0, int z1, int halfW) {
        for (int z = z0; z <= z1; z++) {
            for (int dx = -halfW - 1; dx <= halfW + 1; dx++) {
                int x = cx + dx;
                if (Math.abs(dx) == halfW + 1) {
                    c.set(x, 0, z, Blocks.POLISHED_ANDESITE);
                    c.clearAir(x, 1, z, x, 2, z);
                } else if (dx == 0 && Math.floorMod(z, 6) < 3) {
                    c.set(x, 0, z, Blocks.WHITE_CONCRETE);
                    c.clearAir(x, 1, z, x, 2, z);
                } else {
                    float r = c.rng.nextFloat();
                    BlockState st = r < 0.70F ? Blocks.GRAY_CONCRETE.defaultBlockState()
                            : (r < 0.88F ? Blocks.BLACK_CONCRETE.defaultBlockState()
                            : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                    c.set(x, 0, z, st);
                    c.clearAir(x, 1, z, x, 2, z);
                    if (c.rng.nextFloat() < 0.22F) c.snow(x, 1, z, 1);
                }
            }
        }
    }

    /** Flush timber-and-concrete railway level crossing with raised red-white barrier arms (zero train collision!). */
    private static void buildRailCrossing(Canvas c, int cz) {
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        for (int z = cz - 3; z <= cz + 3; z++) {
            for (int x = -4; x <= 4; x++) {
                c.set(x, 0, z, Math.abs(x) <= 2 ? Blocks.DARK_OAK_PLANKS : Blocks.POLISHED_ANDESITE);
                c.clearAir(x, 1, z, x, 9, z);
            }
            c.set(-2, 1, z, railNS);
            c.set(2, 1, z, railNS);
        }
        // Raised red-and-white barrier gates & unlit twin-lens crossing semaphores at x = +-6
        for (int side : new int[]{-1, 1}) {
            int gx = side * 6;
            int gz = cz + side * 4;
            c.set(gx, 1, gz, Blocks.GRAY_CONCRETE);
            c.set(gx, 2, gz, Blocks.RED_CONCRETE);
            c.set(gx, 3, gz, Blocks.WHITE_CONCRETE);
            c.set(gx, 4, gz, Blocks.RED_CONCRETE);
            c.set(gx, 5, gz, Blocks.WHITE_CONCRETE);
            // Opposite-corner crossing signal post (St. Andrew's cross vibe)
            int szPost = cz - side * 4;
            c.set(gx, 1, szPost, Blocks.COBBLESTONE_WALL);
            c.setConn(gx, 2, szPost, Blocks.IRON_BARS);
            c.setConn(gx, 3, szPost, Blocks.IRON_BARS);
            c.set(gx, 4, szPost, Blocks.BLACK_CONCRETE);
            c.set(gx, 4, szPost - 1, Blocks.RED_TERRACOTTA);
            c.set(gx, 4, szPost + 1, Blocks.RED_TERRACOTTA);
            c.set(gx, 5, szPost, Blocks.WHITE_CONCRETE);
        }
    }

    private static void buildCrosswalkX(Canvas c, int x0, int x1, int z) {
        for (int x = x0; x <= x1; x++) {
            Block stripe = Math.floorMod(x, 2) == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE;
            c.set(x, 0, z, stripe);
            c.set(x, 0, z + 1, stripe);
            c.clearAir(x, 1, z, x, 1, z + 1);
        }
    }

    private static void buildCrosswalkZ(Canvas c, int x, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            Block stripe = Math.floorMod(z, 2) == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE;
            c.set(x, 0, z, stripe);
            c.set(x + 1, 0, z, stripe);
            c.clearAir(x, 1, z, x + 1, 1, z);
        }
    }

    private static void buildTrafficLight(Canvas c, int x, int z, Direction armDir) {
        c.set(x, 1, z, Blocks.COBBLESTONE_WALL);
        for (int y = 2; y <= 6; y++) c.setConn(x, y, z, Blocks.IRON_BARS);
        int ax = x + armDir.getStepX();
        int az = z + armDir.getStepZ();
        c.setConn(ax, 6, az, Blocks.IRON_BARS);
        int hx = ax + armDir.getStepX();
        int hz = az + armDir.getStepZ();
        // 3-section dead Soviet traffic signal (red / yellow / green muted terracotta, light = 0)
        c.set(hx, 6, hz, Blocks.RED_TERRACOTTA);
        c.set(hx, 5, hz, Blocks.YELLOW_TERRACOTTA);
        c.set(hx, 4, hz, Blocks.GREEN_TERRACOTTA);
    }

    private static void buildRoadSign(Canvas c, int x, int z, Block signColor) {
        c.setConn(x, 1, z, Blocks.IRON_BARS);
        c.setConn(x, 2, z, Blocks.IRON_BARS);
        c.set(x, 3, z, signColor);
        c.snow(x, 4, z, 1);
    }

    private static void buildTinyGuardKiosk(Canvas c, int cx, int cz) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                c.set(cx + dx, 0, cz + dz, Blocks.STONE_BRICKS);
                boolean wall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                if (wall) {
                    c.set(cx + dx, 1, cz + dz, Blocks.LIGHT_GRAY_CONCRETE);
                    c.set(cx + dx, 2, cz + dz, (dx == 0 || dz == 0) ? Blocks.GLASS_PANE : Blocks.GRAY_CONCRETE);
                }
                c.slab(cx + dx, 3, cz + dz, Blocks.STONE_BRICK_SLAB, true);
                c.snow(cx + dx, 4, cz + dz, 1);
            }
        }
        c.clearAir(cx + 1, 1, cz, cx + 1, 2, cz);
        c.lootBox(cx - 1, 1, cz, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_RUINED_HOUSE);
    }

    /** Detailed snow-covered abandoned Soviet sedan (Zhiguli / Volga, 3x5 blocks). */
    static void buildAbandonedCar(Canvas c, int cx, int cz, boolean alongZ, Block bodyBlock) {
        buildAbandonedCar(c, cx, 0, cz, alongZ, bodyBlock);
    }

    static void buildAbandonedCar(Canvas c, int cx, int baseDy, int cz, boolean alongZ, Block bodyBlock) {
        BlockState wheel = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState hubWest = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.WEST);
        BlockState hubEast = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.EAST);
        BlockState hubNorth = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH);
        BlockState hubSouth = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.SOUTH);

        for (int len = -2; len <= 2; len++) {
            for (int w = -1; w <= 1; w++) {
                int x = alongZ ? cx + w : cx + len;
                int z = alongZ ? cz + len : cz + w;
                if (Math.abs(x) <= 7) return; // safety guard against blocking train!
                boolean isWheel = (Math.abs(w) == 1 && (len == -1 || len == 1));
                boolean isEnd = (Math.abs(len) == 2);
                if (isWheel) {
                    c.set(x, baseDy + 1, z, wheel);
                    if (alongZ) {
                        c.set(x + w, baseDy + 1, z, w < 0 ? hubWest : hubEast);
                    } else {
                        c.set(x, baseDy + 1, z + w, w < 0 ? hubNorth : hubSouth);
                    }
                } else if (isEnd) {
                    c.slab(x, baseDy + 1, z, Blocks.STONE_SLAB, true);
                    if (Math.abs(w) == 1) c.set(x, baseDy + 1, z, len == 2 ? Blocks.IRON_BLOCK : Blocks.RED_TERRACOTTA);
                } else {
                    c.set(x, baseDy + 1, z, bodyBlock);
                }
                // Cabin glass + snow-dusted roof on middle section (len = -1..1)
                if (Math.abs(len) <= 1) {
                    boolean glass = (Math.abs(len) == 1 || Math.abs(w) == 1);
                    if (glass && !(len == 0 && w == 0)) {
                        if (Math.abs(len) == 1 && Math.abs(w) == 1) {
                            c.set(x, baseDy + 2, z, bodyBlock); // pillars
                        } else if (c.rng.nextFloat() < 0.72F) {
                            c.setConn(x, baseDy + 2, z, Blocks.GLASS_PANE);
                        }
                    } else {
                        c.set(x, baseDy + 2, z, Blocks.GRAY_CARPET);
                    }
                    c.slab(x, baseDy + 3, z, Blocks.STONE_SLAB, true);
                    if (c.rng.nextFloat() < 0.75F) c.snow(x, baseDy + 4, z, 1);
                } else if (c.rng.nextFloat() < 0.65F) {
                    c.snow(x, baseDy + 2, z, 1);
                }
            }
        }
    }

    /** Abandoned Soviet ZIL cargo truck (3x7) with a lootable supply crate in the flatbed! */
    private static void buildAbandonedTruck(Canvas c, int cx, int cz, boolean alongZ,
                                            Block cabBlock, ResourceLocation lootTable) {
        for (int len = -3; len <= 3; len++) {
            for (int w = -1; w <= 1; w++) {
                int x = alongZ ? cx + w : cx + len;
                int z = alongZ ? cz + len : cz + w;
                if (Math.abs(x) <= 7) return;
                boolean isWheel = Math.abs(w) == 1 && (len == -2 || len == 2);
                if (isWheel) {
                    c.set(x, 1, z, Blocks.BLACK_CONCRETE);
                } else if (len >= 1) {
                    c.set(x, 1, z, cabBlock); // hood & cab lower
                } else {
                    c.slab(x, 1, z, Blocks.DARK_OAK_SLAB, true); // wooden cargo chassis
                }
                // Cab upper (len = 1..2)
                if (len == 1 || len == 2) {
                    if (len == 2 && w == 0) {
                        c.setConn(x, 2, z, Blocks.GLASS_PANE);
                    } else if (len == 1 || Math.abs(w) == 1) {
                        c.set(x, 2, z, cabBlock);
                    }
                    c.set(x, 3, z, cabBlock);
                    c.snow(x, 4, z, 1);
                }
                // Cargo bed walls (len = -3..0)
                if (len <= 0) {
                    if (Math.abs(w) == 1 || len == 0) {
                        c.set(x, 2, z, Blocks.SPRUCE_PLANKS);
                        if (c.rng.nextFloat() < 0.55F) c.snow(x, 3, z, 1);
                    } else if (len == -1) {
                        c.snow(x, 2, z, 2);
                    }
                }
            }
        }
        int lx = alongZ ? cx : cx - 2;
        int lz = alongZ ? cz - 2 : cz;
        c.lootBox(lx, 2, lz, ModBlocks.TRAIN_CRATE.get(), alongZ ? Direction.NORTH : Direction.WEST, lootTable);
        int bx = alongZ ? cx : cx - 1;
        int bz = alongZ ? cz - 1 : cz;
        c.barrel(bx, 2, bz, Direction.UP);
    }

    /** 4-story red-brick &amp; grey-panel Soviet Khrushchyovka giving distinct architectural variety in the Dead City. */
    static void buildBrickKhrushchyovka4Story(Canvas c, int baseX, int sideSign, int centerZ,
                                                      int depthX, int lengthZ, ResourceLocation lootTable,
                                                      @Nullable ItemStack[] bonus, List<ShelterBox> coldRuins) {
        int xFront = baseX;
        int xBack = baseX + sideSign * (depthX - 1);
        int x0 = Math.min(xFront, xBack);
        int x1 = Math.max(xFront, xBack);
        int z0 = centerZ - lengthZ / 2;
        int z1 = z0 + lengthZ - 1;
        Direction enterDir = sideSign > 0 ? Direction.EAST : Direction.WEST;

        c.fill(x0, -1, z0, x1, 0, z1, Blocks.STONE_BRICKS);
        int floors = 4;
        for (int fl = 0; fl < floors; fl++) {
            int fy = fl * 4;
            c.fill(x0, fy, z0, x1, fy, z1, fl == 0 ? c.grimeFloor() : Blocks.ANDESITE.defaultBlockState());
            for (int y = fy + 1; y <= fy + 3; y++) {
                for (int z = z0; z <= z1; z++) {
                    boolean band = (y == fy + 3);
                    BlockState bs = band ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
                            : (c.rng.nextFloat() < 0.72F ? Blocks.BRICKS.defaultBlockState() : Blocks.TERRACOTTA.defaultBlockState());
                    c.set(x0, y, z, bs);
                    c.set(x1, y, z, bs);
                }
                for (int x = x0 + 1; x < x1; x++) {
                    BlockState bs = (y == fy + 3) ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.BRICKS.defaultBlockState();
                    c.set(x, y, z0, bs);
                    c.set(x, y, z1, bs);
                }
            }
            for (int z = z0 + 2; z <= z1 - 2; z += 4) {
                if (!(fl == 0 && Math.abs(z - centerZ) <= 1)) {
                    carveBleakWindow(c, xFront, fy + 2, z, false);
                }
                carveBleakWindow(c, xBack, fy + 2, z, false);
            }
            // Cross interior walls with doorways
            for (int pz : new int[]{centerZ - 4, centerZ + 4}) {
                c.fill(x0 + 1, fy + 1, pz, x1 - 1, fy + 3, pz, Blocks.LIGHT_GRAY_CONCRETE);
                int doorX = (x0 + x1) / 2;
                c.clearAir(doorX, fy + 1, pz, doorX, fy + 2, pz);
            }
            // Staircase in center stairwell
            if (fl < floors - 1) {
                int sxStart = xFront + sideSign * 2;
                for (int s = 0; s < 4; s++) {
                    int sx = sxStart + sideSign * s;
                    c.clearAir(sx, fy + 1, centerZ, sx, fy + 4, centerZ + 1);
                    c.stair(sx, fy + 1 + s, centerZ, Blocks.STONE_BRICK_STAIRS, enterDir, false);
                }
            }
            // Loot containers on every floor
            c.lootBox(xBack - sideSign, fy + 1, z0 + 2, ModBlocks.TRAIN_CRATE.get(), enterDir.getOpposite(), lootTable);
            if (fl % 2 == 1) {
                c.lootBox(xBack - sideSign, fy + 1, z1 - 2, ModBlocks.TRAIN_LOCKER.get(), enterDir.getOpposite(), lootTable);
            }
        }
        // Symmetric double entrance doors
        c.clearAir(xFront, 1, centerZ, xFront, 2, centerZ + 1);
        c.door(xFront, 1, centerZ, enterDir, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, false);
        c.door(xFront, 1, centerZ + 1, enterDir, DoorHingeSide.RIGHT, Blocks.SPRUCE_DOOR, false);
        // Snowy roof + parapet
        int roofY = floors * 4;
        // A suspended gravel roof falls into the rooms when its scheduled tick runs.
        c.fill(x0, roofY, z0, x1, roofY, z1, Blocks.ANDESITE);
        for (int z = z0; z <= z1; z++) {
            c.set(x0, roofY + 1, z, Blocks.GRAY_CONCRETE);
            c.set(x1, roofY + 1, z, Blocks.GRAY_CONCRETE);
            c.snow(x0 + 2, roofY + 1, z, 1);
        }
        for (int x = x0; x <= x1; x++) {
            c.set(x, roofY + 1, z0, Blocks.GRAY_CONCRETE);
            c.set(x, roofY + 1, z1, Blocks.GRAY_CONCRETE);
        }
        c.roofBeacon(xFront + sideSign, roofY + 1, z0 + 1);
        c.coldCampfire((x0 + x1) / 2, 1, centerZ - 2, enterDir.getOpposite());
        if (bonus != null) {
            // z1-2 already holds the top-floor locker. Replacing it unpacks and spills
            // its loot table; keep both containers at distinct positions instead.
            c.bonusCrate(xBack - sideSign, 13, z1 - 3, ModBlocks.TRAIN_CRATE.get(), enterDir.getOpposite(), bonus);
        }
        c.spawnBandit((x0 + x1) / 2, 1, centerZ + 6, (x0 + x1) / 2, 1, centerZ, 16, 3);
        coldRuins.add(c.box(x0, 1, z0, x1, roofY + 2, z1));
    }

    /** Row of Soviet garage cooperative boxes (ГСК) with half-open steel gates, barrels, toolbench &amp; loot. */
    private static void buildGarageRow(Canvas c, int baseX, int sideSign, int centerZ, int bayCount,
                                       ResourceLocation lootTable, List<ShelterBox> coldRuins) {
        int bayW = 5;
        int depth = 7;
        int totalZ = bayCount * bayW + 1;
        int z0 = centerZ - totalZ / 2;
        int z1 = z0 + totalZ - 1;
        int xFront = baseX;
        int xBack = baseX + sideSign * (depth - 1);
        int x0 = Math.min(xFront, xBack);
        int x1 = Math.max(xFront, xBack);
        Direction faceOut = sideSign > 0 ? Direction.WEST : Direction.EAST;

        c.fill(x0, 0, z0, x1, 0, z1, Blocks.COBBLESTONE);
        for (int i = 0; i < bayCount; i++) {
            int bz0 = z0 + i * bayW;
            int bz1 = bz0 + bayW;
            // Side & back walls
            c.fill(x0, 1, bz0, x1, 3, bz0, Blocks.GRAY_CONCRETE);
            c.fill(xBack, 1, bz0, xBack, 3, bz1, Blocks.STONE_BRICKS);
            if (i == bayCount - 1) c.fill(x0, 1, bz1, x1, 3, bz1, Blocks.GRAY_CONCRETE);

            // Sloped snowy concrete roof
            c.fill(x0, 4, bz0, x1, 4, bz1, Blocks.STONE_BRICK_SLAB);
            for (int z = bz0 + 1; z < bz1; z++) {
                c.snow(xFront + sideSign * 2, 5, z, 1);
            }

            // Rusted steel garage gate (some closed/breached, some swung open!)
            Block gateMat = (i % 2 == 0) ? Blocks.CYAN_TERRACOTTA : Blocks.DEEPSLATE_BRICKS;
            boolean open = (i != 1);
            c.fill(xFront, 3, bz0 + 1, xFront, 3, bz1 - 1, Blocks.GRAY_CONCRETE);
            if (!open) {
                c.fill(xFront, 1, bz0 + 1, xFront, 2, bz1 - 1, gateMat);
                c.clearAir(xFront, 1, bz0 + 2, xFront, 2, bz0 + 2); // pried gap
            } else {
                // Swung-open half door panel
                c.fill(xFront - sideSign, 1, bz0 + 1, xFront - sideSign, 2, bz0 + 1, gateMat);
                c.fill(xFront, 1, bz1 - 1, xFront, 2, bz1 - 1, gateMat);
            }

            // Interior loot, barrels, workbench, or stripped car shell
            int midZ = bz0 + 2;
            c.barrel(xBack - sideSign, 1, bz0 + 1, Direction.UP);
            if (i == 2) {
                // Stripped car resting inside middle garage bay
                c.set(xFront + sideSign * 3, 1, midZ, Blocks.RED_TERRACOTTA);
                c.set(xFront + sideSign * 4, 1, midZ, Blocks.RED_TERRACOTTA);
                c.set(xFront + sideSign * 3, 1, midZ + 1, Blocks.BLACK_CONCRETE);
                c.set(xFront + sideSign * 4, 1, midZ + 1, Blocks.BLACK_CONCRETE);
            }
            if (i != 3) {
                Block box = (i == 0) ? ModBlocks.TRAIN_COAL_BIN.get()
                        : (i % 2 == 0 ? ModBlocks.TRAIN_CRATE.get() : ModBlocks.TRAIN_LOCKER.get());
                c.lootBox(xBack - sideSign, 1, bz1 - 1, box, faceOut, lootTable);
            } else {
                c.set(xBack - sideSign, 1, midZ, Blocks.CRAFTING_TABLE);
                c.set(xBack - sideSign, 1, midZ + 1, Blocks.COAL_BLOCK);
            }
        }
        coldRuins.add(c.box(x0, 1, z0, x1, 4, z1));
    }

    // ==================== STATION 4: «ДЕПО» (Z = 20000, COVERED SAFE HUB / FINALE!) ====================

    /**
     * Huge heated, illuminated covered railway depot at Z=20000.
     * The railway enters through a wide lit arched portal at {@code dz = -34} and runs ALL the way
     * inside to the buffer-stop at {@code dz = +48} ({@code Z = 20048}), sheltering the entire 4-car train!
     * Safe warm zone with survivor tents, glowing campfires, perimeter barricades, guard towers,
     * 3 diesel generators wired to warm overhead lamps, 7 peaceful residents, and 3 interactive barter traders.
     */
    static void buildStation4Depot(ServerLevel level, int ox, int by, int sz, List<ShelterBox> warmShelters) {
        Canvas c = new Canvas(level, ox, by, sz, 0x4400DE90L);
        c.clearAir(-24, 1, -50, 24, 20, 56);
        c.supportDown(-22, -48, 22, 54, -1, 10, Blocks.STONE_BRICKS.defaultBlockState());

        int x0 = -18;
        int x1 = 18;
        int zFront = -34;
        int zBack = 52;
        int wallH = 10;

        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        BlockState hangLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState floorLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false);
        BlockState litFire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);

        // 1. Dry, warm brick-and-andesite interior platforms flush at Y = by + unbroken track bed right down the center!
        for (int z = zFront - 12; z <= zBack; z++) {
            for (int x = x0; x <= x1; x++) {
                int absX = Math.abs(x);
                if (z < zFront && absX > 16) continue;
                if (absX <= 4) {
                    boolean sleeper = Math.floorMod(z, 2) == 0;
                    if (z <= 48) {
                        c.set(x, 0, z, absX <= 2 && sleeper ? Blocks.DARK_OAK_PLANKS
                                : (absX == 3 ? Blocks.DEEPSLATE_BRICKS : Blocks.GRAVEL));
                        if (absX == 2) c.set(x, 1, z, railNS);
                    } else {
                        c.set(x, 0, z, Blocks.POLISHED_ANDESITE);
                    }
                } else {
                    boolean curb = (absX == 5);
                    boolean aisle = (absX == 9 || absX == 10);
                    c.set(x, 0, z, curb ? Blocks.YELLOW_TERRACOTTA
                            : (aisle ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS));
                }
            }
        }

        // 2. Massive Soviet brick-and-steel depot perimeter walls + glowing intact tall industrial windows
        for (int y = 1; y <= wallH; y++) {
            for (int z = zFront; z <= zBack; z++) {
                boolean pillar = (z == zFront || z == zBack || Math.floorMod(z - zFront, 8) == 0);
                boolean band = (y == 1 || y == 2 || y == wallH);
                BlockState st = pillar ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                        : (band ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
                c.set(x0, y, z, st);
                c.set(x1, y, z, st);
            }
            for (int x = x0 + 1; x < x1; x++) {
                boolean pillar = Math.floorMod(x, 6) == 0;
                BlockState st = pillar ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                        : ((y <= 2 || y == wallH) ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
                c.set(x, y, zBack, st);
                // Front wall leaves a HUGE open rail entrance portal (x = -4..+4, y = 1..9) for the entire train!
                boolean inPortal = (Math.abs(x) <= 4 && y <= 9);
                if (!inPortal) {
                    c.set(x, y, zFront, st);
                }
            }
        }
        // Highlight front rail portal frame with warm brass/amber safety trim & floodlights!
        for (int y = 1; y <= 9; y++) {
            c.set(-5, y, zFront, y % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            c.set(5, y, zFront, y % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        }
        for (int x = -5; x <= 5; x++) {
            c.set(x, 10, zFront, Math.abs(x) % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.DEEPSLATE_BRICKS);
            c.set(x, 10, zFront - 1, Blocks.DEEPSLATE_BRICKS);
            if (Math.abs(x) == 4 || x == 0) {
                c.set(x, 10, zFront - 1, Blocks.SHROOMLIGHT);
            }
        }
        // Pedestrian side doors beside the main rail portal
        for (int side : new int[]{-1, 1}) {
            int dxDoor = side * 9;
            c.clearAir(dxDoor, 1, zFront, dxDoor, 2, zFront);
            c.door(dxDoor, 1, zFront, Direction.SOUTH, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, false);
            c.set(dxDoor, 3, zFront - 1, hangLantern);
        }

        // Tall intact warm-lit glass industrial windows along East & West walls (and rear wall)
        for (int z = zFront + 2; z <= zBack - 2; z += 8) {
            for (int dz = 0; dz < 5; dz++) {
                for (int y = 4; y <= 8; y++) {
                    c.setConn(x0, y, z + dz, Blocks.GLASS_PANE);
                    c.setConn(x1, y, z + dz, Blocks.GLASS_PANE);
                }
            }
        }
        for (int x = -10; x <= 10; x++) {
            if (Math.abs(x) == 5 || Math.abs(x) == 6) continue;
            for (int y = 5; y <= 8; y++) {
                c.setConn(x, y, zBack, Blocks.GLASS_PANE);
            }
        }

        // 3. Vaulted pitched steel-and-timber depot roof with raised skylight ridge + snow layer on top!
        for (int z = zFront - 1; z <= zBack + 1; z++) {
            boolean truss = (z >= zFront && z <= zBack && Math.floorMod(z - zFront, 8) == 0);
            for (int absX = 0; absX <= 19; absX++) {
                int step = (19 - absX) / 4; // 0 at eaves (y=11) -> 4 at ridge (y=15)
                int ry = wallH + 1 + step;
                boolean skylight = (absX <= 2 && z > zFront + 2 && z < zBack - 2 && Math.floorMod(z, 4) != 0);
                Block roofMat = skylight ? Blocks.GLASS : (truss ? Blocks.DEEPSLATE_BRICKS : Blocks.GRAY_CONCRETE);
                c.set(-absX, ry, z, roofMat);
                c.set(absX, ry, z, roofMat);
                if (!skylight && ry <= wallH + 4) {
                    c.snow(-absX, ry + 1, z, 1);
                    c.snow(absX, ry + 1, z, 1);
                }
            }
            // Overhead steel truss beam & bright warm generator-powered hanging lamps every 8 blocks!
            if (truss) {
                for (int x = x0 + 1; x <= x1 - 1; x++) {
                    c.set(x, wallH + 1, z, Blocks.DEEPSLATE_BRICKS);
                }
                for (int lx : new int[]{-13, -7, 7, 13}) {
                    c.set(lx, wallH, z, Blocks.CHAIN);
                    c.set(lx, wallH - 1, z, Math.abs(lx) == 7 ? Blocks.SHROOMLIGHT.defaultBlockState() : hangLantern);
                }
                // High recessed overhead shroomlight directly above train track (zero chimney clearance clash!)
                c.set(0, wallH + 1, z, Blocks.SHROOMLIGHT);
                c.set(0, wallH, z, hangLantern);
                // Warm overhead wall sconces on interior columns
                c.set(x0 + 1, 4, z, floorLantern);
                c.set(x1 - 1, 4, z, floorLantern);
            }
        }
        // Close front & rear gable triangles above wallH
        for (int absX = 0; absX <= 18; absX++) {
            int ry = wallH + 1 + (19 - absX) / 4;
            for (int y = wallH + 1; y < ry; y++) {
                c.set(-absX, y, zFront, Blocks.GRAY_CONCRETE);
                c.set(absX, y, zFront, Blocks.GRAY_CONCRETE);
                c.set(-absX, y, zBack, Blocks.GRAY_CONCRETE);
                c.set(absX, y, zBack, Blocks.GRAY_CONCRETE);
            }
        }

        // End-of-line buffer-stop INSIDE the warm covered depot at dz = +48 (Z = 20048)!
        StationBuilder.buildBufferStop(c, RouteConstants.BUFFER_STOP_OFFSET - 20000);

        // 4. Exterior perimeter BARRICADES & twin warm GUARD TOWERS flanking the rail entrance (|X| >= 6 — rails clear!)
        for (int side : new int[]{-1, 1}) {
            // Sandbag + concrete + plank fortification wall angled slightly across courtyard
            for (int i = 0; i < 11; i++) {
                int bx = side * (7 + i);
                int bz = zFront - 11 + (i / 3);
                c.set(bx, 1, bz, i % 3 == 0 ? Blocks.GRAY_CONCRETE : Blocks.SMOOTH_SANDSTONE);
                c.slab(bx, 2, bz, i % 2 == 0 ? Blocks.SANDSTONE_SLAB : Blocks.OAK_SLAB, false);
                if (i % 4 == 1) c.set(bx, 2, bz, Blocks.OAK_PLANKS);
                // Anti-vehicle iron hedgehog ahead of barricade
                if (i == 2 || i == 6) {
                    c.set(bx, 1, bz - 2, Blocks.ANVIL);
                    c.setConn(bx, 2, bz - 2, Blocks.IRON_BARS);
                }
            }
            // Keep the western tower's roof clear of the outer conductor at X=-12.
            // The eastern tower stays closer to the entrance for the asymmetric courtyard.
            int tx = side < 0 ? -16 : 13;
            int tz = zFront - 6;
            for (int y = 1; y <= 5; y++) {
                c.set(tx - 1, y, tz - 1, Blocks.SPRUCE_LOG);
                c.set(tx + 1, y, tz - 1, Blocks.SPRUCE_LOG);
                c.set(tx - 1, y, tz + 1, Blocks.SPRUCE_LOG);
                c.set(tx + 1, y, tz + 1, Blocks.SPRUCE_LOG);
            }
            c.fill(tx - 1, 4, tz - 1, tx + 1, 4, tz + 1, Blocks.SPRUCE_PLANKS);
            for (int d = -1; d <= 1; d++) {
                c.set(tx + d, 5, tz - 1, Blocks.SPRUCE_FENCE);
                c.set(tx + d, 5, tz + 1, Blocks.SPRUCE_FENCE);
                c.set(tx - 1, 5, tz + d, Blocks.SPRUCE_FENCE);
                c.set(tx + 1, 5, tz + d, Blocks.SPRUCE_FENCE);
            }
            c.fill(tx - 1, 7, tz - 1, tx + 1, 7, tz + 1, Blocks.SPRUCE_SLAB);
            c.set(tx, 6, tz, hangLantern);
            c.set(tx, 5, tz - 1, Blocks.SHROOMLIGHT);
            // Warm brazier campfire right outside the depot portal
            c.set(side * 7, 1, zFront - 4, litFire);
            c.set(side * 8, 1, zFront - 4, Blocks.COBBLESTONE_WALL);
        }

        // 5. Three working DIESEL GENERATORS wired upward to warm overhead lighting!
        buildDieselGenerator(c, -15, 28, Direction.EAST);
        buildDieselGenerator(c, 15, -24, Direction.WEST);
        buildDieselGenerator(c, 15, 34, Direction.WEST);

        // 6. Four cozy survivor TENTS on the interior platforms (green, orange, brown, blue canvas)
        buildCampTent(c, -14, -22, 1, Blocks.GREEN_WOOL);
        buildCampTent(c, -14, 12, 1, Blocks.ORANGE_WOOL);
        buildCampTent(c, 14, 24, -1, Blocks.BROWN_WOOL);
        buildCampTent(c, -14, 38, 1, Blocks.BLUE_WOOL);

        // 7. Burning cozy permanent CAMPFIRES in stone hearths ringed with benches
        int[][] fireSpots = {{-8, -15}, {8, -16}, {-8, 4}, {8, 4}, {-8, 22}, {8, 26}};
        for (int[] fs : fireSpots) {
            int fx = fs[0], fz = fs[1];
            c.set(fx, 0, fz, Blocks.BRICKS);
            c.set(fx, 1, fz, litFire);
            c.slab(fx, 1, fz - 1, Blocks.STONE_BRICK_SLAB, false);
            c.slab(fx, 1, fz + 1, Blocks.STONE_BRICK_SLAB, false);
            c.stair(fx, 1, fz - 2, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
            c.stair(fx, 1, fz + 2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
        }

        // 8. Communal CANTEEN / LOUNGE zone on the West platform (z = -12..-2? Use z = -12..-8 & +18..+24)
        for (int z = -10; z <= -2; z++) {
            for (int x = -16; x <= -11; x++) {
                c.set(x, 1, z, (x == -16 || x == -11 || z == -10 || z == -2) ? Blocks.RED_CARPET : Blocks.BROWN_CARPET);
            }
        }
        for (int z = -9; z <= -5; z++) {
            c.set(-14, 1, z, ModBlocks.TRAIN_TABLE.get());
            c.set(-12, 1, z, ModBlocks.TRAIN_CHAIR.get().defaultBlockState().setValue(TrainChairBlock.FACING, Direction.WEST));
        }
        c.deco(-14, 2, -8, ModBlocks.TRAIN_SAMOVAR.get(), Direction.EAST);
        c.set(-14, 2, -6, ModBlocks.COFFEE_MUG.get().defaultBlockState().setValue(CoffeeMugBlock.FACING, Direction.EAST));
        c.deco(-17, 1, -7, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.EAST);
        c.deco(-17, 3, -7, ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.EAST);
        c.deco(-17, 3, 2, ModBlocks.TRAIN_CLOCK.get(), Direction.EAST);

        // 9. Depot REPAIR WORKSHOP & open welcome supply crates at the warm rear platform (z = 40..49)
        c.set(14, 1, 44, ModBlocks.TRAIN_WORKBENCH.get());
        c.set(14, 1, 46, ModBlocks.TAILOR_STATION.get());
        c.set(16, 1, 45, Blocks.ANVIL);
        c.set(16, 1, 47, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.WEST).setValue(FurnaceBlock.LIT, true));
        c.fill(13, 1, 49, 15, 2, 50, Blocks.COAL_BLOCK); // huge depot coal pile!
        c.bonusCrate(12, 1, 44, ModBlocks.TRAIN_CRATE.get(), Direction.WEST,
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 4),
                new ItemStack(ModItems.TRAIN_COAL.get(), 16),
                new ItemStack(ModItems.ARMY_MEDKIT.get(), 3),
                new ItemStack(ModItems.AMMO_BULLET.get(), 48),
                new ItemStack(Items.COOKED_BEEF, 16),
                new ItemStack(Items.BREAD, 16));
        c.bonusCrate(-12, 1, 46, ModBlocks.TRAIN_CRATE.get(), Direction.EAST,
                new ItemStack(ModItems.SCRAP_METAL.get(), 16),
                new ItemStack(ModItems.THICK_FABRIC.get(), 12),
                new ItemStack(ModItems.COPPER_WIRING.get(), 8),
                new ItemStack(ModItems.CRYO_ALLOY.get(), 6),
                new ItemStack(Items.GOLDEN_APPLE, 3));

        // 10. THREE INTERACTIVE TRADER STALLS (Fuel, Medic/Food, Gear/Ammo)!
        buildTraderStall(c, 13, -8, -1, Blocks.BLACK_WOOL, Blocks.YELLOW_WOOL, Blocks.COAL_BLOCK,
                SurvivorEntity.ROLE_TRADER_FUEL, 0);
        buildTraderStall(c, -13, 2, 1, Blocks.WHITE_WOOL, Blocks.RED_WOOL, ModBlocks.TRAIN_SAMOVAR.get(),
                SurvivorEntity.ROLE_TRADER_MEDIC, 1);
        buildTraderStall(c, 13, 12, -1, Blocks.GREEN_WOOL, Blocks.GRAY_WOOL, Blocks.ANVIL,
                SurvivorEntity.ROLE_TRADER_GEAR, 2);

        // 11. Seven peaceful camp survivors warming by the fires & tending the depot (ZERO bandits!)
        int[][] residents = {
                {-9, -18, 0}, {9, -19, 1}, {-9, -6, 2}, {9, 0, 0},
                {-9, 18, 1}, {9, 22, 2}, {10, 42, 0}
        };
        for (int[] r : residents) {
            c.spawnDepotResident(r[0], 1, r[1], r[0], 1, r[1], 6, r[2]);
        }

        // 12. Register the ENTIRE covered depot & fortified courtyard as a SAFE WARM ZONE!
        warmShelters.add(c.box(x0 - 2, 0, zFront - 14, x1 + 2, wallH + 6, zBack + 2));

        // Ensure crisp clear 9-block-high train clearance portal & central track bay
        c.clearAir(-4, 1, zFront - 14, 4, 9, 47);
        for (int z = zFront - 14; z <= 47; z++) {
            c.set(-2, 1, z, railNS);
            c.set(2, 1, z, railNS);
        }

        buildDepotIntake(c, zFront, false);
    }

    /** Add terminal hardware to an older finished depot without replacing inventories. */
    static void restoreDepotIntake(ServerLevel level, int ox, int by, int sz) {
        buildDepotIntake(new Canvas(level, ox, by, sz, 0x4400DE90L), -34, true);
    }

    private static void buildDepotIntake(Canvas c, int zFront, boolean retrofit) {
        // Substation intake at Z=19966: the three incoming wires end on ceramic
        // insulators on the depot wall, rather than disappearing in mid-air.
        // The last sagging span approaches at dy 7/12 and ends at dy 8/13.
        for (int x = -12; x <= -6; x++) {
            setIntake(c, x, 10, zFront - 1, zFront, Blocks.IRON_BARS, true, retrofit);
        }
        for (int x : new int[]{-12, -6}) {
            setIntake(c, x, 7, zFront - 1, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
            setIntake(c, x, 8, zFront - 1, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
            setIntake(c, x, 8, zFront, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
            setIntake(c, x, 9, zFront - 1, zFront, Blocks.POLISHED_ANDESITE, false, retrofit);
        }
        setIntake(c, -9, 11, zFront - 1, zFront, Blocks.IRON_BARS, true, retrofit);
        setIntake(c, -9, 12, zFront - 1, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
        setIntake(c, -9, 13, zFront - 1, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
        setIntake(c, -9, 13, zFront, zFront, Blocks.QUARTZ_BLOCK, false, retrofit);
        setIntake(c, -10, 11, zFront - 1, zFront, Blocks.SHROOMLIGHT, false, retrofit);
    }

    private static void setIntake(Canvas c, int x, int y, int z, int zFront,
                                  Block block, boolean connect, boolean retrofit) {
        if (retrofit) {
            c.cursor.set(c.ox + x, c.by + y, c.oz + z);
            BlockState existing = c.level.getBlockState(c.cursor);
            if (existing.is(block)) return;
            // The old depot facade/roof may be fitted with an insulator, but an occupied
            // tile entity or unrelated player block is never overwritten by migration.
            boolean originalWall = z == zFront && (existing.is(Blocks.DEEPSLATE_BRICKS)
                    || existing.is(Blocks.GRAY_CONCRETE) || existing.is(Blocks.BRICKS));
            boolean originalRoof = x == -9 && y == 13 && z == zFront - 1 && existing.is(Blocks.GRAY_CONCRETE);
            if (existing.hasBlockEntity() || !(existing.isAir() || existing.is(Blocks.SNOW)
                    || existing.is(Blocks.CHAIN) || originalWall || originalRoof)) return;
        }
        if (connect) c.setConn(x, y, z, block);
        else c.set(x, y, z, block);
    }

    private static void buildDieselGenerator(Canvas c, int cx, int cz, Direction front) {
        c.fill(cx - 1, 0, cz - 1, cx + 1, 0, cz + 2, Blocks.POLISHED_ANDESITE);
        for (int dz = -1; dz <= 2; dz++) {
            c.set(cx, 1, cz + dz, dz == 0 ? Blocks.IRON_BLOCK : Blocks.YELLOW_CONCRETE);
            c.set(cx, 2, cz + dz, dz == 1 ? Blocks.COPPER_BLOCK : Blocks.YELLOW_CONCRETE);
        }
        c.set(cx + front.getStepX(), 1, cz, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(BlastFurnaceBlock.FACING, front).setValue(BlastFurnaceBlock.LIT, true));
        c.set(cx + front.getStepX(), 1, cz + 1, Blocks.REDSTONE_LAMP);
        c.set(cx, 3, cz + 1, Blocks.SHROOMLIGHT);
        // Vertical exhaust pipe & overhead power cable chain up to roof truss!
        for (int y = 3; y <= 10; y++) {
            c.setConn(cx, y, cz - 1, Blocks.IRON_BARS);
            c.set(cx, y, cz + 2, Blocks.CHAIN);
        }
        c.barrel(cx, 1, cz + 3, Direction.UP); // fuel drum
    }

    private static void buildCampTent(Canvas c, int cx, int cz, int openSignX, Block woolColor) {
        int x0 = cx - 2, x1 = cx + 2;
        int z0 = cz - 2, z1 = cz + 2;
        int xOpen = openSignX > 0 ? x1 : x0;
        int xBack = openSignX > 0 ? x0 : x1;
        Direction faceOut = openSignX > 0 ? Direction.EAST : Direction.WEST;
        for (int z = z0; z <= z1; z++) {
            c.set(x0, 1, z, woolColor);
            c.set(x1, 1, z, woolColor);
            c.set(x0, 2, z, woolColor);
            c.set(x1, 2, z, woolColor);
            c.set(cx - 1, 3, z, woolColor);
            c.set(cx + 1, 3, z, woolColor);
            c.set(cx, 4, z, woolColor);
        }
        // Close back, open front flap!
        for (int x = x0; x <= x1; x++) {
            c.set(x, 1, z0, woolColor);
            c.set(x, 2, z0, woolColor);
            c.set(x, 1, z1, woolColor);
            c.set(x, 2, z1, woolColor);
        }
        c.clearAir(xOpen, 1, cz - 1, xOpen, 2, cz + 1);
        c.set(xOpen, 1, z0, Blocks.SPRUCE_FENCE);
        c.set(xOpen, 1, z1, Blocks.SPRUCE_FENCE);
        c.set(cx, 3, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Cozy sleeping bags + resident's personal locked box
        c.set(xBack + openSignX, 1, cz - 1, Blocks.RED_WOOL);
        c.set(xBack + openSignX, 1, cz + 1, Blocks.WHITE_WOOL);
        c.lockedBox(xBack + openSignX, 1, cz, ModBlocks.TRAIN_CRATE.get(), faceOut);
    }

    private static void buildTraderStall(Canvas c, int cx, int cz, int faceSignX,
                                         Block awningA, Block awningB, Block propBlock,
                                         int traderRole, int skinVariant) {
        int counterX = cx + faceSignX * 2;
        int backX = cx - faceSignX * 2;
        Direction faceOut = faceSignX > 0 ? Direction.EAST : Direction.WEST;

        for (int dz = -2; dz <= 2; dz++) {
            // Wooden sales counter
            c.set(counterX, 1, cz + dz, Math.abs(dz) == 2 ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
            if (Math.abs(dz) < 2) c.slab(counterX, 2, cz + dz, Blocks.OAK_SLAB, false);
            // Striped cloth awning overhead
            Block stripe = (Math.floorMod(dz, 2) == 0) ? awningA : awningB;
            c.set(counterX, 4, cz + dz, stripe);
            c.set(cx + faceSignX, 4, cz + dz, stripe);
            c.set(cx, 4, cz + dz, stripe);
            c.set(backX + faceSignX, 4, cz + dz, stripe);
            c.set(backX, 4, cz + dz, stripe);
        }
        // Corner posts & warm stall lanterns
        for (int dz : new int[]{-2, 2}) {
            for (int y = 2; y <= 3; y++) {
                c.set(counterX, y, cz + dz, Blocks.SPRUCE_FENCE);
                c.set(backX, y, cz + dz, Blocks.SPRUCE_FENCE);
            }
        }
        c.set(counterX, 3, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        c.set(cx, 3, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Decorative back shelf prop & barrels
        if (propBlock == ModBlocks.TRAIN_SAMOVAR.get()) {
            c.set(backX, 1, cz, ModBlocks.TRAIN_TABLE.get());
            c.deco(backX, 2, cz, propBlock, faceOut);
        } else {
            c.set(backX, 1, cz, propBlock);
        }
        c.barrel(backX, 1, cz - 1, Direction.UP);
        c.barrel(backX, 1, cz + 1, Direction.UP);
        c.lockedBox(backX, 1, cz - 2, ModBlocks.TRAIN_CRATE.get(), faceOut);

        // Spawn the interactive barter trader right behind the counter!
        c.spawnTrader(cx, 1, cz, traderRole, skinVariant);
    }

    // ==================== ROADSIDE PLAINS MICRO-STRUCTURES (POI_KIND_MICRO_RUIN) ====================

    /**
     * Four varied secondary micro-structures spawned exclusively on open Plains beside the line
     * ({@code |X| = 15..38}, never inside Forest, never obstructing rails).
     */
    static void buildMicroRuinPoi(Canvas c, int baseX, int sideSign, int baseDy, int variant,
                                  int tier, @Nullable List<ShelterBox> coldRuins) {
        int cx = baseX + sideSign * 3;
        Direction faceRail = sideSign > 0 ? Direction.WEST : Direction.EAST;
        ResourceLocation basicLoot = RouteConstants.LOOT_RUINED_HOUSE;
        c.clearAir(cx - 3, baseDy + 1, -4, cx + 3, baseDy + 7, 4);
        c.supportDown(cx - 3, -4, cx + 3, 4, baseDy - 1, 10, Blocks.COBBLESTONE.defaultBlockState());

        switch (Math.floorMod(variant, 4)) {
            case 0 -> {
                // Collapsed wooden line-walker shack / лачуга (5x5) with 1 basic crate & 30s campfire
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        c.set(cx + dx, baseDy, dz, wall ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS);
                        if (corner) {
                            for (int y = 1; y <= 3; y++) c.set(cx + dx, baseDy + y, dz, Blocks.ACACIA_LOG);
                        } else if (wall && !(dx == -sideSign * 2 && dz == 0)) {
                            int h = 1 + c.rng.nextInt(3);
                            for (int y = 1; y <= h; y++) {
                                if (c.rng.nextFloat() < 0.78F) c.set(cx + dx, baseDy + y, dz, Blocks.SPRUCE_PLANKS);
                            }
                        }
                        if (c.rng.nextFloat() < 0.55F) {
                            c.slab(cx + dx, baseDy + 4, dz, Blocks.SPRUCE_SLAB, true);
                            c.snow(cx + dx, baseDy + 5, dz, 1);
                        }
                    }
                }
                c.set(cx + sideSign, baseDy + 1, -1, Blocks.BRICKS);
                c.set(cx + sideSign, baseDy + 2, -1, Blocks.BRICKS);
                c.set(cx + sideSign, baseDy + 4, -1, Blocks.SPRUCE_PLANKS);
                c.roofBeacon(cx + sideSign, baseDy + 5, -1);
                c.coldCampfire(cx, baseDy + 1, 0, faceRail);
                c.lootBox(cx + sideSign, baseDy + 1, 1, ModBlocks.TRAIN_CRATE.get(), faceRail, basicLoot);
                if (coldRuins != null) coldRuins.add(c.box(cx - 2, baseDy + 1, -2, cx + 2, baseDy + 4, 2));
            }
            case 1 -> {
                // Derailed abandoned coal minecart & snapped siding spur
                BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
                for (int z = -4; z <= 4; z++) {
                    c.set(cx, baseDy, z, z % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.GRAVEL);
                    c.set(cx + sideSign, baseDy, z, Blocks.GRAVEL);
                    if (Math.abs(z) >= 2 && c.rng.nextFloat() < 0.85F) {
                        c.set(cx, baseDy + 1, z, railNS);
                    }
                }
                // Tipped rusted steel ore cart shell + spilled coal
                c.fill(cx, baseDy + 1, -1, cx + sideSign, baseDy + 1, 1, Blocks.DEEPSLATE_BRICKS);
                c.set(cx, baseDy + 2, -1, Blocks.CAULDRON);
                c.set(cx + sideSign, baseDy + 2, 0, Blocks.COAL_BLOCK);
                c.set(cx - sideSign, baseDy + 1, 0, Blocks.COAL_BLOCK);
                c.snow(cx + sideSign, baseDy + 3, 0, 1);
                c.lootBox(cx + sideSign, baseDy + 1, 2, ModBlocks.TRAIN_COAL_BIN.get(), faceRail, basicLoot);
            }
            case 2 -> {
                // Ruined stone-brick foundation, crooked fence line & extinguished campfire
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        if (c.rng.nextFloat() < 0.72F) c.set(cx + dx, baseDy, dz, c.grimeFloor());
                    }
                }
                for (int i = -2; i <= 2; i++) {
                    int h = 1 + c.rng.nextInt(3);
                    for (int y = 1; y <= h; y++) c.set(cx + sideSign * 2, baseDy + y, i, Blocks.CRACKED_STONE_BRICKS);
                    if (c.rng.nextFloat() < 0.45F) c.setConn(cx + sideSign * 2, baseDy + h + 1, i, Blocks.IRON_BARS);
                }
                for (int fz = -4; fz <= 4; fz++) {
                    if (Math.abs(fz) > 1 && c.rng.nextFloat() < 0.7F) c.set(cx - sideSign * 2, baseDy + 1, fz, Blocks.SPRUCE_FENCE);
                }
                c.coldCampfire(cx, baseDy + 1, 0, faceRail);
                c.barrel(cx + sideSign, baseDy + 1, -2, Direction.UP);
                c.lootBox(cx + sideSign, baseDy + 1, 2, ModBlocks.TRAIN_CRATE.get(), faceRail,
                        tier >= 2 ? RouteConstants.lootForTier(tier) : basicLoot);
            }
            default -> {
                // Abandoned snow-buried Soviet sedan by roadside rubble & sign
                Block[] colors = {Blocks.RED_TERRACOTTA, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA};
                Block color = colors[c.rng.nextInt(colors.length)];
                buildAbandonedCar(c, cx, baseDy, 0, c.rng.nextBoolean(), color);
                c.barrel(cx + sideSign * 2, baseDy + 1, -2, Direction.UP);
                c.setConn(cx - sideSign * 2, baseDy + 1, 3, Blocks.IRON_BARS);
                c.setConn(cx - sideSign * 2, baseDy + 2, 3, Blocks.IRON_BARS);
                c.set(cx - sideSign * 2, baseDy + 3, 3, Blocks.YELLOW_CONCRETE);
                c.lootBox(cx + sideSign * 2, baseDy + 1, 2, ModBlocks.TRAIN_CRATE.get(), faceRail, basicLoot);
            }
        }
    }
}
