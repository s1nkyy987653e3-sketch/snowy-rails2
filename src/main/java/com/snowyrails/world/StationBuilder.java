package com.snowyrails.world;

import com.snowyrails.block.FlickeringLampBlock;
import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import com.snowyrails.world.RouteConstants.ShelterBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Random;

/**
 * Handcrafted cozy Soviet-winter railway structure & landscape generator:
 * <ul>
 *   <li>Starting Depot platform ("Отправление")</li>
 *   <li>Station 1 — «Полустанок Берёзовый» (Tier 1 -> Tier 2, cozy timber halt)</li>
 *   <li>Station 2 — «Сосновый Узел» (Tier 2 -> Tier 3, two-story brick depot, water tower, parked green boxcar)</li>
 *   <li>Station 3 — «Обсерватория „Север-7“» (Tier 3 -> Tier 4, polar lab dome, boiler plant, cozy bunkhouse)</li>
 *   <li>Station 4 — «Лагерь „Надежда“» (Stage 7 Finale teaser, warm lodge, bonfire plaza & clearing)</li>
 *   <li>3 animated openable railway semaphore gates (red locked <-> green open)</li>
 *   <li>4 alternating charming roadside vignettes & snow-blanketed Siberian spruce corridor</li>
 * </ul>
 * <p>
 * <b>VS2 Clearance Contract:</b> The 7-wide train occupies {@code dx in [-3..+3], dy in [1..8]}.
 * Every station platform starts at {@code dx = ±5} ({@code dy = 2} flush with the wagon floor),
 * leaving a clean 1-block air buffer at {@code dx = ±4} and overhead beams at {@code dy >= 10}
 * so the moving ship never snags.
 */
public final class StationBuilder {
    private static final int FAST_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SHAPE_FLAGS = Block.UPDATE_ALL;

    private StationBuilder() {
    }

    // ==================== LIGHTWEIGHT RELATIVE BUILDER ====================

    private static final class Ctx {
        final ServerLevel level;
        final int ox, by, oz;
        final Random rng;
        final List<ShelterBox> shelters;
        final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        Ctx(ServerLevel level, int ox, int by, int oz, long seed, List<ShelterBox> shelters) {
            this.level = level;
            this.ox = ox;
            this.by = by;
            this.oz = oz;
            this.rng = new Random(seed);
            this.shelters = shelters;
        }

        BlockPos pos(int dx, int dy, int dz) {
            return new BlockPos(ox + dx, by + dy, oz + dz);
        }

        void set(int dx, int dy, int dz, BlockState state) {
            m.set(ox + dx, by + dy, oz + dz);
            level.setBlock(m, state, FAST_FLAGS);
        }

        void setShape(int dx, int dy, int dz, BlockState state) {
            m.set(ox + dx, by + dy, oz + dz);
            level.setBlock(m, state, SHAPE_FLAGS);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
            int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
            int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int x = minX; x <= maxX; x++) {
                        m.set(ox + x, by + y, oz + z);
                        level.setBlock(m, state, FAST_FLAGS);
                    }
                }
            }
        }

        void clearAir(int x1, int y1, int z1, int x2, int y2, int z2) {
            fill(x1, y1, z1, x2, y2, z2, Blocks.AIR.defaultBlockState());
        }

        void addShelter(int x1, int y1, int z1, int x2, int y2, int z2) {
            if (shelters != null) {
                shelters.add(new ShelterBox(
                        ox + Math.min(x1, x2), by + Math.min(y1, y2), oz + Math.min(z1, z2),
                        ox + Math.max(x1, x2), by + Math.max(y1, y2), oz + Math.max(z1, z2)
                ));
            }
        }

        /**
         * Builds a grounded snowy foundation pad (never floating over caves/water/valleys)
         * and clears all terrain/trees cleanly inside the building airspace above.
         */
        void prepareSnowPad(int x1, int z1, int x2, int z2, int topY, int clearUpToY, boolean arcticIce) {
            int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
            int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
            BlockState topSnow = Blocks.SNOW_BLOCK.defaultBlockState();
            BlockState sub = arcticIce ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
            BlockState support = arcticIce ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            BlockState dirt = Blocks.DIRT.defaultBlockState();
            BlockState air = Blocks.AIR.defaultBlockState();
            int minWorldY = level.getMinBuildHeight();

            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    if (Math.abs(x) <= 4) {
                        continue; // Never disturb the track clearance envelope here
                    }
                    // Clear air above pad
                    for (int y = topY + 1; y <= clearUpToY; y++) {
                        m.set(ox + x, by + y, oz + z);
                        if (!level.getBlockState(m).isAir()) {
                            level.setBlock(m, air, FAST_FLAGS);
                        }
                    }
                    // Snow top & solid sub-base
                    set(x, topY, z, topSnow);
                    set(x, topY - 1, z, sub);
                    // Fill underneath along edges & every 2 blocks (solid perimeter skirt + dirt core)
                    boolean perimeter = (x == minX || x == maxX || z == minZ || z == maxZ);
                    boolean pillar = ((x & 3) == 0 && (z & 3) == 0);
                    int maxDepth = perimeter ? 14 : (pillar ? 20 : 4);
                    for (int d = 2; d <= maxDepth; d++) {
                        int wy = by + topY - d;
                        if (wy <= minWorldY) break;
                        m.set(ox + x, wy, oz + z);
                        BlockState cur = level.getBlockState(m);
                        if (!cur.isAir() && cur.getFluidState().isEmpty() && !cur.is(Blocks.SNOW)) {
                            break;
                        }
                        level.setBlock(m, (perimeter || pillar) ? support : dirt, FAST_FLAGS);
                    }
                }
            }
        }

        void ensureTrackCorridorClear(int zMin, int zMax, int maxY) {
            clearAir(-4, 2, zMin, 4, maxY, zMax);
            // Keep dx = ±4 at dy = 1 clear too so the moving ship's lower bogies have full air buffer
            for (int z = zMin; z <= zMax; z++) {
                set(-4, 1, z, Blocks.AIR.defaultBlockState());
                set(4, 1, z, Blocks.AIR.defaultBlockState());
            }
        }

        void door(int dx, int dy, int dz, Direction facing) {
            BlockState lo = ModBlocks.TRAIN_DOOR.get().defaultBlockState()
                    .setValue(DoorBlock.FACING, facing)
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                    .setValue(DoorBlock.OPEN, false);
            set(dx, dy, dz, lo);
            set(dx, dy + 1, dz, lo.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        void bed(int footX, int dy, int footZ, Direction towardHead, Block bedBlock) {
            BlockState foot = bedBlock.defaultBlockState()
                    .setValue(TrainBedBlock.FACING, towardHead)
                    .setValue(TrainBedBlock.PART, BedPart.FOOT)
                    .setValue(TrainBedBlock.OCCUPIED, false);
            set(footX, dy, footZ, foot);
            set(footX + towardHead.getStepX(), dy, footZ + towardHead.getStepZ(),
                    foot.setValue(TrainBedBlock.PART, BedPart.HEAD));
        }

        void wallCarpet(int dx, int botY, int dz, Direction facingInward) {
            // Right-direction vector when standing in front looking at the wall
            Direction right = facingInward.getCounterClockWise();
            for (int col = 0; col < 3; col++) {
                int cx = dx + right.getStepX() * col;
                int cz = dz + right.getStepZ() * col;
                for (int row = 0; row < 2; row++) {
                    set(cx, botY + row, cz, ModBlocks.TRAIN_WALL_CARPET.get().defaultBlockState()
                            .setValue(SovietCarpetBlock.FACING, facingInward)
                            .setValue(SovietCarpetBlock.COL, col)
                            .setValue(SovietCarpetBlock.ROW, row));
                }
            }
        }

        void sofaRow(int startX, int dy, int startZ, Direction facing, Direction along, int count) {
            for (int i = 0; i < count; i++) {
                TrainSofaBlock.SofaPart part;
                if (count == 1) {
                    part = TrainSofaBlock.SofaPart.SINGLE;
                } else if (i == 0) {
                    part = TrainSofaBlock.SofaPart.LEFT;
                } else if (i == count - 1) {
                    part = TrainSofaBlock.SofaPart.RIGHT;
                } else {
                    part = TrainSofaBlock.SofaPart.MIDDLE;
                }
                set(startX + along.getStepX() * i, dy, startZ + along.getStepZ() * i,
                        ModBlocks.TRAIN_SOFA.get().defaultBlockState()
                                .setValue(TrainSofaBlock.FACING, facing)
                                .setValue(TrainSofaBlock.PART, part));
            }
        }

        void lootContainer(int dx, int dy, int dz, Block storageBlock, Direction facing, ResourceLocation lootTable) {
            BlockPos p = pos(dx, dy, dz);
            level.setBlock(p, storageBlock.defaultBlockState().setValue(TrainStorageBlock.FACING, facing), SHAPE_FLAGS);
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof TrainStorageBlockEntity storage) {
                storage.setLootTable(lootTable, rng.nextLong());
                storage.setChanged();
            }
        }

        void stockedContainer(int dx, int dy, int dz, Block storageBlock, Direction facing, List<ItemStack> items) {
            BlockPos p = pos(dx, dy, dz);
            level.setBlock(p, storageBlock.defaultBlockState().setValue(TrainStorageBlock.FACING, facing), SHAPE_FLAGS);
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof TrainStorageBlockEntity storage) {
                storage.clearContent();
                for (int i = 0; i < items.size() && i < storage.getContainerSize(); i++) {
                    storage.setItem(i, items.get(i).copy());
                }
                storage.setChanged();
            }
        }

        void lantern(int dx, int dy, int dz, boolean hanging) {
            set(dx, dy, dz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
        }

        void lamp(int dx, int dy, int dz) {
            set(dx, dy, dz, ModBlocks.TRAIN_LAMP.get().defaultBlockState()
                    .setValue(FlickeringLampBlock.LIT, true)
                    .setValue(FlickeringLampBlock.ENABLED, true));
        }

        void deskLamp(int dx, int dy, int dz) {
            set(dx, dy, dz, ModBlocks.TRAIN_DESK_LAMP.get().defaultBlockState()
                    .setValue(FlickeringLampBlock.LIT, true)
                    .setValue(FlickeringLampBlock.ENABLED, true));
        }

        void campfireBarrel(int dx, int dy, int dz) {
            set(dx, dy - 1, dz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            set(dx, dy, dz, Blocks.CAMPFIRE.defaultBlockState()
                    .setValue(CampfireBlock.LIT, true)
                    .setValue(CampfireBlock.SIGNAL_FIRE, false));
            // Cozy surrounding half-slab stone rim so players can warm their hands right beside it
            BlockState slab = Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                set(dx + d.getStepX(), dy, dz + d.getStepZ(), slab);
            }
        }

        void chimneyWithSmoke(int dx, int botY, int topY, int dz, BlockState brick) {
            for (int y = botY; y <= topY; y++) {
                set(dx, y, dz, brick);
            }
            set(dx, topY + 1, dz, Blocks.CAMPFIRE.defaultBlockState()
                    .setValue(CampfireBlock.LIT, true)
                    .setValue(CampfireBlock.SIGNAL_FIRE, true));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                set(dx + d.getStepX(), topY + 1, dz + d.getStepZ(),
                        Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                                .setValue(TrapDoorBlock.FACING, d)
                                .setValue(TrapDoorBlock.OPEN, true));
            }
        }

        /**
         * Builds a pitched snowy gable roof running lengthwise along Z (ridge parallel to track).
         */
        void gableRoofAlongZ(int x1, int x2, int z1, int z2, int eaveY, BlockState stairBlock, BlockState gableWall, boolean addIcicles) {
            int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
            int width = maxX - minX + 1;
            int half = width / 2;
            BlockState slab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            BlockState snowLayer = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
            BlockState snowTop = Blocks.SNOW_BLOCK.defaultBlockState();

            for (int step = 0; step <= half; step++) {
                int lx = minX - 1 + step;
                int rx = maxX + 1 - step;
                int y = eaveY + step;
                if (lx > rx) break;
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    if (lx == rx) {
                        set(lx, y, z, snowTop);
                        set(lx, y - 1, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    } else {
                        set(lx, y, z, stairBlock.setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
                        set(rx, y, z, stairBlock.setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
                        if (step > 0 && step < half && rng.nextFloat() < 0.72F) {
                            set(lx, y + 1, z, snowLayer);
                        }
                        if (step > 0 && step < half && rng.nextFloat() < 0.72F) {
                            set(rx, y + 1, z, snowLayer);
                        }
                    }
                }
                // Fill triangular gable walls at z1 and z2
                if (step > 0 && lx + 1 <= rx - 1) {
                    for (int gx = lx + 1; gx <= rx - 1; gx++) {
                        set(gx, y - 1, z1, gableWall);
                        set(gx, y - 1, z2, gableWall);
                    }
                }
                // Cap ridge smoothly on even widths
                if (rx - lx == 1) {
                    for (int z = z1 - 1; z <= z2 + 1; z++) {
                        set(lx, y + 1, z, slab);
                        set(rx, y + 1, z, slab);
                    }
                }
            }
            if (addIcicles) {
                for (int z = z1; z <= z2; z++) {
                    if (rng.nextFloat() < 0.45F && Math.abs(minX - 1) > 4) {
                        set(minX - 1, eaveY - 1, z, deco(ModBlocks.TRAIN_ICICLES.get(), Direction.WEST));
                    }
                    if (rng.nextFloat() < 0.45F && Math.abs(maxX + 1) > 4) {
                        set(maxX + 1, eaveY - 1, z, deco(ModBlocks.TRAIN_ICICLES.get(), Direction.EAST));
                    }
                }
            }
        }

        /**
         * Builds a lush snow-covered Siberian spruce pine tree.
         */
        void spruceTree(int dx, int baseY, int dz, int height) {
            if (Math.abs(dx) <= 6) return;
            BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
            BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            BlockState snow1 = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
            BlockState snowThin = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);

            for (int y = 0; y < height; y++) {
                set(dx, baseY + y, dz, log);
            }
            int crownStart = 2;
            for (int y = crownStart; y <= height + 1; y++) {
                int relTop = (height + 1) - y;
                int rad;
                if (relTop == 0) rad = 0;
                else if (relTop == 1) rad = 1;
                else if (relTop == 2) rad = 1;
                else if (relTop <= 4) rad = 2;
                else if (relTop % 2 == 0) rad = 3;
                else rad = 2;

                for (int lz = -rad; lz <= rad; lz++) {
                    for (int lx = -rad; lx <= rad; lx++) {
                        if (lx == 0 && lz == 0 && y < height) continue;
                        if (Math.abs(lx) + Math.abs(lz) > rad + 1) continue;
                        if (Math.abs(dx + lx) <= 5) continue; // Keep track envelope crisp
                        set(dx + lx, baseY + y, dz + lz, leaves);
                    }
                }
            }
            // Dust exposed top foliage with soft snow layers
            for (int lz = -3; lz <= 3; lz++) {
                for (int lx = -3; lx <= 3; lx++) {
                    if (Math.abs(dx + lx) <= 5) continue;
                    for (int y = height + 1; y >= crownStart; y--) {
                        m.set(ox + dx + lx, by + baseY + y, oz + dz + lz);
                        if (level.getBlockState(m).is(Blocks.SPRUCE_LEAVES)) {
                            m.set(ox + dx + lx, by + baseY + y + 1, oz + dz + lz);
                            if (level.getBlockState(m).isAir()) {
                                level.setBlock(m, rng.nextFloat() < 0.6F ? snow1 : snowThin, FAST_FLAGS);
                            }
                            break;
                        }
                    }
                }
            }
        }

        void dustSnowOnGround(int x1, int z1, int x2, int z2, int groundY, float chance) {
            int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
            int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    if (Math.abs(x) <= 4) continue;
                    m.set(ox + x, by + groundY, oz + z);
                    BlockState below = level.getBlockState(m);
                    if (below.is(Blocks.SNOW_BLOCK)) {
                        m.set(ox + x, by + groundY + 1, oz + z);
                        if (level.getBlockState(m).isAir() && rng.nextFloat() < chance) {
                            int layers = 1 + rng.nextInt(3);
                            level.setBlock(m, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers), FAST_FLAGS);
                        }
                    }
                }
            }
        }
    }

    private static BlockState deco(Block b, Direction facing) {
        return b.defaultBlockState().setValue(TrainDecoBlock.FACING, facing);
    }

    private static BlockState logAxis(Direction.Axis axis) {
        return Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState chair(Direction facing) {
        return ModBlocks.TRAIN_CHAIR.get().defaultBlockState().setValue(TrainChairBlock.FACING, facing);
    }

    private static BlockState radio(Direction facing) {
        return ModBlocks.TRAIN_RADIO.get().defaultBlockState()
                .setValue(TrainRadioBlock.FACING, facing)
                .setValue(TrainRadioBlock.LIT, false);
    }

    private static void buildPlatformEdge(Ctx c, int sideSign, int innerX, int outerX, int zMin, int zMax, BlockState deck, BlockState curb, BlockState under) {
        int x1 = Math.min(innerX * sideSign, outerX * sideSign);
        int x2 = Math.max(innerX * sideSign, outerX * sideSign);
        int curbX = innerX * sideSign;
        for (int z = zMin; z <= zMax; z++) {
            for (int x = x1; x <= x2; x++) {
                c.set(x, 0, z, under);
                c.set(x, 1, z, under);
                c.set(x, 2, z, x == curbX ? curb : deck);
            }
        }
        // Cozy sloping entry stairs at both ends of platform
        Direction stairSouth = Direction.NORTH;
        Direction stairNorth = Direction.SOUTH;
        BlockState stN = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, stairNorth).setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState stS = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, stairSouth).setValue(StairBlock.HALF, Half.BOTTOM);
        for (int x = x1; x <= x2; x++) {
            c.set(x, 1, zMin - 1, under);
            c.set(x, 2, zMin - 1, stN);
            c.set(x, 1, zMin - 2, stN);
            c.set(x, 1, zMax + 1, under);
            c.set(x, 2, zMax + 1, stS);
            c.set(x, 1, zMax + 2, stS);
        }
    }

    // ==================== STARTING DEPOT ("ОТПРАВЛЕНИЕ") ====================

    public static void buildStartingDepot(ServerLevel level, int ox, int by, int oz) {
        Ctx c = new Ctx(level, ox, by, oz, level.getSeed() ^ 0x57A1L, null);
        c.prepareSnowPad(5, -21, 14, 21, 0, 12, false);

        BlockState deck = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState curb = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        buildPlatformEdge(c, 1, 5, 10, -16, 16, deck, curb, stone);

        // Warm overhanging timber canopy along the middle
        for (int z = -10; z <= 10; z += 5) {
            c.set(9, 3, z, Blocks.SPRUCE_LOG.defaultBlockState());
            c.set(9, 4, z, Blocks.SPRUCE_LOG.defaultBlockState());
            c.set(9, 5, z, Blocks.SPRUCE_LOG.defaultBlockState());
            c.set(9, 6, z, Blocks.SPRUCE_LOG.defaultBlockState());
            c.set(6, 6, z, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            c.lantern(6, 5, z, true);
        }
        c.fill(6, 7, -11, 10, 7, 11, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        for (int z = -11; z <= 11; z++) {
            for (int x = 6; x <= 10; x++) {
                if (c.rng.nextFloat() < 0.85F) {
                    c.set(x, 8, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + c.rng.nextInt(2)));
                }
            }
        }

        // Cozy waiting bench, route map signboard, campfire barrel & starter coal bin
        c.sofaRow(9, 3, -3, Direction.WEST, Direction.SOUTH, 3);
        c.set(10, 4, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        c.set(10, 5, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        c.set(9, 4, 0, deco(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.WEST));
        c.set(9, 5, 0, deco(ModBlocks.TRAIN_CLOCK.get(), Direction.WEST));
        c.campfireBarrel(8, 3, 12);
        c.stockedContainer(9, 3, 6, ModBlocks.TRAIN_COAL_BIN.get(), Direction.WEST, List.of(
                new ItemStack(ModItems.TRAIN_COAL.get(), 6),
                new ItemStack(Items.BREAD, 6),
                new ItemStack(ModItems.BANDAGE.get(), 2)
        ));
        c.set(9, 3, 7, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.WEST));

        // Flanking snowy pines
        c.spruceTree(13, 1, -16, 8);
        c.spruceTree(13, 1, 15, 9);
        c.spruceTree(-11, 1, -12, 8);
        c.spruceTree(-12, 1, 11, 9);
    }

    // ==================== STATION 1: «ПОЛУСТАНОК БЕРЁЗОВЫЙ» ====================

    public static void buildStation1BirchHalt(ServerLevel level, int ox, int by, int sz, List<ShelterBox> shelters) {
        Ctx c = new Ctx(level, ox, by, sz, level.getSeed() ^ 0x1111L, shelters);
        c.prepareSnowPad(5, -30, 29, 30, 1, 16, false);
        c.prepareSnowPad(-26, -26, -5, 26, 1, 16, false);
        c.ensureTrackCorridorClear(-30, 30, 16);

        BlockState deck = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState darkWood = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState curb = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState brick = Blocks.BRICKS.defaultBlockState();
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState wallWood = ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState();
        BlockState beam = ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState();
        BlockState stairSpruce = Blocks.SPRUCE_STAIRS.defaultBlockState();
        BlockState rail = Blocks.SPRUCE_FENCE.defaultBlockState();

        // Twin cozy boarding platforms flush with wagon floor (dy = 2)
        buildPlatformEdge(c, 1, 5, 10, -24, 24, deck, curb, stone);
        buildPlatformEdge(c, -1, 5, 9, -20, 20, deck, curb, stone);

        // Warm platform canopy (east side)
        for (int z = -18; z <= 18; z += 6) {
            c.fill(9, 3, z, 9, 6, z, log);
            c.set(6, 6, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            c.set(7, 6, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            c.set(8, 6, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            c.lantern(6, 5, z, true);
        }
        c.fill(6, 7, -19, 10, 7, 19, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        for (int z = -19; z <= 19; z++) {
            for (int x = 6; x <= 10; x++) {
                if (c.rng.nextFloat() < 0.85F) {
                    c.set(x, 8, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + c.rng.nextInt(2)));
                }
            }
            if (Math.floorMod(z, 6) == 3) {
                c.set(6, 6, z, deco(ModBlocks.TRAIN_ICICLES.get(), Direction.WEST));
            }
        }
        // West platform lantern posts
        for (int z = -15; z <= 15; z += 10) {
            c.fill(-8, 3, z, -8, 6, z, log);
            c.set(-7, 6, z, rail);
            c.lantern(-7, 5, z, true);
        }

        // Open-air warming campfire barrels on platforms (so Tier 1 30s timer feels smooth & fair!)
        c.campfireBarrel(8, 3, -15);
        c.campfireBarrel(8, 3, 16);
        c.campfireBarrel(-7, 3, 0);

        // --- BUILDING 1A: Heated Wooden Station House & Waiting Room (East, dx=11..22, dz=-12..7) ---
        c.fill(11, 2, -12, 22, 2, 7, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());
        c.fill(11, 1, -12, 22, 1, 7, stone);
        for (int y = 3; y <= 6; y++) {
            for (int x = 11; x <= 22; x++) {
                c.set(x, y, -12, y == 3 ? beam : wallWood);
                c.set(x, y, 7, y == 3 ? beam : wallWood);
            }
            for (int z = -12; z <= 7; z++) {
                c.set(11, y, z, y == 3 ? beam : wallWood);
                c.set(22, y, z, y == 3 ? beam : wallWood);
            }
            // Corner log pillars
            c.set(11, y, -12, log);
            c.set(22, y, -12, log);
            c.set(11, y, 7, log);
            c.set(22, y, 7, log);
        }
        c.clearAir(12, 3, -11, 21, 6, 6);
        // Vaulted ceiling so TRAIN_LAMP canopy rods flush-mount neatly
        c.fill(11, 7, -12, 22, 7, 7, ModBlocks.HULL_CEILING.get().defaultBlockState());
        c.gableRoofAlongZ(11, 22, -12, 7, 7, stairSpruce, deck, true);
        c.chimneyWithSmoke(20, 7, 13, -7, brick);

        // Entry doors facing the platform + warm curtained windows
        c.door(11, 3, -3, Direction.WEST);
        c.door(11, 3, -2, Direction.WEST);
        c.set(10, 5, -3, deco(ModBlocks.SIGN_EXIT.get(), Direction.WEST));
        c.lantern(10, 5, -2, true);
        for (int wz : new int[]{-9, -8, 1, 2, 4, 5}) {
            c.set(11, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
            c.set(22, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
        }
        for (int wx : new int[]{14, 15, 18, 19}) {
            c.set(wx, 4, -12, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.NORTH));
            c.set(wx, 4, 7, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.SOUTH));
        }

        // Cozy waiting hall interior
        for (int z = -10; z <= 5; z++) {
            c.set(15, 3, z, ModBlocks.HULL_RUNNER_CARPET.get().defaultBlockState());
            c.set(16, 3, z, ModBlocks.HULL_RUNNER_CARPET.get().defaultBlockState());
        }
        c.set(20, 2, -7, ModBlocks.HULL_FLOOR_HEARTH.get().defaultBlockState());
        c.set(20, 3, -7, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST)); // Radiates warmth!
        c.set(21, 3, -8, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.WEST));
        c.sofaRow(13, 3, -10, Direction.SOUTH, Direction.EAST, 3);
        c.sofaRow(19, 3, 2, Direction.WEST, Direction.SOUTH, 3);
        // Tea table with glowing samovar & cups + working VEF radio!
        c.set(18, 3, -2, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(18, 4, -2, deco(ModBlocks.TRAIN_SAMOVAR.get(), Direction.WEST));
        c.set(18, 3, -1, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(18, 4, -1, deco(ModBlocks.PODSTAKANNIK.get(), Direction.WEST));
        c.set(17, 3, -2, chair(Direction.EAST));
        c.set(20, 3, -10, ModBlocks.TRAIN_COUNTER.get().defaultBlockState());
        c.set(20, 4, -10, radio(Direction.SOUTH));
        c.set(21, 3, -10, ModBlocks.TRAIN_COUNTER.get().defaultBlockState());
        c.set(21, 4, -10, ModBlocks.COFFEE_MUG.get().defaultBlockState());
        // Cozy Soviet wall carpet, clock, route map, potted plants & warm overhead lanterns
        c.wallCarpet(21, 4, -4, Direction.WEST);
        c.set(12, 5, -6, deco(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.EAST));
        c.set(12, 5, 0, deco(ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.EAST));
        c.set(16, 5, -11, deco(ModBlocks.TRAIN_CLOCK.get(), Direction.SOUTH));
        c.set(12, 3, 5, deco(ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST));
        c.set(21, 3, 5, deco(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        c.set(13, 3, 5, deco(ModBlocks.TRAIN_RADIATOR.get(), Direction.NORTH));
        c.lantern(14, 6, -7, true);
        c.lantern(19, 6, -7, true);
        c.lantern(14, 6, 2, true);
        c.lantern(19, 6, 2, true);

        // 3 loot containers inside Station House
        c.lootContainer(12, 3, -11, ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_1);
        c.lootContainer(13, 3, 6, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_STATION_1);
        c.lootContainer(17, 3, 6, ModBlocks.TRAIN_LOCKER.get(), Direction.NORTH, RouteConstants.LOOT_STATION_1);
        c.addShelter(12, 3, -11, 21, 6, 6);

        // --- BUILDING 1B: Hunter's Cabin & Woodshed (East-South, dx=12..22, dz=12..23) ---
        c.fill(12, 2, 12, 22, 2, 23, darkWood);
        c.fill(12, 1, 12, 22, 1, 23, stone);
        for (int y = 3; y <= 5; y++) {
            for (int x = 12; x <= 22; x++) {
                c.set(x, y, 12, logAxis(Direction.Axis.X));
                c.set(x, y, 23, logAxis(Direction.Axis.X));
            }
            for (int z = 12; z <= 23; z++) {
                c.set(12, y, z, logAxis(Direction.Axis.Z));
                c.set(22, y, z, logAxis(Direction.Axis.Z));
            }
            c.set(12, y, 12, log); c.set(22, y, 12, log);
            c.set(12, y, 23, log); c.set(22, y, 23, log);
        }
        c.clearAir(13, 3, 13, 21, 5, 22);
        c.fill(12, 6, 12, 22, 6, 23, deck);
        c.gableRoofAlongZ(12, 22, 12, 23, 6, stairSpruce, deck, true);
        c.chimneyWithSmoke(20, 6, 11, 20, Blocks.COBBLESTONE.defaultBlockState());
        c.door(12, 3, 17, Direction.WEST);
        c.set(12, 4, 15, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
        c.set(12, 4, 20, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
        c.set(17, 4, 12, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.NORTH));
        c.set(20, 3, 20, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST));
        c.bed(14, 3, 21, Direction.EAST, ModBlocks.TRAIN_BED_RED.get());
        c.set(17, 3, 17, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.deskLamp(17, 4, 17);
        c.set(16, 3, 17, chair(Direction.EAST));
        c.set(21, 3, 15, deco(ModBlocks.TRAIN_COAT_RACK.get(), Direction.WEST));
        c.lantern(15, 5, 15, true);
        c.lantern(19, 5, 19, true);
        // 4 loot containers (hunter's fur/fabric stash!)
        c.lootContainer(13, 3, 13, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_1);
        c.lootContainer(14, 3, 13, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_1);
        c.lootContainer(21, 3, 13, ModBlocks.TRAIN_LOCKER.get(), Direction.WEST, RouteConstants.LOOT_STATION_1);
        c.lootContainer(21, 3, 18, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_1);
        c.addShelter(13, 3, 13, 21, 5, 22);

        // --- BUILDING 1C: West Cargo Warehouse & Coal Siding (dx=-21..-10, dz=-14..13) ---
        c.fill(-21, 2, -14, -10, 2, 13, ModBlocks.HULL_FLOOR_WORKSHOP.get().defaultBlockState());
        c.fill(-21, 1, -14, -10, 1, 13, stone);
        BlockState greenHull = ModBlocks.HULL_GREEN.get().defaultBlockState();
        for (int y = 3; y <= 6; y++) {
            for (int x = -21; x <= -10; x++) {
                c.set(x, y, -14, y == 3 ? stone : (y == 6 ? beam : greenHull));
                c.set(x, y, 13, y == 3 ? stone : (y == 6 ? beam : greenHull));
            }
            for (int z = -14; z <= 13; z++) {
                c.set(-21, y, z, y == 3 ? stone : (y == 6 ? beam : greenHull));
                c.set(-10, y, z, y == 3 ? stone : (y == 6 ? beam : greenHull));
            }
            c.set(-21, y, -14, ModBlocks.HULL_PILLAR.get().defaultBlockState());
            c.set(-10, y, -14, ModBlocks.HULL_PILLAR.get().defaultBlockState());
            c.set(-21, y, 13, ModBlocks.HULL_PILLAR.get().defaultBlockState());
            c.set(-10, y, 13, ModBlocks.HULL_PILLAR.get().defaultBlockState());
        }
        c.clearAir(-20, 3, -13, -11, 6, 12);
        c.fill(-21, 7, -14, -10, 7, 13, deck);
        c.gableRoofAlongZ(-21, -10, -14, 13, 7, stairSpruce, deck, true);
        c.door(-10, 3, -1, Direction.EAST);
        c.door(-10, 3, 0, Direction.EAST);
        c.lantern(-9, 5, -1, true);
        for (int wz : new int[]{-9, -4, 5, 9}) {
            c.set(-10, 4, wz, deco(ModBlocks.TRAIN_WINDOW.get(), Direction.EAST));
        }
        c.set(-19, 3, 0, deco(ModBlocks.TRAIN_STOVE.get(), Direction.EAST));
        c.set(-15, 3, -6, deco(ModBlocks.TRAIN_TOOLBOX.get(), Direction.EAST));
        c.set(-20, 3, 6, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST));
        c.set(-20, 3, 7, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST));
        c.lantern(-15, 6, -8, true);
        c.lantern(-15, 6, 0, true);
        c.lantern(-15, 6, 8, true);
        // 4 station_1_loot containers + 1 GUARANTEED bonus Tier 2 supply crate + 1 stocked coal bin!
        c.lootContainer(-20, 3, -12, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_1);
        c.lootContainer(-20, 3, -10, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_1);
        c.lootContainer(-14, 3, -12, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_1);
        c.lootContainer(-19, 3, 11, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_1);
        c.stockedContainer(-15, 3, 11, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, List.of(
                new ItemStack(ModItems.WOLF_PELT.get(), 6),
                new ItemStack(ModItems.THICK_FABRIC.get(), 6),
                new ItemStack(ModItems.SCRAP_METAL.get(), 4),
                new ItemStack(ModItems.TRAIN_COAL.get(), 4),
                new ItemStack(ModItems.BANDAGE.get(), 3)
        ));
        c.stockedContainer(-19, 3, 8, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST, List.of(
                new ItemStack(ModItems.TRAIN_COAL.get(), 8),
                new ItemStack(Items.COAL, 12)
        ));
        c.addShelter(-20, 3, -13, -11, 6, 12);

        // Snowdrifts & lush Siberian spruce pines framing the halt
        c.dustSnowOnGround(5, -30, 29, 30, 1, 0.55F);
        c.dustSnowOnGround(-26, -26, -5, 26, 1, 0.55F);
        int[][] trees = {
                {15, -23, 9}, {25, -18, 11}, {26, -5, 10}, {26, 9, 9}, {26, 23, 11}, {16, 27, 8},
                {-15, -22, 10}, {-24, -18, 9}, {-24, 2, 11}, {-23, 20, 10}, {-14, 23, 8}
        };
        for (int[] t : trees) {
            c.spruceTree(t[0], 2, t[1], t[2]);
        }
    }

    // ==================== STATION 2: «СОСНОВЫЙ УЗЕЛ» ====================

    public static void buildStation2PineJunction(ServerLevel level, int ox, int by, int sz, List<ShelterBox> shelters) {
        Ctx c = new Ctx(level, ox, by, sz, level.getSeed() ^ 0x2222L, shelters);
        c.prepareSnowPad(5, -34, 32, 34, 1, 22, false);
        c.prepareSnowPad(-29, -30, -5, 30, 1, 18, false);
        c.ensureTrackCorridorClear(-34, 34, 20);

        BlockState stoneDeck = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState deepDeck = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState curb = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState brick = Blocks.BRICKS.defaultBlockState();
        BlockState woodPanel = ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState();
        BlockState beam = ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState();
        BlockState crimson = ModBlocks.HULL_CRIMSON.get().defaultBlockState();
        BlockState green = ModBlocks.HULL_GREEN.get().defaultBlockState();
        BlockState pillar = ModBlocks.HULL_PILLAR.get().defaultBlockState();
        BlockState stairDeep = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState();
        BlockState stairSpruce = Blocks.SPRUCE_STAIRS.defaultBlockState();
        BlockState spruce = Blocks.SPRUCE_PLANKS.defaultBlockState();

        // Grand twin stone-brick boarding platforms
        buildPlatformEdge(c, 1, 5, 10, -28, 28, stoneDeck, curb, deepDeck);
        buildPlatformEdge(c, -1, 5, 10, -24, 24, stoneDeck, curb, deepDeck);

        // Platform lamps & sheltered canopy posts
        for (int z = -22; z <= 22; z += 7) {
            c.fill(9, 3, z, 9, 6, z, pillar);
            c.fill(6, 6, z, 8, 6, z, beam);
            c.lantern(6, 5, z, true);
        }
        c.fill(6, 7, -23, 10, 7, 23, Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        for (int z = -23; z <= 23; z++) {
            for (int x = 6; x <= 10; x++) {
                if (c.rng.nextFloat() < 0.85F) {
                    c.set(x, 8, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + c.rng.nextInt(3)));
                }
            }
        }
        for (int z = -18; z <= 18; z += 9) {
            c.fill(-9, 3, z, -9, 6, z, pillar);
            c.set(-7, 6, z, beam);
            c.set(-8, 6, z, beam);
            c.lantern(-7, 5, z, true);
        }

        // Warming campfire braziers along both platforms
        c.campfireBarrel(8, 3, -18);
        c.campfireBarrel(8, 3, 18);
        c.campfireBarrel(-8, 3, -6);
        c.campfireBarrel(-8, 3, 10);

        // --- BUILDING 2A: Two-Story Brick Station & Telegraph Post Office (dx=11..26, dz=-10..11) ---
        c.fill(11, 2, -10, 26, 2, 11, ModBlocks.HULL_FLOOR_LINOLEUM.get().defaultBlockState());
        c.fill(11, 1, -10, 26, 1, 11, deepDeck);
        // 1st floor walls (dy=3..6): brick exterior framed by stone corners
        for (int y = 3; y <= 6; y++) {
            for (int x = 11; x <= 26; x++) {
                c.set(x, y, -10, y == 3 ? stoneDeck : brick);
                c.set(x, y, 11, y == 3 ? stoneDeck : brick);
            }
            for (int z = -10; z <= 11; z++) {
                c.set(11, y, z, y == 3 ? stoneDeck : brick);
                c.set(26, y, z, y == 3 ? stoneDeck : brick);
            }
            c.set(11, y, -10, stoneDeck); c.set(26, y, -10, stoneDeck);
            c.set(11, y, 11, stoneDeck); c.set(26, y, 11, stoneDeck);
        }
        // 2nd floor deck (dy=7) & cozy wood-paneled Telegraph Office walls (dy=8..10)
        c.fill(11, 7, -10, 26, 7, 11, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());
        for (int y = 8; y <= 10; y++) {
            for (int x = 11; x <= 26; x++) {
                c.set(x, y, -10, y == 10 ? beam : woodPanel);
                c.set(x, y, 11, y == 10 ? beam : woodPanel);
            }
            for (int z = -10; z <= 11; z++) {
                c.set(11, y, z, y == 10 ? beam : woodPanel);
                c.set(26, y, z, y == 10 ? beam : woodPanel);
            }
            c.set(11, y, -10, beam); c.set(26, y, -10, beam);
            c.set(11, y, 11, beam); c.set(26, y, 11, beam);
        }
        c.clearAir(12, 3, -9, 25, 6, 10);
        c.clearAir(12, 8, -9, 25, 10, 10);
        c.fill(11, 11, -10, 26, 11, 11, ModBlocks.HULL_CEILING.get().defaultBlockState());
        c.gableRoofAlongZ(11, 26, -10, 11, 11, stairDeep, woodPanel, true);
        c.chimneyWithSmoke(24, 11, 19, -5, brick);

        // Grand double doors & glowing windows (both floors)
        c.door(11, 3, 0, Direction.WEST);
        c.door(11, 3, 1, Direction.WEST);
        c.set(10, 5, 0, deco(ModBlocks.SIGN_EXIT.get(), Direction.WEST));
        c.set(10, 5, 1, deco(ModBlocks.TRAIN_CLOCK.get(), Direction.WEST));
        for (int wz : new int[]{-7, -6, -3, 4, 5, 8}) {
            c.set(11, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
            c.set(11, 9, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
            c.set(26, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
            c.set(26, 9, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
        }

        // 1st floor interior: cozy buffet counter, stove, red runner, sofas, radio
        for (int x = 12; x <= 23; x++) {
            c.set(x, 3, 0, ModBlocks.HULL_RUNNER_CARPET.get().defaultBlockState());
            c.set(x, 3, 1, ModBlocks.HULL_RUNNER_CARPET.get().defaultBlockState());
        }
        c.set(24, 3, -5, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST));
        c.set(24, 3, 6, deco(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));
        for (int z = -8; z <= -4; z++) {
            c.set(16, 3, z, ModBlocks.TRAIN_COUNTER.get().defaultBlockState());
        }
        c.set(16, 4, -7, deco(ModBlocks.TRAIN_SAMOVAR.get(), Direction.WEST));
        c.set(16, 4, -5, deco(ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.WEST));
        c.set(16, 4, -4, radio(Direction.WEST));
        c.sofaRow(13, 3, 5, Direction.EAST, Direction.SOUTH, 4);
        c.set(19, 3, 6, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(19, 4, 6, deco(ModBlocks.PODSTAKANNIK.get(), Direction.WEST));
        c.set(20, 3, 6, chair(Direction.WEST));
        c.wallCarpet(25, 4, -2, Direction.WEST);
        c.set(12, 5, -4, deco(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.EAST));
        c.lantern(15, 6, -4, true); c.lantern(22, 6, -4, true);
        c.lantern(15, 6, 5, true);  c.lantern(22, 6, 5, true);

        // Wooden staircase along north wall up to 2nd floor Telegraph Office
        for (int s = 0; s < 5; s++) {
            c.set(18 + s, 3 + s, -9, stairSpruce.setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
            c.clearAir(18 + s, 4 + s, -9, 18 + s, 7, -9);
        }
        c.clearAir(23, 7, -9, 24, 7, -9);

        // 2nd floor Telegraph & Post Office interior
        c.set(14, 8, -3, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.deskLamp(14, 9, -3);
        c.set(14, 8, 3, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.deskLamp(14, 9, 3);
        c.set(15, 8, -3, chair(Direction.WEST));
        c.set(15, 8, 3, chair(Direction.WEST));
        c.set(24, 8, 2, deco(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        c.set(24, 8, 3, deco(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        c.set(24, 8, 4, deco(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        c.bed(21, 8, 9, Direction.EAST, ModBlocks.TRAIN_BED_BLUE.get());
        c.set(12, 8, 9, deco(ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST));
        c.lantern(16, 10, 0, true);
        c.lantern(22, 10, 0, true);

        // 5 loot containers across both floors
        c.lootContainer(13, 3, -9, ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_2);
        c.lootContainer(24, 3, 9, ModBlocks.TRAIN_LOCKER.get(), Direction.NORTH, RouteConstants.LOOT_STATION_2);
        c.lootContainer(13, 8, -8, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(13, 8, -6, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(24, 8, 7, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_2);
        c.addShelter(12, 3, -9, 25, 10, 10);

        // --- BUILDING 2B: Repair Depot & Electrical Switchhouse (dx=12..25, dz=-28..-14) ---
        c.fill(12, 2, -28, 25, 2, -14, ModBlocks.HULL_FLOOR_WORKSHOP.get().defaultBlockState());
        c.fill(12, 1, -28, 25, 1, -14, deepDeck);
        for (int y = 3; y <= 6; y++) {
            for (int x = 12; x <= 25; x++) {
                c.set(x, y, -28, y == 3 ? deepDeck : crimson);
                c.set(x, y, -14, y == 3 ? deepDeck : crimson);
            }
            for (int z = -28; z <= -14; z++) {
                c.set(12, y, z, y == 3 ? deepDeck : crimson);
                c.set(25, y, z, y == 3 ? deepDeck : crimson);
            }
            c.set(12, y, -28, pillar); c.set(25, y, -28, pillar);
            c.set(12, y, -14, pillar); c.set(25, y, -14, pillar);
        }
        c.clearAir(13, 3, -27, 24, 6, -15);
        c.fill(12, 7, -28, 25, 7, -14, ModBlocks.HULL_ROOF.get().defaultBlockState());
        c.gableRoofAlongZ(12, 25, -28, -14, 7, stairDeep, crimson, true);
        c.door(12, 3, -21, Direction.WEST);
        c.set(12, 4, -24, deco(ModBlocks.TRAIN_WINDOW.get(), Direction.WEST));
        c.set(12, 4, -18, deco(ModBlocks.TRAIN_WINDOW.get(), Direction.WEST));
        c.set(23, 3, -21, deco(ModBlocks.TRAIN_FORGE.get(), Direction.WEST)); // Warmth!
        c.set(19, 3, -26, deco(ModBlocks.TRAIN_VICE.get(), Direction.SOUTH));
        c.set(20, 4, -27, deco(ModBlocks.TRAIN_TOOL_RACK.get(), Direction.SOUTH));
        c.set(18, 3, -16, deco(ModBlocks.TRAIN_TOOLBOX.get(), Direction.NORTH));
        // Decorative copper electrical transformer coils
        c.set(23, 3, -26, Blocks.COPPER_BLOCK.defaultBlockState());
        c.set(23, 4, -26, Blocks.CUT_COPPER.defaultBlockState());
        c.set(23, 5, -26, Blocks.LIGHTNING_ROD.defaultBlockState());
        c.lantern(16, 6, -24, true); c.lantern(21, 6, -24, true);
        c.lantern(16, 6, -18, true); c.lantern(21, 6, -18, true);
        // 4 loot containers inside Repair Depot
        c.lootContainer(13, 3, -26, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(13, 3, -25, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(24, 3, -16, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(14, 3, -16, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_STATION_2);
        c.addShelter(13, 3, -27, 24, 6, -15);

        // --- LANDMARK 2C: Classic Soviet Brick Water Tower «МПС» (dx=15..21, dz=17..23, glowing tall beacon!) ---
        buildWaterTower(c, 18, 2, 20);

        // --- BUILDING 2D: West Freight Siding with Parked Stationary Green Boxcar (dx=-24..-12, dz=-16..16) ---
        // Parallel decorative siding rails
        for (int z = -22; z <= 22; z++) {
            c.set(-16, 1, z, Blocks.GRAVEL.defaultBlockState());
            c.set(-20, 1, z, Blocks.GRAVEL.defaultBlockState());
            c.set(-16, 2, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
            c.set(-20, 2, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
        }
        // Stationary green freight/mail railcar (dx=-21..-15, dz=-10..10)
        for (int wz : new int[]{-7, -5, 5, 7}) {
            c.set(-16, 2, wz, deco(ModBlocks.TRAIN_WHEEL.get(), Direction.EAST));
            c.set(-20, 2, wz, deco(ModBlocks.TRAIN_WHEEL.get(), Direction.WEST));
        }
        c.fill(-21, 3, -10, -15, 3, 10, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());
        for (int y = 4; y <= 6; y++) {
            for (int x = -21; x <= -15; x++) {
                c.set(x, y, -10, green);
                c.set(x, y, 10, green);
            }
            for (int z = -10; z <= 10; z++) {
                c.set(-21, y, z, y == 5 ? ModBlocks.HULL_GREEN_STRIPE.get().defaultBlockState() : green);
                c.set(-15, y, z, y == 5 ? ModBlocks.HULL_GREEN_STRIPE.get().defaultBlockState() : green);
            }
        }
        c.clearAir(-20, 4, -9, -16, 6, 9);
        c.fill(-21, 7, -10, -15, 7, 10, ModBlocks.HULL_ROOF_SNOW.get().defaultBlockState());
        // Wide open sliding cargo doorway facing the west platform + wooden gangplank ramp
        c.clearAir(-15, 4, -1, -15, 5, 1);
        c.fill(-14, 2, -1, -11, 2, 1, spruce);
        c.set(-14, 3, 0, stairSpruce.setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
        c.lantern(-18, 6, -5, true);
        c.lantern(-18, 6, 5, true);
        c.set(-20, 4, 0, deco(ModBlocks.TRAIN_STOVE.get(), Direction.EAST));
        // 4 station_2_loot + 1 GUARANTEED Tier 3 bonus crate + coal bin on siding!
        c.lootContainer(-20, 4, -8, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(-16, 4, -8, ModBlocks.TRAIN_LOCKER.get(), Direction.WEST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(-20, 4, 8, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.lootContainer(-16, 4, 8, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_2);
        c.stockedContainer(-18, 4, -8, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, List.of(
                new ItemStack(ModItems.THERMAL_LINING.get(), 6),
                new ItemStack(ModItems.REINFORCED_CLOTH.get(), 6),
                new ItemStack(ModItems.COPPER_WIRING.get(), 5),
                new ItemStack(ModItems.TRAIN_COAL.get(), 5),
                new ItemStack(ModItems.MEDKIT.get(), 2)
        ));
        c.addShelter(-20, 4, -9, -16, 6, 9);

        // Sideways coal yard next to parked railcar
        c.fill(-14, 2, 13, -11, 2, 18, deepDeck);
        c.set(-13, 3, 14, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST));
        c.set(-13, 3, 15, deco(ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST));
        c.stockedContainer(-12, 3, 17, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST, List.of(
                new ItemStack(ModItems.TRAIN_COAL.get(), 10),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1)
        ));

        c.dustSnowOnGround(5, -34, 32, 34, 1, 0.55F);
        c.dustSnowOnGround(-29, -30, -5, 30, 1, 0.55F);
        int[][] trees = {
                {29, -24, 11}, {30, -8, 12}, {29, 10, 10}, {28, 26, 11}, {13, 29, 9},
                {-26, -24, 11}, {-26, -6, 10}, {-26, 14, 12}, {-22, 26, 9}, {-14, -26, 10}
        };
        for (int[] t : trees) {
            c.spruceTree(t[0], 2, t[1], t[2]);
        }
    }

    private static void buildWaterTower(Ctx c, int cx, int baseY, int cz) {
        BlockState brick = Blocks.BRICKS.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState spruce = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState deep = Blocks.DEEPSLATE_BRICKS.defaultBlockState();

        // Chamfered brick shaft (height 10)
        for (int y = 0; y < 10; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (edge) {
                        c.set(cx + dx, baseY + y, cz + dz, y == 0 ? stone : brick);
                    }
                }
            }
        }
        // Overhanging wooden water tank drum (y=10..14)
        for (int y = 10; y <= 14; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (edge || y == 10 || y == 14) {
                        c.set(cx + dx, baseY + y, cz + dz, (y == 10 || y == 14) ? log : spruce);
                    }
                }
            }
        }
        // Conical snowy roof + bright warm amber beacon lantern visible down the track!
        for (int step = 0; step <= 3; step++) {
            int r = 3 - step;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > r + 1 && r > 1) continue;
                    c.set(cx + dx, baseY + 15 + step, cz + dz, step >= 1 ? Blocks.SNOW_BLOCK.defaultBlockState() : deep);
                }
            }
        }
        c.set(cx, baseY + 19, cz, Blocks.GLOWSTONE.defaultBlockState());
        c.set(cx, baseY + 20, cz, Blocks.LANTERN.defaultBlockState());
        c.lantern(cx - 3, baseY + 9, cz, true);
        c.lantern(cx, baseY + 9, cz - 3, true);
    }

    // ==================== STATION 3: «ОБСЕРВАТОРИЯ „СЕВЕР-7“» ====================

    public static void buildStation3PolarObservatory(ServerLevel level, int ox, int by, int sz, List<ShelterBox> shelters) {
        Ctx c = new Ctx(level, ox, by, sz, level.getSeed() ^ 0x3333L, shelters);
        c.prepareSnowPad(5, -37, 34, 37, 1, 24, true);
        c.prepareSnowPad(-32, -32, -5, 32, 1, 18, true);
        c.ensureTrackCorridorClear(-37, 37, 22);

        BlockState deep = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState curb = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState copper = Blocks.CUT_COPPER.defaultBlockState();
        BlockState woodPanel = ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState();
        BlockState beam = ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState();
        BlockState pillar = ModBlocks.HULL_PILLAR.get().defaultBlockState();
        BlockState iceGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState stairDeep = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState();

        // Sweeping Arctic boarding platforms
        buildPlatformEdge(c, 1, 5, 11, -32, 32, tile, curb, deep);
        buildPlatformEdge(c, -1, 5, 11, -28, 28, tile, curb, deep);

        // Glowing golden polar lantern archways high overhead (y = 10, clears train!)
        for (int az : new int[]{-22, 0, 22}) {
            c.fill(6, 3, az, 6, 10, az, pillar);
            c.fill(-6, 3, az, -6, 10, az, pillar);
            c.fill(-6, 10, az, 6, 10, az, copper);
            c.lantern(-3, 9, az, true);
            c.lantern(0, 9, az, true);
            c.lantern(3, 9, az, true);
        }

        // Warming campfire braziers on both platforms
        c.campfireBarrel(8, 3, -16);
        c.campfireBarrel(8, 3, 14);
        c.campfireBarrel(-8, 3, -10);
        c.campfireBarrel(-8, 3, 12);

        // --- BUILDING 3A: Main Polar Research Building & Glowing Observatory Dome (dx=12..29, dz=-11..11) ---
        c.fill(12, 2, -11, 29, 2, 11, ModBlocks.HULL_FLOOR_LINOLEUM.get().defaultBlockState());
        c.fill(12, 1, -11, 29, 1, 11, deep);
        for (int y = 3; y <= 6; y++) {
            for (int x = 12; x <= 29; x++) {
                c.set(x, y, -11, y == 3 ? deep : (y == 6 ? copper : white));
                c.set(x, y, 11, y == 3 ? deep : (y == 6 ? copper : white));
            }
            for (int z = -11; z <= 11; z++) {
                c.set(12, y, z, y == 3 ? deep : (y == 6 ? copper : white));
                c.set(29, y, z, y == 3 ? deep : (y == 6 ? copper : white));
            }
            c.set(12, y, -11, pillar); c.set(29, y, -11, pillar);
            c.set(12, y, 11, pillar);  c.set(29, y, 11, pillar);
        }
        c.clearAir(13, 3, -10, 28, 6, 10);
        c.fill(12, 7, -11, 29, 7, 11, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());

        // Panoramic warm glass windows along 1st floor
        c.door(12, 3, 0, Direction.WEST);
        c.door(12, 3, 1, Direction.WEST);
        c.set(11, 5, 0, deco(ModBlocks.SIGN_EXIT.get(), Direction.WEST));
        for (int wz : new int[]{-8, -7, -6, -4, -3, 4, 5, 7, 8}) {
            c.set(12, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
            c.set(12, 5, wz, iceGlass);
            c.set(29, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
        }

        // Rounded Glass-and-Copper Arctic Observatory Dome on the roof (center dx=21, dz=0, radius 6)
        int dcx = 21, dcz = 0;
        for (int dy = 0; dy <= 6; dy++) {
            for (int rx = -6; rx <= 6; rx++) {
                for (int rz = -6; rz <= 6; rz++) {
                    double dist = Math.sqrt(rx * rx + rz * rz + dy * dy);
                    if (dist >= 5.2 && dist <= 6.35) {
                        boolean rib = (rx == 0 || rz == 0 || dy == 0);
                        c.set(dcx + rx, 8 + dy, dcz + rz, rib ? copper : iceGlass);
                    }
                }
            }
        }
        // Warm golden beacon lantern floating in center of the dome + brass telescope prop!
        c.fill(dcx, 8, dcz, dcx, 10, dcz, pillar);
        c.set(dcx, 11, dcz, Blocks.GLOWSTONE.defaultBlockState());
        c.set(dcx, 15, dcz, Blocks.LIGHTNING_ROD.defaultBlockState());
        c.set(dcx - 1, 9, dcz, ModBlocks.HULL_BOILER_BAND.get().defaultBlockState());
        c.set(dcx - 2, 10, dcz, ModBlocks.HULL_BOILER.get().defaultBlockState());
        // Snow ring around flat roof apron
        for (int z = -11; z <= 11; z++) {
            for (int x = 12; x <= 29; x++) {
                double d = Math.hypot(x - dcx, z - dcz);
                if (d > 6.6) {
                    c.set(x, 8, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
                }
            }
        }

        // Cozy Research Atrium interior (1st floor)
        c.set(20, 3, -2, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST));
        c.set(20, 3, 2, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST));
        c.set(16, 3, -6, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.deskLamp(16, 4, -6);
        c.set(16, 3, -5, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(16, 4, -5, radio(Direction.WEST));
        c.set(16, 3, 6, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(16, 4, 6, deco(ModBlocks.TRAIN_SAMOVAR.get(), Direction.WEST));
        c.set(17, 3, 6, chair(Direction.WEST));
        c.sofaRow(24, 3, -2, Direction.WEST, Direction.SOUTH, 4);
        for (int z = -9; z <= -5; z++) {
            c.set(28, 3, z, deco(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        }
        c.set(13, 5, -2, deco(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.EAST));
        c.set(13, 5, 3, deco(ModBlocks.TRAIN_CLOCK.get(), Direction.EAST));
        c.set(28, 3, 9, deco(ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.WEST));
        c.lantern(16, 6, -7, true); c.lantern(24, 6, -7, true);
        c.lantern(16, 6, 0, true);  c.lantern(24, 6, 0, true);
        c.lantern(16, 6, 7, true);  c.lantern(24, 6, 7, true);

        // 5 loot lockers/crates inside Observatory Lab
        c.lootContainer(13, 3, -10, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(14, 3, -10, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(28, 3, 4, ModBlocks.TRAIN_LOCKER.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        c.lootContainer(28, 3, 6, ModBlocks.TRAIN_CRATE.get(), Direction.WEST, RouteConstants.LOOT_STATION_3);
        c.lootContainer(14, 3, 10, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_STATION_3);
        c.addShelter(13, 3, -10, 28, 6, 10);

        // --- BUILDING 3B: Geothermal Boiler Plant «Север-7» (dx=13..27, dz=16..30) ---
        c.fill(13, 2, 16, 27, 2, 30, ModBlocks.HULL_FLOOR_WORKSHOP.get().defaultBlockState());
        c.fill(13, 1, 16, 27, 1, 30, deep);
        for (int y = 3; y <= 6; y++) {
            for (int x = 13; x <= 27; x++) {
                c.set(x, y, 16, y == 3 ? deep : (y == 6 ? copper : ModBlocks.HULL_CRIMSON.get().defaultBlockState()));
                c.set(x, y, 30, y == 3 ? deep : (y == 6 ? copper : ModBlocks.HULL_CRIMSON.get().defaultBlockState()));
            }
            for (int z = 16; z <= 30; z++) {
                c.set(13, y, z, y == 3 ? deep : (y == 6 ? copper : ModBlocks.HULL_CRIMSON.get().defaultBlockState()));
                c.set(27, y, z, y == 3 ? deep : (y == 6 ? copper : ModBlocks.HULL_CRIMSON.get().defaultBlockState()));
            }
            c.set(13, y, 16, pillar); c.set(27, y, 16, pillar);
            c.set(13, y, 30, pillar); c.set(27, y, 30, pillar);
        }
        c.clearAir(14, 3, 17, 26, 6, 29);
        c.fill(13, 7, 16, 27, 7, 30, ModBlocks.HULL_ROOF.get().defaultBlockState());
        c.gableRoofAlongZ(13, 27, 16, 30, 7, stairDeep, deep, true);
        c.chimneyWithSmoke(24, 7, 16, 21, deep);
        c.chimneyWithSmoke(24, 7, 16, 26, deep);
        c.door(13, 3, 23, Direction.WEST);
        // Twin massive glowing steam boilers!
        for (int bz : new int[]{21, 26}) {
            c.fill(21, 3, bz - 1, 25, 4, bz, ModBlocks.HULL_BOILER.get().defaultBlockState());
            c.set(22, 4, bz, ModBlocks.HULL_BOILER_BAND.get().defaultBlockState());
            c.set(20, 3, bz, deco(ModBlocks.TRAIN_FORGE.get(), Direction.WEST));
        }
        c.lantern(17, 6, 20, true); c.lantern(17, 6, 26, true);
        // 5 loot lockers/crates inside Boiler Plant
        c.lootContainer(14, 3, 17, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(16, 3, 17, ModBlocks.TRAIN_LOCKER.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(18, 3, 17, ModBlocks.TRAIN_CRATE.get(), Direction.SOUTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(14, 3, 29, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(16, 3, 29, ModBlocks.TRAIN_LOCKER.get(), Direction.NORTH, RouteConstants.LOOT_STATION_3);
        c.addShelter(14, 3, 17, 26, 6, 29);

        // --- BUILDING 3C: Polar Bunkhouse & Expedition Supply Hangar (dx=-27..-12, dz=-18..16) ---
        c.fill(-27, 2, -18, -12, 2, 16, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());
        c.fill(-27, 1, -18, -12, 1, 16, deep);
        for (int y = 3; y <= 6; y++) {
            for (int x = -27; x <= -12; x++) {
                c.set(x, y, -18, y == 3 ? beam : woodPanel);
                c.set(x, y, 16, y == 3 ? beam : woodPanel);
            }
            for (int z = -18; z <= 16; z++) {
                c.set(-27, y, z, y == 3 ? beam : woodPanel);
                c.set(-12, y, z, y == 3 ? beam : woodPanel);
            }
            c.set(-27, y, -18, pillar); c.set(-12, y, -18, pillar);
            c.set(-27, y, 16, pillar);  c.set(-12, y, 16, pillar);
        }
        c.clearAir(-26, 3, -17, -13, 6, 15);
        c.fill(-27, 7, -18, -12, 7, 16, ModBlocks.HULL_CEILING.get().defaultBlockState());
        c.gableRoofAlongZ(-27, -12, -18, 16, 7, Blocks.SPRUCE_STAIRS.defaultBlockState(), woodPanel, true);
        c.chimneyWithSmoke(-24, 7, 14, -4, Blocks.BRICKS.defaultBlockState());
        c.door(-12, 3, -2, Direction.EAST);
        c.door(-12, 3, 10, Direction.EAST);
        for (int wz : new int[]{-13, -8, 3, 13}) {
            c.set(-12, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
        }
        // Ultra-cozy polar quarters interior
        c.bed(-25, 3, -14, Direction.WEST, ModBlocks.TRAIN_BED_RED.get());
        c.bed(-25, 3, -10, Direction.WEST, ModBlocks.TRAIN_BED_BLUE.get());
        c.wallCarpet(-26, 4, -14, Direction.EAST);
        c.set(-24, 3, -4, deco(ModBlocks.TRAIN_STOVE.get(), Direction.EAST));
        c.set(-19, 3, -5, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(-19, 4, -5, deco(ModBlocks.TRAIN_SAMOVAR.get(), Direction.EAST));
        c.set(-19, 3, -4, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(-19, 4, -4, deco(ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.EAST));
        c.set(-18, 3, -5, chair(Direction.WEST));
        c.set(-20, 3, -4, chair(Direction.EAST));
        c.sofaRow(-16, 3, -14, Direction.WEST, Direction.SOUTH, 3);
        c.lantern(-19, 6, -12, true); c.lantern(-19, 6, -2, true);
        c.lantern(-19, 6, 6, true);   c.lantern(-19, 6, 12, true);

        // Partition dividing bunkhouse from supply hangar
        for (int x = -26; x <= -16; x++) {
            for (int y = 3; y <= 6; y++) {
                c.set(x, y, 2, woodPanel);
            }
        }
        // 5 station_3_loot + 1 GUARANTEED Tier 4 bonus crate + 1 stocked briquette coal bin!
        c.lootContainer(-26, 3, 5, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_3);
        c.lootContainer(-26, 3, 7, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_3);
        c.lootContainer(-26, 3, 10, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_STATION_3);
        c.lootContainer(-22, 3, 15, ModBlocks.TRAIN_LOCKER.get(), Direction.NORTH, RouteConstants.LOOT_STATION_3);
        c.lootContainer(-18, 3, 15, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, RouteConstants.LOOT_STATION_3);
        c.stockedContainer(-24, 3, 13, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, List.of(
                new ItemStack(ModItems.POLAR_MEMBRANE.get(), 6),
                new ItemStack(ModItems.HEATING_COIL.get(), 5),
                new ItemStack(ModItems.CRYO_ALLOY.get(), 6),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2),
                new ItemStack(ModItems.ARMY_MEDKIT.get(), 2)
        ));
        c.stockedContainer(-14, 3, 15, ModBlocks.TRAIN_COAL_BIN.get(), Direction.NORTH, List.of(
                new ItemStack(ModItems.TRAIN_COAL.get(), 8),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2)
        ));
        c.addShelter(-26, 3, -17, -13, 6, 15);

        // Shimmering blue glacial ice spikes flanking the polar observatory + frosted pines
        buildIceRidge(c, 22, 2, -26, 6);
        buildIceRidge(c, -22, 2, -26, 5);
        buildIceRidge(c, -24, 2, 24, 6);
        c.spruceTree(16, 2, -28, 9);
        c.spruceTree(31, 2, -16, 10);
        c.spruceTree(31, 2, 14, 11);
        c.spruceTree(-30, 2, -12, 10);
        c.spruceTree(-29, 2, 12, 9);
    }

    private static void buildIceRidge(Ctx c, int cx, int baseY, int cz, int height) {
        for (int y = 0; y < height; y++) {
            int r = Math.max(0, (height - y) / 2);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= r + 1) {
                        BlockState ice = (y >= height - 2) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                        c.set(cx + dx, baseY + y, cz + dz, ice);
                    }
                }
            }
        }
    }

    // ==================== STATION 4: «ЛАГЕРЬ „НАДЕЖДА“» (FINALE TEASER) ====================

    public static void buildStation4HopeCamp(ServerLevel level, int ox, int by, int sz, List<ShelterBox> shelters) {
        Ctx c = new Ctx(level, ox, by, sz, level.getSeed() ^ 0x4444L, shelters);
        c.prepareSnowPad(5, -32, 30, 34, 1, 18, false);
        c.prepareSnowPad(-38, -28, -5, 28, 1, 18, false);
        c.ensureTrackCorridorClear(-32, 31, 18);

        BlockState deck = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState curb = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState woodPanel = ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState();
        BlockState beam = ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState();

        // Cozy end-of-the-line timber boarding platforms
        buildPlatformEdge(c, 1, 5, 10, -24, 24, deck, curb, stone);
        buildPlatformEdge(c, -1, 5, 9, -20, 20, deck, curb, stone);

        // Sturdy railway Buffer-Stop ("Тупик") across the end of the tracks at dz = +32
        int bz = RouteConstants.BUFFER_STOP_OFFSET - 1820; // +32
        c.fill(-3, 1, bz, 3, 2, bz + 2, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        c.fill(-3, 3, bz, 3, 3, bz, Blocks.RED_CONCRETE.defaultBlockState());
        c.set(-2, 3, bz, Blocks.WHITE_CONCRETE.defaultBlockState());
        c.set(0, 3, bz, Blocks.WHITE_CONCRETE.defaultBlockState());
        c.set(2, 3, bz, Blocks.WHITE_CONCRETE.defaultBlockState());
        c.lantern(-3, 4, bz, false);
        c.lantern(3, 4, bz, false);

        // Festive golden welcome archway spanning the tracks
        c.fill(-6, 3, -18, -6, 10, -18, log);
        c.fill(6, 3, -18, 6, 10, -18, log);
        c.fill(-6, 10, -18, 6, 10, -18, beam);
        for (int lx = -4; lx <= 4; lx += 2) {
            c.lantern(lx, 9, -18, true);
        }

        // Warm Welcome Lodge (East, dx=12..25, dz=-10..10)
        c.fill(12, 2, -10, 25, 2, 10, ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState());
        c.fill(12, 1, -10, 25, 1, 10, stone);
        for (int y = 3; y <= 6; y++) {
            for (int x = 12; x <= 25; x++) {
                c.set(x, y, -10, y == 3 ? beam : woodPanel);
                c.set(x, y, 10, y == 3 ? beam : woodPanel);
            }
            for (int z = -10; z <= 10; z++) {
                c.set(12, y, z, y == 3 ? beam : woodPanel);
                c.set(25, y, z, y == 3 ? beam : woodPanel);
            }
            c.set(12, y, -10, log); c.set(25, y, -10, log);
            c.set(12, y, 10, log);  c.set(25, y, 10, log);
        }
        c.clearAir(13, 3, -9, 24, 6, 9);
        c.fill(12, 7, -10, 25, 7, 10, ModBlocks.HULL_CEILING.get().defaultBlockState());
        c.gableRoofAlongZ(12, 25, -10, 10, 7, Blocks.SPRUCE_STAIRS.defaultBlockState(), deck, true);
        c.chimneyWithSmoke(22, 7, 14, 0, Blocks.BRICKS.defaultBlockState());
        c.door(12, 3, 0, Direction.WEST);
        c.door(12, 3, 1, Direction.WEST);
        for (int wz : new int[]{-7, -4, 4, 7}) {
            c.set(12, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.WEST));
            c.set(25, 4, wz, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), Direction.EAST));
        }
        c.set(22, 3, 0, deco(ModBlocks.TRAIN_STOVE.get(), Direction.WEST));
        c.wallCarpet(24, 4, -2, Direction.WEST);
        c.bed(22, 3, -8, Direction.EAST, ModBlocks.TRAIN_BED_RED.get());
        c.bed(22, 3, 7, Direction.EAST, ModBlocks.TRAIN_BED_BLUE.get());
        c.sofaRow(15, 3, -6, Direction.EAST, Direction.SOUTH, 3);
        c.set(18, 3, -5, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(18, 4, -5, deco(ModBlocks.TRAIN_SAMOVAR.get(), Direction.WEST));
        c.set(18, 3, -4, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        c.set(18, 4, -4, radio(Direction.WEST));
        c.lantern(16, 6, -5, true); c.lantern(21, 6, -5, true);
        c.lantern(16, 6, 5, true);  c.lantern(21, 6, 5, true);
        c.stockedContainer(14, 3, 8, ModBlocks.TRAIN_CRATE.get(), Direction.NORTH, List.of(
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 3),
                new ItemStack(ModItems.ARMY_MEDKIT.get(), 3),
                new ItemStack(ModItems.AMMO_BULLET.get(), 32),
                new ItemStack(Items.COOKED_BEEF, 12),
                new ItemStack(Items.BREAD, 12)
        ));
        c.addShelter(13, 3, -9, 24, 6, 9);

        // West: Wide scenic lantern-lit snow clearing & giant warm campfire hearth (ready for Stage 7 Yeti & Survivors!)
        int acx = -23, acz = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    c.set(acx + dx, 1, acz + dz, stone);
                    c.set(acx + dx, 2, acz + dz, Blocks.CAMPFIRE.defaultBlockState()
                            .setValue(CampfireBlock.LIT, true)
                            .setValue(CampfireBlock.SIGNAL_FIRE, dx == 0 && dz == 0));
                } else {
                    c.set(acx + dx, 2, acz + dz, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        // Cozy log benches around the bonfire + warm ring of lanterns framing the open amphitheater
        for (int i = -1; i <= 1; i++) {
            c.set(acx + i, 2, acz - 5, logAxis(Direction.Axis.X));
            c.set(acx + i, 2, acz + 5, logAxis(Direction.Axis.X));
            c.set(acx - 5, 2, acz + i, logAxis(Direction.Axis.Z));
            c.set(acx + 5, 2, acz + i, logAxis(Direction.Axis.Z));
        }
        for (int[] lp : new int[][]{{-12, -16}, {-12, 16}, {-34, -16}, {-34, 16}, {-23, -21}, {-23, 21}}) {
            c.fill(lp[0], 2, lp[1], lp[0], 5, lp[1], log);
            c.lantern(lp[0], 6, lp[1], false);
        }
        // Circle of snowy pines framing Camp Nadezhda
        for (int[] t : new int[][]{{27, -20, 11}, {28, 0, 12}, {27, 20, 10}, {14, -26, 9}, {14, 26, 10},
                {-36, -24, 12}, {-36, 0, 11}, {-36, 24, 12}, {-16, -25, 10}, {-16, 25, 10}}) {
            c.spruceTree(t[0], 2, t[1], t[2]);
        }
    }

    // ==================== SEMAPHORE PROGRESSION GATE (RED LOCKED <-> GREEN OPEN) ====================

    public static void buildSemaphoreGate(ServerLevel level, int ox, int by, int gz, boolean open) {
        Ctx c = new Ctx(level, ox, by, gz, level.getSeed() ^ gz, null);
        BlockState pillar = ModBlocks.HULL_PILLAR.get().defaultBlockState();
        BlockState deep = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState lampCore = open ? Blocks.EMERALD_BLOCK.defaultBlockState() : Blocks.REDSTONE_BLOCK.defaultBlockState();
        BlockState signalGlass = open ? Blocks.LIME_STAINED_GLASS.defaultBlockState() : Blocks.RED_STAINED_GLASS.defaultBlockState();
        BlockState glow = Blocks.GLOWSTONE.defaultBlockState();

        // Solid base towers outside the VS2 clearance envelope (dx = ±5..±6)
        for (int side : new int[]{-1, 1}) {
            int px = side * 5;
            c.set(px, 0, 0, deep);
            c.set(px + side, 0, 0, deep);
            c.fill(px, 1, 0, px, 10, 0, pillar);
            // Glowing signal light box at dy = 6..7 facing approaching train (-Z)
            c.set(px, 6, 0, lampCore);
            c.set(px, 7, 0, glow);
            c.set(px, 7, -1, signalGlass);
            c.set(px, 6, -1, signalGlass);
            c.set(px, 7, 1, signalGlass);
        }

        // High overhead steel signal gantry at dy = 10 (2 blocks clear above locomotive smokestack!)
        c.fill(-5, 10, 0, 5, 10, 0, pillar);
        c.set(0, 10, 0, glow);
        c.set(0, 10, -1, signalGlass);
        c.set(0, 10, 1, signalGlass);
        c.set(-2, 10, -1, signalGlass);
        c.set(2, 10, -1, signalGlass);
        c.lantern(-4, 9, 0, true);
        c.lantern(4, 9, 0, true);

        // Striped red-and-white physical barrier arm across tracks when LOCKED; raised & cleared when OPEN!
        if (open) {
            c.clearAir(-4, 2, 0, 4, 8, 0);
            // Raised diagonal arms docked neatly up against the towers (dx = ±4 stays CLEAR, mount on ±6!)
            for (int y = 4; y <= 8; y++) {
                BlockState stripe = (y % 2 == 0) ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                c.set(-6, y, 0, stripe);
                c.set(6, y, 0, stripe);
            }
        } else {
            c.clearAir(-6, 4, 0, -6, 8, 0);
            c.clearAir(6, 4, 0, 6, 8, 0);
            for (int x = -4; x <= 4; x++) {
                BlockState stripe = (Math.floorMod(x, 2) == 0) ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                c.set(x, 3, 0, stripe);
            }
            c.lantern(-2, 4, 0, false);
            c.lantern(2, 4, 0, false);
        }
    }

    // ==================== CHARMING ROADSIDE VIGNETTES ====================

    public static void buildRoadsideVignette(ServerLevel level, int ox, int by, int vz, int index, List<ShelterBox> shelters) {
        Ctx c = new Ctx(level, ox, by, vz, level.getSeed() ^ (vz * 31L + index), shelters);
        int kind = Math.floorMod(index, 4);
        int side = (index % 2 == 0) ? 1 : -1;

        switch (kind) {
            case 0 -> {
                // Cozy Crossing Keeper's Warm Booth ("Будка обходчика")
                int x1 = side > 0 ? 7 : -12;
                int x2 = side > 0 ? 12 : -7;
                c.prepareSnowPad(x1 - 2, -5, x2 + 2, 5, 0, 10, false);
                c.fill(x1, 1, -3, x2, 1, 3, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = 2; y <= 4; y++) {
                    for (int x = x1; x <= x2; x++) {
                        c.set(x, y, -3, ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState());
                        c.set(x, y, 3, ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState());
                    }
                    for (int z = -3; z <= 3; z++) {
                        c.set(x1, y, z, ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState());
                        c.set(x2, y, z, ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState());
                    }
                }
                c.clearAir(x1 + 1, 2, -2, x2 - 1, 4, 2);
                c.fill(x1, 5, -3, x2, 5, 3, Blocks.SPRUCE_PLANKS.defaultBlockState());
                c.gableRoofAlongZ(x1, x2, -3, 3, 5, Blocks.SPRUCE_STAIRS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState(), true);
                int frontX = side > 0 ? x1 : x2;
                int backX = side > 0 ? x2 - 1 : x1 + 1;
                Direction faceTrack = side > 0 ? Direction.WEST : Direction.EAST;
                c.door(frontX, 2, 0, faceTrack);
                c.set(frontX, 3, -2, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), faceTrack));
                c.set(frontX, 3, 2, deco(ModBlocks.TRAIN_WINDOW_CURTAIN.get(), faceTrack));
                c.lantern(frontX - side, 4, 0, true);
                c.set(backX, 2, -1, deco(ModBlocks.TRAIN_STOVE.get(), faceTrack));
                c.chimneyWithSmoke(backX, 5, 9, -1, Blocks.BRICKS.defaultBlockState());
                c.stockedContainer(backX, 2, 2, ModBlocks.TRAIN_CRATE.get(), faceTrack, List.of(
                        new ItemStack(ModItems.TRAIN_COAL.get(), 3),
                        new ItemStack(Items.BREAD, 4),
                        new ItemStack(ModItems.BANDAGE.get(), 2)
                ));
                c.addShelter(x1 + 1, 2, -2, x2 - 1, 4, 2);
                c.spruceTree(side * 15, 1, -4, 8);
                c.spruceTree(side * 15, 1, 5, 9);
            }
            case 1 -> {
                // Wayside Emergency Coal Siding ("Угольный разъезд")
                int x1 = side > 0 ? 6 : -11;
                int x2 = side > 0 ? 11 : -6;
                c.prepareSnowPad(x1 - 1, -5, x2 + 1, 5, 0, 9, false);
                c.fill(x1, 1, -4, x2, 1, 4, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                int midX = (x1 + x2) / 2;
                Direction faceTrack = side > 0 ? Direction.WEST : Direction.EAST;
                c.set(midX, 2, -2, deco(ModBlocks.TRAIN_COAL_PILE.get(), faceTrack));
                c.set(midX, 2, -1, deco(ModBlocks.TRAIN_COAL_PILE.get(), faceTrack));
                c.stockedContainer(midX, 2, 0, ModBlocks.TRAIN_COAL_BIN.get(), faceTrack, List.of(
                        new ItemStack(ModItems.TRAIN_COAL.get(), 5),
                        new ItemStack(Items.COAL, 8)
                ));
                c.campfireBarrel(midX, 2, 3);
                // Timber shelter roof overhead
                for (int cz : new int[]{-4, 4}) {
                    c.fill(x1, 2, cz, x1, 4, cz, Blocks.SPRUCE_LOG.defaultBlockState());
                    c.fill(x2, 2, cz, x2, 4, cz, Blocks.SPRUCE_LOG.defaultBlockState());
                }
                c.fill(x1, 5, -4, x2, 5, 4, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                c.lantern(side > 0 ? x1 : x2, 4, 0, true);
                c.spruceTree(-side * 10, 1, 0, 10);
            }
            case 2 -> {
                // Nostalgic Tall Timber/Brick Water Tower Beacon beside the tracks
                int cx = side * 12;
                c.prepareSnowPad(cx - 4, -4, cx + 4, 4, 0, 22, false);
                buildWaterTower(c, cx, 1, 0);
                c.spruceTree(-side * 11, 1, -3, 10);
                c.spruceTree(-side * 12, 1, 4, 9);
            }
            default -> {
                // Magical Snow-Laden Spruce Grove & Glowing Warm Overhead Lantern Arch
                for (int az : new int[]{-4, 4}) {
                    c.fill(-6, 1, az, -6, 10, az, Blocks.SPRUCE_LOG.defaultBlockState());
                    c.fill(6, 1, az, 6, 10, az, Blocks.SPRUCE_LOG.defaultBlockState());
                    c.fill(-6, 10, az, 6, 10, az, ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState());
                    c.lantern(-3, 9, az, true);
                    c.lantern(0, 9, az, true);
                    c.lantern(3, 9, az, true);
                }
                for (int tz : new int[]{-7, 0, 7}) {
                    c.spruceTree(-11, 0, tz, 9 + c.rng.nextInt(3));
                    c.spruceTree(11, 0, tz, 9 + c.rng.nextInt(3));
                }
            }
        }
    }

    // ==================== AUTOMATIC WINTER TAIGA CORRIDOR DECORATION ====================

    /**
     * Softly blankets the landscape alongside each newly-laid track segment in cozy white snow,
     * freezes surface water, and plants occasional snow-covered Siberian spruce pines so every
     * vanilla biome looks like an atmospheric Russian winter from the train windows!
     */
    public static void decorateTrackCorridorWinter(ServerLevel level, int ox, int bedY, int zStart, int zEnd) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState snowThin = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        BlockState snowMed = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
        BlockState ice = Blocks.ICE.defaultBlockState();
        Ctx treeCtx = new Ctx(level, ox, bedY, 0, level.getSeed() ^ (zStart * 131L), null);

        for (int z = zStart; z <= zEnd; z++) {
            boolean special = RouteManager.isZInSpecialZone(level, z);
            // Gentle snow blanket outside track bed (dx = ±5..±16), striding softly for ultra-fast chunk fill
            for (int side : new int[]{-1, 1}) {
                for (int adx = 5; adx <= 15; adx++) {
                    if (special && adx <= 11) continue;
                    int wx = ox + side * adx;
                    int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                    if (topY <= level.getMinBuildHeight() + 1 || topY >= level.getMaxBuildHeight() - 2) continue;
                    // Avoid climbing tall cliffs far above/below track
                    if (Math.abs(topY - bedY) > 18) continue;

                    m.set(wx, topY - 1, z);
                    BlockState ground = level.getBlockState(m);
                    if (ground.getFluidState().is(FluidTags.WATER)) {
                        level.setBlock(m, ice, FAST_FLAGS);
                    } else if (ground.isSolidRender(level, m) && !ground.is(Blocks.ICE) && !ground.is(Blocks.PACKED_ICE)) {
                        m.set(wx, topY, z);
                        BlockState above = level.getBlockState(m);
                        if (above.isAir()) {
                            boolean thicker = ((wx * 7 + z * 13) & 3) == 0;
                            level.setBlock(m, thicker ? snowMed : snowThin, FAST_FLAGS);
                        }
                    }
                }
            }

            // Plant charming snow-covered Siberian spruce pines flanking the railway outside stations
            if (!special && Math.floorMod(z, 19) == 0) {
                long h = (z * 6364136223846793005L) ^ level.getSeed();
                int side = ((h & 1L) == 0) ? 1 : -1;
                int dist = 10 + (int) Math.floorMod(h >> 4, 8);
                int wx = ox + side * dist;
                int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                if (Math.abs(topY - bedY) <= 10) {
                    m.set(wx, topY - 1, z);
                    BlockState g = level.getBlockState(m);
                    if (g.isSolidRender(level, m) && g.getFluidState().isEmpty()) {
                        int treeH = 7 + (int) Math.floorMod(h >> 10, 5);
                        treeCtx.spruceTree(side * dist, topY - bedY, z, treeH);
                    }
                }
            }
        }
    }
}
