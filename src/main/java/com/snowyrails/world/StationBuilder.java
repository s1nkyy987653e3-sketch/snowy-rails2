package com.snowyrails.world;

import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.entity.BanditEntity;
import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.world.RouteConstants.CorridorDensity;
import com.snowyrails.world.RouteConstants.PoiSpec;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * Procedural builder for the bleak post-Soviet winter railway world:
 * - Unique lootless Starting Depot at Z=0
 * - 4 grim, dark, electricity-free 3-story Soviet panel Khrushchyovka stations (spaced 5,000 blocks apart)
 *   with broken windows, drifted indoor snow, debris, symmetric double doors, extinguished 30s campfires,
 *   tier loot caches, and patrolling masked bandits
 * - Random near-rail lootable POIs (grey weathered village huts & lone 3-story panel blocks) + far silhouettes
 * - Progression-gated semaphore barrier arches
 * - Dynamic trackside environment smoothly blending snowy waste, dense dark spruce forest,
 *   distant forest walls, and split forest/wasteland corridors
 */
public final class StationBuilder {
    private static final int FLAGS_FAST = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int FLAGS_CONNECT = Block.UPDATE_ALL;

    private StationBuilder() {
    }

    // ==================== LIGHTWEIGHT COORDINATE CANVAS ====================

    static final class Canvas {
        final ServerLevel level;
        final int ox, by, oz;
        final Random rng;
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        Canvas(ServerLevel level, int ox, int by, int oz, long seedSalt) {
            this.level = level;
            this.ox = ox;
            this.by = by;
            this.oz = oz;
            this.rng = new Random(level.getSeed() ^ seedSalt ^ ((long) ox * 341873128712L) ^ ((long) oz * 132897987541L));
        }

        void set(int dx, int dy, int dz, BlockState state) {
            int wy = by + dy;
            if (wy <= level.getMinBuildHeight() + 1 || wy >= level.getMaxBuildHeight() - 1) return;
            cursor.set(ox + dx, wy, oz + dz);
            level.setBlock(cursor, state, FLAGS_FAST);
        }

        void set(int dx, int dy, int dz, Block block) {
            set(dx, dy, dz, block.defaultBlockState());
        }

        /** Place bars/panes with their own connections, then notify already-placed neighbors. */
        void setConn(int dx, int dy, int dz, Block block) {
            int wy = by + dy;
            if (wy <= level.getMinBuildHeight() + 1 || wy >= level.getMaxBuildHeight() - 1) return;
            BlockPos pos = new BlockPos(ox + dx, wy, oz + dz);
            BlockState state = block.defaultBlockState();
            if (block instanceof IronBarsBlock) {
                // setBlock's neighbor notifications update existing panes, but do NOT compute
                // the just-placed pane's connections (unlike normal player placement).
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos neighbor = pos.relative(dir);
                    state = state.updateShape(dir, level.getBlockState(neighbor), level, pos, neighbor);
                }
            }
            level.setBlock(pos, state, FLAGS_CONNECT);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
            int ay = Math.min(y0, y1), by2 = Math.max(y0, y1);
            int az = Math.min(z0, z1), bz = Math.max(z0, z1);
            for (int y = ay; y <= by2; y++) {
                for (int z = az; z <= bz; z++) {
                    for (int x = ax; x <= bx; x++) {
                        set(x, y, z, state);
                    }
                }
            }
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
            fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
        }

        void clearAir(int x0, int y0, int z0, int x1, int y1, int z1) {
            fill(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
        }

        void supportDown(int x0, int z0, int x1, int z1, int topDy, int maxDepth, BlockState fillState) {
            int ax = Math.min(x0, x1), bx = Math.max(x0, x1);
            int az = Math.min(z0, z1), bz = Math.max(z0, z1);
            for (int z = az; z <= bz; z++) {
                for (int x = ax; x <= bx; x++) {
                    for (int d = 0; d < maxDepth; d++) {
                        int wy = by + topDy - d;
                        if (wy <= level.getMinBuildHeight() + 2) break;
                        cursor.set(ox + x, wy, oz + z);
                        BlockState existing = level.getBlockState(cursor);
                        if (existing.isSolidRender(level, cursor) && existing.getFluidState().isEmpty()
                                && !existing.is(Blocks.SNOW_BLOCK) && !existing.is(Blocks.ICE)
                                && !existing.is(Blocks.PACKED_ICE) && !existing.is(Blocks.BLUE_ICE)) {
                            break;
                        }
                        level.setBlock(cursor, fillState, FLAGS_FAST);
                    }
                }
            }
        }

        /** Place a dim red warning lens on a solid roof, without covering other decorations. */
        void roofBeacon(int dx, int dy, int dz) {
            BlockPos pos = new BlockPos(ox + dx, by + dy, oz + dz);
            BlockState existing = level.getBlockState(pos);
            BlockState beacon = ModBlocks.ROOF_RED_BEACON.get().defaultBlockState();
            if ((existing.isAir() || existing.is(Blocks.SNOW)) && beacon.canSurvive(level, pos)) {
                level.setBlock(pos, beacon, FLAGS_FAST);
            }
        }

        void snow(int dx, int dy, int dz, int layers) {
            int clamped = Math.max(1, Math.min(8, layers));
            if (clamped >= 8) {
                set(dx, dy, dz, Blocks.SNOW_BLOCK);
            } else {
                set(dx, dy, dz, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, clamped));
            }
        }

        void slab(int dx, int dy, int dz, Block slab, boolean top) {
            set(dx, dy, dz, slab.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
        }

        void stair(int dx, int dy, int dz, Block stair, Direction facing, boolean upsideDown) {
            set(dx, dy, dz, stair.defaultBlockState()
                    .setValue(StairBlock.FACING, facing)
                    .setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM));
        }

        void pillar(int dx, int dy, int dz, Block pillar, Direction.Axis axis) {
            set(dx, dy, dz, pillar.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
        }

        void door(int dx, int dy, int dz, Direction facing, DoorHingeSide hinge, Block doorBlock, boolean open) {
            BlockState lo = doorBlock.defaultBlockState()
                    .setValue(DoorBlock.FACING, facing)
                    .setValue(DoorBlock.HINGE, hinge)
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                    .setValue(DoorBlock.OPEN, open);
            set(dx, dy, dz, lo);
            set(dx, dy + 1, dz, lo.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        /**
         * Places a properly symmetric double door: left leaf hinged LEFT, right leaf hinged RIGHT.
         * Leaves meet cleanly in the center with zero gap and open symmetrically (left -> left, right -> right).
         */
        void doubleDoor(int dx, int dy, int dz, Direction facing, Block doorBlock) {
            Direction right = facing.getClockWise();
            door(dx, dy, dz, facing, DoorHingeSide.LEFT, doorBlock, false);
            door(dx + right.getStepX(), dy, dz + right.getStepZ(), facing, DoorHingeSide.RIGHT, doorBlock, false);
        }

        void doubleDoorOpen(int dx, int dy, int dz, Direction facing, Block doorBlock, boolean openLeft, boolean openRight) {
            Direction right = facing.getClockWise();
            door(dx, dy, dz, facing, DoorHingeSide.LEFT, doorBlock, openLeft);
            door(dx + right.getStepX(), dy, dz + right.getStepZ(), facing, DoorHingeSide.RIGHT, doorBlock, openRight);
        }

        /** Extinguished 30-second station campfire (light 0 until player clicks RMB to ignite). */
        void coldCampfire(int dx, int dy, int dz, Direction facing) {
            if(!CampaignCampfires.includes(level.getDifficulty(),ox+dx,oz+dz))return;
            essentialCampfire(dx,dy,dz,facing);
        }
        /** A minimum safety stop remains even on hard; optional stops are thinned above. */
        void essentialCampfire(int dx,int dy,int dz,Direction facing){
            set(dx, dy, dz, ModBlocks.STATION_CAMPFIRE.get().defaultBlockState()
                    .setValue(TimedCampfireBlock.FACING, facing)
                    .setValue(TimedCampfireBlock.LIT, false)
                    .setValue(TimedCampfireBlock.BURN_STAGE, 0));
        }

        /** Dead, gutted ceiling light fixture with ZERO light emission (no electricity!). */
        void deadFixture(int dx, int dy, int dz) {
            set(dx, dy, dz, Blocks.CHAIN);
            if (dy - 1 >= 1 && rng.nextFloat() < 0.45F) {
                set(dx, dy - 1, dz, Blocks.IRON_TRAPDOOR.defaultBlockState()
                        .setValue(TrapDoorBlock.HALF, Half.TOP)
                        .setValue(TrapDoorBlock.OPEN, rng.nextFloat() < 0.25F));
            }
        }

        void deco(int dx, int dy, int dz, Block block, Direction facing) {
            set(dx, dy, dz, block.defaultBlockState().setValue(TrainDecoBlock.FACING, facing));
        }

        void lootBox(int dx, int dy, int dz, Block storageBlock, Direction facing, @Nullable ResourceLocation lootTable) {
            BlockPos pos = new BlockPos(ox + dx, by + dy, oz + dz);
            BlockState st = storageBlock.defaultBlockState().setValue(TrainStorageBlock.FACING, facing);
            level.setBlock(pos, st, FLAGS_CONNECT);
            if (lootTable != null) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof TrainStorageBlockEntity box) {
                    box.setLootTable(lootTable, rng.nextLong());
                }
            }
        }

        void bonusCrate(int dx, int dy, int dz, Block storageBlock, Direction facing, ItemStack... items) {
            BlockPos pos = new BlockPos(ox + dx, by + dy, oz + dz);
            BlockState st = storageBlock.defaultBlockState().setValue(TrainStorageBlock.FACING, facing);
            level.setBlock(pos, st, FLAGS_CONNECT);
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TrainStorageBlockEntity box) {
                for (int i = 0; i < items.length && i < box.getContainerSize(); i++) {
                    box.setItem(i, items[i].copy());
                }
                box.setChanged();
            }
        }

        /** Empty locked storage container inside a peaceful survivor house (cannot be opened or mined). */
        void lockedBox(int dx, int dy, int dz, Block storageBlock, Direction facing) {
            BlockPos pos = new BlockPos(ox + dx, by + dy, oz + dz);
            BlockState st = storageBlock.defaultBlockState().setValue(TrainStorageBlock.FACING, facing);
            level.setBlock(pos, st, FLAGS_CONNECT);
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TrainStorageBlockEntity box) {
                box.setSurvivorLocked(true);
            }
        }

        void barrel(int dx, int dy, int dz, Direction facing) {
            set(dx, dy, dz, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing));
        }

        /** Clear the train envelope without deleting its two rails (including at POIs). */
        void ensureTrackCorridorClear(int zMin, int zMax) {
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
            TrainSavedData train = TrainSavedData.get(level);
            for (int z = zMin; z <= zMax; z++) {
                for (int x = -4; x <= 4; x++) {
                    for (int y = 1; y <= 9; y++) {
                        cursor.set(ox + x, by + y, oz + z);
                        // In the no-VS fallback the train occupies real world blocks.
                        if (insideStaticTrain(train, cursor)) continue;
                        BlockState current = level.getBlockState(cursor);
                        if (current.isAir() || current.hasBlockEntity()) continue;
                        if (y == 1 && Math.abs(x) == 2 && current.is(Blocks.RAIL)) continue;
                        level.setBlock(cursor, air, FLAGS_FAST);
                    }
                }
                // A structure's earlier ground preparation may also have removed a rail.
                // Replace only an empty slot over a solid, supported bed.
                for (int x : new int[]{-2, 2}) {
                    BlockPos pos = new BlockPos(ox + x, by + 1, oz + z);
                    if (!insideStaticTrain(train, pos) && level.getBlockState(pos).isAir()
                            && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                        level.setBlock(pos, rail, FLAGS_FAST);
                    }
                }
            }
        }

        private static boolean insideStaticTrain(TrainSavedData train, BlockPos pos) {
            return train.hasTrain() && !train.isVsAssembled()
                    && pos.getX() >= train.getShipMinX() && pos.getX() <= train.getShipMaxX()
                    && pos.getY() >= train.getShipMinY() && pos.getY() <= train.getShipMaxY()
                    && pos.getZ() >= train.getShipMinZ() && pos.getZ() <= train.getShipMaxZ();
        }

        ShelterBox box(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new ShelterBox(
                    ox + Math.min(x0, x1), by + Math.min(y0, y1), oz + Math.min(z0, z1),
                    ox + Math.max(x0, x1), by + Math.max(y0, y1), oz + Math.max(z0, z1)
            );
        }

        void spawnBandit(int dx, int dy, int dz, int homeDx, int homeDy, int homeDz, int radius, int tier) {
            if (level.getDifficulty() == Difficulty.PEACEFUL) return;
            BanditEntity bandit = ModEntities.BANDIT.get().create(level);
            if (bandit == null) return;
            BlockPos spawnPos = new BlockPos(ox + dx, by + dy, oz + dz);
            // Clear head space in case snow drifted slightly
            if (!level.getBlockState(spawnPos).isAir() && level.getBlockState(spawnPos).is(Blocks.SNOW)) {
                level.setBlock(spawnPos, Blocks.AIR.defaultBlockState(), FLAGS_FAST);
            }
            bandit.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
            bandit.configureForStation(new BlockPos(ox + homeDx, by + homeDy, oz + homeDz), radius, tier, level.random);
            level.addFreshEntity(bandit);
        }

        void spawnSurvivor(int dx, int dy, int dz, int homeDx, int homeDy, int homeDz, int radius, int variant) {
            SurvivorEntity survivor = ModEntities.SURVIVOR.get().create(level);
            if (survivor == null) return;
            BlockPos spawnPos = new BlockPos(ox + dx, by + dy, oz + dz);
            survivor.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
            survivor.configureForHouse(new BlockPos(ox + homeDx, by + homeDy, oz + homeDz), radius, variant);
            level.addFreshEntity(survivor);
        }

        void spawnDepotResident(int dx, int dy, int dz, int homeDx, int homeDy, int homeDz, int radius, int variant) {
            SurvivorEntity survivor = ModEntities.SURVIVOR.get().create(level);
            if (survivor == null) return;
            BlockPos spawnPos = new BlockPos(ox + dx, by + dy, oz + dz);
            survivor.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
            survivor.configureForDepot(new BlockPos(ox + homeDx, by + homeDy, oz + homeDz), radius, variant, SurvivorEntity.ROLE_DEPOT_RESIDENT);
            level.addFreshEntity(survivor);
        }

        void spawnTrader(int dx, int dy, int dz, int traderRole, int variant) {
            SurvivorEntity trader = ModEntities.SURVIVOR.get().create(level);
            if (trader == null) return;
            BlockPos spawnPos = new BlockPos(ox + dx, by + dy, oz + dz);
            float yaw = dx >= 0 ? 90.0F : -90.0F; // Face inward toward track/customers
            trader.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, yaw, 0.0F);
            trader.setYHeadRot(yaw);
            trader.configureForDepot(spawnPos, 1, variant, traderRole);
            level.addFreshEntity(trader);
        }

        BlockState panelBlock() {
            float r = rng.nextFloat();
            if (r < 0.36F) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
            if (r < 0.62F) return Blocks.GRAY_CONCRETE.defaultBlockState();
            if (r < 0.78F) return Blocks.ANDESITE.defaultBlockState();
            if (r < 0.90F) return Blocks.STONE_BRICKS.defaultBlockState();
            if (r < 0.97F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            return Blocks.COBBLESTONE.defaultBlockState();
        }

        BlockState grimeFloor() {
            float r = rng.nextFloat();
            if (r < 0.44F) return Blocks.POLISHED_ANDESITE.defaultBlockState();
            if (r < 0.68F) return Blocks.ANDESITE.defaultBlockState();
            if (r < 0.82F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            if (r < 0.92F) return Blocks.GRAVEL.defaultBlockState();
            return Blocks.COBBLESTONE.defaultBlockState();
        }

        BlockState innerWall() {
            float r = rng.nextFloat();
            if (r < 0.45F) return Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState();
            if (r < 0.74F) return Blocks.CLAY.defaultBlockState();
            if (r < 0.90F) return Blocks.GRAY_CONCRETE.defaultBlockState();
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }

        BlockState rubbleBlock() {
            float r = rng.nextFloat();
            if (r < 0.35F) return Blocks.COBBLESTONE_SLAB.defaultBlockState();
            if (r < 0.60F) return Blocks.ANDESITE_SLAB.defaultBlockState();
            // Decorative rubble must not turn into falling blocks/items over a broken floor.
            if (r < 0.80F) return Blocks.ANDESITE.defaultBlockState();
            return Blocks.STONE_BRICK_SLAB.defaultBlockState();
        }
    }

    // ==================== UNIQUE LOOTLESS STARTING DEPOT (Z = 0) ====================

    /**
     * Stark, minimal, strictly flat ground-level departure pad used in the independent
     * "Snowy Rails (Flat Winter)" world type: flush at {@code y = by} (exact same height as rails &amp; train),
     * ZERO structures beside the tracks, ZERO loot, ZERO bandits, and a buffer-stop behind the tail.
     */
    public static void buildFlatStartingPad(ServerLevel level, int ox, int by, int oz) {
        Canvas c = new Canvas(level, ox, by, oz, 0x1002L);
        c.clearAir(5, 1, -22, 10, 10, 22);
        for (int z = -20; z <= 20; z++) {
            for (int x = 5; x <= 9; x++) {
                if (x == 5) {
                    c.set(x, 0, z, Math.floorMod(z, 4) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                } else if (x <= 8) {
                    c.set(x, 0, z, c.grimeFloor());
                    if (x >= 7 && Math.abs(z - 19) > 2 && c.rng.nextFloat() < 0.42F) {
                        c.snow(x, 1, z, 1);
                    }
                } else if (c.rng.nextFloat() < 0.55F) {
                    c.set(x, 0, z, Blocks.GRAVEL);
                }
            }
        }
        buildBufferStop(c, -42);
        c.ensureTrackCorridorClear(-22, 22);
    }

    /**
     * Unique weathered departure platform built only once at Z=0 alongside the spawned train.
     * Intentionally contains ZERO loot chests, ZERO electricity, and ZERO bandits — only bleak snowy concrete,
     * a small locked-up/empty departure booth with symmetric double doors, and dead hanging fixtures (only the train glows).
     */
    public static void buildStartingDepot(ServerLevel level, int ox, int by, int oz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, oz, 0x1001L);

        // Grey cracked concrete boarding platform on the EAST side (flush with wagon floor dy=2)
        c.clearAir(5, 3, -18, 17, 11, 18);
        c.supportDown(5, -18, 17, 18, 0, 14, Blocks.COBBLESTONE.defaultBlockState());
        for (int z = -18; z <= 18; z++) {
            for (int x = 5; x <= 11; x++) {
                c.set(x, 0, z, Blocks.DEEPSLATE_BRICKS);
                c.set(x, 1, z, Blocks.STONE_BRICKS);
                if (x == 5) {
                    c.set(x, 2, z, Math.floorMod(z, 4) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                } else {
                    c.set(x, 2, z, c.grimeFloor());
                    if (x >= 9 && c.rng.nextFloat() < 0.45F) {
                        c.snow(x, 3, z, 1 + c.rng.nextInt(3));
                    }
                }
            }
        }
        // End ramps down to trackbed level
        for (int x = 6; x <= 10; x++) {
            c.stair(x, 2, -19, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
            c.stair(x, 1, -20, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
            c.stair(x, 2, 19, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
            c.stair(x, 1, 20, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
        }

        // Old rusted canopy along middle of platform. The icicle row needs a
        // full-height support; the remaining top slabs put the snow flush above it.
        for (int z = -10; z <= 10; z++) {
            for (int x = 7; x <= 11; x++) {
                if (x == 7) c.set(x, 7, z, Blocks.DEEPSLATE_BRICKS);
                else c.slab(x, 7, z, Blocks.DEEPSLATE_BRICK_SLAB, true);
                if (c.rng.nextFloat() < 0.70F) {
                    c.snow(x, 8, z, 1 + c.rng.nextInt(2));
                }
            }
            if (Math.floorMod(z, 5) == 0) {
                for (int y = 3; y <= 6; y++) {
                    c.setConn(7, y, z, Blocks.IRON_BARS);
                    c.set(11, y, z, Blocks.GRAY_CONCRETE);
                }
            }
            if (z == -4 || z == 4) {
                c.deadFixture(9, 6, z);
            }
            if (Math.floorMod(z, 4) == 2) {
                c.deco(7, 6, z, ModBlocks.TRAIN_ICICLES.get(), Direction.WEST);
            }
        }

        // Small empty LOOTLESS concrete departure waiting booth (x = 12..17, z = -6..6)
        c.fill(12, 0, -6, 17, 2, 6, Blocks.DEEPSLATE_BRICKS);
        c.fill(12, 3, -6, 17, 7, 6, Blocks.GRAY_CONCRETE);
        c.clearAir(13, 3, -5, 16, 6, 5);
        for (int z = -5; z <= 5; z++) {
            for (int x = 13; x <= 16; x++) {
                c.set(x, 2, z, c.grimeFloor());
            }
        }
        // Symmetric double entrance door on west wall (facing EAST inward -> left leaf at z=-1, right leaf at z=0!)
        c.doubleDoor(12, 3, -1, Direction.EAST, ModBlocks.TRAIN_DOOR.get());
        // Broken drafty waiting-room windows
        for (int wz : new int[]{-4, 3}) {
            c.clearAir(12, 4, wz, 12, 5, wz + 1);
            c.setConn(12, 4, wz, Blocks.GRAY_STAINED_GLASS_PANE);
            c.snow(13, 3, wz + 1, 2);
        }
        // Roof snow & crooked antenna
        for (int z = -6; z <= 6; z++) {
            for (int x = 12; x <= 17; x++) {
                c.set(x, 7, z, Blocks.POLISHED_ANDESITE);
                c.snow(x, 8, z, 1 + c.rng.nextInt(3));
            }
        }
        c.set(15, 8, 0, Blocks.IRON_BARS);
        c.set(15, 9, 0, Blocks.LIGHTNING_ROD);
        c.set(15, 10, 0, Blocks.LIGHTNING_ROD);

        // Simple empty benches + cold campfire (NO loot containers at all!)
        for (int bz : new int[]{-3, -2, 2, 3}) {
            c.stair(16, 3, bz, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
        }
        c.stair(9, 3, -8, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.stair(9, 3, -7, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.stair(9, 3, 7, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.stair(9, 3, 8, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
        c.deco(13, 5, -5, ModBlocks.SIGN_ROUTE_MAP.get(), Direction.SOUTH);
        c.coldCampfire(14, 3, 0, Direction.WEST);

        // Wooden buffer-stop far behind the train tail (z = -42)
        buildBufferStop(c, -42);

        coldRuins.add(c.box(12, 3, -6, 17, 7, 6));
        c.ensureTrackCorridorClear(-20, 20);
    }

    // ==================== BLEAK CONCRETE PLATFORM HELPER ====================

    private static void buildGrimPlatform(Canvas c, int sideSign, int width, int halfZ) {
        int xNear = sideSign * 5;
        int xFar = sideSign * (5 + width - 1);
        int x0 = Math.min(xNear, xFar);
        int x1 = Math.max(xNear, xFar);

        c.clearAir(x0, 3, -halfZ - 3, x1, 14, halfZ + 3);
        c.supportDown(x0, -halfZ, x1, halfZ, 0, 14, Blocks.COBBLESTONE.defaultBlockState());

        for (int z = -halfZ; z <= halfZ; z++) {
            for (int x = x0; x <= x1; x++) {
                c.set(x, 0, z, Blocks.DEEPSLATE_BRICKS);
                c.set(x, 1, z, (Math.floorMod(z, 6) == 0) ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                if (x == xNear) {
                    // Chipped weathered platform curb flush with wagon floor (dy=2)
                    c.set(x, 2, z, c.rng.nextFloat() < 0.22F ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                } else {
                    c.set(x, 2, z, c.grimeFloor());
                }
                // Drifted snow piles & rubble clutter on the grey platform
                if (Math.abs(x) >= 6) {
                    float sr = c.rng.nextFloat();
                    if (sr < 0.34F) {
                        c.snow(x, 3, z, 1 + c.rng.nextInt(4));
                    } else if (sr < 0.38F && Math.abs(x) >= 7) {
                        c.set(x, 3, z, c.rubbleBlock());
                    }
                }
            }
        }
        // End stairs descending to ground
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            c.stair(x, 2, -halfZ - 1, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
            c.stair(x, 1, -halfZ - 2, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
            c.stair(x, 2, halfZ + 1, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
            c.stair(x, 1, halfZ + 2, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
        }
        // Dead unlit rusted platform lamp poles (ZERO light!)
        for (int z = -halfZ + 6; z <= halfZ - 6; z += 14) {
            int px = sideSign * 6;
            c.set(px, 3, z, Blocks.COBBLESTONE_WALL);
            for (int y = 4; y <= 7; y++) {
                c.setConn(px, y, z, Blocks.IRON_BARS);
            }
            c.set(px - sideSign, 7, z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        }
    }

    // ==================== CORE 3-STORY SOVIET PANEL KHRUSHCHYOVKA ====================

    /**
     * Builds an atmospheric, grim, dark 3-story Soviet panel block (хрущёвка):
     * - ZERO electricity / light level 0
     * - 3 full navigable floors connected by an interior concrete stairwell + rooftop access
     * - Properly hinged symmetric double entrance door (подъезд) under a concrete visor canopy
     * - Broken open windows on every floor & facade with jagged leftover panes / boards
     * - Heavy drifted snow blown in beneath broken windows
     * - Cantilevered balconies with rusted iron bar railings & broken gaps
     * - Rich post-Soviet rubble, clutter, dead hanging light brackets, cobwebs, overturned furniture
     * - Extinguished 30s campfires (lightable by RMB) & distributed loot containers across all 3 floors
     *
     * @param baseX    closest wall X toward the tracks (builds outward by {@code sideSign * depthX})
     * @param sideSign +1 builds east (+X), entrance faces WEST; -1 builds west (-X), entrance faces EAST
     * @param centerZ  center Z relative to canvas
     * @param depthX   building depth in blocks (recommended 11..14)
     * @param lengthZ  building length in blocks (recommended 15..29)
     * @param baseDy   floor slab top Y (2 for platform-mounted station, 0 for ground POI)
     * @param backdrop if true, builds a fast exterior-only dark silhouette (zero entities/loot!)
     */
    static void buildKhrushchyovka3Story(
            Canvas c,
            int baseX,
            int sideSign,
            int centerZ,
            int depthX,
            int lengthZ,
            int baseDy,
            boolean backdrop,
            @Nullable ResourceLocation lootTable,
            int lootCount,
            int banditCount,
            int tier,
            @Nullable List<ShelterBox> coldRuins,
            @Nullable ItemStack[] bonusItems
    ) {
        int xFront = baseX;
        int xBack = baseX + sideSign * (depthX - 1);
        int x0 = Math.min(xFront, xBack);
        int x1 = Math.max(xFront, xBack);
        int halfL = lengthZ / 2;
        int z0 = centerZ - halfL;
        int z1 = z0 + lengthZ - 1;

        int floorH = 5; // 4 blocks tall interior + 1 block concrete floor slab
        int roofY = baseDy + floorH * 3; // total +15 blocks above baseDy!
        int stairX = xFront + sideSign * Math.min(4, depthX - 5);
        int stairX2 = stairX + sideSign;
        int stZStart = centerZ - 2;
        int roofDoorX = Math.min(stairX, stairX2);

        // Anchor foundation solidly into terrain
        c.supportDown(x0, z0, x1, z1, baseDy - 1, 18, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        c.fill(x0, baseDy - 1, z0, x1, baseDy, z1, Blocks.DEEPSLATE_BRICKS);

        if (!backdrop) {
            c.clearAir(x0 - 2, baseDy + 1, z0 - 2, x1 + 2, roofY + 6, z1 + 2);
        }

        // === 1. EXTERIOR PREFAB CONCRETE PANEL SHELL (3 stories) ===
        for (int fl = 0; fl < 3; fl++) {
            int fy = baseDy + fl * floorH;
            int ceilY = fy + floorH;

            // Floor slab
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    if (backdrop && x > x0 && x < x1 && z > z0 && z < z1 && fl < 2) continue;
                    c.set(x, fy, z, fl == 0 ? c.grimeFloor() : Blocks.ANDESITE.defaultBlockState());
                }
            }

            // Outer walls with Soviet horizontal inter-floor panel seams & vertical ribs
            for (int y = fy + 1; y < ceilY; y++) {
                boolean isSeam = (y == ceilY - 1);
                for (int z = z0; z <= z1; z++) {
                    boolean verticalJoint = Math.floorMod(z - z0, 4) == 0;
                    BlockState stFront = isSeam ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : (verticalJoint ? Blocks.GRAY_CONCRETE.defaultBlockState() : c.panelBlock());
                    BlockState stBack = isSeam ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : (verticalJoint ? Blocks.GRAY_CONCRETE.defaultBlockState() : c.panelBlock());
                    c.set(xFront, y, z, stFront);
                    c.set(xBack, y, z, stBack);
                }
                for (int x = x0 + 1; x < x1; x++) {
                    boolean verticalJoint = Math.floorMod(x - x0, 4) == 0;
                    BlockState stEnd = isSeam ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : (verticalJoint ? Blocks.GRAY_CONCRETE.defaultBlockState() : c.panelBlock());
                    c.set(x, y, z0, stEnd);
                    c.set(x, y, z1, stEnd);
                }
            }

            // Broken 2x2 / 3x2 dark windows along FRONT & BACK walls
            for (int wz = z0 + 2; wz <= z1 - 3; wz += 4) {
                // Skip entrance pod'ezd bay on floor 0 front face
                if (fl == 0 && Math.abs((wz + 1) - centerZ) <= 2) {
                    continue;
                }
                carveBrokenWindowZ(c, xFront, fy + 2, wz, 2, 2, sideSign, !backdrop);
                carveBrokenWindowZ(c, xBack, fy + 2, wz, 2, 2, -sideSign, !backdrop);

                // Cantilevered concrete balconies on floors 2 & 3 (front facade + some back)
                if (fl >= 1 && Math.floorMod((wz - z0) / 4 + fl, 2) == 0) {
                    buildPanelBalcony(c, xFront, fy, wz - 1, wz + 2, -sideSign);
                }
                if (fl == 2 && Math.floorMod((wz - z0) / 4, 3) == 1) {
                    buildPanelBalcony(c, xBack, fy, wz - 1, wz + 2, sideSign);
                }
            }

            // Broken stairwell / side windows on NORTH & SOUTH end gables
            for (int wx = x0 + 2; wx <= x1 - 3; wx += 4) {
                carveBrokenWindowX(c, wx, fy + 2, z0, 2, 2, 1, !backdrop);
                carveBrokenWindowX(c, wx, fy + 2, z1, 2, 2, -1, !backdrop);
            }
        }

        // === 2. FLAT TAR-AND-GRAVEL SOVIET ROOF, PARAPET, VENT SHAFTS & TV ANTENNAS ===
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean rim = (x == x0 || x == x1 || z == z0 || z == z1);
                // A real gravel block above an empty top floor falls as soon as it ticks.
                c.set(x, roofY, z, c.rng.nextFloat() < 0.35F ? Blocks.ANDESITE : Blocks.GRAY_CONCRETE);
                if (rim) {
                    c.set(x, roofY + 1, z, c.rng.nextFloat() < 0.25F ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                    c.slab(x, roofY + 2, z, Blocks.STONE_BRICK_SLAB, true);
                    if (c.rng.nextFloat() < 0.38F) {
                        c.snow(x, roofY + 3, z, 1);
                    }
                    // Hanging frost icicles along eaves
                    if (c.rng.nextFloat() < 0.28F) {
                        if (x == xFront) {
                            c.deco(xFront - sideSign, roofY - 1, z, ModBlocks.TRAIN_ICICLES.get(),
                                    sideSign > 0 ? Direction.WEST : Direction.EAST);
                        }
                    }
                } else if (c.rng.nextFloat() < 0.85F) {
                    c.snow(x, roofY + 1, z, 1 + c.rng.nextInt(4));
                }
            }
        }

        // Keep ventilation shafts well away from the stair hut and the path outside its door.
        int ventX = sideSign > 0 ? xBack - 2 : xBack + 1;
        for (int vz : new int[]{z0 + 3, z1 - 4}) {
            if (vz > z0 + 1 && vz < z1 - 1) {
                c.fill(ventX, roofY + 1, vz, ventX + 1, roofY + 3, vz + 1, Blocks.DEEPSLATE_BRICKS);
                c.slab(ventX, roofY + 4, vz, Blocks.STONE_BRICK_SLAB, false);
                c.slab(ventX + 1, roofY + 4, vz, Blocks.STONE_BRICK_SLAB, false);
                c.slab(ventX, roofY + 4, vz + 1, Blocks.STONE_BRICK_SLAB, false);
                c.slab(ventX + 1, roofY + 4, vz + 1, Blocks.STONE_BRICK_SLAB, false);
            }
        }
        // Iconic crooked Soviet rooftop TV antennas, not in the exit corridor.
        for (int az : new int[]{z0 + 2, centerZ + 2, z1 - 2}) {
            int ax = c.rng.nextBoolean() ? x0 + 2 : x1 - 2;
            int ah = 3 + c.rng.nextInt(3);
            if (Math.abs(ax - roofDoorX) <= 1 && az >= stZStart && az <= stZStart + 7) continue;
            for (int dy = 1; dy <= ah; dy++) {
                c.setConn(ax, roofY + dy, az, dy <= 2 ? Blocks.IRON_BARS : Blocks.LIGHTNING_ROD);
            }
            if (ax + 1 < x1 && ax - 1 > x0) {
                c.setConn(ax - 1, roofY + ah - 1, az, Blocks.IRON_BARS);
                c.setConn(ax + 1, roofY + ah - 1, az, Blocks.IRON_BARS);
            }
        }

        // Track-facing roof edge, away from antennas and the rooftop stair exit.
        c.roofBeacon(xFront + sideSign, roofY + 1, z0 + 1);

        // === 3. POD'EZD ENTRANCE WITH CONCRETE VISOR CANOPY & SYMMETRIC DOUBLE DOOR ===
        Direction enterDir = sideSign > 0 ? Direction.EAST : Direction.WEST;
        int doorLeftZ = enterDir == Direction.EAST ? centerZ - 1 : centerZ;
        // Clear entrance doorway (2 wide x 2 tall)
        c.clearAir(xFront, baseDy + 1, centerZ - 1, xFront, baseDy + 2, centerZ);
        // Symmetric LEFT + RIGHT double door (fixes the old gap & same-direction swing bug!)
        c.doubleDoor(xFront, baseDy + 1, doorLeftZ, enterDir, ModBlocks.TRAIN_DOOR.get());
        // Full-height canopy blocks support both the snow on top and the icicles below.
        // Snow above a bottom slab otherwise floats half a block above its surface.
        int visorX1 = xFront - sideSign;
        int visorX2 = xFront - sideSign * 2;
        for (int z = centerZ - 2; z <= centerZ + 1; z++) {
            c.set(visorX1, baseDy + 4, z, Blocks.STONE_BRICKS);
            c.set(visorX2, baseDy + 4, z, Blocks.STONE_BRICKS);
            if (c.rng.nextFloat() < 0.75F) {
                c.snow(visorX1, baseDy + 5, z, 1 + c.rng.nextInt(2));
                c.snow(visorX2, baseDy + 5, z, 1);
            }
        }
        c.setConn(visorX2, baseDy + 1, centerZ - 2, Blocks.IRON_BARS);
        c.setConn(visorX2, baseDy + 2, centerZ - 2, Blocks.IRON_BARS);
        c.setConn(visorX2, baseDy + 3, centerZ - 2, Blocks.IRON_BARS);
        c.setConn(visorX2, baseDy + 1, centerZ + 1, Blocks.IRON_BARS);
        c.setConn(visorX2, baseDy + 2, centerZ + 1, Blocks.IRON_BARS);
        c.setConn(visorX2, baseDy + 3, centerZ + 1, Blocks.IRON_BARS);
        c.deco(visorX2, baseDy + 3, centerZ - 1, ModBlocks.TRAIN_ICICLES.get(), enterDir.getOpposite());
        c.deco(visorX2, baseDy + 3, centerZ, ModBlocks.TRAIN_ICICLES.get(), enterDir.getOpposite());

        // Fast exit for distant backdrop silhouettes (zero interior overhead!)
        if (backdrop) {
            return;
        }

        // === 4. INTERIOR CONCRETE STAIRWELL (Floor 1 -> Floor 2 -> Floor 3 -> Roof Hatch!) ===
        // Partition stairwell cheeks slightly leaving wide access
        for (int fl = 0; fl < 3; fl++) {
            int fy = baseDy + fl * floorH;
            int nextY = fy + floorH;
            // Clear vertical stairwell opening in ceiling above
            c.clearAir(Math.min(stairX, stairX2), fy + 1, stZStart, Math.max(stairX, stairX2), nextY + 2, stZStart + 4);
            // 5 crisp stone-brick steps climbing +Z from fy+1 up to nextY
            for (int step = 0; step < floorH; step++) {
                int sy = fy + 1 + step;
                int sz = stZStart + step;
                c.stair(stairX, sy, sz, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
                c.stair(stairX2, sy, sz, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
                if (step >= 1) {
                    c.set(stairX, sy - 1, sz, Blocks.ANDESITE);
                    c.set(stairX2, sy - 1, sz, Blocks.ANDESITE);
                }
            }
            // Landing slab right past top step
            c.set(stairX, nextY, stZStart + floorH, Blocks.POLISHED_ANDESITE);
            c.set(stairX2, nextY, stZStart + floorH, Blocks.POLISHED_ANDESITE);
            // Safety iron bar rail on outer stair edge on upper floors
            if (fl >= 1) {
                int railX = stairX - sideSign;
                for (int rz = stZStart; rz <= stZStart + 3; rz++) {
                    c.setConn(railX, fy + 1, rz, Blocks.IRON_BARS);
                }
            }
        }
        // Rooftop stairwell exit shack (будка выхода на крышу)
        int sx0 = Math.min(stairX, stairX2) - 1;
        int sx1 = Math.max(stairX, stairX2) + 1;
        c.fill(sx0, roofY + 1, stZStart - 1, sx1, roofY + 4, stZStart + 5, Blocks.GRAY_CONCRETE);
        c.clearAir(Math.min(stairX, stairX2), roofY + 1, stZStart, Math.max(stairX, stairX2), roofY + 3, stZStart + 4);
        c.clearAir(roofDoorX, roofY + 1, stZStart + 5, roofDoorX, roofY + 2, stZStart + 5);
        c.door(roofDoorX, roofY + 1, stZStart + 5, Direction.SOUTH, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, true);
        for (int x = sx0; x <= sx1; x++) {
            for (int z = stZStart - 1; z <= stZStart + 5; z++) {
                c.slab(x, roofY + 4, z, Blocks.DEEPSLATE_BRICK_SLAB, true);
                if (c.rng.nextFloat() < 0.7F) c.snow(x, roofY + 5, z, 1 + c.rng.nextInt(2));
            }
        }
        // A door is not a usable exit if a roof vent, antenna or deep drift stands right
        // outside it. Leave two supported, two-block-high steps onto the open roof.
        for (int z = stZStart + 6; z <= stZStart + 7; z++) {
            c.set(roofDoorX, roofY, z, Blocks.ANDESITE);
            c.clearAir(roofDoorX, roofY + 1, z, roofDoorX, roofY + 3, z);
        }

        // === 5. PARTITIONED APARTMENT ROOMS, SNOWDRIFTS, DEBRIS & DEAD FIXTURES ===
        int innerMinX = x0 + 1;
        int innerMaxX = x1 - 1;
        int corridorX = xFront + sideSign * 2;
        int placedLoot = 0;
        boolean hasBonus = bonusItems != null && bonusItems.length > 0;
        int bonusX = xBack - sideSign;
        int bonusZ = Math.max(z0 + 2, centerZ - 3);

        for (int fl = 0; fl < 3; fl++) {
            int fy = baseDy + fl * floorH;
            int ceilY = fy + floorH;

            // Cross-wall partitions splitting north & south apartments away from central stairwell
            for (int pz : new int[]{centerZ - 4, centerZ + 4}) {
                if (pz <= z0 + 2 || pz >= z1 - 2) continue;
                for (int x = innerMinX; x <= innerMaxX; x++) {
                    if (Math.abs(x - corridorX) <= 0) continue; // open doorway corridor
                    for (int y = fy + 1; y < ceilY; y++) {
                        // Occasional crumbled hole in decaying interior drywall
                        if (y == fy + 2 && c.rng.nextFloat() < 0.14F) continue;
                        c.set(x, y, pz, c.innerWall());
                    }
                }
                // Half-open weathered wooden apartment door in doorway
                if (c.rng.nextFloat() < 0.65F) {
                    c.door(corridorX, fy + 1, pz, pz < centerZ ? Direction.NORTH : Direction.SOUTH,
                            DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, c.rng.nextBoolean());
                }
            }

            // Secondary apartment dividers on larger stations
            for (int pz : new int[]{z0 + 5, z1 - 5}) {
                if (Math.abs(pz - centerZ) < 7 || pz <= z0 + 2 || pz >= z1 - 2) continue;
                for (int x = innerMinX; x <= innerMaxX; x++) {
                    if (x == corridorX) continue;
                    for (int y = fy + 1; y < ceilY; y++) {
                        c.set(x, y, pz, c.innerWall());
                    }
                }
            }

            // Dead gutted ceiling light fixtures (ZERO light!)
            for (int lz = z0 + 3; lz <= z1 - 3; lz += 5) {
                if (Math.abs(lz - centerZ) <= 2) continue;
                c.deadFixture(corridorX, ceilY - 1, lz);
                int deepX = xBack - sideSign * 2;
                if (deepX != corridorX && deepX >= innerMinX && deepX <= innerMaxX && c.rng.nextFloat() < 0.6F) {
                    c.deadFixture(deepX, ceilY - 1, lz);
                }
            }

            // Indoor snowdrifts, rubble, cobwebs & post-Soviet apartment clutter
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                for (int x = innerMinX; x <= innerMaxX; x++) {
                    // Keep stairwell & entrance walkway clear for players & patrolling bandits
                    if (Math.abs(x - stairX) <= 1 && z >= stZStart - 1 && z <= stZStart + 5) continue;
                    if (fl == 0 && Math.abs(x - xFront) <= 3 && Math.abs(z - centerZ) <= 2) continue;

                    BlockPos check = new BlockPos(c.ox + x, c.by + fy + 1, c.oz + z);
                    if (!c.level.getBlockState(check).isAir()) continue;

                    boolean nearOuterWall = (x == innerMinX || x == innerMaxX || z == z0 + 1 || z == z1 - 1);
                    float r = c.rng.nextFloat();

                    if (nearOuterWall && r < 0.30F) {
                        // Wind-blown snowbanks beneath broken windows
                        c.snow(x, fy + 1, z, 2 + c.rng.nextInt(4));
                    } else if (!nearOuterWall && r < 0.14F) {
                        // Light frost & drifted snow further inside rooms
                        c.snow(x, fy + 1, z, 1 + c.rng.nextInt(2));
                    } else if (nearOuterWall && r < 0.36F) {
                        // Rubble chunks, collapsed plaster, trash heaps
                        c.set(x, fy + 1, z, c.rubbleBlock());
                    } else if (nearOuterWall && r < 0.40F) {
                        // Cold rusted radiator, overturned barrel, battered bookshelf, or broken chair
                        placeRandomSovietClutter(c, x, fy + 1, z, x == xFront + sideSign ? enterDir : enterDir.getOpposite());
                    }

                    // Ceiling cobwebs in shadowy corners
                    if (nearOuterWall && c.rng.nextFloat() < 0.13F) {
                        c.set(x, ceilY - 1, z, Blocks.COBWEB);
                    }
                }
            }

            // Extinguished 30-second scavenger campfire (Floor 1 lobby + Floor 2 north room + Floor 3 south room)
            int campX = xBack - sideSign * 2;
            int campZ = switch (fl) {
                case 0 -> Math.min(z1 - 2, centerZ + 2);
                case 1 -> Math.max(z0 + 2, centerZ - 6);
                default -> Math.min(z1 - 2, centerZ + 6);
            };
            if (fl == 0 || lengthZ >= 17 || fl == 2) {
                c.clearAir(campX - 1, fy + 1, campZ - 1, campX + 1, fy + 2, campZ + 1);
                c.coldCampfire(campX, fy + 1, campZ, enterDir.getOpposite());
                // Ring of broken rubble slab & old wooden seat crate around the fire pit
                c.slab(campX - sideSign, fy + 1, campZ + 1, Blocks.COBBLESTONE_SLAB, false);
                c.stair(campX, fy + 1, campZ - 1, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
            }

            // Distribute loot containers across all 3 floors!
            int targetForFloor = (fl == 2) ? (lootCount - placedLoot) : Math.max(1, lootCount / 3);
            int tries = 0;
            int placedHere = 0;
            while (placedHere < targetForFloor && placedLoot < lootCount && tries < 36) {
                tries++;
                int lx = c.rng.nextBoolean() ? xBack - sideSign : xFront + sideSign;
                int lz = z0 + 2 + c.rng.nextInt(Math.max(1, lengthZ - 4));
                if (Math.abs(lx - stairX) <= 2 && lz >= stZStart - 1 && lz <= stZStart + 5) continue;
                if (Math.abs(lz - campZ) <= 1 && Math.abs(lx - campX) <= 1) continue;
                if (fl == 0 && Math.abs(lz - centerZ) <= 2) continue;
                if (hasBonus && fl == 2 && lx == bonusX && lz == bonusZ) continue;
                BlockPos lootPos = new BlockPos(c.ox + lx, c.by + fy + 1, c.oz + lz);
                // Random draws can repeat a previous position. Clearing that container
                // would resolve its loot table and spill its contents onto the floor.
                if (c.level.getBlockState(lootPos).hasBlockEntity()
                        || c.level.getBlockState(lootPos.above()).hasBlockEntity()) continue;

                Block storageType = switch (c.rng.nextInt(3)) {
                    case 0 -> ModBlocks.TRAIN_CRATE.get();
                    case 1 -> ModBlocks.TRAIN_LOCKER.get();
                    default -> ModBlocks.TRAIN_KITCHEN_CABINET.get();
                };
                Direction face = (lx == xBack - sideSign) ? enterDir.getOpposite() : enterDir;
                c.clearAir(lx, fy + 1, lz, lx, fy + 2, lz);
                c.lootBox(lx, fy + 1, lz, storageType, face, lootTable);
                placedHere++;
                placedLoot++;
            }
        }

        // The bonus spot was reserved before drawing random loot positions. Never clear
        // another block entity that may already occupy it.
        if (hasBonus) {
            int topFy = baseDy + 2 * floorH + 1;
            BlockPos bonusPos = new BlockPos(c.ox + bonusX, c.by + topFy, c.oz + bonusZ);
            if (!c.level.getBlockState(bonusPos).hasBlockEntity()
                    && !c.level.getBlockState(bonusPos.above()).hasBlockEntity()) {
                c.clearAir(bonusX, topFy, bonusZ, bonusX, topFy + 1, bonusZ);
                c.bonusCrate(bonusX, topFy, bonusZ, ModBlocks.TRAIN_CRATE.get(), enterDir.getOpposite(), bonusItems);
            }
        }

        // The old z0+2 position was in a broken window. z0+4 is the solid
        // vertical wall joint between windows, on either mirrored facade.
        for (int fl = 0; fl < 3; fl++) {
            c.deco(xBack - sideSign, baseDy + fl * floorH + 2, z0 + 4,
                    fl % 2 == 0 ? ModBlocks.SIGN_POSTER_WARMTH.get() : ModBlocks.SIGN_ROUTE_MAP.get(),
                    enterDir.getOpposite());
        }

        // Register cold ruin box so WarmthDetector NEVER gives free indoor warmth inside
        if (coldRuins != null) {
            coldRuins.add(c.box(x0, baseDy + 1, z0, x1, roofY, z1));
        }

        // Spawn masked patrolling Bandits across entrance yard & floors 1–2!
        for (int i = 0; i < banditCount; i++) {
            int floorPick = (i == 0) ? 0 : (i % 3 == 0 ? 2 : (i % 2));
            int byOff = baseDy + floorPick * floorH + 1;
            int sx, sz;
            if (i == 0) {
                // First bandit patrols outside right near the entrance porch / platform!
                sx = xFront - sideSign * 3;
                sz = centerZ + (c.rng.nextBoolean() ? -3 : 3);
                byOff = baseDy + 1;
            } else {
                sx = corridorX;
                sz = (i % 2 == 0) ? Math.max(z0 + 2, centerZ - 6) : Math.min(z1 - 2, centerZ + 6);
            }
            c.spawnBandit(sx, byOff, sz, sx, byOff, sz, i == 0 ? 18 : 12, tier);
        }
    }

    private static void carveBrokenWindowZ(Canvas c, int wx, int wy, int wz, int wLen, int wH, int inwardSign, boolean indoorSnow) {
        for (int dy = 0; dy < wH; dy++) {
            for (int dz = 0; dz < wLen; dz++) {
                float r = c.rng.nextFloat();
                if (r < 0.72F) {
                    // Smashed completely open to the freezing winter wind!
                    c.set(wx, wy + dy, wz + dz, Blocks.AIR);
                } else if (r < 0.88F) {
                    // Jagged leftover dark glass shard
                    c.setConn(wx, wy + dy, wz + dz, Blocks.GRAY_STAINED_GLASS_PANE);
                } else if (r < 0.95F) {
                    // Crooked boarded timber plank
                    c.slab(wx, wy + dy, wz + dz, Blocks.SPRUCE_SLAB, dy == 1);
                } else {
                    // Rusted bent security bar
                    c.setConn(wx, wy + dy, wz + dz, Blocks.IRON_BARS);
                }
            }
        }
        // Subtle concrete window sill & icicle
        c.slab(wx - inwardSign, wy - 1, wz, Blocks.STONE_BRICK_SLAB, true);
        if (wLen >= 2) c.slab(wx - inwardSign, wy - 1, wz + 1, Blocks.STONE_BRICK_SLAB, true);
        if (indoorSnow && c.rng.nextFloat() < 0.72F) {
            c.snow(wx + inwardSign, wy - 1, wz, 2 + c.rng.nextInt(4));
        }
    }

    private static void carveBrokenWindowX(Canvas c, int wx, int wy, int wz, int wLen, int wH, int inwardSignZ, boolean indoorSnow) {
        for (int dy = 0; dy < wH; dy++) {
            for (int dx = 0; dx < wLen; dx++) {
                float r = c.rng.nextFloat();
                if (r < 0.74F) {
                    c.set(wx + dx, wy + dy, wz, Blocks.AIR);
                } else if (r < 0.90F) {
                    c.setConn(wx + dx, wy + dy, wz, Blocks.GRAY_STAINED_GLASS_PANE);
                } else {
                    c.slab(wx + dx, wy + dy, wz, Blocks.SPRUCE_SLAB, dy == 1);
                }
            }
        }
        if (indoorSnow && c.rng.nextFloat() < 0.65F) {
            c.snow(wx, wy - 1, wz + inwardSignZ, 2 + c.rng.nextInt(3));
        }
    }

    private static void buildPanelBalcony(Canvas c, int wallX, int floorY, int z0, int z1, int outSign) {
        int bx1 = wallX + outSign;
        int bx2 = wallX + outSign * 2;
        for (int z = z0; z <= z1; z++) {
            c.set(bx1, floorY, z, Blocks.POLISHED_ANDESITE);
            c.slab(bx2, floorY, z, Blocks.STONE_BRICK_SLAB, true);
            boolean end = (z == z0 || z == z1);
            if (end) {
                c.setConn(bx1, floorY + 1, z, Blocks.IRON_BARS);
            }
            // Broken/missing balcony iron railing gap for decayed look
            if (c.rng.nextFloat() < 0.80F) {
                c.setConn(bx2, floorY + 1, z, Blocks.IRON_BARS);
            }
            if (c.rng.nextFloat() < 0.68F) {
                c.snow(bx1, floorY + 1, z, 1 + c.rng.nextInt(3));
            }
            if (c.rng.nextFloat() < 0.30F) {
                c.deco(bx2, floorY - 1, z, ModBlocks.TRAIN_ICICLES.get(),
                        outSign > 0 ? Direction.EAST : Direction.WEST);
            }
        }
    }

    private static void placeRandomSovietClutter(Canvas c, int dx, int dy, int dz, Direction face) {
        switch (c.rng.nextInt(9)) {
            case 0 -> c.deco(dx, dy, dz, ModBlocks.TRAIN_RADIATOR.get(), face);
            case 1 -> c.barrel(dx, dy, dz, c.rng.nextBoolean() ? Direction.UP : face);
            case 2 -> c.set(dx, dy, dz, Blocks.CAULDRON);
            case 3 -> c.stair(dx, dy, dz, Blocks.SPRUCE_STAIRS, face, c.rng.nextBoolean());
            case 4 -> c.deco(dx, dy, dz, ModBlocks.TRAIN_BOOKSHELF.get(), face);
            case 5 -> c.set(dx, dy, dz, Blocks.FLOWER_POT);
            case 6 -> c.set(dx, dy, dz, Blocks.IRON_TRAPDOOR.defaultBlockState());
            case 7 -> c.set(dx, dy, dz, Blocks.DAMAGED_ANVIL);
            default -> c.set(dx, dy, dz, Blocks.ANDESITE);
        }
    }

    // ==================== SMALL GREY WEATHERED VILLAGE HUT (POI) ====================

    private static void buildVillageHut(
            Canvas c,
            int baseX,
            int sideSign,
            int centerZ,
            int baseDy,
            boolean backdrop,
            int tier,
            @Nullable List<ShelterBox> coldRuins
    ) {
        buildVillageHut(c, baseX, sideSign, centerZ, baseDy, backdrop, tier,
                RouteConstants.lootForTier(tier), 1 + (c.rng.nextFloat() < 0.55F ? 1 : 0), coldRuins);
    }

    private static void buildVillageHut(
            Canvas c,
            int baseX,
            int sideSign,
            int centerZ,
            int baseDy,
            boolean backdrop,
            int tier,
            @Nullable ResourceLocation lootTable,
            int banditCount,
            @Nullable List<ShelterBox> coldRuins
    ) {
        int depth = 8;
        int len = 9;
        int xFront = baseX;
        int xBack = baseX + sideSign * (depth - 1);
        int x0 = Math.min(xFront, xBack);
        int x1 = Math.max(xFront, xBack);
        int z0 = centerZ - len / 2;
        int z1 = z0 + len - 1;

        c.supportDown(x0, z0, x1, z1, baseDy - 1, 16, Blocks.COBBLESTONE.defaultBlockState());
        c.fill(x0, baseDy - 1, z0, x1, baseDy, z1, Blocks.COBBLESTONE);
        if (!backdrop) {
            c.clearAir(x0 - 1, baseDy + 1, z0 - 1, x1 + 1, baseDy + 9, z1 + 1);
        }

        // Weathered grey post-Soviet timber logs (ACACIA_LOG has natural faded grey bark!)
        BlockState logV = Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState logZ = Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState logX = Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);

        for (int y = baseDy + 1; y <= baseDy + 4; y++) {
            for (int z = z0; z <= z1; z++) {
                boolean corner = (z == z0 || z == z1);
                c.set(x0, y, z, corner ? logV : (c.rng.nextFloat() < 0.18F ? Blocks.GRAY_TERRACOTTA.defaultBlockState() : logZ));
                c.set(x1, y, z, corner ? logV : (c.rng.nextFloat() < 0.18F ? Blocks.GRAY_TERRACOTTA.defaultBlockState() : logZ));
            }
            for (int x = x0 + 1; x < x1; x++) {
                c.set(x, y, z0, c.rng.nextFloat() < 0.16F ? Blocks.ANDESITE.defaultBlockState() : logX);
                c.set(x, y, z1, c.rng.nextFloat() < 0.16F ? Blocks.ANDESITE.defaultBlockState() : logX);
            }
        }

        // Broken dark hut windows
        carveBrokenWindowZ(c, xFront, baseDy + 2, centerZ - 3, 2, 1, sideSign, !backdrop);
        carveBrokenWindowZ(c, xFront, baseDy + 2, centerZ + 2, 2, 1, sideSign, !backdrop);
        carveBrokenWindowZ(c, xBack, baseDy + 2, centerZ - 1, 2, 2, -sideSign, !backdrop);
        carveBrokenWindowX(c, x0 + 3, baseDy + 2, z0, 2, 1, 1, !backdrop);
        carveBrokenWindowX(c, x0 + 3, baseDy + 2, z1, 2, 1, -1, !backdrop);

        // Sagging dark grey slate/spruce gable roof running along Z (with missing holes & snow!)
        for (int step = 0; step <= 4; step++) {
            int ry = baseDy + 4 + step;
            int lx = x0 - 1 + step;
            int rx = x1 + 1 - step;
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                if (lx <= rx) {
                    if (c.rng.nextFloat() > 0.06F) {
                        c.stair(lx, ry, z, Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, false);
                        if (c.rng.nextFloat() < 0.65F) c.snow(lx, ry + 1, z, 1 + c.rng.nextInt(2));
                    }
                    if (rx != lx && c.rng.nextFloat() > 0.06F) {
                        c.stair(rx, ry, z, Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, false);
                        if (c.rng.nextFloat() < 0.65F) c.snow(rx, ry + 1, z, 1 + c.rng.nextInt(2));
                    }
                }
            }
            // Gable end wooden triangles
            if (step >= 1 && lx + 1 <= rx - 1) {
                for (int x = lx + 1; x <= rx - 1; x++) {
                    c.set(x, ry, z0, logX);
                    c.set(x, ry, z1, logX);
                }
            }
        }
        // Cold dead brick chimney (NO smoke, NO fire!)
        int chimX = xBack - sideSign * 2;
        for (int y = baseDy + 1; y <= baseDy + 9; y++) {
            c.set(chimX, y, z0 + 2, c.rng.nextFloat() < 0.35F ? Blocks.COBBLESTONE : Blocks.BRICKS);
        }
        c.roofBeacon(chimX, baseDy + 10, z0 + 2);

        // Front doorway + tiny crooked porch
        Direction enterDir = sideSign > 0 ? Direction.EAST : Direction.WEST;
        c.clearAir(xFront, baseDy + 1, centerZ, xFront, baseDy + 2, centerZ);
        c.door(xFront, baseDy + 1, centerZ, enterDir, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, c.rng.nextBoolean());
        c.slab(xFront - sideSign, baseDy, centerZ, Blocks.COBBLESTONE_SLAB, true);
        c.slab(xFront - sideSign, baseDy, centerZ - 1, Blocks.COBBLESTONE_SLAB, true);
        c.slab(xFront - sideSign, baseDy, centerZ + 1, Blocks.COBBLESTONE_SLAB, true);
        c.set(xFront - sideSign, baseDy + 1, centerZ - 1, Blocks.SPRUCE_FENCE);
        c.set(xFront - sideSign, baseDy + 1, centerZ + 1, Blocks.SPRUCE_FENCE);

        if (backdrop) return;

        // Interior dark floorboards, drifted snow, cold brick pechka, debris, 30s campfire & loot
        for (int z = z0 + 1; z <= z1 - 1; z++) {
            for (int x = x0 + 1; x <= x1 - 1; x++) {
                c.set(x, baseDy, z, c.rng.nextFloat() < 0.30F ? Blocks.GRAVEL : Blocks.SPRUCE_PLANKS);
                if (c.rng.nextFloat() < 0.28F) {
                    c.snow(x, baseDy + 1, z, 1 + c.rng.nextInt(3));
                }
            }
        }
        // Dead cold Russian brick stove (печка)
        c.fill(chimX, baseDy + 1, z0 + 1, chimX, baseDy + 2, z0 + 2, Blocks.COBBLESTONE);
        c.set(chimX, baseDy + 3, z0 + 2, Blocks.BRICKS);
        // Extinguished 30s campfire in middle of hut
        int midX = (x0 + x1) / 2;
        c.clearAir(midX, baseDy + 1, centerZ, midX, baseDy + 2, centerZ);
        c.coldCampfire(midX, baseDy + 1, centerZ, enterDir.getOpposite());
        // Clutter & cobwebs
        c.set(x0 + 1, baseDy + 4, z0 + 1, Blocks.COBWEB);
        c.set(x1 - 1, baseDy + 4, z1 - 1, Blocks.COBWEB);
        c.barrel(xBack - sideSign, baseDy + 1, z1 - 1, Direction.UP);
        c.stair(midX, baseDy + 1, centerZ + 2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
        c.set(xFront + sideSign, baseDy + 1, z0 + 1, Blocks.COBBLESTONE_SLAB);

        // 2-3 loot crates wired to the chosen loot table (basic survival loot for standalone ruined houses)
        if (lootTable != null) {
            c.lootBox(xBack - sideSign, baseDy + 1, centerZ - 2, ModBlocks.TRAIN_CRATE.get(), enterDir.getOpposite(), lootTable);
            c.lootBox(xBack - sideSign, baseDy + 1, centerZ + 1, ModBlocks.TRAIN_LOCKER.get(), enterDir.getOpposite(), lootTable);
            if (c.rng.nextFloat() < 0.72F) {
                c.lootBox(xFront + sideSign, baseDy + 1, z1 - 2, ModBlocks.TRAIN_COAL_BIN.get(), enterDir, lootTable);
            }
        }

        // Old broken snowy wooden fence post yard outside
        for (int fz = z0 - 2; fz <= z1 + 2; fz += 2) {
            if (Math.abs(fz - centerZ) <= 1) continue;
            if (c.rng.nextFloat() < 0.65F) {
                c.set(xFront - sideSign * 3, baseDy + 1, fz, Blocks.SPRUCE_FENCE);
            }
        }

        if (coldRuins != null) {
            coldRuins.add(c.box(x0, baseDy + 1, z0, x1, baseDy + 6, z1));
        }

        // Optional patrolling bandits (0 for low-risk standalone ruined houses)
        for (int i = 0; i < banditCount; i++) {
            int bx = i == 0 ? xFront - sideSign * 2 : midX;
            int bz = i == 0 ? centerZ + 2 : centerZ - 1;
            c.spawnBandit(bx, baseDy + 1, bz, xFront - sideSign * 2, baseDy + 1, centerZ, 12, tier);
        }
    }

    // ==================== WARM INTACT HOUSE WITH PEACEFUL SURVIVORS (POI) ====================

    /**
     * Intact, warm, glowing wooden-and-brick winter house inhabited by 2–3 peaceful human survivors.
     * Warm amber light shines out through unbroken windows and a smoking brick chimney serves as a
     * comforting landmark across the endless snowy plain. Players are safe inside and thaw out freely,
     * but every storage container inside is locked (empty &amp; unopenable) — zero loot incentive.
     */
    private static void buildSurvivorHouse(
            Canvas c,
            int baseX,
            int sideSign,
            int centerZ,
            int baseDy,
            int survivorCount,
            @Nullable List<ShelterBox> warmShelters
    ) {
        int depth = 10;
        int len = 11;
        int xFront = baseX;
        int xBack = baseX + sideSign * (depth - 1);
        int x0 = Math.min(xFront, xBack);
        int x1 = Math.max(xFront, xBack);
        int z0 = centerZ - len / 2;
        int z1 = z0 + len - 1;
        int midX = (x0 + x1) / 2;
        Direction enterDir = sideSign > 0 ? Direction.EAST : Direction.WEST;
        Direction faceTrack = enterDir.getOpposite();

        c.supportDown(x0 - 2, z0 - 2, x1 + 2, z1 + 2, baseDy - 1, 16, Blocks.STONE_BRICKS.defaultBlockState());
        // The porch needs two clear blocks; leave the surrounding drifts intact.
        c.clearAir(x0 - 2, baseDy + 1, z0 - 1, x1 + 2, baseDy + 12, z1 + 1);

        // Neat stone-brick foundation & warm dry oak floorboards flush at baseDy
        c.fill(x0, baseDy - 1, z0, x1, baseDy - 1, z1, Blocks.STONE_BRICKS);
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean rim = (x == x0 || x == x1 || z == z0 || z == z1);
                c.set(x, baseDy, z, rim ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS);
            }
        }

        // Solid intact dark-spruce log corners & warm spruce/oak timber walls (height 4)
        BlockState logV = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState logZ = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState logX = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int y = baseDy + 1; y <= baseDy + 4; y++) {
            boolean beamRow = (y == baseDy + 1 || y == baseDy + 4);
            for (int z = z0; z <= z1; z++) {
                boolean corner = (z == z0 || z == z1);
                BlockState wallZ = corner ? logV : (beamRow ? logZ : Blocks.SPRUCE_PLANKS.defaultBlockState());
                c.set(x0, y, z, wallZ);
                c.set(x1, y, z, wallZ);
            }
            for (int x = x0 + 1; x < x1; x++) {
                BlockState wallX = beamRow ? logX : Blocks.SPRUCE_PLANKS.defaultBlockState();
                c.set(x, y, z0, wallX);
                c.set(x, y, z1, wallX);
            }
        }

        // Warm unbroken glass windows on ALL 4 sides so cozy golden light shines far across the snow!
        for (int wz : new int[]{centerZ - 3, centerZ + 2}) {
            c.setConn(xFront, baseDy + 2, wz, Blocks.GLASS_PANE);
            c.setConn(xFront, baseDy + 2, wz + 1, Blocks.GLASS_PANE);
            c.setConn(xFront, baseDy + 3, wz, Blocks.GLASS_PANE);
            c.setConn(xFront, baseDy + 3, wz + 1, Blocks.GLASS_PANE);
            c.slab(xFront - sideSign, baseDy + 1, wz, Blocks.SPRUCE_SLAB, true);
            c.slab(xFront - sideSign, baseDy + 1, wz + 1, Blocks.SPRUCE_SLAB, true);
        }
        for (int wz : new int[]{centerZ - 2, centerZ + 1}) {
            c.setConn(xBack, baseDy + 2, wz, Blocks.GLASS_PANE);
            c.setConn(xBack, baseDy + 2, wz + 1, Blocks.GLASS_PANE);
            c.setConn(xBack, baseDy + 3, wz, Blocks.GLASS_PANE);
            c.setConn(xBack, baseDy + 3, wz + 1, Blocks.GLASS_PANE);
        }
        for (int wx = x0 + 3; wx <= x1 - 3; wx += 3) {
            c.setConn(wx, baseDy + 2, z0, Blocks.GLASS_PANE);
            c.setConn(wx + 1, baseDy + 2, z0, Blocks.GLASS_PANE);
            c.setConn(wx, baseDy + 2, z1, Blocks.GLASS_PANE);
            c.setConn(wx + 1, baseDy + 2, z1, Blocks.GLASS_PANE);
        }

        // Intact flat ceiling inside (y = baseDy + 5) to trap warmth visually
        c.fill(x0 + 1, baseDy + 5, z0 + 1, x1 - 1, baseDy + 5, z1 - 1, Blocks.OAK_PLANKS);

        // Intact snowy pitched gable roof (zero holes!)
        for (int step = 0; step <= 5; step++) {
            int ry = baseDy + 4 + step;
            int lx = x0 - 1 + step;
            int rx = x1 + 1 - step;
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                if (lx < rx) {
                    c.stair(lx, ry, z, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
                    c.stair(rx, ry, z, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
                    c.snow(lx, ry + 1, z, 1);
                    c.snow(rx, ry + 1, z, 1);
                } else if (lx == rx) {
                    c.slab(lx, ry, z, Blocks.SPRUCE_SLAB, true);
                    c.snow(lx, ry + 1, z, 1);
                }
            }
            if (step >= 1 && lx + 1 <= rx - 1) {
                for (int x = lx + 1; x <= rx - 1; x++) {
                    c.set(x, ry, z0, Blocks.SPRUCE_PLANKS);
                    c.set(x, ry, z1, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        // Subtle hanging frost icicles along eaves
        for (int z = z0; z <= z1; z += 3) {
            c.deco(xFront - sideSign, baseDy + 3, z, ModBlocks.TRAIN_ICICLES.get(), faceTrack);
        }

        // Warm lit brick Russian pechka stove & smoking chimney beacon!
        int chimX = xBack - sideSign * 2;
        int chimZ = z0 + 2;
        for (int y = baseDy + 1; y <= baseDy + 10; y++) {
            c.set(chimX, y, chimZ, Blocks.BRICKS);
        }
        // Real rising cozy chimney smoke on top (unobstructed so the tall smoke column guides players across the snow!)
        c.set(chimX, baseDy + 10, chimZ, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.LIT, true)
                .setValue(CampfireBlock.SIGNAL_FIRE, true));
        // Ground-floor warm hearth burning inside brick alcove
        c.fill(chimX, baseDy + 1, chimZ - 1, chimX, baseDy + 3, chimZ, Blocks.BRICKS);
        c.set(chimX - sideSign, baseDy + 1, chimZ, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.LIT, true));
        c.set(chimX - sideSign, baseDy + 3, chimZ, Blocks.BRICKS);
        c.set(chimX - sideSign, baseDy + 2, chimZ, Blocks.IRON_BARS);

        // Welcoming sheltered wooden front porch with warm lantern & intact spruce door
        c.clearAir(xFront, baseDy + 1, centerZ, xFront, baseDy + 2, centerZ);
        c.door(xFront, baseDy + 1, centerZ, enterDir, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, false);
        int px1 = xFront - sideSign;
        int px2 = xFront - sideSign * 2;
        for (int pz = centerZ - 1; pz <= centerZ + 1; pz++) {
            c.set(px1, baseDy, pz, Blocks.SPRUCE_PLANKS);
            c.set(px2, baseDy, pz, Blocks.SPRUCE_PLANKS);
            // Full blocks hold the porch snow flush and support any eave icicles below.
            c.set(px1, baseDy + 4, pz, Blocks.SPRUCE_PLANKS);
            c.set(px2, baseDy + 4, pz, Blocks.SPRUCE_PLANKS);
            c.snow(px1, baseDy + 5, pz, 1);
            c.snow(px2, baseDy + 5, pz, 1);
        }
        for (int y = baseDy + 1; y <= baseDy + 3; y++) {
            c.set(px2, y, centerZ - 1, Blocks.SPRUCE_FENCE);
            c.set(px2, y, centerZ + 1, Blocks.SPRUCE_FENCE);
        }
        // Bright hanging porch lantern beckoning across the snowy night!
        c.set(px1, baseDy + 3, centerZ, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Cozy interior lighting (hanging warm lanterns so interior & windows glow golden!)
        BlockState hangLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        c.set(midX, baseDy + 4, centerZ, hangLantern);
        c.set(xFront + sideSign * 2, baseDy + 4, centerZ - 3, hangLantern);
        c.set(xFront + sideSign * 2, baseDy + 4, centerZ + 3, hangLantern);
        c.set(xBack - sideSign * 2, baseDy + 4, centerZ + 2, hangLantern);

        // Cozy rugs across living area
        for (int z = centerZ - 2; z <= centerZ + 2; z++) {
            for (int x = Math.min(midX - 1, midX + 1); x <= Math.max(midX - 1, midX + 1); x++) {
                boolean border = (z == centerZ - 2 || z == centerZ + 2 || x == midX - 1 || x == midX + 1);
                c.set(x, baseDy + 1, z, border ? Blocks.RED_CARPET : Blocks.BROWN_CARPET);
            }
        }

        // Dining table with samovar, bread plate, coffee mug & chairs
        c.set(midX, baseDy + 1, centerZ, ModBlocks.TRAIN_TABLE.get());
        c.set(midX, baseDy + 1, centerZ + 1, ModBlocks.TRAIN_TABLE.get());
        c.deco(midX, baseDy + 2, centerZ, ModBlocks.TRAIN_SAMOVAR.get(), faceTrack);
        c.set(midX, baseDy + 2, centerZ + 1, ModBlocks.COFFEE_MUG.get().defaultBlockState()
                .setValue(CoffeeMugBlock.FACING, faceTrack));
        c.set(midX - sideSign, baseDy + 1, centerZ, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, enterDir));
        c.set(midX + sideSign, baseDy + 1, centerZ + 1, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, faceTrack));

        // Two neat cozy civilian cots (built from spruce slabs + wool blankets + white pillow slabs)
        int bedX = xBack - sideSign;
        c.set(bedX, baseDy + 1, z1 - 1, Blocks.WHITE_WOOL);
        c.set(bedX - sideSign, baseDy + 1, z1 - 1, Blocks.RED_WOOL);
        c.set(bedX, baseDy + 1, z1 - 3, Blocks.WHITE_WOOL);
        c.set(bedX - sideSign, baseDy + 1, z1 - 3, Blocks.BLUE_WOOL);

        // Homey decor: bookshelf, clock, warm poster, firewood stack outside
        c.deco(xFront + sideSign, baseDy + 1, z0 + 1, ModBlocks.TRAIN_BOOKSHELF.get(), enterDir);
        c.deco(xFront + sideSign, baseDy + 1, z1 - 1, ModBlocks.TRAIN_BOOKSHELF.get(), enterDir);
        c.deco(xBack - sideSign, baseDy + 3, centerZ, ModBlocks.TRAIN_CLOCK.get(), faceTrack);
        c.deco(midX, baseDy + 3, z0 + 1, ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.SOUTH);
        // Neat stacked firewood logs beside front yard
        c.pillar(px1, baseDy + 1, z0 + 1, Blocks.SPRUCE_LOG, Direction.Axis.Z);
        c.pillar(px1, baseDy + 1, z0 + 2, Blocks.SPRUCE_LOG, Direction.Axis.Z);
        c.snow(px1, baseDy + 2, z0 + 1, 1);

        // LOCKED empty survivor supply crates & lockers (players CANNOT open or mine them!)
        c.lockedBox(xBack - sideSign, baseDy + 1, centerZ - 1, ModBlocks.TRAIN_CRATE.get(), faceTrack);
        c.lockedBox(xBack - sideSign, baseDy + 1, centerZ, ModBlocks.TRAIN_LOCKER.get(), faceTrack);
        c.lockedBox(xBack - sideSign, baseDy + 1, centerZ + 1, ModBlocks.TRAIN_KITCHEN_CABINET.get(), faceTrack);
        c.lockedBox(xFront + sideSign, baseDy + 1, z0 + 2, ModBlocks.TRAIN_CRATE.get(), enterDir);

        // Register cozy warm shelter box so players can safely thaw out indoors!
        if (warmShelters != null) {
            warmShelters.add(c.box(x0, baseDy + 1, z0, x1, baseDy + 5, z1));
        }

        // Spawn 2–3 peaceful human survivors inside their warm home
        int count = Math.max(2, Math.min(3, survivorCount));
        int[][] spots = {
                {midX - sideSign, centerZ - 2},
                {midX + sideSign, centerZ + 2},
                {xFront + sideSign * 2, centerZ + 2}
        };
        int startVar = c.rng.nextInt(SurvivorEntity.VARIANT_COUNT);
        for (int i = 0; i < count; i++) {
            c.spawnSurvivor(
                    spots[i][0], baseDy + 1, spots[i][1],
                    midX, baseDy + 1, centerZ,
                    3,
                    (startVar + i) % SurvivorEntity.VARIANT_COUNT
            );
        }
    }

    // ==================== RUINED SOVIET CITY (3–4 PANEL KHRUSHCHYOVKAS, POI) ====================

    /**
     * Grim abandoned microdistrict consisting of 3 or 4 standing-together ruined 3-story
     * Soviet panel Khrushchyovkas surrounding a snow-swept cracked concrete courtyard.
     * Completely unlit ({@code light = 0}), rich in coal &amp; tier crafting loot across every building,
     * with extinguished 30-second campfires and patrolling masked bandits.
     */
    private static void buildRuinedCity(
            Canvas c,
            int baseX,
            int sideSign,
            int centerZ,
            int baseDy,
            int buildingCount,
            int tier,
            @Nullable List<ShelterBox> coldRuins
    ) {
        int count = (buildingCount >= 4) ? 4 : 3;
        int frontDepth = 10;
        int rearOffset = frontDepth + 9; // 9-block wide snow-drifted Soviet courtyard between rows!
        int rearDepth = 11;

        int yardX0 = Math.min(baseX - sideSign * 2, baseX + sideSign * (rearOffset + rearDepth));
        int yardX1 = Math.max(baseX - sideSign * 2, baseX + sideSign * (rearOffset + rearDepth));
        int yardZ0 = centerZ - 24;
        int yardZ1 = centerZ + 24;

        // Clear any stray trees across the entire courtyard & block footprints
        c.clearAir(yardX0, baseDy + 1, yardZ0, yardX1, baseDy + 22, yardZ1);

        // Cracked flat snowy asphalt/concrete courtyard strictly flush at baseDy
        for (int z = yardZ0; z <= yardZ1; z++) {
            for (int x = yardX0; x <= yardX1; x++) {
                float r = c.rng.nextFloat();
                if (r < 0.62F) {
                    c.set(x, baseDy, z, c.grimeFloor());
                } else if (r < 0.82F) {
                    c.set(x, baseDy, z, Blocks.GRAVEL);
                } else {
                    c.set(x, baseDy, z, Blocks.SNOW_BLOCK);
                }
                if (c.rng.nextFloat() < 0.42F) {
                    c.snow(x, baseDy + 1, z, 1 + c.rng.nextInt(3));
                } else if (c.rng.nextFloat() < 0.04F) {
                    c.set(x, baseDy + 1, z, c.rubbleBlock());
                }
            }
        }

        ResourceLocation richLoot = RouteConstants.LOOT_KHRUSHCHYOVKA_RICH;
        ResourceLocation tierLoot = RouteConstants.lootForTier(tier);
        ItemStack[] cityBonus = buildBonusCacheForTier(tier, true);

        // Building 1: Front-North ruined 3-story panel Khrushchyovka (facing rails)
        buildKhrushchyovka3Story(c, baseX, sideSign, centerZ - 14, frontDepth, 15, baseDy, false,
                tierLoot, 5, 2, tier, coldRuins, null);

        // Building 2: Front-South ruined 3-story panel Khrushchyovka (facing rails)
        buildKhrushchyovka3Story(c, baseX, sideSign, centerZ + 14, frontDepth, 15, baseDy, false,
                richLoot, 5, 2, tier, coldRuins, null);

        if (count == 3) {
            // Building 3: Rear-Center larger ruined 3-story panel Khrushchyovka anchoring the courtyard
            buildKhrushchyovka3Story(c, baseX + sideSign * rearOffset, sideSign, centerZ, rearDepth, 19, baseDy, false,
                    richLoot, 6, 3, Math.min(4, tier + 1), coldRuins, cityBonus);
        } else {
            // Building 3 & 4: Twin Rear ruined 3-story panel Khrushchyovkas forming a 4-building city block!
            buildKhrushchyovka3Story(c, baseX + sideSign * rearOffset, sideSign, centerZ - 12, rearDepth, 15, baseDy, false,
                    richLoot, 5, 2, Math.min(4, tier + 1), coldRuins, cityBonus);
            buildKhrushchyovka3Story(c, baseX + sideSign * rearOffset, sideSign, centerZ + 12, rearDepth, 15, baseDy, false,
                    tierLoot, 5, 2, tier, coldRuins, null);
        }

        // Grim courtyard details: central extinguished 30s campfire, dead rusted streetlamp poles, benches & barrels
        int courtX = baseX + sideSign * (frontDepth + 4);
        c.clearAir(courtX - 2, baseDy + 1, centerZ - 2, courtX + 2, baseDy + 3, centerZ + 2);
        c.coldCampfire(courtX, baseDy + 1, centerZ, sideSign > 0 ? Direction.WEST : Direction.EAST);
        c.stair(courtX, baseDy + 1, centerZ - 2, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
        c.stair(courtX, baseDy + 1, centerZ + 2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
        c.barrel(courtX - sideSign, baseDy + 1, centerZ + 3, Direction.UP);
        c.barrel(courtX + sideSign, baseDy + 1, centerZ - 3, Direction.UP);

        // Dead unlit Soviet yard lamp poles (ZERO light!)
        for (int lz : new int[]{centerZ - 10, centerZ + 10}) {
            c.set(courtX, baseDy + 1, lz, Blocks.COBBLESTONE_WALL);
            for (int y = 2; y <= 6; y++) {
                c.setConn(courtX, baseDy + y, lz, Blocks.IRON_BARS);
            }
            c.set(courtX - sideSign, baseDy + 6, lz, Blocks.IRON_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.HALF, Half.TOP));
        }

        // Rusted dead Soviet courtyard iron climbing-bar frame (турник)
        int barZ = centerZ - 5;
        for (int y = 1; y <= 3; y++) {
            c.setConn(courtX + sideSign * 2, baseDy + y, barZ, Blocks.IRON_BARS);
            c.setConn(courtX + sideSign * 2, baseDy + y, barZ + 2, Blocks.IRON_BARS);
        }
        c.setConn(courtX + sideSign * 2, baseDy + 3, barZ + 1, Blocks.IRON_BARS);

        // One extra bandit patrolling the open snowy courtyard between blocks
        c.spawnBandit(courtX, baseDy + 1, centerZ + 5, courtX, baseDy + 1, centerZ, 18, tier);
    }

    static ItemStack[] buildBonusCacheForTier(int tier, boolean cityScale) {
        int mult = cityScale ? 2 : 1;
        return switch (tier) {
            case 2 -> new ItemStack[]{
                    new ItemStack(ModItems.THERMAL_LINING.get(), 3 * mult),
                    new ItemStack(ModItems.REINFORCED_CLOTH.get(), 3 * mult),
                    new ItemStack(ModItems.COPPER_WIRING.get(), 2 * mult),
                    new ItemStack(ModItems.TRAIN_COAL.get(), 4 * mult),
                    new ItemStack(ModItems.COAL_BRIQUETTE.get(), mult),
                    new ItemStack(ModItems.MEDKIT.get(), mult)
            };
            case 3, 4 -> new ItemStack[]{
                    new ItemStack(ModItems.POLAR_MEMBRANE.get(), 3 * mult),
                    new ItemStack(ModItems.HEATING_COIL.get(), 2 * mult),
                    new ItemStack(ModItems.CRYO_ALLOY.get(), 3 * mult),
                    new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1 + mult),
                    new ItemStack(ModItems.ARMY_MEDKIT.get(), mult),
                    new ItemStack(ModItems.AMMO_BULLET.get(), 16 * mult)
            };
            default -> new ItemStack[]{
                    new ItemStack(ModItems.WOLF_PELT.get(), 3 * mult),
                    new ItemStack(ModItems.THICK_FABRIC.get(), 3 * mult),
                    new ItemStack(ModItems.SCRAP_METAL.get(), 3 * mult),
                    new ItemStack(ModItems.TRAIN_COAL.get(), 5 * mult),
                    new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                    new ItemStack(ModItems.MEDKIT.get(), 1)
            };
        };
    }

    // ==================== AUXILIARY GRIM STATION STRUCTURES ====================

    private static void buildRuinedPlatformShelter(Canvas c, int baseX, int sideSign, int centerZ, int halfZ) {
        int x0 = Math.min(baseX, baseX + sideSign * 4);
        int x1 = Math.max(baseX, baseX + sideSign * 4);
        int xBack = baseX + sideSign * 4;
        for (int z = centerZ - halfZ; z <= centerZ + halfZ; z++) {
            for (int y = 3; y <= 6; y++) {
                if (c.rng.nextFloat() < 0.14F) continue; // crumbled concrete gaps
                c.set(xBack, y, z, c.panelBlock());
            }
            for (int x = x0; x <= x1; x++) {
                if (c.rng.nextFloat() < 0.08F) continue;
                c.slab(x, 7, z, Blocks.DEEPSLATE_BRICK_SLAB, true);
                if (c.rng.nextFloat() < 0.72F) c.snow(x, 8, z, 1 + c.rng.nextInt(2));
            }
            if (Math.abs(z - centerZ) == halfZ) {
                for (int y = 3; y <= 6; y++) c.setConn(baseX, y, z, Blocks.IRON_BARS);
            }
        }
        c.coldCampfire(baseX + sideSign * 2, 3, centerZ, sideSign > 0 ? Direction.WEST : Direction.EAST);
        c.stair(baseX + sideSign * 3, 3, centerZ - 2, Blocks.SPRUCE_STAIRS, sideSign > 0 ? Direction.WEST : Direction.EAST, false);
        c.stair(baseX + sideSign * 3, 3, centerZ + 2, Blocks.SPRUCE_STAIRS, sideSign > 0 ? Direction.WEST : Direction.EAST, false);
        c.set(baseX + sideSign * 3, 3, centerZ + 3, Blocks.GRAVEL);
        c.barrel(baseX + sideSign * 3, 3, centerZ - 3, Direction.UP);
    }

    private static void buildDerelictWaterTower(Canvas c, int cx, int cz) {
        c.supportDown(cx - 3, cz - 3, cx + 3, cz + 3, 1, 16, Blocks.COBBLESTONE.defaultBlockState());
        for (int y = 2; y <= 14; y++) {
            int rad = y >= 10 ? 3 : 2;
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad) continue;
                    boolean wall = Math.abs(dx) == rad || Math.abs(dz) == rad;
                    if (wall) {
                        if (y == 6 && dz == 0 && dx == -rad) {
                            c.set(cx + dx, y, cz + dz, Blocks.AIR); // broken slit window
                        } else {
                            c.set(cx + dx, y, cz + dz, y >= 10
                                    ? (c.rng.nextFloat() < 0.4F ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState())
                                    : c.panelBlock());
                        }
                    } else if (y == 2 || y == 10 || y == 14) {
                        c.set(cx + dx, y, cz + dz, Blocks.ANDESITE);
                    }
                }
            }
        }
        // Conical snowy roof cap (no light!)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 4) {
                    c.slab(cx + dx, 15, cz + dz, Blocks.DEEPSLATE_TILE_SLAB, true);
                    c.snow(cx + dx, 16, cz + dz, 1 + c.rng.nextInt(2));
                }
            }
        }
        c.set(cx, 16, cz, Blocks.LIGHTNING_ROD);
        c.set(cx, 17, cz, Blocks.LIGHTNING_ROD);
    }

    private static void buildAbandonedBoxcar(Canvas c, int cx, int cz, @Nullable ResourceLocation lootTable) {
        // Siding rails under rusted dark boxcar
        c.supportDown(cx - 2, cz - 8, cx + 2, cz + 8, 0, 14, Blocks.GRAVEL.defaultBlockState());
        for (int z = cz - 8; z <= cz + 8; z++) {
            c.set(cx - 1, 1, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
            c.set(cx + 1, 1, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
        }
        for (int z = cz - 6; z <= cz + 6; z++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                c.set(x, 2, z, Blocks.DEEPSLATE_BRICKS);
                boolean rim = (x == cx - 2 || x == cx + 2 || z == cz - 6 || z == cz + 6);
                if (rim) {
                    for (int y = 3; y <= 5; y++) {
                        // Open sliding cargo door gap on track-facing side
                        if (x == cx + 2 && Math.abs(z - cz) <= 1 && y <= 4) continue;
                        c.set(x, y, z, c.rng.nextFloat() < 0.28F ? Blocks.GRAY_CONCRETE : Blocks.DEEPSLATE_TILES);
                    }
                } else {
                    c.clearAir(x, 3, z, x, 5, z);
                    if (c.rng.nextFloat() < 0.35F) c.snow(x, 3, z, 1 + c.rng.nextInt(3));
                }
                c.slab(x, 6, z, Blocks.DEEPSLATE_BRICK_SLAB, true);
                c.snow(x, 7, z, 1 + c.rng.nextInt(3));
            }
        }
        for (int wz : new int[]{cz - 4, cz + 4}) {
            c.deco(cx - 2, 1, wz, ModBlocks.TRAIN_WHEEL.get(), Direction.WEST);
            c.deco(cx + 2, 1, wz, ModBlocks.TRAIN_WHEEL.get(), Direction.EAST);
        }
        if (lootTable != null) {
            c.lootBox(cx - 1, 3, cz - 4, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, lootTable);
            c.lootBox(cx - 1, 3, cz + 4, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, lootTable);
        }
        c.barrel(cx - 1, 3, cz, Direction.UP);
        c.set(cx + 1, 5, cz - 5, Blocks.COBWEB);
    }

    static void buildBufferStop(Canvas c, int dz) {
        for (int x = -3; x <= 3; x++) {
            c.set(x, 1, dz, Blocks.DEEPSLATE_BRICKS);
            c.set(x, 2, dz, Math.abs(x) % 2 == 0 ? Blocks.GRAY_CONCRETE : Blocks.RED_CONCRETE);
            c.set(x, 3, dz, Math.abs(x) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
            c.snow(x, 4, dz, 2);
        }
        c.fill(-3, 1, dz + 1, 3, 2, dz + 2, Blocks.GRAVEL);
        c.snow(-2, 3, dz + 1, 3);
        c.snow(0, 3, dz + 1, 4);
        c.snow(2, 3, dz + 1, 2);
    }

    // ==================== 4 MAJOR POST-SOVIET KHRUSHCHYOVKA STATIONS (EVERY 5,000m) ====================

    /** Station 1 (+5000): "Квартал Берёзовый" — 3-story panel Khrushchyovka + ruined west shelter & coal yard. */
    public static void buildStation1Khrushchyovka(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x5101L);
        buildGrimPlatform(c, 1, 7, 30);
        buildGrimPlatform(c, -1, 6, 24);

        ItemStack[] bonus1 = {
                new ItemStack(ModItems.WOLF_PELT.get(), 6),
                new ItemStack(ModItems.THICK_FABRIC.get(), 6),
                new ItemStack(ModItems.SCRAP_METAL.get(), 4),
                new ItemStack(ModItems.TRAIN_COAL.get(), 6),
                new ItemStack(ModItems.BANDAGE.get(), 3)
        };
        // Main east 3-story Khrushchyovka (9 loot containers inside + bonus cache + 3 bandits)
        buildKhrushchyovka3Story(c, 12, 1, 0, 12, 27, 2, false,
                RouteConstants.LOOT_STATION_1, 9, 3, 1, coldRuins, bonus1);

        // West ruined concrete waiting shelter + cold coal bunker + 2 extra loot crates + 1 bandit
        buildRuinedPlatformShelter(c, -9, -1, 0, 6);
        c.lootBox(-10, 3, -10, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_1);
        c.lootBox(-10, 3, 10, ModBlocks.TRAIN_LOCKER.get(), Direction.EAST, RouteConstants.LOOT_STATION_1);
        c.bonusCrate(-9, 3, 14, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST,
                new ItemStack(ModItems.TRAIN_COAL.get(), 5), new ItemStack(Items.COAL, 18));
        c.deco(-10, 3, 15, ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST);
        c.spawnBandit(-7, 3, 4, -7, 3, 0, 14, 1);

        // Additional bleak outdoor rubble & cold campfire on east platform
        c.coldCampfire(8, 3, -15, Direction.WEST);
        c.barrel(10, 3, -16, Direction.UP);
        c.set(10, 3, 16, Blocks.GRAVEL);
        c.set(9, 3, 16, Blocks.COBBLESTONE_SLAB);

        c.ensureTrackCorridorClear(-34, 34);
    }

    /** Station 2 (+10000): "Сосновый Массив" — big 3-story Khrushchyovka + derelict water tower + rusted boxcar. */
    public static void buildStation2PineBlock(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x5202L);
        buildGrimPlatform(c, 1, 7, 34);
        buildGrimPlatform(c, -1, 6, 30);

        ItemStack[] bonus2 = {
                new ItemStack(ModItems.THERMAL_LINING.get(), 6),
                new ItemStack(ModItems.REINFORCED_CLOTH.get(), 6),
                new ItemStack(ModItems.COPPER_WIRING.get(), 5),
                new ItemStack(ModItems.TRAIN_COAL.get(), 6),
                new ItemStack(ModItems.MEDKIT.get(), 2)
        };
        buildKhrushchyovka3Story(c, 12, 1, 0, 13, 31, 2, false,
                RouteConstants.LOOT_STATION_2, 10, 4, 2, coldRuins, bonus2);

        // Secondary grey village caretaker hut beside east block
        buildVillageHut(c, 12, 1, -24, 2, false, 2, coldRuins);

        // West side: derelict grey concrete water tower + rusted abandoned boxcar (2 loot crates!) + shelter
        buildDerelictWaterTower(c, -15, -18);
        buildAbandonedBoxcar(c, -14, 8, RouteConstants.LOOT_STATION_2);
        buildRuinedPlatformShelter(c, -8, -1, -4, 5);
        c.lootBox(-9, 3, 21, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        c.bonusCrate(-9, 3, 23, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST,
                new ItemStack(ModItems.TRAIN_COAL.get(), 6), new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1));
        c.spawnBandit(-7, 3, 10, -8, 3, 8, 16, 2);

        c.coldCampfire(8, 3, 19, Direction.WEST);
        c.ensureTrackCorridorClear(-38, 38);
    }

    /** Station 3 (+15000): "Промзона Север-7" — twin facing 3-story panel blocks + dead radar mast! */
    public static void buildStation3North7Complex(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x5303L);
        buildGrimPlatform(c, 1, 7, 36);
        buildGrimPlatform(c, -1, 7, 36);

        ItemStack[] bonus3 = {
                new ItemStack(ModItems.POLAR_MEMBRANE.get(), 6),
                new ItemStack(ModItems.HEATING_COIL.get(), 5),
                new ItemStack(ModItems.CRYO_ALLOY.get(), 6),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2),
                new ItemStack(ModItems.ARMY_MEDKIT.get(), 2)
        };
        // East primary 3-story panel complex
        buildKhrushchyovka3Story(c, 12, 1, 0, 13, 31, 2, false,
                RouteConstants.LOOT_STATION_3, 9, 3, 3, coldRuins, bonus3);

        // Tall rusted rooftop radio/radar mast on east block (no lights!)
        int mastX = 18, mastY = 18;
        for (int dy = 0; dy <= 10; dy++) {
            c.setConn(mastX, mastY + dy, 0, dy % 3 == 0 ? Blocks.DEEPSLATE_BRICKS : Blocks.IRON_BARS);
            if (dy == 5 || dy == 8) {
                for (int r = -2; r <= 2; r++) {
                    c.setConn(mastX + r, mastY + dy, 0, Blocks.IRON_BARS);
                    c.setConn(mastX, mastY + dy, r, Blocks.IRON_BARS);
                }
            }
        }
        c.set(mastX, mastY + 11, 0, Blocks.LIGHTNING_ROD);

        // West facing 3-story panel dormitory block (creates an imposing grim Soviet canyon right around the rails!)
        buildKhrushchyovka3Story(c, -12, -1, -2, 11, 23, 2, false,
                RouteConstants.LOOT_STATION_3, 6, 3, 3, coldRuins, null);

        c.bonusCrate(-10, 3, 18, ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST,
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2), new ItemStack(ModItems.TRAIN_COAL.get(), 6));
        c.coldCampfire(8, 3, -20, Direction.WEST);
        c.coldCampfire(-8, 3, 15, Direction.EAST);

        c.ensureTrackCorridorClear(-40, 40);
    }

    /** Station 4 (+20000): "Микрорайон Надежда" — end-of-line 3-story panel fortress + buffer-stop (Stage 7 teaser). */
    public static void buildStation4HopeDistrict(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x5404L);
        buildGrimPlatform(c, 1, 7, 34);
        buildGrimPlatform(c, -1, 7, 30);

        ItemStack[] bonus4 = {
                new ItemStack(ModItems.ARMY_MEDKIT.get(), 4),
                new ItemStack(ModItems.AMMO_BULLET.get(), 48),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 3),
                new ItemStack(ModItems.CRYO_ALLOY.get(), 4),
                new ItemStack(ModItems.POLAR_MEMBRANE.get(), 4)
        };
        buildKhrushchyovka3Story(c, 12, 1, -2, 13, 29, 2, false,
                RouteConstants.LOOT_STATION_3, 8, 4, 4, coldRuins, bonus4);

        // West frozen concrete courtyard ringed by extinguished signal campfires & rusted barricades
        buildRuinedPlatformShelter(c, -10, -1, 0, 7);
        c.coldCampfire(-14, 3, -12, Direction.EAST);
        c.coldCampfire(-14, 3, 12, Direction.EAST);
        c.coldCampfire(8, 3, 18, Direction.WEST);
        buildDerelictWaterTower(c, -19, -18);
        c.spawnBandit(-8, 3, -8, -10, 3, 0, 16, 4);
        c.spawnBandit(-8, 3, 9, -10, 3, 0, 16, 4);

        // End-of-line concrete & red-striped buffer-stop
        buildBufferStop(c, RouteConstants.BUFFER_STOP_OFFSET - 20000);

        c.ensureTrackCorridorClear(-38, 42);
    }

    // ==================== 0.9.0 CAMPAIGN STATIONS DISPATCHER ====================

    /**
     * Builds one of the 4 signature 0.9.0 campaign stations strictly aligned with the track bed ({@code Y = by}):
     * <ol>
     *   <li>Station 1 residential district (Z=5000) — platform, parking and a fourteen-storey apartment block.</li>
     *   <li>Abandoned Village («Заброшенная деревня», Z=10000) — 10 ruined houses (5 left, 5 right, chaotic &amp; 45° angled).</li>
     *   <li>Dead City («Мёртвый город», Z=15000) — railway slicing through avenues, crossings, traffic lights, cars, garages &amp; Khrushchyovkas.</li>
     *   <li>Covered Safe Depot («Депо», Z=20000) — warm safe hub with campfires, barricades, generators, tents, survivors &amp; traders.</li>
     * </ol>
     */
    public static void buildCampaignStation(ServerLevel level, int ox, int by, int sz, int stationNum,
                                            List<ShelterBox> coldRuins, List<ShelterBox> warmShelters) {
        switch (stationNum) {
            case 1 -> StationOneDistrict.build(level, ox, by, sz, coldRuins);
            case 2 -> StationSetpieces.buildStation2AbandonedVillage(level, ox, by, sz, coldRuins);
            case 3 -> StationSetpieces.buildStation3DeadCity(level, ox, by, sz, coldRuins);
            default -> NorthernDepot.build(level, ox, by, sz, warmShelters);
        }
    }

    /** Retrofit just the terminal hardware in a depot that was already built before 0.10.0. */
    public static void restoreDepotPowerIntake(ServerLevel level, int ox, int by, int sz) {
        StationSetpieces.restoreDepotIntake(level, ox, by, sz);
    }

    // ==================== FLAT-WORLD DISTANT CAMPAIGN STATIONS (LEGACY DELEGATE) ====================

    public static void buildFlatDistantStation(ServerLevel level, int ox, int by, int sz,
                                               int stationNum, List<ShelterBox> coldRuins) {
        buildCampaignStation(level, ox, by, sz, stationNum, coldRuins, new java.util.ArrayList<>());
    }

    // ==================== RANDOM POIs (5 DISTINCT STRUCTURE TYPES) ====================

    public static void buildRandomPoi(ServerLevel level, int ox, int by, int pz, PoiSpec poi,
                                      boolean flatWorld, List<ShelterBox> coldRuins,
                                      List<ShelterBox> warmShelters) {
        if (DepotApproachLayout.ruinOverlaps(poi.sideX()-poi.depthOutwardX()-8,
                poi.sideX()+poi.depthOutwardX()+8,poi.zOffset()-poi.clearHalfZ()-8,
                poi.zOffset()+poi.clearHalfZ()+8)) return;
        Canvas c = new Canvas(level, ox, by, pz, 0x90000L + poi.id() * 7919L);
        int sideSign = poi.sideX() >= 0 ? 1 : -1;
        int baseX = poi.sideX();

        // In the independent "Snowy Rails" flat world, EVERY structure spawns strictly at baseDy = 0 (same Y as train!)
        int baseDy = 0;
        if (!flatWorld) {
            if (poi.distant()) {
                int surfY = sampleSolidGroundY(level, ox + baseX + sideSign * 4, pz, by);
                baseDy = Math.max(-18, Math.min(26, surfY - by));
            } else {
                int surfY = sampleSolidGroundY(level, ox + baseX + sideSign * 3, pz, by);
                baseDy = Math.max(-3, Math.min(4, surfY - by));
            }
        }

        // Prepare the actual building/door footprint, not the surrounding snowfield.
        // This also protects 0.9.0 saved POIs in newly generated terrain.
        preparePoiGround(c, poi, baseDy);

        switch (poi.kind()) {
            case RouteConstants.POI_KIND_MICRO_RUIN -> {
                StationSetpieces.buildMicroRuinPoi(c, baseX, sideSign, baseDy, poi.variant(), poi.tier(),
                        poi.distant() ? null : coldRuins);
            }
            case RouteConstants.POI_KIND_SURVIVOR_HOUSE -> {
                buildSurvivorHouse(c, baseX, sideSign, 0, baseDy, Math.max(2, poi.variant()), warmShelters);
            }
            case RouteConstants.POI_KIND_PANEL_BLOCK -> {
                if (poi.distant()) {
                    buildKhrushchyovka3Story(c, baseX, sideSign, 0, 11, 15, baseDy, true,
                            null, 0, 0, poi.tier(), null, null);
                } else {
                    // Very useful high-value loot + HIGH chance (85%) of dangerous masked bandits!
                    boolean hasBandits = poi.variant() < 85;
                    int banditCnt = hasBandits ? (3 + c.rng.nextInt(3)) : 0; // 3..5 dangerous raiders!
                    int banditTier = Math.min(4, poi.tier() + (c.rng.nextFloat() < 0.35F ? 1 : 0));
                    ItemStack[] richBonus = buildBonusCacheForTier(poi.tier(), false);
                    buildKhrushchyovka3Story(
                            c,
                            baseX,
                            sideSign,
                            0,
                            12,
                            17,
                            baseDy,
                            false,
                            RouteConstants.LOOT_KHRUSHCHYOVKA_RICH,
                            8,
                            banditCnt,
                            banditTier,
                            coldRuins,
                            richBonus
                    );
                }
            }
            case RouteConstants.POI_KIND_RUINED_CITY -> {
                int buildings = (poi.variant() >= 4) ? 4 : 3;
                buildRuinedCity(c, baseX, sideSign, 0, baseDy, buildings, poi.tier(), coldRuins);
            }
            default -> {
                // POI_KIND_RUINED_HOUSE: single abandoned house with basic survival/fuel loot (0 bandits)
                buildVillageHut(
                        c,
                        baseX,
                        sideSign,
                        0,
                        baseDy,
                        poi.distant(),
                        poi.tier(),
                        poi.distant() ? null : RouteConstants.LOOT_RUINED_HOUSE,
                        0,
                        poi.distant() ? null : coldRuins
                );
            }
        }

        if (!poi.distant() && Math.abs(baseX) <= 28) {
            c.ensureTrackCorridorClear(-14, 14);
        }
    }

    private static void preparePoiGround(Canvas c, PoiSpec poi, int baseDy) {
        int sign = poi.sideX() >= 0 ? 1 : -1;
        int x0 = poi.groundMinX();
        int x1 = poi.groundMaxX();
        int halfZ = poi.groundHalfZ();
        // Never cut the railway or the west-side power-line corridor.
        if (sign < 0) x1 = Math.min(x1, RouteConstants.POWER_LINE_X - 3);
        else x0 = Math.max(x0, 9);
        if (x0 > x1) return;

        BlockState air = Blocks.AIR.defaultBlockState();
        int routeZ = c.oz - poi.zOffset();
        for (int z = -halfZ; z <= halfZ; z++) {
            for (int x = x0; x <= x1; x++) {
                int wx = c.ox + x;
                int wz = c.oz + z;
                int top = c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                for (int y = c.by + baseDy + 1; y < top && y < c.level.getMaxBuildHeight(); y++) {
                    c.cursor.set(wx, y, wz);
                    BlockState existing = c.level.getBlockState(c.cursor);
                    boolean powerConductor = sign < 0 && x == RouteConstants.POWER_LINE_X - 3
                            && y == c.by + RouteConstants.powerLinePhaseOffsetY(wz - routeZ)
                            && (existing.is(Blocks.CHAIN) || existing.is(Blocks.COBBLESTONE_WALL));
                    if (!powerConductor && !existing.isAir()) c.level.setBlock(c.cursor, air, FLAGS_FAST);
                }
            }
        }
        int foundationDepth = Math.min(128, c.by + baseDy - c.level.getMinBuildHeight() - 2);
        c.supportDown(x0, -halfZ, x1, halfZ, baseDy - 1, foundationDepth, Blocks.STONE.defaultBlockState());
        for (int z = -halfZ; z <= halfZ; z++) {
            for (int x = x0; x <= x1; x++) {
                c.cursor.set(c.ox + x, c.by + baseDy, c.oz + z);
                BlockState ground = c.level.getBlockState(c.cursor);
                if (!ground.isSolidRender(c.level, c.cursor) || !ground.getFluidState().isEmpty()
                        || ground.is(Blocks.ICE) || ground.is(Blocks.PACKED_ICE) || ground.is(Blocks.BLUE_ICE)) {
                    c.level.setBlock(c.cursor, Blocks.SNOW_BLOCK.defaultBlockState(), FLAGS_FAST);
                }
            }
        }
    }

    private static int sampleSolidGroundY(ServerLevel level, int wx, int wz, int fallbackY) {
        int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
        if (h <= level.getMinBuildHeight() + 4) return fallbackY;
        return h;
    }

    // ==================== PROGRESSION SEMAPHORE BARRIER GATE ====================

    public static void buildSemaphoreGate(ServerLevel level, int ox, int by, int gz, boolean open) {
        Canvas c = new Canvas(level, ox, by, gz, 0x6A7E00L + gz);
        c.supportDown(-6, -2, -5, 2, 0, 14, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        c.supportDown(5, -2, 6, 2, 0, 14, Blocks.DEEPSLATE_BRICKS.defaultBlockState());

        // Heavy riveted grey steel gantry towers at dx = +-5, overhead truss at dy = 10
        for (int side : new int[]{-5, 5}) {
            for (int y = 0; y <= 10; y++) {
                c.set(side, y, 0, y % 3 == 0 ? Blocks.GRAY_CONCRETE : Blocks.DEEPSLATE_BRICKS);
                if (y <= 3) {
                    c.set(side + (side < 0 ? -1 : 1), y, 0, Blocks.STONE_BRICKS);
                }
            }
        }
        for (int x = -5; x <= 5; x++) {
            c.set(x, 10, 0, x % 2 == 0 ? Blocks.GRAY_CONCRETE : Blocks.DEEPSLATE_BRICKS);
            c.snow(x, 11, 0, 1 + (Math.abs(x) % 2));
        }

        // Keep center corridor clean, or drop red/white striped barrier beam when locked
        c.clearAir(-4, 1, -1, 4, 9, 1);
        Block signalBlock = open ? Blocks.EMERALD_BLOCK : Blocks.REDSTONE_BLOCK;
        Block glassBlock = open ? Blocks.LIME_STAINED_GLASS : Blocks.RED_STAINED_GLASS;
        c.set(-5, 9, -1, signalBlock);
        c.set(5, 9, -1, signalBlock);
        c.set(0, 10, -1, glassBlock);

        if (!open) {
            for (int x = -4; x <= 4; x++) {
                c.set(x, 3, 0, Math.floorMod(x, 2) == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                c.set(x, 6, 0, Math.floorMod(x, 2) == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
                if (Math.floorMod(x, 2) == 0) {
                    c.setConn(x, 4, 0, Blocks.IRON_BARS);
                    c.setConn(x, 5, 0, Blocks.IRON_BARS);
                }
            }
        } else {
            // Raised barrier arms flanking outside the track clearance (dx = +-6)
            for (int y = 4; y <= 9; y++) {
                c.set(-6, y, 0, y % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                c.set(6, y, 0, y % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
            }
        }
    }

    // ==================== DYNAMIC WINTER CORRIDOR (SNOW WASTE <-> DARK FOREST) ====================

    /**
     * Blankets the terrain along {@code [zStart..zEnd]} in snow and dynamically alternates between:
     * 1. Flat snowy wasteland with rare lonely spruces
     * 2. Dense dark towering spruce forest on both sides
     * 3. Distant dark forest wall far in the background (open snowy plain beside rails)
     * 4. Split corridor (dense forest on one side, flat snowy wasteland on the other)
     * Tuned for smooth chunk-friendly performance on modest CPUs.
     */
    public static void decorateTrackCorridorWinter(ServerLevel level, int ox, int bedY, int zStart, int zEnd) {
        // Independent "Snowy Rails" flat world already builds endless flat snow & full-horizon forests during chunk gen!
        if (SnowyPlainsChunkGenerator.isSnowyRailsWorld(level)) {
            return;
        }
        long seed = level.getSeed();
        Random rng = new Random(seed ^ ((long) zStart * 6364136223846793005L) ^ 0xF02E57L);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int z = zStart; z <= zEnd; z++) {
            boolean special = RouteManager.isZInSpecialZone(level, z);
            CorridorDensity dens = RouteConstants.sampleCorridorDensity(seed, z);

            // Soft snow blanket across near embankments (|dx| = 6..22; every 2nd Z beyond 22 for fast speed)
            int maxSnowX = (z & 1) == 0 ? 36 : 16;
            for (int side : new int[]{-1, 1}) {
                for (int dist = 6; dist <= maxSnowX; dist += (dist > 18 ? 2 : 1)) {
                    if (special && dist <= 22) continue;
                    int wx = ox + side * dist;
                    int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                    if (topY <= level.getMinBuildHeight() + 4 || topY >= level.getMaxBuildHeight() - 4) continue;
                    cursor.set(wx, topY - 1, z);
                    BlockState ground = level.getBlockState(cursor);

                    if (ground.getFluidState().is(FluidTags.WATER)) {
                        level.setBlock(cursor, Blocks.ICE.defaultBlockState(), FLAGS_FAST);
                        continue;
                    }
                    if (!ground.isSolidRender(level, cursor)) continue;
                    if (ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.ICE) || ground.is(Blocks.PACKED_ICE)) continue;

                    cursor.set(wx, topY, z);
                    BlockState above = level.getBlockState(cursor);
                    if (above.isAir()) {
                        int layers = (dist > 14 && rng.nextFloat() < 0.25F) ? 2 : 1;
                        level.setBlock(cursor, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers), FLAGS_FAST);
                    }
                }
            }

            // Plant dynamic Siberian spruce trees every 3rd row for crisp visuals + fast frame times
            if (Math.floorMod(z, 3) != 0) continue;

            for (int side : new int[]{-1, 1}) {
                float nearD = side < 0 ? dens.leftNear() : dens.rightNear();
                float farD = side < 0 ? dens.leftFar() : dens.rightFar();

                // Near zone (dx = 9..26): skip in special station/POI zones
                if (!special) {
                    int nearAttempts = nearD > 0.45F ? 3 : 1;
                    for (int a = 0; a < nearAttempts; a++) {
                        if (rng.nextFloat() < nearD * 0.62F) {
                            int dx = side * ((side < 0 ? 16 : 10) + rng.nextInt(side < 0 ? 11 : 16));
                            int wx = ox + dx;
                            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                            boolean tall = nearD > 0.5F;
                            plantDarkSpruce(level, ox, wx, ty, z, rng, tall ? (9 + rng.nextInt(8)) : (6 + rng.nextInt(4)));
                        }
                    }
                    // Fallen snowy dark log on dense forest floor
                    if (nearD > 0.60F && rng.nextFloat() < 0.14F) {
                        int wx = ox + side * ((side < 0 ? 18 : 11) + rng.nextInt(13));
                        int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                        placeFallenLog(level, ox, wx, ty, z, rng.nextBoolean());
                    }
                    // Plains corridor detailing in classic worlds (boulders, dead trees, broken fences — strictly |dx| >= 10!)
                    if (nearD <= 0.10F) {
                        if (rng.nextFloat() < 0.055F) {
                            int wx = ox + side * ((side < 0 ? 16 : 11) + rng.nextInt(14));
                            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                            placeClassicBoulder(level, wx, ty, z, rng);
                        } else if (rng.nextFloat() < 0.022F) {
                            int wx = ox + side * (16 + rng.nextInt(16));
                            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                            placeClassicDeadTree(level, wx, ty, z, rng);
                        } else if (rng.nextFloat() < 0.06F) {
                            int wx = ox + side * ((side < 0 ? 15 : 11) + rng.nextInt(10));
                            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                            for (int f = 0; f < 3; f++) {
                                if (rng.nextFloat() < 0.75F) {
                                    BlockPos fp = new BlockPos(wx, ty, z + f);
                                    if (level.getBlockState(fp.below()).isSolidRender(level, fp.below())
                                            && level.getBlockState(fp).isAir()) {
                                        level.setBlock(fp, Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS_FAST);
                                    }
                                }
                            }
                        }
                    }
                }

                // Far background horizon zone (dx = 28..52): visible dark forest wall in DISTANT_FOREST & split moods!
                int farAttempts = farD > 0.45F ? 3 : 1;
                for (int a = 0; a < farAttempts; a++) {
                    if (rng.nextFloat() < farD * 0.58F) {
                        int dx = side * (28 + rng.nextInt(25));
                        int wx = ox + dx;
                        int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, z);
                        plantDarkSpruce(level, ox, wx, ty, z, rng, farD > 0.5F ? (11 + rng.nextInt(8)) : (6 + rng.nextInt(4)));
                    }
                }
            }
        }
    }

    private static void plantDarkSpruce(ServerLevel level, int ox, int wx, int wy, int wz, Random rng, int height) {
        if (wx - ox >= -15 && wx - ox <= 9) return;
        if (wy <= level.getMinBuildHeight() + 5 || wy + height + 3 >= level.getMaxBuildHeight()) return;
        BlockPos base = new BlockPos(wx, wy - 1, wz);
        BlockState under = level.getBlockState(base);
        if (!under.isSolidRender(level, base) || under.is(Blocks.GRAY_CONCRETE) || under.is(Blocks.LIGHT_GRAY_CONCRETE)
                || under.is(Blocks.DEEPSLATE_BRICKS) || under.is(Blocks.STONE_BRICKS) || under.is(Blocks.POLISHED_ANDESITE)
                || under.is(Blocks.ICE) || under.is(Blocks.SPRUCE_LOG) || under.is(Blocks.ACACIA_LOG)) {
            return;
        }
        // Dark imposing boreal spruce trunk + layered frosty needles
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int y = 0; y < height; y++) {
            p.set(wx, wy + y, wz);
            level.setBlock(p, log, FLAGS_FAST);
        }

        int crownStart = Math.max(2, height / 4);
        for (int y = crownStart; y <= height + 1; y++) {
            int fromTop = (height + 1) - y;
            int rad;
            if (fromTop == 0) rad = 0;
            else if (fromTop == 1) rad = 1;
            else rad = Math.min(3, 1 + ((fromTop + ((y & 1) == 0 ? 1 : 0)) / 3));

            for (int dx = -rad; dx <= rad; dx++) {
                int relX = wx + dx - ox;
                if (relX >= -12 && relX <= 8) continue;
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && y < height) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rad >= 2) continue;
                    p.set(wx + dx, wy + y, wz + dz);
                    if (level.getBlockState(p).isAir()) {
                        level.setBlock(p, leaves, FLAGS_FAST);
                        if (fromTop <= 1 || ((y & 1) == 0 && rng.nextFloat() < 0.55F)) {
                            p.set(wx + dx, wy + y + 1, wz + dz);
                            if (level.getBlockState(p).isAir()) {
                                level.setBlock(p, snow, FLAGS_FAST);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void placeFallenLog(ServerLevel level, int ox, int wx, int wy, int wz, boolean alongX) {
        if (wy <= level.getMinBuildHeight() + 5 || wy >= level.getMaxBuildHeight() - 4) return;
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        for (int i = 0; i < 4; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (x - ox >= -13 && x - ox <= 9) return;
            BlockPos ground = new BlockPos(x, wy - 1, z);
            if (!level.getBlockState(ground).isSolidRender(level, ground)) return;
            BlockPos lp = new BlockPos(x, wy, z);
            if (level.getBlockState(lp).isAir() || level.getBlockState(lp).is(Blocks.SNOW)) {
                level.setBlock(lp, log, FLAGS_FAST);
                if (level.getBlockState(lp.above()).isAir()) {
                    level.setBlock(lp.above(), snow, FLAGS_FAST);
                }
            }
        }
    }

    private static void placeClassicBoulder(ServerLevel level, int wx, int wy, int wz, Random rng) {
        if (wy <= level.getMinBuildHeight() + 5 || wy >= level.getMaxBuildHeight() - 5) return;
        BlockPos base = new BlockPos(wx, wy - 1, wz);
        if (!level.getBlockState(base).isSolidRender(level, base)) return;
        BlockState stone = rng.nextBoolean() ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                if (dx == 1 && dz == 1 && rng.nextBoolean()) continue;
                BlockPos p = new BlockPos(wx + dx, wy, wz + dz);
                if (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.SNOW)) {
                    level.setBlock(p, stone, FLAGS_FAST);
                    if (level.getBlockState(p.above()).isAir()) {
                        level.setBlock(p.above(), snow, FLAGS_FAST);
                    }
                }
            }
        }
        if (rng.nextFloat() < 0.45F) {
            BlockPos top = new BlockPos(wx, wy + 1, wz);
            level.setBlock(top, Blocks.COBBLESTONE_SLAB.defaultBlockState(), FLAGS_FAST);
        }
    }

    private static void placeClassicDeadTree(ServerLevel level, int wx, int wy, int wz, Random rng) {
        if (wy <= level.getMinBuildHeight() + 5 || wy >= level.getMaxBuildHeight() - 10) return;
        BlockPos base = new BlockPos(wx, wy - 1, wz);
        BlockState under = level.getBlockState(base);
        if (!under.isSolidRender(level, base) || under.is(Blocks.ICE)) return;
        int h = 4 + rng.nextInt(4);
        BlockState log = Blocks.ACACIA_LOG.defaultBlockState();
        for (int y = 0; y < h; y++) {
            level.setBlock(new BlockPos(wx, wy + y, wz), log, FLAGS_FAST);
        }
        level.setBlock(new BlockPos(wx + 1, wy + h - 2, wz), Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS_FAST);
        level.setBlock(new BlockPos(wx, wy + h - 1, wz - 1), Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS_FAST);
    }
}
