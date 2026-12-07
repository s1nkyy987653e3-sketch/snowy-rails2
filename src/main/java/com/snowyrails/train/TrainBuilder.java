package com.snowyrails.train;

import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.TailorStationBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainWorkbenchBlock;
import com.snowyrails.entity.TrainCatEntity;
import com.snowyrails.entity.TrainSeatEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.joml.Vector3d;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Constructs the straight snowy railway test track and the handcrafted 4-wagon Snowy Rails train:
 * - Wagon 1 (Cab / Locomotive): throttle & brake levers, coffee table + mug, speed & coal gauges, firebox, snowplow.
 * - Wagon 2 (Kitchen): full kitchen interior, dining nook, crimson sofa + custom sleeping black cat entity.
 * - Wagon 3 (Bedroom): two player beds, nightstands, bookshelves, storage chests, cozy carpet.
 * - Wagon 4 (Workshop): custom Train Workbench, Tailor Station, chests, barrels, anvil, grindstone, blast furnace, rear balcony.
 */
public final class TrainBuilder {
    // Skip neighbor break callbacks while placing multi-part doors/beds cleanly
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private TrainBuilder() {
    }

    public record SpawnResult(boolean assembledWithVS, long shipId, BlockPos cabWorldPos) {
    }

    public static void removeExistingTrain(ServerLevel level) {
        TrainSavedData data = TrainSavedData.get(level);
        if (!data.hasTrain()) {
            return;
        }

        // Cleanly dismount any players seated on this train and clear VS2 drag info BEFORE deleting the ship
        for (net.minecraft.server.level.ServerPlayer sp : level.players()) {
            if (sp.getVehicle() instanceof TrainSeatEntity seat) {
                if (seat.getBoundShipId() == data.getShipId() || !data.isVsAssembled()) {
                    double wx = sp.getX();
                    double wy = sp.getY() + 0.2;
                    double wz = sp.getZ();
                    sp.stopRiding();
                    seat.discard();
                    ValkyrienSkiesBridge.clearEntityDragState(sp);
                    if (!ValkyrienSkiesBridge.isPosInShipyard(level, wx, wy, wz)) {
                        sp.teleportTo(level, wx, wy, wz, sp.getYRot(), sp.getXRot());
                    }
                    level.getChunkSource().move(sp);
                }
            } else if (data.isVsAssembled() && ValkyrienSkiesBridge.getDraggedShipId(sp) == data.getShipId()) {
                ValkyrienSkiesBridge.clearEntityDragState(sp);
                level.getChunkSource().move(sp);
            }
        }

        // Remove sleeping cat entity
        if (data.getCatUuid() != null) {
            Entity cat = level.getEntity(data.getCatUuid());
            if (cat != null) {
                cat.discard();
            }
        }

        if (data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable()) {
            ValkyrienSkiesBridge.deleteShip(level, data.getShipId());
        } else {
            // Static train: clear placed blocks in world space
            for (int x = data.getShipMinX(); x <= data.getShipMaxX(); x++) {
                for (int y = data.getShipMinY(); y <= data.getShipMaxY(); y++) {
                    for (int z = data.getShipMinZ(); z <= data.getShipMaxZ(); z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (level.isLoaded(pos)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                        }
                    }
                }
            }
            // Restore straight rails under removed static train
            layTrackSegment(level, data.getTrackOriginX(), data.getTrackBedY(), data.getShipMinZ(), data.getShipMaxZ(), false);
        }

        data.clearTrain();
        TrainManager.broadcastTrainState(level, data);
    }

    public static SpawnResult spawnTrain(ServerLevel level, int originX, int trackBedY, int originZ) {
        removeExistingTrain(level);

        int minZ = originZ - TrainConstants.INITIAL_TRACK_BACK;
        int maxZ = originZ + TrainConstants.INITIAL_TRACK_AHEAD;

        // 1. Lay straight snowy railway track & clear overhead corridor
        layTrackSegment(level, originX, trackBedY, minZ, maxZ, true);

        // 2. Build all 4 wagons at baseY = trackBedY + 1 and collect every train BlockPos
        int baseY = trackBedY + 1;
        Set<BlockPos> trainBlocks = new LinkedHashSet<>(1600);
        Builder b = new Builder(level, originX, baseY, originZ, trainBlocks);

        // Clear rails under the immediate assembly footprint temporarily so rails don't get grabbed into the ship
        for (int z = TrainConstants.LOCAL_MIN_Z; z <= TrainConstants.LOCAL_MAX_Z; z++) {
            for (int x = -3; x <= 3; x++) {
                level.setBlock(new BlockPos(originX + x, baseY, originZ + z), Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
            }
        }

        buildLocomotiveNose(b);       // z = +26 .. +30
        buildWagon1Cab(b);            // z = +17 .. +25
        buildGangway(b, 15, 16);      // z = +15 .. +16
        buildWagon2Kitchen(b);        // z =  +2 .. +14
        buildGangway(b, 0, 1);        // z =   0 .. +1
        buildWagon3Bedroom(b);        // z = -12 .. -1
        buildGangway(b, -14, -13);    // z = -14 .. -13
        buildWagon4Workshop(b);       // z = -27 .. -15

        // Stock starter supplies in chests/barrels BEFORE VS2 assembly (VS2 copies BlockEntity NBT to shipyard!)
        stockStarterContainers(level, originX, baseY, originZ);

        TrainSavedData data = TrainSavedData.get(level);
        data.setTrackBounds(originX, trackBedY, minZ, maxZ);
        data.setAutoExtendTrack(true);
        data.setThrottleLevel(0);
        data.setBrakeEngaged(true);
        data.setCurrentSpeed(0.0);
        data.setCoalTicks(TrainConstants.STARTER_COAL_TICKS);

        int worldMinX = originX + TrainConstants.LOCAL_MIN_X;
        int worldMinY = baseY + TrainConstants.LOCAL_MIN_Y;
        int worldMinZ = originZ + TrainConstants.LOCAL_MIN_Z;

        // 3. Assemble into a real Valkyrien Skies 2 physics ship if VS2 is installed
        BlockPos centerPos = new BlockPos(originX, baseY + 2, originZ + 2);
        ValkyrienSkiesBridge.AssembledShipInfo shipInfo =
                ValkyrienSkiesBridge.isAvailable() ? ValkyrienSkiesBridge.assembleTrain(level, centerPos, trainBlocks) : null;

        boolean assembledWithVS = shipInfo != null;
        if (assembledWithVS) {
            int offsetX = shipInfo.minX() - worldMinX;
            int offsetY = shipInfo.minY() - worldMinY;
            int offsetZ = shipInfo.minZ() - worldMinZ;

            data.setHasTrain(true);
            data.setShipId(shipInfo.shipId());
            data.setShipOrigin(originX + offsetX, baseY + offsetY, originZ + offsetZ);
            data.setShipBounds(
                    shipInfo.minX(), shipInfo.minY(), shipInfo.minZ(),
                    shipInfo.maxX(), shipInfo.maxY(), shipInfo.maxZ()
            );
            // Lift by 0.08 blocks so wheels kiss the rails cleanly with zero ground snagging
            double railY = shipInfo.worldCenterY() + 0.08;
            data.setRailCenter(shipInfo.worldCenterX(), railY, shipInfo.worldCenterZ());
            ValkyrienSkiesBridge.teleportShip(
                    level, shipInfo.shipId(),
                    shipInfo.worldCenterX(), railY, shipInfo.worldCenterZ(),
                    0.0, 0.0, 0.0
            );

            // Re-lay crisp continuous iron rails directly under the assembled ship!
            layRailsOnly(level, originX, trackBedY, originZ + TrainConstants.LOCAL_MIN_Z - 1, originZ + TrainConstants.LOCAL_MAX_Z + 1);
        } else {
            data.setHasTrain(true);
            data.setShipId(-1L);
            data.setShipOrigin(originX, baseY, originZ);
            data.setShipBounds(
                    worldMinX, worldMinY, worldMinZ,
                    originX + TrainConstants.LOCAL_MAX_X,
                    baseY + TrainConstants.LOCAL_MAX_Y,
                    originZ + TrainConstants.LOCAL_MAX_Z
            );
            data.setRailCenter(originX + 0.5, baseY + 2.5, originZ + 0.5);
        }

        // 4. Spawn the sleeping black cat snugly on the Wagon 2 sofa
        spawnSleepingCat(level, data);

        TrainManager.broadcastTrainState(level, data);
        BlockPos cabWorld = computeWorldPos(level, data, TrainConstants.CAB_TP_X, TrainConstants.CAB_TP_Y, TrainConstants.CAB_TP_Z);
        return new SpawnResult(assembledWithVS, data.getShipId(), cabWorld);
    }

    public static TrainCatEntity spawnSleepingCat(ServerLevel level, TrainSavedData data) {
        Vector3d worldPos = TrainManager.localToWorld(
                level, data,
                TrainConstants.CAT_LOCAL_X, TrainConstants.CAT_LOCAL_Y, TrainConstants.CAT_LOCAL_Z
        );
        TrainCatEntity cat = ModEntities.TRAIN_CAT.get().create(level);
        if (cat == null) {
            return null;
        }
        cat.moveTo(worldPos.x, worldPos.y, worldPos.z, 90.0F, 0.0F);
        cat.setYHeadRot(90.0F);
        cat.setYBodyRot(90.0F);
        cat.setBoundToTrain(true);
        cat.setPersistenceRequired();
        level.addFreshEntity(cat);
        data.setCatUuid(cat.getUUID());
        return cat;
    }

    private static BlockPos computeWorldPos(ServerLevel level, TrainSavedData data, double lx, double ly, double lz) {
        Vector3d w = TrainManager.localToWorld(level, data, lx, ly, lz);
        return BlockPos.containing(w.x, w.y, w.z);
    }

    /**
     * Lays a wide-gauge straight snowy railway track along the Z axis with sleepers, ballast,
     * parallel iron rails, occasional warm milepost lanterns, and a cleared overhead tunnel.
     */
    public static void layTrackSegment(ServerLevel level, int originX, int bedY, int zStart, int zEnd, boolean clearCorridor) {
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        BlockState stone = Blocks.COBBLESTONE.defaultBlockState();
        BlockState deepslate = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState sleeper = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int z = zStart; z <= zEnd; z++) {
            boolean isSleeper = Math.floorMod(z, 2) == 0;
            boolean isPillar = Math.floorMod(z, 16) == 0;
            boolean isLampPost = Math.floorMod(z, 24) == 0;

            for (int dx = -5; dx <= 5; dx++) {
                int wx = originX + dx;
                if (clearCorridor) {
                    for (int dy = 1; dy <= 9; dy++) {
                        cursor.set(wx, bedY + dy, z);
                        if (!level.getBlockState(cursor).isAir()) {
                            level.setBlock(cursor, air, PLACE_FLAGS);
                        }
                    }
                }

                // Ballast roadbed (x = -4 .. +4)
                if (Math.abs(dx) <= 4) {
                    cursor.set(wx, bedY, z);
                    BlockState bedState;
                    if (Math.abs(dx) <= 2 && isSleeper) {
                        bedState = sleeper;
                    } else if (Math.abs(dx) == 3) {
                        bedState = deepslate;
                    } else if (Math.abs(dx) == 4) {
                        bedState = Blocks.SNOW_BLOCK.defaultBlockState();
                    } else {
                        bedState = gravel;
                    }
                    level.setBlock(cursor, bedState, PLACE_FLAGS);

                    // Solid sub-base so track cleanly bridges ravines & rivers
                    cursor.set(wx, bedY - 1, z);
                    if (level.getBlockState(cursor).isAir() || !level.getBlockState(cursor).getFluidState().isEmpty()) {
                        level.setBlock(cursor, Math.abs(dx) <= 3 ? stone : Blocks.PACKED_ICE.defaultBlockState(), PLACE_FLAGS);
                    }
                }
            }

            // Support bridge pillars down to solid ground every 16 blocks if hovering over a valley
            if (isPillar) {
                for (int dx : new int[]{-3, 3}) {
                    for (int y = bedY - 2; y >= Math.max(level.getMinBuildHeight(), bedY - 24); y--) {
                        cursor.set(originX + dx, y, z);
                        BlockState existing = level.getBlockState(cursor);
                        if (!existing.isAir() && existing.getFluidState().isEmpty()) {
                            break;
                        }
                        level.setBlock(cursor, deepslate, PLACE_FLAGS);
                    }
                }
            }

            // Dual parallel rails at x = -2 and x = +2
            level.setBlock(new BlockPos(originX - 2, bedY + 1, z), railNS, PLACE_FLAGS);
            level.setBlock(new BlockPos(originX + 2, bedY + 1, z), railNS, PLACE_FLAGS);

            // Light decorative snow dusting on outer edge
            if (!isLampPost && Math.floorMod(z, 3) != 0) {
                level.setBlock(new BlockPos(originX - 4, bedY + 1, z), snow, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + 4, bedY + 1, z), snow, PLACE_FLAGS);
            }

            // Warm winter railway milepost lantern every 24 blocks (clear of train width!)
            if (isLampPost) {
                int side = Math.floorMod(z / 24, 2) == 0 ? 5 : -5;
                level.setBlock(new BlockPos(originX + side, bedY, z), deepslate, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + side, bedY + 1, z), fence, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + side, bedY + 2, z), fence, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + side, bedY + 3, z), fence, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + side, bedY + 4, z), lantern, PLACE_FLAGS);
            }
        }
    }

    private static void layRailsOnly(ServerLevel level, int originX, int bedY, int zStart, int zEnd) {
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        for (int z = zStart; z <= zEnd; z++) {
            level.setBlock(new BlockPos(originX - 2, bedY + 1, z), railNS, PLACE_FLAGS);
            level.setBlock(new BlockPos(originX + 2, bedY + 1, z), railNS, PLACE_FLAGS);
        }
    }

    // ==================== WAGON SHELL & BOGIE HELPERS ====================

    private static void buildCarriageShell(Builder b, int zMin, int zMax, BlockState hullPrimary, BlockState floorPlanks, BlockState carpet, int... wheelZs) {
        BlockState ironDark = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState tileRoof = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState tileSlab = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState spruceSlabTop = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState darkOak = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState darkLog = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        BlockState brass = Blocks.WAXED_CUT_COPPER.defaultBlockState();
        BlockState wheel = Blocks.NETHERITE_BLOCK.defaultBlockState(); // rich dark steel rim look
        BlockState ironAxle = Blocks.POLISHED_BASALT.defaultBlockState();
        BlockState windowNS = Blocks.GLASS_PANE.defaultBlockState()
                .setValue(IronBarsBlock.NORTH, true)
                .setValue(IronBarsBlock.SOUTH, true);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);

        // Undercarriage spine (dy=0)
        for (int z = zMin; z <= zMax; z++) {
            b.set(-1, 0, z, ironDark);
            b.set(0, 0, z, ironAxle);
            b.set(1, 0, z, ironDark);
        }

        // Heavy bogie wheelsets (x = -2 and +2, dy=0)
        for (int wz : wheelZs) {
            b.set(-2, 0, wz, wheel);
            b.set(2, 0, wz, wheel);
            b.set(-3, 0, wz, Blocks.IRON_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.WEST)
                    .setValue(TrapDoorBlock.OPEN, true));
            b.set(3, 0, wz, Blocks.IRON_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, Direction.EAST)
                    .setValue(TrapDoorBlock.OPEN, true));
        }

        // Floor (dy=1) with warm wood inside & dark oak chassis skirt
        for (int z = zMin; z <= zMax; z++) {
            b.set(-3, 1, z, (z == zMin || z == zMax) ? brass : darkOak);
            b.set(3, 1, z, (z == zMin || z == zMax) ? brass : darkOak);
            for (int x = -2; x <= 2; x++) {
                b.set(x, 1, z, floorPlanks);
            }
            if (carpet != null && z > zMin && z < zMax) {
                b.set(0, 2, z, carpet);
            }
        }

        // Side walls (x = -3 and +3, dy = 2..4) with rhythmic brass/wood pillars and wide windows
        for (int z = zMin; z <= zMax; z++) {
            boolean endWall = (z == zMin || z == zMax);
            boolean pillar = endWall || Math.floorMod(z - zMin, 3) == 0;
            for (int side : new int[]{-3, 3}) {
                b.set(side, 2, z, pillar ? darkLog : hullPrimary);
                b.set(side, 3, z, pillar ? darkLog : windowNS);
                b.set(side, 4, z, pillar ? brass : darkOak);
            }
        }

        // Front & back bulkheads (z = zMin and zMax)
        for (int bz : new int[]{zMin, zMax}) {
            for (int x = -2; x <= 2; x++) {
                b.set(x, 2, bz, darkLog);
                b.set(x, 3, bz, Math.abs(x) == 2 ? hullPrimary : darkOak);
                b.set(x, 4, bz, darkOak);
            }
        }

        // Vaulted insulated ceiling (dy=5) + clerestory roof crown (dy=6) + subtle snow rim
        for (int z = zMin; z <= zMax; z++) {
            b.set(-3, 5, z, tileRoof);
            b.set(3, 5, z, tileRoof);
            for (int x = -2; x <= 2; x++) {
                b.set(x, 5, z, (Math.abs(x) == 2 || z == zMin || z == zMax) ? tileRoof : spruceSlabTop);
            }
            for (int x = -2; x <= 2; x++) {
                b.set(x, 6, z, tileSlab);
            }
            if (Math.floorMod(z, 2) == 0) {
                b.set(-3, 6, z, snow);
                b.set(3, 6, z, snow);
            }
        }
    }

    private static void carveDoorwayWithDoor(Builder b, int x, int z, Direction facing) {
        BlockState lower = Blocks.SPRUCE_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.OPEN, false);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        b.set(x, 2, z, lower);
        b.set(x, 3, z, upper);
    }

    private static BlockState paneEW() {
        return Blocks.GLASS_PANE.defaultBlockState()
                .setValue(IronBarsBlock.EAST, true)
                .setValue(IronBarsBlock.WEST, true);
    }

    private static void buildGangway(Builder b, int zMin, int zMax) {
        BlockState bellows = Blocks.GRAY_WOOL.defaultBlockState();
        BlockState coupler = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState chainZ = Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState floor = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState roof = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);

        for (int z = zMin; z <= zMax; z++) {
            // Steel coupling drawbar underneath
            b.set(0, 0, z, coupler);
            b.set(-1, 0, z, chainZ);
            b.set(1, 0, z, chainZ);

            // 3-block wide interior walkway (-1..+1), accordion walls at x=+-2 (recessed from wagon x=+-3!)
            for (int x = -1; x <= 1; x++) {
                b.set(x, 1, z, floor);
                b.set(x, 5, z, roof);
            }
            for (int side : new int[]{-2, 2}) {
                b.set(side, 1, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                b.set(side, 2, z, bellows);
                b.set(side, 3, z, bellows);
                b.set(side, 4, z, bellows);
                b.set(side, 5, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        // Subtle warm overhead lantern in the middle of the coupling corridor
        b.set(0, 4, zMin, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ==================== WAGON 1: LOCOMOTIVE NOSE & ENGINEER'S CAB ====================

    private static void buildLocomotiveNose(Builder b) {
        BlockState boiler = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState boilerDark = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState brass = Blocks.WAXED_CUT_COPPER.defaultBlockState();
        BlockState copper = Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        BlockState wheel = Blocks.NETHERITE_BLOCK.defaultBlockState();
        BlockState plowStair = Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);

        // Chassis + big steam wheels
        for (int z = 26; z <= 29; z++) {
            for (int x = -2; x <= 2; x++) {
                b.set(x, 1, z, boilerDark);
            }
            b.set(-1, 0, z, boilerDark);
            b.set(0, 0, z, boilerDark);
            b.set(1, 0, z, boilerDark);
        }
        for (int wz : new int[]{26, 28}) {
            b.set(-2, 0, wz, wheel);
            b.set(2, 0, wz, wheel);
            b.set(-3, 1, wz, copper);
            b.set(3, 1, wz, copper);
        }

        // Cylindrical armored boiler drum (z = 26..29)
        for (int z = 26; z <= 29; z++) {
            boolean band = (z == 27 || z == 29);
            BlockState shell = band ? brass : boiler;
            for (int x = -1; x <= 1; x++) {
                b.set(x, 2, z, boiler);
                b.set(x, 3, z, boiler);
                b.set(x, 4, z, shell);
            }
            b.set(-2, 2, z, shell);
            b.set(2, 2, z, shell);
            b.set(-2, 3, z, shell);
            b.set(2, 3, z, shell);
            b.set(0, 5, z, band ? copper : boilerDark);
        }

        // Front boiler faceplate & warm twin headlights (z = 30)
        for (int x = -2; x <= 2; x++) {
            b.set(x, 0, 30, plowStair);
        }
        b.set(-1, 1, 30, brass);
        b.set(0, 1, 30, Blocks.IRON_BLOCK.defaultBlockState());
        b.set(1, 1, 30, brass);
        b.set(-2, 1, 30, plowStair);
        b.set(2, 1, 30, plowStair);

        b.set(-1, 2, 30, Blocks.GLOWSTONE.defaultBlockState());
        b.set(1, 2, 30, Blocks.GLOWSTONE.defaultBlockState());
        b.set(0, 2, 30, brass);
        b.set(0, 3, 30, Blocks.SEA_LANTERN.defaultBlockState());
        b.set(-1, 3, 30, boilerDark);
        b.set(1, 3, 30, boilerDark);

        // Smokestack chimney (z = 28)
        b.set(0, 5, 28, Blocks.POLISHED_BASALT.defaultBlockState());
        b.set(0, 6, 28, Blocks.POLISHED_BASALT.defaultBlockState());
        b.set(0, 7, 28, Blocks.CAULDRON.defaultBlockState());
        // Brass steam whistle behind smokestack
        b.set(0, 5, 26, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static void buildWagon1Cab(Builder b) {
        buildCarriageShell(
                b, 17, 25,
                Blocks.RED_TERRACOTTA.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                Blocks.RED_CARPET.defaultBlockState(),
                18, 20, 23
        );

        // Front windshield glass windows flanking the boiler nose (z = 25)
        b.set(-2, 3, 25, paneEW());
        b.set(2, 3, 25, paneEW());
        // Heavy riveted boiler bulkhead center (z = 25)
        for (int x = -1; x <= 1; x++) {
            b.set(x, 2, 25, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            b.set(x, 3, 25, Blocks.WAXED_CUT_COPPER.defaultBlockState());
            b.set(x, 4, 25, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }

        // === INTERACTIVE ENGINEER CONSOLE (z = 24, facing NORTH towards player looking forward +Z) ===
        b.set(TrainConstants.FIREBOX_X, TrainConstants.FIREBOX_Y, TrainConstants.FIREBOX_Z,
                ModBlocks.TRAIN_FIREBOX.get().defaultBlockState()
                        .setValue(TrainFireboxBlock.FACING, Direction.NORTH)
                        .setValue(TrainFireboxBlock.LIT, true));

        // Left (when facing +Z, +X is left): Throttle Lever + Speedometer
        b.set(TrainConstants.THROTTLE_X, TrainConstants.THROTTLE_Y, TrainConstants.THROTTLE_Z,
                ModBlocks.THROTTLE_LEVER.get().defaultBlockState()
                        .setValue(ThrottleLeverBlock.FACING, Direction.NORTH)
                        .setValue(ThrottleLeverBlock.STEP, TrainConstants.throttleToBlockStep(0)));
        b.set(TrainConstants.SPEEDOMETER_X, TrainConstants.SPEEDOMETER_Y, TrainConstants.SPEEDOMETER_Z,
                ModBlocks.SPEEDOMETER.get().defaultBlockState()
                        .setValue(TrainGaugeBlock.FACING, Direction.NORTH));

        // Right (when facing +Z, -X is right): Brake Lever + Coal Gauge
        b.set(TrainConstants.BRAKE_X, TrainConstants.BRAKE_Y, TrainConstants.BRAKE_Z,
                ModBlocks.BRAKE_LEVER.get().defaultBlockState()
                        .setValue(BrakeLeverBlock.FACING, Direction.NORTH)
                        .setValue(BrakeLeverBlock.ENGAGED, true));
        b.set(TrainConstants.COAL_GAUGE_X, TrainConstants.COAL_GAUGE_Y, TrainConstants.COAL_GAUGE_Z,
                ModBlocks.COAL_GAUGE.get().defaultBlockState()
                        .setValue(TrainGaugeBlock.FACING, Direction.NORTH));

        // Warm brass pressure trim & cab lamp above firebox
        b.set(0, 3, 24, Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        b.set(0, 4, 24, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Clear carpet directly in front of firebox for hearth iron plate look
        b.set(0, 2, 23, Blocks.AIR.defaultBlockState());
        b.set(0, 1, 23, Blocks.POLISHED_DEEPSLATE.defaultBlockState());

        // === SIDE TABLE WITH STEAMING COFFEE MUG & ENGINEER ARMCHAIRS (2 seats for co-op!) ===
        b.set(2, 2, 21, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        b.set(2, 3, 21, ModBlocks.COFFEE_MUG.get().defaultBlockState()
                .setValue(CoffeeMugBlock.FACING, Direction.WEST));
        // Engineer armchair facing forward (+Z) right at the coffee table & front window
        b.set(2, 2, 20, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));

        // Emergency coal bunker barrel (x = -2, z = 22) + spare coal block + co-pilot armchair
        b.set(-2, 2, 22, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        b.set(-2, 2, 23, Blocks.COAL_BLOCK.defaultBlockState());
        b.set(-2, 2, 20, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));

        // Side boarding doors (left & right walls, z = 19)
        carveDoorwayWithDoor(b, -3, 19, Direction.EAST);
        carveDoorwayWithDoor(b, 3, 19, Direction.WEST);

        // Overhead warm lanterns
        b.set(-1, 4, 20, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        b.set(1, 4, 20, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Rear gangway doorway to Wagon 2 (Kitchen)
        carveDoorwayWithDoor(b, 0, 17, Direction.SOUTH);
        b.set(-1, 3, 17, paneEW());
        b.set(1, 3, 17, paneEW());
    }

    // ==================== WAGON 2: KITCHEN & SLEEPING BLACK CAT ====================

    private static void buildWagon2Kitchen(Builder b) {
        buildCarriageShell(
                b, 2, 14,
                Blocks.BROWN_TERRACOTTA.defaultBlockState(),
                Blocks.OAK_PLANKS.defaultBlockState(),
                Blocks.ORANGE_CARPET.defaultBlockState(),
                4, 6, 10, 12
        );

        // Front & rear gangway doors
        carveDoorwayWithDoor(b, 0, 14, Direction.NORTH);
        b.set(-1, 3, 14, paneEW());
        b.set(1, 3, 14, paneEW());
        carveDoorwayWithDoor(b, 0, 2, Direction.SOUTH);
        b.set(-1, 3, 2, paneEW());
        b.set(1, 3, 2, paneEW());

        // === KITCHEN COUNTER (West wall x = -2, z = 4..12) ===
        b.set(-2, 2, 12, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        b.set(-2, 4, 12, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        // Stove & oven with chimney hood
        b.set(-2, 2, 11, Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.EAST));
        b.set(-2, 4, 11, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM));
        b.set(-2, 2, 10, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.EAST));
        b.set(-2, 4, 10, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM));
        // Prep counter with samovar (brewing stand)
        b.set(-2, 2, 9, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        b.set(-2, 3, 9, Blocks.BREWING_STAND.defaultBlockState());
        // Sink cauldron with water + brass tap
        b.set(-2, 2, 8, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        b.set(-3, 3, 8, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        b.set(-2, 3, 8, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST));
        // Pastry counter with cake
        b.set(-2, 2, 7, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        b.set(-2, 3, 7, Blocks.CAKE.defaultBlockState());
        // Food pantry barrel + fern
        b.set(-2, 2, 6, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        b.set(-2, 3, 6, Blocks.POTTED_FERN.defaultBlockState());
        b.set(-2, 4, 6, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        // Cookbook shelf
        b.set(-2, 2, 4, Blocks.BOOKSHELF.defaultBlockState());
        b.set(-2, 3, 4, Blocks.LANTERN.defaultBlockState());

        // === DINING BOOTH WITH CUSTOM CHAIRS, TABLE & SECOND COFFEE MUG (East wall x = +2, z = 10..12) ===
        b.set(2, 2, 12, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.NORTH));
        b.set(2, 2, 11, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        b.set(2, 3, 11, ModBlocks.COFFEE_MUG.get().defaultBlockState().setValue(CoffeeMugBlock.FACING, Direction.WEST));
        b.set(2, 2, 10, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));

        // === CUSTOM PLUSH SITTABLE SOFA FOR PLAYERS & SLEEPING BLACK CAT (East wall x = +2, z = 4..7) ===
        // Facing WEST (-X): sitter's right is NORTH (z=4), sitter's left is SOUTH (z=7); cat sleeps at z=6!
        b.set(2, 2, 4, ModBlocks.TRAIN_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST)
                .setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.RIGHT));
        b.set(2, 2, 5, ModBlocks.TRAIN_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST)
                .setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.MIDDLE));
        b.set(2, 2, 6, ModBlocks.TRAIN_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST)
                .setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.MIDDLE));
        b.set(2, 2, 7, ModBlocks.TRAIN_SOFA.get().defaultBlockState()
                .setValue(TrainSofaBlock.FACING, Direction.WEST)
                .setValue(TrainSofaBlock.PART, TrainSofaBlock.SofaPart.LEFT));
        // Soft rug in front of the sofa
        b.set(1, 2, 5, Blocks.YELLOW_CARPET.defaultBlockState());
        b.set(1, 2, 6, Blocks.YELLOW_CARPET.defaultBlockState());

        // Warm overhead kitchen lanterns
        b.set(0, 4, 11, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        b.set(0, 4, 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ==================== WAGON 3: BEDROOM (2 BEDS FOR 2 PLAYERS) ====================

    private static void buildWagon3Bedroom(Builder b) {
        buildCarriageShell(
                b, -12, -1,
                Blocks.BLUE_TERRACOTTA.defaultBlockState(),
                Blocks.BIRCH_PLANKS.defaultBlockState(),
                Blocks.RED_CARPET.defaultBlockState(),
                -10, -8, -4, -3
        );

        // Gangway doors
        carveDoorwayWithDoor(b, 0, -1, Direction.NORTH);
        b.set(-1, 3, -1, paneEW());
        b.set(1, 3, -1, paneEW());
        carveDoorwayWithDoor(b, 0, -12, Direction.SOUTH);
        b.set(-1, 3, -12, paneEW());
        b.set(1, 3, -12, paneEW());

        // === PLAYER 1 BED (West side — warm crimson bed) ===
        placeBed(b, -2, 2, -5, Direction.SOUTH, Blocks.RED_BED);
        // Nightstand & bedside reading lamp
        b.set(-2, 2, -3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        b.set(-2, 3, -3, Blocks.LANTERN.defaultBlockState());
        // Personal gear chest & bookshelf
        b.set(-2, 2, -8, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        b.set(-2, 2, -10, Blocks.BOOKSHELF.defaultBlockState());
        b.set(-2, 3, -10, Blocks.BOOKSHELF.defaultBlockState());
        b.set(-2, 2, -9, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        b.set(-2, 3, -9, Blocks.POTTED_SPRUCE_SAPLING.defaultBlockState());

        // === PLAYER 2 BED (East side — cozy winter blue bed) ===
        placeBed(b, 2, 2, -5, Direction.SOUTH, Blocks.LIGHT_BLUE_BED);
        // Nightstand & bedside reading lamp
        b.set(2, 2, -3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        b.set(2, 3, -3, Blocks.LANTERN.defaultBlockState());
        // Personal gear chest & bookshelf
        b.set(2, 2, -8, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
        b.set(2, 2, -10, Blocks.BOOKSHELF.defaultBlockState());
        b.set(2, 3, -10, Blocks.BOOKSHELF.defaultBlockState());
        b.set(2, 2, -9, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        b.set(2, 3, -9, Blocks.POTTED_ORANGE_TULIP.defaultBlockState());

        // Cozy wooden divider arch between sleeping berth & wardrobe end (z = -7)
        b.set(-2, 2, -7, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(-2, 3, -7, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(-2, 4, -7, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        b.set(-1, 4, -7, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        b.set(2, 2, -7, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(2, 3, -7, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(2, 4, -7, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        b.set(1, 4, -7, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));

        // Soft carpet runner accents beside beds
        b.set(-1, 2, -5, Blocks.WHITE_CARPET.defaultBlockState());
        b.set(-1, 2, -4, Blocks.WHITE_CARPET.defaultBlockState());
        b.set(1, 2, -5, Blocks.WHITE_CARPET.defaultBlockState());
        b.set(1, 2, -4, Blocks.WHITE_CARPET.defaultBlockState());

        // Hanging warm sleeper lantern
        b.set(0, 4, -6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void placeBed(Builder b, int footX, int y, int footZ, Direction towardHead, Block bedBlock) {
        BlockState foot = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, towardHead)
                .setValue(BedBlock.PART, BedPart.FOOT);
        BlockState head = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, towardHead)
                .setValue(BedBlock.PART, BedPart.HEAD);
        b.set(footX, y, footZ, foot);
        b.set(footX + towardHead.getStepX(), y, footZ + towardHead.getStepZ(), head);
    }

    // ==================== WAGON 4: WORKSHOP & REAR BALCONY ====================

    private static void buildWagon4Workshop(Builder b) {
        // Enclosed workshop cabin (z = -25 .. -15)
        buildCarriageShell(
                b, -25, -15,
                Blocks.GRAY_TERRACOTTA.defaultBlockState(),
                Blocks.SPRUCE_PLANKS.defaultBlockState(),
                null,
                -24, -22, -18, -16
        );

        // Gangway door from Bedroom (z = -15)
        carveDoorwayWithDoor(b, 0, -15, Direction.NORTH);
        b.set(-1, 3, -15, paneEW());
        b.set(1, 3, -15, paneEW());

        // Rear exit door onto the snowy open balcony (z = -25)
        carveDoorwayWithDoor(b, 0, -25, Direction.SOUTH);
        b.set(-1, 3, -25, paneEW());
        b.set(1, 3, -25, paneEW());

        // === WEST SIDE: CUSTOM WORKBENCHES & METALWORKING ===
        b.set(-2, 2, -17, ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState()
                .setValue(TrainWorkbenchBlock.FACING, Direction.EAST));
        b.set(-2, 2, -18, ModBlocks.TAILOR_STATION.get().defaultBlockState()
                .setValue(TailorStationBlock.FACING, Direction.EAST));
        b.set(-2, 2, -19, Blocks.SMITHING_TABLE.defaultBlockState());
        b.set(-2, 4, -17, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        b.set(-2, 4, -18, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));

        b.set(-2, 2, -21, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH));
        b.set(-2, 2, -22, Blocks.GRINDSTONE.defaultBlockState()
                .setValue(GrindstoneBlock.FACE, AttachFace.FLOOR)
                .setValue(GrindstoneBlock.FACING, Direction.EAST));
        b.set(-2, 2, -23, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));

        // === EAST SIDE: SMELTING & STORAGE CHESTS ===
        b.set(2, 2, -17, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING, Direction.WEST));
        b.set(2, 2, -18, Blocks.STONECUTTER.defaultBlockState().setValue(StonecutterBlock.FACING, Direction.WEST));
        b.set(2, 2, -19, Blocks.CRAFTING_TABLE.defaultBlockState());

        // Double storage chest (facing WEST: LEFT is north -Z, RIGHT is south +Z)
        b.set(2, 2, -21, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST)
                .setValue(ChestBlock.TYPE, ChestType.RIGHT));
        b.set(2, 2, -22, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST)
                .setValue(ChestBlock.TYPE, ChestType.LEFT));
        b.set(2, 4, -21, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        b.set(2, 4, -22, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        b.set(2, 2, -23, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));

        // Industrial stone runner down the workshop center
        for (int z = -24; z <= -16; z++) {
            b.set(0, 1, z, Blocks.POLISHED_ANDESITE.defaultBlockState());
        }

        // Warm overhead lanterns
        b.set(0, 4, -18, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        b.set(0, 4, -22, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // === OPEN REAR OBSERVATION BALCONY (z = -27 .. -26, outside cozy aura!) ===
        BlockState deck = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState railNS = Blocks.IRON_BARS.defaultBlockState()
                .setValue(IronBarsBlock.NORTH, true)
                .setValue(IronBarsBlock.SOUTH, true);
        BlockState railEW = Blocks.IRON_BARS.defaultBlockState()
                .setValue(IronBarsBlock.EAST, true)
                .setValue(IronBarsBlock.WEST, true);
        BlockState brass = Blocks.WAXED_CUT_COPPER.defaultBlockState();
        BlockState deepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int z = -27; z <= -26; z++) {
            b.set(-1, 0, z, deepslate);
            b.set(0, 0, z, deepslate);
            b.set(1, 0, z, deepslate);
            for (int x = -3; x <= 3; x++) {
                b.set(x, 1, z, Math.abs(x) == 3 ? brass : deck);
            }
            b.set(-3, 2, z, railNS);
            b.set(3, 2, z, railNS);
        }
        // Rear bumper railing with twin lantern tail lamps
        for (int x = -2; x <= 2; x++) {
            b.set(x, 2, -27, railEW);
        }
        b.set(-3, 2, -27, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(3, 2, -27, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.set(-3, 3, -27, Blocks.LANTERN.defaultBlockState());
        b.set(3, 3, -27, Blocks.LANTERN.defaultBlockState());
        // Overhang awning above the rear balcony
        for (int x = -3; x <= 3; x++) {
            b.set(x, 5, -26, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
    }

    private static void stockStarterContainers(ServerLevel level, int ox, int by, int oz) {
        // Cab coal barrel: starter coal + high-grade train coal
        putItems(level, new BlockPos(ox - 2, by + 2, oz + 22),
                new ItemStack(ModItems.TRAIN_COAL.get(), 8),
                new ItemStack(Items.COAL, 24),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                new ItemStack(Items.CHARCOAL, 12)
        );

        // Kitchen pantry barrel: cozy winter travel provisions + starter bandages
        putItems(level, new BlockPos(ox - 2, by + 2, oz + 6),
                new ItemStack(Items.BREAD, 16),
                new ItemStack(Items.COOKED_BEEF, 8),
                new ItemStack(Items.BAKED_POTATO, 12),
                new ItemStack(Items.COOKIE, 16),
                new ItemStack(ModItems.BANDAGE.get(), 4)
        );

        // Workshop supply barrel: starter iron, wood & emergency crowbar
        putItems(level, new BlockPos(ox + 2, by + 2, oz - 23),
                new ItemStack(ModItems.CROWBAR.get(), 1),
                new ItemStack(ModItems.TRAIN_COAL.get(), 4),
                new ItemStack(Items.IRON_INGOT, 12),
                new ItemStack(Items.SPRUCE_PLANKS, 32),
                new ItemStack(Items.GUNPOWDER, 8),
                new ItemStack(Items.FLINT, 4)
        );
    }

    private static void putItems(ServerLevel level, BlockPos pos, ItemStack... stacks) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof Container container) {
            for (int i = 0; i < stacks.length && i < container.getContainerSize(); i++) {
                container.setItem(i, stacks[i]);
            }
            be.setChanged();
        }
    }

    private static final class Builder {
        private final ServerLevel level;
        private final int ox, by, oz;
        private final Set<BlockPos> recorded;

        Builder(ServerLevel level, int ox, int by, int oz, Set<BlockPos> recorded) {
            this.level = level;
            this.ox = ox;
            this.by = by;
            this.oz = oz;
            this.recorded = recorded;
        }

        void set(int lx, int ly, int lz, BlockState state) {
            BlockPos pos = new BlockPos(ox + lx, by + ly, oz + lz);
            level.setBlock(pos, state, PLACE_FLAGS);
            if (state.isAir()) {
                recorded.remove(pos);
            } else {
                recorded.add(pos);
            }
        }
    }
}
