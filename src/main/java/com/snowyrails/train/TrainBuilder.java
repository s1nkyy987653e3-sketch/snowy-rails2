package com.snowyrails.train;

import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.CoffeeMugBlock;
import com.snowyrails.block.FlickeringLampBlock;
import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TailorStationBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.block.TrainLadderBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.block.TrainWorkbenchBlock;
import com.snowyrails.entity.TrainCatEntity;
import com.snowyrails.entity.TrainSeatEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteManager;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.StationBuilder;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.LevelChunk;
import org.joml.Vector3d;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Constructs the straight snowy railway track and the 100% custom-block 4-wagon
 * Russian-winter Soviet Express ("СЕВЕРНЫЙ ЭКСПРЕСС № 047") with ZERO vanilla blocks
 * inside the assembled train ship:
 * - Locomotive Nose (z = +26..+30): riveted boiler, brass bands, red-star plate, headlights, snowplow, smokestack, whistle.
 * - Wagon 1 — Cab / "ЛОКОМОТИВ П-47" (z = +17..+25): firebox, throttle/brake scroll levers, live gauges, railway clock, radio, coal bunker.
 * - Wagon 2 — Kitchen / "ВАГОН-РЕСТОРАН" (z = +2..+14): Tula samovar, podstakannik, burzhuyka stoves, sink, bread board, dining booth, sofa + sleeping black cat.
 * - Wagon 3 — Bedroom / "СПАЛЬНЫЙ ВАГОН" (z = -12..-1): 2 custom Soviet plaid berths, TWO seamless 3x2 ornate wall carpets, bankers' lamps, luggage racks, Russian posters.
 * - Wagon 4 — Workshop / "МАСТЕРСКАЯ" (z = -27..-15): Train Workbench, Tailor Station, forge, vise, tool racks, crates/lockers, illuminated EXIT box, snowy rear balcony.
 */
public final class TrainBuilder {
    // Skip neighbor break callbacks while placing multi-part doors/beds cleanly
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private TrainBuilder() {
    }

    public record SpawnResult(boolean assembledWithVS, long shipId, BlockPos cabWorldPos) {
    }

    /** Refuse corrupt static removal metadata rather than guessing geometry or traversing an unbounded volume. */
    public static void validateRemoval(ServerLevel level,TrainSavedData data){
        if(!data.hasTrain())return;
        // A saved VS ship must not be mistaken for static world blocks when the optional bridge is absent.
        if(data.isVsAssembled()){
            if(!ValkyrienSkiesBridge.isAvailable())throw new IllegalStateException("Cannot remove a VS train while its bridge is unavailable; restore dependencies and back up the world.");
            if(ValkyrienSkiesBridge.getShipById(level,data.getShipId())==null)
                throw new IllegalStateException("Saved VS train is not currently resolvable; removal cancelled. Load the ship and check VS dependencies before retrying.");
            return;
        }
        long width=(long)data.getShipMaxX()-data.getShipMinX()+1;
        long height=(long)data.getShipMaxY()-data.getShipMinY()+1;
        long length=(long)data.getShipMaxZ()-data.getShipMinZ()+1;
        boolean safe=width>0&&width<=32&&height>0&&height<=32&&length>0&&length<=128
                &&data.getShipMinX()>=-30000000&&data.getShipMaxX()<30000000
                &&data.getShipMinZ()>=-30000000&&data.getShipMaxZ()<30000000
                &&data.getShipMinY()>=level.getMinBuildHeight()&&data.getShipMaxY()<level.getMaxBuildHeight()
                &&Math.abs((long)data.getShipMinX()-data.getShipOriginX())<=32
                &&Math.abs((long)data.getShipMaxX()-data.getShipOriginX())<=32
                &&Math.abs((long)data.getShipMinY()-data.getShipOriginY())<=32
                &&Math.abs((long)data.getShipMaxY()-data.getShipOriginY())<=32
                &&Math.abs((long)data.getShipMinZ()-data.getShipOriginZ())<=128
                &&Math.abs((long)data.getShipMaxZ()-data.getShipOriginZ())<=128
                &&Math.abs((long)data.getTrackOriginX()-data.getShipOriginX())<=32
                &&data.getTrackBedY()>=level.getMinBuildHeight()&&data.getTrackBedY()+2L<level.getMaxBuildHeight()
                &&Math.abs((long)data.getTrackBedY()-data.getShipOriginY())<=32;
        if(!safe)throw new IllegalStateException("Unsafe saved static-train bounds; removal cancelled without changing the world. Back up and inspect the train save.");
    }

    public static void removeExistingTrain(ServerLevel level) {
        TrainSavedData data = TrainSavedData.get(level);
        if (!data.hasTrain()) {
            return;
        }

        validateRemoval(level,data); // Preflight before dismount, media cleanup, block edits or saved-state changes.
        if(!data.isVsAssembled()){
            // A skipped unloaded portion would become orphaned after clearTrain. Refuse instead of partial deletion.
            for(int cx=Math.floorDiv(data.getShipMinX(),16);cx<=Math.floorDiv(data.getShipMaxX(),16);cx++)
                for(int cz=Math.floorDiv(data.getShipMinZ(),16);cz<=Math.floorDiv(data.getShipMaxZ(),16);cz++)
                    if(level.getChunkSource().getChunkNow(cx,cz)==null)
                        throw new IllegalStateException("Static train footprint is not fully loaded; removal cancelled without loading chunks. Approach the train before retrying.");
        }

        // Cleanly dismount any players seated on this train and clear VS2 drag info BEFORE deleting the ship
        for (net.minecraft.server.level.ServerPlayer sp : level.players()) {
            if (sp.getVehicle() instanceof TrainSeatEntity seat) {
                if (seat.belongsToTrain(data)) {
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

        // Retire owned runtime playback before a VS deletion can bypass individual block callbacks.
        ServerRadioManager.stopTrain(level,data);
        ServerTvManager.stopTrain(level,data);

        if (data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable()) {
            ValkyrienSkiesBridge.setShipStatic(level,data.getShipId(),true);
            if(!ValkyrienSkiesBridge.deleteShip(level,data.getShipId())){
                // Do not forget a ship that may still exist; park commanded controls, preserve fuel/identity/cat.
                data.setCurrentSpeed(0);data.setThrottleLevel(0);data.setBrakeEngaged(true);
                TrainManager.syncCabControlBlocks(level,data);TrainManager.broadcastTrainState(level,data);
                throw new IllegalStateException("VS train deletion was not acknowledged; saved identity retained and controls parked. Check logs and back up before retrying.");
            }
        } else {
            // Static train: clear placed blocks in world space
            for (int x = data.getShipMinX(); x <= data.getShipMaxX(); x++) {
                for (int y = data.getShipMinY(); y <= data.getShipMaxY(); y++) {
                    for (int z = data.getShipMinZ(); z <= data.getShipMaxZ(); z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (level.isLoaded(pos)) {
                            // Rails are infrastructure, not train cargo/blueprint; preserve custom shape/type/state.
                            if(y==data.getTrackBedY()+1&&(x==data.getTrackOriginX()-2||x==data.getTrackOriginX()+2)
                                    &&level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock)continue;
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                        }
                    }
                }
            }
            // No world-generation/decorating pass on removal: only heal empty authored rail cells in loaded chunks.
            repairLoadedRails(level,data.getTrackOriginX(),data.getTrackBedY(),data.getShipMinZ(),data.getShipMaxZ());
        }

        // Remove sleeping cat entity
        if (data.getCatUuid() != null) {
            Entity cat = level.getEntity(data.getCatUuid());
            // Corrupt/stale UUID metadata must not discard a player, ordinary mob or unbound pet.
            if (cat instanceof TrainCatEntity owned&&owned.isBoundToTrain()) {
                owned.discard();
            }
        }

        data.clearTrain();
        TrainManager.broadcastTrainState(level, data);
    }

    /** Validate initial track + blueprint envelope with long arithmetic before old train/route changes. */
    public static void validatePlacement(ServerLevel level,int originX,int bedY,int originZ){
        if(level.dimension()!=Level.OVERWORLD
                ||(long)originX-8 < -30000000L||(long)originX+8>=30000000L
                ||(long)originZ-TrainConstants.INITIAL_TRACK_BACK < -30000000L
                ||(long)originZ+TrainConstants.INITIAL_TRACK_AHEAD>=30000000L
                ||bedY<level.getMinBuildHeight()+2L||(long)bedY+1+TrainConstants.LOCAL_MAX_Y>=level.getMaxBuildHeight())
            throw new IllegalStateException("Train placement exceeds world/build limits; existing train and route were not removed.");
    }

    public static SpawnResult spawnTrain(ServerLevel level, int originX, int trackBedY, int originZ) {
        boolean flatWorld = SnowyPlainsChunkGenerator.isSnowyRailsWorld(level);
        if (flatWorld) {
            // This preset's chunk generator lays the railway, bridges, terraces and line at a
            // fixed world anchor. The item and command may be used anywhere, so align every
            // newly deployed train to that anchor rather than creating a second broken route.
            originX = 0;
            trackBedY = SnowyPlainsChunkGenerator.GROUND_Y;
            originZ = 0;
        }

        validatePlacement(level,originX,trackBedY,originZ);
        removeExistingTrain(level); // Target was validated before any destructive action on the previous train.

        int minZ = originZ - TrainConstants.INITIAL_TRACK_BACK;
        int maxZ = originZ + TrainConstants.INITIAL_TRACK_AHEAD;

        // Anchor the winter route BEFORE laying track so depot/station zones stay clear of stray side poles & pines
        RouteSavedData.get(level).reset(originX, trackBedY, originZ, level.getSeed(), flatWorld);

        // 1. Lay straight snowy railway track & clear overhead corridor
        layTrackSegment(level, originX, trackBedY, minZ, maxZ, true);

        // 2. Build all 4 wagons at baseY = trackBedY + 1 using 100% custom snowyrails:* blocks
        int baseY = trackBedY + 1;
        Set<BlockPos> trainBlocks = new LinkedHashSet<>(1800);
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

        // Stock starter supplies in custom storage containers BEFORE VS2 assembly
        stockStarterContainers(level, originX, baseY, originZ);

        TrainSavedData data = TrainSavedData.get(level);
        data.setTrackBounds(originX, trackBedY, minZ, maxZ);
        data.setAutoExtendTrack(true);
        data.setThrottleLevel(0);
        data.setBrakeEngaged(true);
        data.setCurrentSpeed(0.0);
        data.setCoalTicks(TrainConstants.STARTER_COAL_TICKS);
        data.initializeEngineOff();

        int actualMinX = Integer.MAX_VALUE;
        int actualMinY = Integer.MAX_VALUE;
        int actualMinZ = Integer.MAX_VALUE;
        int actualMaxX = Integer.MIN_VALUE;
        int actualMaxY = Integer.MIN_VALUE;
        int actualMaxZ = Integer.MIN_VALUE;
        for (BlockPos bp : trainBlocks) {
            if (bp.getX() < actualMinX) actualMinX = bp.getX();
            if (bp.getY() < actualMinY) actualMinY = bp.getY();
            if (bp.getZ() < actualMinZ) actualMinZ = bp.getZ();
            if (bp.getX() > actualMaxX) actualMaxX = bp.getX();
            if (bp.getY() > actualMaxY) actualMaxY = bp.getY();
            if (bp.getZ() > actualMaxZ) actualMaxZ = bp.getZ();
        }
        if (actualMinX == Integer.MAX_VALUE) {
            actualMinX = originX + TrainConstants.LOCAL_MIN_X;
            actualMinY = baseY + TrainConstants.LOCAL_MIN_Y;
            actualMinZ = originZ + TrainConstants.LOCAL_MIN_Z;
            actualMaxX = originX + TrainConstants.LOCAL_MAX_X;
            actualMaxY = baseY + TrainConstants.LOCAL_MAX_Y;
            actualMaxZ = originZ + TrainConstants.LOCAL_MAX_Z;
        }

        // 3. Assemble into a real Valkyrien Skies 2 physics ship if VS2 is installed
        BlockPos centerPos = new BlockPos(originX, baseY + 2, originZ + 2);
        ValkyrienSkiesBridge.AssembledShipInfo shipInfo =
                ValkyrienSkiesBridge.isAvailable() ? ValkyrienSkiesBridge.assembleTrain(level, centerPos, trainBlocks) : null;

        boolean assembledWithVS = shipInfo != null;
        if (assembledWithVS) {
            int offsetX = shipInfo.minX() - actualMinX;
            int offsetY = shipInfo.minY() - actualMinY;
            int offsetZ = shipInfo.minZ() - actualMinZ;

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

            // Re-lay crisp continuous iron rails directly under the assembled ship
            layRailsOnly(level, originX, trackBedY, originZ + TrainConstants.LOCAL_MIN_Z - 1, originZ + TrainConstants.LOCAL_MAX_Z + 1);
        } else {
            data.setHasTrain(true);
            data.setShipId(-1L);
            data.setShipOrigin(originX, baseY, originZ);
            data.setShipBounds(
                    actualMinX, actualMinY, actualMinZ,
                    actualMaxX, actualMaxY, actualMaxZ
            );
            data.setRailCenter(originX + 0.5, baseY + 2.5, originZ + 0.5);
        }

        // 4. Spawn the sleeping black cat snugly on the Wagon 2 sofa
        spawnSleepingCat(level, data);

        // 5. Build the cozy Starting Depot platform & stream nearby winter route vignettes
        RouteManager.initForNewTrain(level, originX, trackBedY, originZ);

        TrainManager.broadcastTrainState(level, data);
        TrainPower.sync(level,data);
        BlockPos cabWorld = computeWorldPos(level, data, TrainConstants.CAB_TP_X, TrainConstants.CAB_TP_Y, TrainConstants.CAB_TP_Z);
        return new SpawnResult(assembledWithVS, data.getShipId(), cabWorld);
    }

    public static TrainCatEntity spawnSleepingCat(ServerLevel level, TrainSavedData data) {
        if(!data.hasTrain())return null;
        // Known identity may be unloaded; do not replace it just because getEntity cannot resolve it.
        if(data.getCatUuid()!=null){
            Entity existing=level.getEntity(data.getCatUuid());
            return existing instanceof TrainCatEntity cat&&cat.isAlive()&&cat.isBoundToTrain()?cat:null;
        }
        Vector3d worldPos = TrainManager.localToWorldIfResolved(
                level, data,
                TrainConstants.CAT_LOCAL_X, TrainConstants.CAT_LOCAL_Y, TrainConstants.CAT_LOCAL_Z
        );
        if(worldPos==null||!level.isLoaded(BlockPos.containing(worldPos.x,worldPos.y,worldPos.z)))return null;
        TrainCatEntity cat = ModEntities.TRAIN_CAT.get().create(level);
        if (cat == null) {
            return null;
        }
        cat.moveTo(worldPos.x, worldPos.y, worldPos.z, 90.0F, 0.0F);
        cat.setYHeadRot(90.0F);
        cat.setYBodyRot(90.0F);
        cat.setBoundToTrain(true);
        cat.setPersistenceRequired();
        if(!level.addFreshEntity(cat)){cat.discard();return null;}
        data.setCatUuid(cat.getUUID());
        return cat;
    }

    private static BlockPos computeWorldPos(ServerLevel level, TrainSavedData data, double lx, double ly, double lz) {
        Vector3d w = TrainManager.localToWorld(level, data, lx, ly, lz);
        return BlockPos.containing(w.x, w.y, w.z);
    }

    // ==================== WORLD TRACK GENERATOR (TERRAIN) ====================

    public static void layTrackSegment(ServerLevel level, int originX, int bedY, int zStart, int zEnd, boolean clearCorridor) {
        layTrackSegment(level, originX, bedY, zStart, zEnd, clearCorridor,
                SnowyPlainsChunkGenerator.isSnowyRailsWorld(level));
    }

    // The explicit preset mode also lets headless GameTests exercise this branch in their flat test level.
    static void layTrackSegment(ServerLevel level, int originX, int bedY, int zStart, int zEnd,
                                boolean clearCorridor, boolean flatWorld) {
        // The preset generator already lays the entire railway and its snowy shoulders.
        // Re-running the classic-world bulldozer here carves the generated snow as the
        // train streams forward (particularly visible beyond station 3). Load track chunks
        // normally, then heal only missing rail cells; never rewrite the surrounding terrain.
        if(flatWorld&&originX==0&&bedY==SnowyPlainsChunkGenerator.GROUND_Y){
            for(int cz=Math.floorDiv(zStart,16);cz<=Math.floorDiv(zEnd,16);cz++){
                level.getChunk(Math.floorDiv(originX-2,16),cz);
                level.getChunk(Math.floorDiv(originX+2,16),cz);
            }
            repairLoadedRails(level,originX,bedY,zStart,zEnd);
            return;
        }
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        BlockState stone = Blocks.COBBLESTONE.defaultBlockState();
        BlockState deepslate = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState sleeper = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
        BlockState air = Blocks.AIR.defaultBlockState();

        RouteSavedData route = RouteSavedData.get(level);
        int routeOriginZ = route.isInitialized() ? route.getOriginZ() : 0;
        double bufferStopZ = RouteManager.getBufferStopWorldZ(level);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int z = zStart; z <= zEnd; z++) {
            boolean isSleeper = Math.floorMod(z, 2) == 0;
            // Legacy saves may have deployed this preset off the generator's X=0 railway.
            // Provide supports for those streamed tracks rather than leaving a new river span floating.
            boolean isPillar = (!flatWorld || originX != 0) && Math.floorMod(z, 16) == 0;
            boolean builtStation = RouteManager.isBuiltStationAtZ(level, z);
            // Never overwrite Station 4's end-of-line buffer stop or anything behind it inside the Depot!
            if (builtStation && z >= bufferStopZ) {
                continue;
            }
            // The generated bridge has load-bearing trusses at x = +/-5. Never clear them
            // when the forward track streamer revisits this span.
            boolean isBridge = flatWorld && originX == 0 && bedY == SnowyPlainsChunkGenerator.GROUND_Y
                    && RouteConstants.isBridgeSpanZ(level.getSeed(), z);
            int clearHalf = (builtStation || isBridge) ? 4 : 5;

            for (int dx = -clearHalf; dx <= clearHalf; dx++) {
                int wx = originX + dx;
                if (clearCorridor) {
                    for (int dy = 1; dy <= 9; dy++) {
                        cursor.set(wx, bedY + dy, z);
                        if (!level.getBlockState(cursor).isAir()) {
                            level.setBlock(cursor, air, PLACE_FLAGS);
                        }
                    }
                }

                if (Math.abs(dx) <= 4) {
                    cursor.set(wx, bedY, z);
                    // Preserve handcrafted Station 3 asphalt/timber crossing decks & Station 4 depot track bay!
                    if (!(builtStation && level.getBlockState(cursor).isSolidRender(level, cursor))) {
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
                    }

                    cursor.set(wx, bedY - 1, z);
                    if (level.getBlockState(cursor).isAir() || !level.getBlockState(cursor).getFluidState().isEmpty()) {
                        level.setBlock(cursor, Math.abs(dx) <= 3 ? stone : Blocks.PACKED_ICE.defaultBlockState(), PLACE_FLAGS);
                    }
                }
            }

            if (isPillar) {
                for (int dx : new int[]{-3, 3}) {
                    for (int y = bedY - 2; y >= Math.max(level.getMinBuildHeight(), bedY - 24); y--) {
                        cursor.set(originX + dx, y, z);
                        BlockState existing = level.getBlockState(cursor);
                        if (!existing.isAir() && existing.getFluidState().isEmpty()
                                && !existing.is(Blocks.SNOW) && !existing.is(Blocks.SNOW_BLOCK)
                                && !existing.is(Blocks.ICE) && !existing.is(Blocks.PACKED_ICE)
                                && !existing.is(Blocks.BLUE_ICE)) {
                            break;
                        }
                        level.setBlock(cursor, deepslate, PLACE_FLAGS);
                    }
                }
            }

            level.setBlock(new BlockPos(originX - 2, bedY + 1, z), railNS, PLACE_FLAGS);
            level.setBlock(new BlockPos(originX + 2, bedY + 1, z), railNS, PLACE_FLAGS);

            if (!builtStation && !isBridge && Math.floorMod(z, 3) != 0) {
                level.setBlock(new BlockPos(originX - 4, bedY + 1, z), snow, PLACE_FLAGS);
                level.setBlock(new BlockPos(originX + 4, bedY + 1, z), snow, PLACE_FLAGS);
            }
        }

        // Classic-world vegetation must not grow into the electrical corridor. The custom
        // world already has its own terrain, trees, bridges and power line at chunk generation.
        if (!flatWorld) StationBuilder.decorateTrackCorridorWinter(level, originX, bedY, zStart, zEnd);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, routeOriginZ, zStart, zEnd);
    }

    public static void layRailsOnly(ServerLevel level, int originX, int bedY, int zStart, int zEnd) {
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        for (int z = zStart; z <= zEnd; z++) {
            for (int dx : new int[]{-2, 2}) {
                BlockPos railPos = new BlockPos(originX + dx, bedY + 1, z);
                // Never force-load a chunk and never cut through player blocks: a chunk that is not
                // loaded is left to the normal streaming pass, which lays its rails on arrival.
                if (!level.isLoaded(railPos) || !level.getBlockState(railPos).canBeReplaced()) {
                    continue;
                }
                level.setBlock(railPos, railNS, PLACE_FLAGS);
            }
        }
    }

    /**
     * Heal gaps from older POI generation without loading chunks or rebuilding the trackbed.
     * Only the original gravel/sleeper beds and empty/snow-covered rail cells qualify;
     * player blocks, block entities, other track beds and unsupported gaps are untouched.
     */
    public static int repairLoadedRails(ServerLevel level, int originX, int bedY, int zStart, int zEnd) {
        if (zStart > zEnd || bedY <= level.getMinBuildHeight() || bedY + 1 >= level.getMaxBuildHeight()) return 0;
        BlockState railNS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int repaired = 0;
        for (int chunkZ = Math.floorDiv(zStart, 16); chunkZ <= Math.floorDiv(zEnd, 16); chunkZ++) {
            int from = Math.max(zStart, chunkZ * 16);
            int to = Math.min(zEnd, chunkZ * 16 + 15);
            for (int x : new int[]{originX - 2, originX + 2}) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(Math.floorDiv(x, 16), chunkZ);
                if (chunk == null) continue;
                for (int z = from; z <= to; z++) {
                    BlockState bed = chunk.getBlockState(p.set(x, bedY, z));
                    if (!(bed.is(Blocks.GRAVEL) || bed.is(Blocks.DARK_OAK_PLANKS))) continue;
                    BlockState current = chunk.getBlockState(p.set(x, bedY + 1, z));
                    if (!(current.isAir() || current.is(Blocks.SNOW))) continue;
                    level.setBlock(p, railNS, PLACE_FLAGS);
                    repaired++;
                }
            }
        }
        return repaired;
    }

    // ==================== CUSTOM BLOCK STATE HELPERS ====================

    private static BlockState facing(Block block, Direction dir) {
        return block.defaultBlockState().setValue(TrainDecoBlock.FACING, dir);
    }

    private static BlockState storage(Block block, Direction dir) {
        return block.defaultBlockState().setValue(TrainStorageBlock.FACING, dir);
    }

    private static BlockState ceilingLamp() {
        return ModBlocks.TRAIN_LAMP.get().defaultBlockState()
                .setValue(FlickeringLampBlock.LIT, true)
                .setValue(FlickeringLampBlock.ENABLED, true);
    }

    private static BlockState deskLamp() {
        return ModBlocks.TRAIN_DESK_LAMP.get().defaultBlockState()
                .setValue(FlickeringLampBlock.LIT, true)
                .setValue(FlickeringLampBlock.ENABLED, true);
    }

    private static BlockState window(boolean curtained, Direction exteriorFacing) {
        Block w = curtained ? ModBlocks.TRAIN_WINDOW_CURTAIN.get() : ModBlocks.TRAIN_WINDOW.get();
        return facing(w, exteriorFacing);
    }

    private static void carveDoorwayWithDoor(Builder b, int x, int z, Direction doorFacing) {
        BlockState lower = ModBlocks.TRAIN_DOOR.get().defaultBlockState()
                .setValue(DoorBlock.FACING, doorFacing)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.OPEN, false);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        b.set(x, 2, z, lower);
        b.set(x, 3, z, upper);
    }

    private static void placeBed(Builder b, int footX, int y, int footZ, Direction towardHead, Block bedBlock) {
        BlockState foot = bedBlock.defaultBlockState()
                .setValue(TrainBedBlock.FACING, towardHead)
                .setValue(TrainBedBlock.PART, BedPart.FOOT)
                .setValue(TrainBedBlock.OCCUPIED, false);
        BlockState head = foot.setValue(TrainBedBlock.PART, BedPart.HEAD);
        b.set(footX, y, footZ, foot);
        b.set(footX + towardHead.getStepX(), y, footZ + towardHead.getStepZ(), head);
    }

    // ==================== WAGON SHELL & BOGIE HELPERS (0 VANILLA BLOCKS!) ====================

    private static void buildCarriageShell(
            Builder b,
            int zMin,
            int zMax,
            Block hullLowerBlock,
            Block hullUpperBlock,
            BlockState floorState,
            boolean runnerCarpet,
            boolean curtainedWindows,
            int[] wheelZs,
            int[] ventZs
    ) {
        BlockState chassis = ModBlocks.HULL_CHASSIS.get().defaultBlockState();
        BlockState pillar = ModBlocks.HULL_PILLAR.get().defaultBlockState();
        BlockState woodBeam = ModBlocks.HULL_WOOD_BEAM.get().defaultBlockState();
        BlockState woodPanel = ModBlocks.HULL_WOOD_PANEL.get().defaultBlockState();
        BlockState brass = ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState();
        BlockState roof = ModBlocks.HULL_ROOF.get().defaultBlockState();
        BlockState roofSnow = ModBlocks.HULL_ROOF_SNOW.get().defaultBlockState();
        BlockState ceilingSlab = ModBlocks.HULL_CEILING_SLAB.get().defaultBlockState();
        BlockState runner = facing(ModBlocks.HULL_RUNNER_CARPET.get(), Direction.NORTH);

        // Undercarriage spine (dy=0)
        for (int z = zMin; z <= zMax; z++) {
            b.set(-1, 0, z, chassis);
            b.set(0, 0, z, chassis);
            b.set(1, 0, z, chassis);
        }

        // Heavy 3D crimson-spoked Soviet railway wheelsets (x = -2 and +2, dy=0)
        for (int wz : wheelZs) {
            b.set(-2, 0, wz, facing(ModBlocks.TRAIN_WHEEL.get(), Direction.WEST));
            b.set(2, 0, wz, facing(ModBlocks.TRAIN_WHEEL.get(), Direction.EAST));
        }

        // Floor (dy=1): brass corner kick-plates, dark riveted skirt, custom interior floorboards
        for (int z = zMin; z <= zMax; z++) {
            boolean end = (z == zMin || z == zMax);
            b.set(-3, 1, z, end ? brass : chassis);
            b.set(3, 1, z, end ? brass : chassis);
            for (int x = -2; x <= 2; x++) {
                b.set(x, 1, z, floorState);
            }
            if (runnerCarpet && z > zMin && z < zMax) {
                b.set(0, 2, z, runner);
            }
        }

        // Dual-faced side walls (x = -3 exterior WEST, x = +3 exterior EAST, dy = 2..4)
        for (int z = zMin; z <= zMax; z++) {
            boolean endWall = (z == zMin || z == zMax);
            boolean isPillar = endWall || Math.floorMod(z - zMin, 3) == 0;
            for (int side : new int[]{-3, 3}) {
                Direction outDir = side < 0 ? Direction.WEST : Direction.EAST;
                b.set(side, 2, z, isPillar ? pillar : facing(hullLowerBlock, outDir));
                b.set(side, 3, z, isPillar ? pillar : window(curtainedWindows, outDir));
                b.set(side, 4, z, isPillar ? brass : facing(hullUpperBlock, outDir));
            }
        }

        // Front & back bulkheads (z = zMin faces NORTH outward, z = zMax faces SOUTH outward)
        for (int bz : new int[]{zMin, zMax}) {
            Direction outDir = bz == zMin ? Direction.NORTH : Direction.SOUTH;
            for (int x = -2; x <= 2; x++) {
                b.set(x, 2, bz, Math.abs(x) == 2 ? facing(hullLowerBlock, outDir) : woodBeam);
                b.set(x, 3, bz, Math.abs(x) == 2 ? facing(hullLowerBlock, outDir) : woodPanel);
                b.set(x, 4, bz, facing(hullUpperBlock, outDir));
            }
        }

        // Vaulted insulated Soviet beadboard ceiling (dy=5), icicle eaves, arched snowy roof (dy=6)
        for (int z = zMin; z <= zMax; z++) {
            b.set(-3, 5, z, facing(ModBlocks.HULL_ROOF_EAVE.get(), Direction.WEST));
            b.set(3, 5, z, facing(ModBlocks.HULL_ROOF_EAVE.get(), Direction.EAST));
            for (int x = -2; x <= 2; x++) {
                boolean solidEdge = (Math.abs(x) == 2 || z == zMin || z == zMax);
                b.set(x, 5, z, solidEdge ? roof : ceilingSlab);
            }
            for (int x = -2; x <= 2; x++) {
                b.set(x, 6, z, roofSnow);
            }
        }

        // Iconic Soviet rooftop mushroom exhaust ventilators ("дефлектор ЦАГИ")
        for (int vz : ventZs) {
            b.set(0, 6, vz, facing(ModBlocks.TRAIN_VENT.get(), Direction.NORTH));
        }
    }

    private static void buildGangway(Builder b, int zMin, int zMax) {
        BlockState bellows = ModBlocks.HULL_BELLOWS.get().defaultBlockState();
        BlockState chassis = ModBlocks.HULL_CHASSIS.get().defaultBlockState();
        BlockState coupler = facing(ModBlocks.TRAIN_COUPLER.get(), Direction.NORTH);
        BlockState floor = ModBlocks.HULL_FLOOR_WORKSHOP.get().defaultBlockState();
        BlockState roof = ModBlocks.HULL_CEILING_SLAB.get().defaultBlockState();

        for (int z = zMin; z <= zMax; z++) {
            // SA-3 steel railway coupler drawbar & coiled brake hoses underneath
            b.set(0, 0, z, coupler);
            b.set(-1, 0, z, chassis);
            b.set(1, 0, z, chassis);

            // 3-block wide interior walkway (-1..+1), accordion diaphragm walls at x = +-2
            for (int x = -1; x <= 1; x++) {
                b.set(x, 1, z, floor);
                b.set(x, 5, z, roof);
            }
            for (int side : new int[]{-2, 2}) {
                b.set(side, 1, z, chassis);
                b.set(side, 2, z, bellows);
                b.set(side, 3, z, bellows);
                b.set(side, 4, z, bellows);
                b.set(side, 5, z, chassis);
            }
        }

        // Cold-tambour flickering caged lightbulb (matches TrainConstants.FLICKER_LAMPS!)
        b.set(0, 4, zMin, ceilingLamp());
        // Iconic 3D red emergency brake lever ("СТОП-КРАН") inside every gangway vestibule
        b.set(-1, 3, zMax, facing(ModBlocks.SIGN_STOP_KRAN.get(), Direction.EAST));
    }

    // ==================== LOCOMOTIVE NOSE (z = +26 .. +30) ====================

    private static void buildLocomotiveNose(Builder b) {
        BlockState boiler = ModBlocks.HULL_BOILER.get().defaultBlockState();
        BlockState band = ModBlocks.HULL_BOILER_BAND.get().defaultBlockState();
        BlockState chassis = ModBlocks.HULL_CHASSIS.get().defaultBlockState();
        BlockState brass = ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState();
        BlockState plow = facing(ModBlocks.TRAIN_SNOWPLOW.get(), Direction.SOUTH);
        BlockState headlight = facing(ModBlocks.TRAIN_HEADLIGHT.get(), Direction.SOUTH);
        BlockState stack = facing(ModBlocks.TRAIN_SMOKESTACK.get(), Direction.SOUTH);
        BlockState roofSnow = ModBlocks.HULL_ROOF_SNOW.get().defaultBlockState();

        // Armored steel chassis & twin driving steam wheelsets
        for (int z = 26; z <= 29; z++) {
            for (int x = -2; x <= 2; x++) {
                b.set(x, 1, z, chassis);
            }
            b.set(-1, 0, z, chassis);
            b.set(0, 0, z, chassis);
            b.set(1, 0, z, chassis);
        }
        for (int wz : new int[]{26, 28}) {
            b.set(-2, 0, wz, facing(ModBlocks.TRAIN_WHEEL.get(), Direction.WEST));
            b.set(2, 0, wz, facing(ModBlocks.TRAIN_WHEEL.get(), Direction.EAST));
            b.set(-3, 1, wz, brass);
            b.set(3, 1, wz, brass);
        }
        // Running-board catwalk sides (x = +-3, z = 27, 29)
        for (int z : new int[]{27, 29}) {
            b.set(-3, 1, z, chassis);
            b.set(3, 1, z, chassis);
        }

        // Cylindrical riveted black-iron steam boiler with gleaming brass pressure bands
        for (int z = 26; z <= 29; z++) {
            boolean isBand = (z == 27 || z == 29);
            BlockState shell = isBand ? band : boiler;
            for (int x = -1; x <= 1; x++) {
                b.set(x, 2, z, boiler);
                b.set(x, 3, z, boiler);
                b.set(x, 4, z, shell);
            }
            b.set(-2, 2, z, shell);
            b.set(2, 2, z, shell);
            b.set(-2, 3, z, shell);
            b.set(2, 3, z, shell);
            b.set(-1, 5, z, roofSnow);
            b.set(1, 5, z, roofSnow);
            b.set(0, 5, z, isBand ? band : boiler);
        }

        // Front Soviet hazard-striped wedge cowcatcher snowplow (z = 30)
        for (int x = -2; x <= 2; x++) {
            b.set(x, 0, 30, plow);
        }
        b.set(-2, 1, 30, plow);
        b.set(2, 1, 30, plow);
        b.set(-1, 1, 30, brass);
        b.set(0, 1, 30, facing(ModBlocks.TRAIN_COUPLER.get(), Direction.SOUTH));
        b.set(1, 1, 30, brass);

        // Front boiler faceplate: embossed 3D Soviet Red Star ("МПС") + triple armored amber headlights
        b.set(-1, 2, 30, headlight);
        b.set(1, 2, 30, headlight);
        b.set(0, 2, 30, facing(ModBlocks.HULL_STAR_PLATE.get(), Direction.SOUTH));
        b.set(0, 3, 30, headlight);
        b.set(-1, 3, 30, boiler);
        b.set(1, 3, 30, boiler);
        b.set(0, 4, 30, brass);

        // Tall flared locomotive smokestack (top at y = 7 = LOCAL_MAX_Y / SMOKESTACK_Y!)
        b.set(0, 5, 28, boiler);
        b.set(0, 6, 28, stack);
        b.set(0, 7, 28, stack);

        // Gleaming twin-chime brass steam whistle behind smokestack
        b.set(0, 5, 26, facing(ModBlocks.TRAIN_WHISTLE.get(), Direction.SOUTH));
    }

    // ==================== WAGON 1: ENGINEER'S CAB / "ЛОКОМОТИВ П-47" ====================

    private static void buildWagon1Cab(Builder b) {
        buildCarriageShell(
                b, 17, 25,
                ModBlocks.HULL_CRIMSON.get(),
                ModBlocks.HULL_CRIMSON.get(),
                ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState(),
                true,
                false,
                new int[]{18, 20, 23},
                new int[]{21}
        );

        // Exterior brass-bolted locomotive nameplate plaques ("ЛОКОМОТИВ П-47")
        b.set(-3, 2, 21, facing(ModBlocks.HULL_CRIMSON_SIGN.get(), Direction.WEST));
        b.set(3, 2, 21, facing(ModBlocks.HULL_CRIMSON_SIGN.get(), Direction.EAST));

        // Raised twin narrow front lookout windshields above the boiler shoulders (z = 25, y = 4 -> clear view ahead!)
        b.set(-2, 3, 25, facing(ModBlocks.HULL_CRIMSON.get(), Direction.SOUTH));
        b.set(2, 3, 25, ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState()); // solid ignition backing under left windshield
        b.set(-2, 4, 25, window(false, Direction.SOUTH));
        b.set(2, 4, 25, window(false, Direction.SOUTH));

        // Armored riveted boiler bulkhead center (z = 25)
        BlockState bulkhead = ModBlocks.HULL_BOILER_BULKHEAD.get().defaultBlockState();
        BlockState brass = ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            b.set(x, 2, 25, bulkhead);
            b.set(x, 3, 25, brass);
            b.set(x, 4, 25, bulkhead);
        }

        // === INTERACTIVE ENGINEER CONSOLE (exact preserved contract coords at z = 24) ===
        b.set(TrainConstants.FIREBOX_X, TrainConstants.FIREBOX_Y, TrainConstants.FIREBOX_Z,
                ModBlocks.TRAIN_FIREBOX.get().defaultBlockState()
                        .setValue(TrainFireboxBlock.FACING, Direction.NORTH)
                        .setValue(TrainFireboxBlock.LIT, true));

        b.set(TrainConstants.THROTTLE_X, TrainConstants.THROTTLE_Y, TrainConstants.THROTTLE_Z,
                ModBlocks.THROTTLE_LEVER.get().defaultBlockState()
                        .setValue(ThrottleLeverBlock.FACING, Direction.NORTH)
                        .setValue(ThrottleLeverBlock.STEP, TrainConstants.throttleToBlockStep(0)));
        b.set(TrainConstants.SPEEDOMETER_X, TrainConstants.SPEEDOMETER_Y, TrainConstants.SPEEDOMETER_Z,
                ModBlocks.SPEEDOMETER.get().defaultBlockState()
                        .setValue(TrainGaugeBlock.FACING, Direction.NORTH));

        b.set(TrainConstants.BRAKE_X, TrainConstants.BRAKE_Y, TrainConstants.BRAKE_Z,
                ModBlocks.BRAKE_LEVER.get().defaultBlockState()
                        .setValue(BrakeLeverBlock.FACING, Direction.NORTH)
                        .setValue(BrakeLeverBlock.ENGAGED, true));
        b.set(TrainConstants.COAL_GAUGE_X, TrainConstants.COAL_GAUGE_Y, TrainConstants.COAL_GAUGE_Z,
                ModBlocks.COAL_GAUGE.get().defaultBlockState()
                        .setValue(TrainGaugeBlock.FACING, Direction.NORTH));

        b.set(TrainPower.KEY_X,TrainPower.KEY_Y,TrainPower.KEY_Z,ModBlocks.TRAIN_IGNITION.get().defaultBlockState());
        // Vintage round Soviet railway clock right between Speedometer & Coal Gauge!
        b.set(0, 3, 24, facing(ModBlocks.TRAIN_CLOCK.get(), Direction.NORTH));
        // Flickering cab console lamp directly above firebox
        b.set(0, 4, 24, ceilingLamp());

        // Riveted iron hearth plate directly in front of firebox (no carpet burn hazard!)
        b.set(0, 2, 23, Blocks.AIR.defaultBlockState());
        b.set(0, 1, 23, ModBlocks.HULL_FLOOR_HEARTH.get().defaultBlockState());

        // === EAST SIDE: ENGINEER SEAT, COFFEE TABLE & RETRO TUBE RADIO ===
        b.set(2, 2, 24, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));
        b.set(2, 2, 23, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 3, 23, facing(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.WEST)); // on solid pillar x=3, z=23!
        b.set(2, 2, 21, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        b.set(2, 3, 21, ModBlocks.COFFEE_MUG.get().defaultBlockState()
                .setValue(CoffeeMugBlock.FACING, Direction.WEST));
        b.set(2, 2, 20, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));
        b.set(2, 2, 18, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 3, 18, facing(ModBlocks.TRAIN_RADIO.get(), Direction.WEST));

        // === WEST SIDE: COAL BUNKER, HEAPED COAL, CO-PILOT SEAT & RUSSIAN RULES PLAQUE ===
        b.set(-2, 2, 24, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 2, 23, facing(ModBlocks.TRAIN_COAL_PILE.get(), Direction.EAST));
        b.set(-2, 3, 23, facing(ModBlocks.SIGN_CAB_RULES.get(), Direction.EAST)); // on solid pillar x=-3, z=23!
        // Working 27-slot starter coal bunker at (-2, 2, 22)
        b.set(-2, 2, 22, storage(ModBlocks.TRAIN_COAL_BIN.get(), Direction.EAST));
        b.set(-2, 2, 21, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 2, 20, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));
        b.set(-2, 2, 18, storage(ModBlocks.TRAIN_CRATE.get(), Direction.EAST));
        b.set(-2, 3, 18, facing(ModBlocks.TRAIN_COAT_RACK.get(), Direction.SOUTH)); // ushanka & scarf on rear bulkhead!

        // Overhead cab side luggage shelves & hanging lanterns
        b.set(-2, 4, 21, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.EAST));
        b.set(2, 4, 21, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));
        b.set(-1, 4, 20, ceilingLamp());
        b.set(1, 4, 20, ceilingLamp());

        // Heavy dark-green Soviet boarding tambour doors (left & right, z = 19)
        carveDoorwayWithDoor(b, -3, 19, Direction.EAST);
        carveDoorwayWithDoor(b, 3, 19, Direction.WEST);

        // Functional riveted steel boarding ladders directly beneath BOTH exterior side doors
        BlockState stepBacking = ModBlocks.HULL_CHASSIS.get().defaultBlockState();
        b.set(-3, 0, 19, stepBacking);
        b.set(3, 0, 19, stepBacking);
        BlockState ladderWest = ModBlocks.TRAIN_LADDER.get().defaultBlockState()
                .setValue(TrainLadderBlock.FACING, Direction.WEST);
        BlockState ladderEast = ModBlocks.TRAIN_LADDER.get().defaultBlockState()
                .setValue(TrainLadderBlock.FACING, Direction.EAST);
        b.set(-4, 0, 19, ladderWest);
        b.set(-4, 1, 19, ladderWest);
        b.set(4, 0, 19, ladderEast);
        b.set(4, 1, 19, ladderEast);

        // Rear gangway doorway to Wagon 2 (Kitchen)
        carveDoorwayWithDoor(b, 0, 17, Direction.SOUTH);
        b.set(-1, 3, 17, window(false, Direction.NORTH));
        b.set(1, 3, 17, window(false, Direction.NORTH));
    }

    // ==================== WAGON 2: KITCHEN / "ВАГОН-РЕСТОРАН" & SLEEPING CAT ====================

    private static void buildWagon2Kitchen(Builder b) {
        buildCarriageShell(
                b, 2, 14,
                ModBlocks.HULL_GREEN.get(),
                ModBlocks.HULL_GREEN_STRIPE.get(),
                ModBlocks.HULL_FLOOR_LINOLEUM.get().defaultBlockState(),
                true,
                true,
                new int[]{4, 6, 10, 12},
                new int[]{5, 10}
        );

        // Exterior Soviet railway nameplate plaques ("СЕВЕРНЫЙ ЭКСПРЕСС № 047")
        b.set(-3, 2, 7, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.WEST));
        b.set(3, 2, 7, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.EAST));

        // Solid wood panel directly behind the kitchen sink so faucet mounts naturally
        b.set(-3, 3, 8, facing(ModBlocks.HULL_GREEN.get(), Direction.WEST));

        // Front & rear gangway tambour doors
        carveDoorwayWithDoor(b, 0, 14, Direction.NORTH);
        b.set(-1, 3, 14, window(false, Direction.SOUTH));
        b.set(1, 3, 14, window(false, Direction.SOUTH));
        carveDoorwayWithDoor(b, 0, 2, Direction.SOUTH);
        b.set(-1, 3, 2, window(false, Direction.NORTH));
        b.set(1, 3, 2, window(false, Direction.NORTH));

        // === WEST SIDE: COZY SOVIET DINING-CAR KITCHEN LINE (x = -2) ===
        b.set(-2, 3, 13, facing(ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.NORTH)); // "БЕРЕГИ ТЕПЛО!" poster
        b.set(-2, 2, 12, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));
        b.set(-2, 3, 12, facing(ModBlocks.TRAIN_RADIO.get(), Direction.EAST));
        b.set(-2, 4, 12, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));

        // Cast-iron glowing Soviet "буржуйка" stoves with blue enamel kettle
        b.set(-2, 2, 11, facing(ModBlocks.TRAIN_STOVE.get(), Direction.EAST));
        b.set(-2, 4, 11, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));
        b.set(-2, 2, 10, facing(ModBlocks.TRAIN_COUNTER.get(), Direction.EAST));
        b.set(-2, 3, 10, facing(ModBlocks.TRAIN_BREAD_PLATE.get(), Direction.EAST));
        b.set(-2, 4, 10, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));

        // Butcher-block counter with gleaming 3D brass Tula samovar (interactive!)
        b.set(-2, 2, 9, facing(ModBlocks.TRAIN_COUNTER.get(), Direction.EAST));
        b.set(-2, 3, 9, facing(ModBlocks.TRAIN_SAMOVAR.get(), Direction.EAST));

        // Vintage white-enamel sink with brass faucet
        b.set(-2, 2, 8, facing(ModBlocks.TRAIN_SINK.get(), Direction.EAST));

        // Tea prep counter with iconic Soviet glass cup in silver podstakannik
        b.set(-2, 2, 7, facing(ModBlocks.TRAIN_COUNTER.get(), Direction.EAST));
        b.set(-2, 3, 7, facing(ModBlocks.PODSTAKANNIK.get(), Direction.EAST));

        // Starter food pantry cabinet at (-2, 2, 6) + potted geranium + overhead cupboard
        b.set(-2, 2, 6, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));
        b.set(-2, 3, 6, facing(ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST));
        b.set(-2, 4, 6, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));

        // Wall-mounted dining-car television "ЭЛЕКТРОНИКА 402" above the radiator,
        // between the pantry cupboards — exactly where the reference photo looks.
        b.set(-2, 3, 5, ModBlocks.TRAIN_TV.get().defaultBlockState()
                .setValue(TrainTvBlock.FACING, Direction.EAST)
                .setValue(TrainTvBlock.LIT, false));

        // Ribbed cast-iron radiator & cookbook shelf + green banker's desk lamp
        b.set(-2, 2, 5, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 2, 4, facing(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.EAST));
        b.set(-2, 3, 4, deskLamp());
        b.set(-2, 3, 3, facing(ModBlocks.SIGN_KITCHEN.get(), Direction.SOUTH)); // "ВАГОН-РЕСТОРАН • КИПЯТОК"

        // === EAST SIDE: DINING BOOTH & PLUSH CAT SOFA (x = +2) ===
        b.set(2, 3, 13, facing(ModBlocks.TRAIN_CLOCK.get(), Direction.NORTH));
        b.set(2, 2, 12, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.NORTH));
        b.set(2, 2, 11, ModBlocks.TRAIN_TABLE.get().defaultBlockState());
        b.set(2, 3, 11, ModBlocks.COFFEE_MUG.get().defaultBlockState()
                .setValue(CoffeeMugBlock.FACING, Direction.WEST));
        b.set(2, 2, 10, ModBlocks.TRAIN_CHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.SOUTH));
        b.set(2, 4, 11, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));

        b.set(2, 2, 9, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));

        // EXACT PRESERVED SOFA COORDS for players & sleeping black cat (z = 4..7, cat at z = 6)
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
        b.set(2, 4, 5, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));
        b.set(2, 4, 6, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));

        // Woven wool rug right in front of the sofa
        b.set(1, 2, 5, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.WEST));
        b.set(1, 2, 6, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.WEST));

        // Coat rack with ushanka & scarf on rear bulkhead
        b.set(2, 3, 3, facing(ModBlocks.TRAIN_COAT_RACK.get(), Direction.SOUTH));

        // Flickering overhead Soviet caged ceiling lamps
        b.set(0, 4, 11, ceilingLamp());
        b.set(0, 4, 6, ceilingLamp());
    }

    // ==================== WAGON 3: BEDROOM / "СПАЛЬНЫЙ ВАГОН" + 3x2 WALL CARPETS ====================

    private static void buildWagon3Bedroom(Builder b) {
        buildCarriageShell(
                b, -12, -1,
                ModBlocks.HULL_GREEN.get(),
                ModBlocks.HULL_GREEN_STRIPE.get(),
                ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState(),
                true,
                true,
                new int[]{-10, -8, -4, -3},
                new int[]{-9, -4}
        );

        // Exterior railway plaques clear of the wall carpets (z = -10)
        b.set(-3, 2, -10, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.WEST));
        b.set(3, 2, -10, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.EAST));

        // === ICONIC 3x2 SEAMLESS ORNATE SOVIET WALL CARPETS ("БАБУШКИН КОВЁР") ===
        // West wall (x = -3, facing EAST into bedroom): viewer looking west has LEFT = +Z (-4), RIGHT = -Z (-6)
        for (int row = 0; row <= 1; row++) {
            int y = 2 + row;
            for (int col = 0; col <= 2; col++) {
                int z = -4 - col;
                b.set(-3, y, z, ModBlocks.TRAIN_WALL_CARPET.get().defaultBlockState()
                        .setValue(SovietCarpetBlock.FACING, Direction.EAST)
                        .setValue(SovietCarpetBlock.COL, col)
                        .setValue(SovietCarpetBlock.ROW, row));
            }
        }
        // East wall (x = +3, facing WEST into bedroom): viewer looking east has LEFT = -Z (-6), RIGHT = +Z (-4)
        for (int row = 0; row <= 1; row++) {
            int y = 2 + row;
            for (int col = 0; col <= 2; col++) {
                int z = -6 + col;
                b.set(3, y, z, ModBlocks.TRAIN_WALL_CARPET.get().defaultBlockState()
                        .setValue(SovietCarpetBlock.FACING, Direction.WEST)
                        .setValue(SovietCarpetBlock.COL, col)
                        .setValue(SovietCarpetBlock.ROW, row));
            }
        }

        // Gangway tambour doors
        carveDoorwayWithDoor(b, 0, -1, Direction.NORTH);
        b.set(-1, 3, -1, window(false, Direction.SOUTH));
        b.set(1, 3, -1, window(false, Direction.SOUTH));
        carveDoorwayWithDoor(b, 0, -12, Direction.SOUTH);
        b.set(-1, 3, -12, window(false, Direction.NORTH));
        b.set(1, 3, -12, window(false, Direction.NORTH));

        // === PLAYER 1 BERTH (West side — burgundy-gold plaid Soviet berth) ===
        placeBed(b, -2, 2, -5, Direction.SOUTH, ModBlocks.TRAIN_BED_RED.get());
        b.set(-2, 2, -6, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 2, -3, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.EAST));
        b.set(-2, 3, -3, deskLamp());
        b.set(-2, 2, -2, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 3, -2, facing(ModBlocks.SIGN_BEDROOM.get(), Direction.NORTH)); // "СПАЛЬНЫЙ ВАГОН • ТИШИНА"
        b.set(-2, 4, -4, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.EAST));

        // Wardrobe & bookshelf alcove
        b.set(-2, 2, -8, storage(ModBlocks.TRAIN_CRATE.get(), Direction.EAST));
        b.set(-2, 4, -8, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.EAST));
        b.set(-2, 2, -9, storage(ModBlocks.TRAIN_KITCHEN_CABINET.get(), Direction.EAST));
        b.set(-2, 3, -9, facing(ModBlocks.TRAIN_POTTED_PLANT.get(), Direction.EAST));
        b.set(-2, 4, -9, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.EAST));
        b.set(-2, 2, -10, facing(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.EAST));
        b.set(-2, 3, -10, facing(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.EAST));
        b.set(-2, 3, -11, facing(ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.SOUTH)); // "БЕРЕГИ ТЕПЛО!"

        // === PLAYER 2 BERTH (East side — arctic-blue plaid Soviet berth) ===
        placeBed(b, 2, 2, -5, Direction.SOUTH, ModBlocks.TRAIN_BED_BLUE.get());
        b.set(2, 2, -6, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));
        b.set(2, 2, -3, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 3, -3, deskLamp());
        b.set(2, 2, -2, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));
        b.set(2, 3, -2, facing(ModBlocks.SIGN_ROUTE_MAP.get(), Direction.NORTH));
        b.set(2, 4, -4, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));

        // Wardrobe & bookshelf alcove
        b.set(2, 2, -8, storage(ModBlocks.TRAIN_CRATE.get(), Direction.WEST));
        b.set(2, 4, -8, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));
        b.set(2, 2, -9, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 3, -9, facing(ModBlocks.PODSTAKANNIK.get(), Direction.WEST));
        b.set(2, 4, -9, facing(ModBlocks.TRAIN_LUGGAGE_RACK.get(), Direction.WEST));
        b.set(2, 2, -10, facing(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        b.set(2, 3, -10, facing(ModBlocks.TRAIN_BOOKSHELF.get(), Direction.WEST));
        b.set(2, 3, -11, facing(ModBlocks.TRAIN_COAT_RACK.get(), Direction.SOUTH));

        // Carved walnut & brass Soviet coupe arch divider (z = -7)
        b.set(-2, 2, -7, facing(ModBlocks.TRAIN_PARTITION.get(), Direction.NORTH));
        b.set(-2, 3, -7, facing(ModBlocks.TRAIN_PARTITION.get(), Direction.NORTH));
        b.set(-2, 4, -7, facing(ModBlocks.TRAIN_PARTITION_TOP.get(), Direction.NORTH));
        b.set(-1, 4, -7, facing(ModBlocks.TRAIN_PARTITION_TOP.get(), Direction.NORTH));
        b.set(2, 2, -7, facing(ModBlocks.TRAIN_PARTITION.get(), Direction.NORTH));
        b.set(2, 3, -7, facing(ModBlocks.TRAIN_PARTITION.get(), Direction.NORTH));
        b.set(2, 4, -7, facing(ModBlocks.TRAIN_PARTITION_TOP.get(), Direction.NORTH));
        b.set(1, 4, -7, facing(ModBlocks.TRAIN_PARTITION_TOP.get(), Direction.NORTH));

        // Soft woven bedside rugs along both berths
        b.set(-1, 2, -5, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.EAST));
        b.set(-1, 2, -4, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.EAST));
        b.set(1, 2, -5, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.WEST));
        b.set(1, 2, -4, facing(ModBlocks.HULL_BEDSIDE_RUG.get(), Direction.WEST));

        // Flickering caged sleeper lamps
        b.set(0, 4, -5, ceilingLamp());
        b.set(0, 4, -10, ceilingLamp());
    }

    // ==================== WAGON 4: WORKSHOP / "МАСТЕРСКАЯ" & SNOWY REAR BALCONY ====================

    static void buildWagon4Workshop(Builder b) {
        buildCarriageShell(
                b, -25, -15,
                ModBlocks.HULL_GREEN.get(),
                ModBlocks.HULL_GREEN_STRIPE.get(),
                ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState(),
                false,
                false,
                new int[]{-24, -22, -18, -16},
                new int[]{-22, -18}
        );

        // Exterior plaques
        b.set(-3, 2, -20, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.WEST));
        b.set(3, 2, -20, facing(ModBlocks.HULL_GREEN_SIGN.get(), Direction.EAST));

        // Industrial checkered diamond-plate walkway down the workshop center
        BlockState steelFloor = ModBlocks.HULL_FLOOR_WORKSHOP.get().defaultBlockState();
        for (int z = -24; z <= -16; z++) {
            b.set(0, 1, z, steelFloor);
        }

        // Gangway tambour door from Bedroom (z = -15)
        carveDoorwayWithDoor(b, 0, -15, Direction.NORTH);
        b.set(-1, 3, -15, window(false, Direction.SOUTH));
        b.set(1, 3, -15, window(false, Direction.SOUTH));

        // Rear exit tambour door onto open observation balcony (z = -25)
        carveDoorwayWithDoor(b, 0, -25, Direction.SOUTH);
        b.set(-1, 3, -25, window(false, Direction.NORTH));
        b.set(1, 3, -25, window(false, Direction.NORTH));
        // Illuminated green enamel Soviet "ВЫХОД" sign above the rear exit door!
        b.set(0, 4, -24, facing(ModBlocks.SIGN_EXIT.get(), Direction.SOUTH));

        // === WEST SIDE: PROGRESSION WORKBENCH, TAILOR STATION, TOOLBOX & VISE ===
        b.set(-2, 3, -16, facing(ModBlocks.SIGN_WORKSHOP.get(), Direction.NORTH)); // "МАСТЕРСКАЯ • НЕ ВЛЕЗАЙ!"
        b.set(-2, 2, -17, ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState()
                .setValue(TrainWorkbenchBlock.FACING, Direction.EAST));
        b.set(-2, 4, -17, storage(ModBlocks.TRAIN_CRATE.get(), Direction.EAST));
        b.set(-2, 2, -18, ModBlocks.TAILOR_STATION.get().defaultBlockState()
                .setValue(TailorStationBlock.FACING, Direction.EAST));
        b.set(-2, 4, -18, storage(ModBlocks.TRAIN_CRATE.get(), Direction.EAST));
        b.set(-2, 2, -19, facing(ModBlocks.TRAIN_COUNTER.get(), Direction.EAST));
        b.set(-2, 3, -19, facing(ModBlocks.TRAIN_TOOLBOX.get(), Direction.EAST));

        // Solid tool-rack pillar section at z = -19? Check pillar schedule: zMin=-25 -> pillars at -25,-22,-19,-16
        b.set(-3, 3, -20, facing(ModBlocks.HULL_GREEN.get(), Direction.WEST));
        b.set(-2, 2, -20, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.EAST));
        b.set(-2, 3, -20, facing(ModBlocks.TRAIN_TOOL_RACK.get(), Direction.EAST));

        b.set(-2, 2, -21, facing(ModBlocks.TRAIN_VICE.get(), Direction.EAST));
        b.set(-2, 2, -22, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.EAST));
        b.set(-2, 3, -22, facing(ModBlocks.TRAIN_RADIO.get(), Direction.EAST));
        b.set(-2, 2, -23, storage(ModBlocks.TRAIN_CRATE.get(), Direction.EAST));
        b.set(-2, 3, -24, facing(ModBlocks.SIGN_STOP_KRAN.get(), Direction.SOUTH));

        // === EAST SIDE: FORGE, COAL BIN, TOOL RACK & WORKING STORAGE CRATES ===
        b.set(2, 3, -16, facing(ModBlocks.TRAIN_CLOCK.get(), Direction.NORTH));
        b.set(2, 2, -17, facing(ModBlocks.TRAIN_FORGE.get(), Direction.WEST));
        b.set(2, 2, -18, storage(ModBlocks.TRAIN_COAL_BIN.get(), Direction.WEST));
        b.set(2, 2, -19, facing(ModBlocks.TRAIN_COUNTER.get(), Direction.WEST));
        b.set(2, 3, -19, deskLamp());

        b.set(3, 3, -20, facing(ModBlocks.HULL_GREEN.get(), Direction.EAST));
        b.set(2, 2, -20, facing(ModBlocks.TRAIN_RADIATOR.get(), Direction.WEST));
        b.set(2, 3, -20, facing(ModBlocks.TRAIN_TOOL_RACK.get(), Direction.WEST));

        b.set(2, 2, -21, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 2, -22, storage(ModBlocks.TRAIN_LOCKER.get(), Direction.WEST));
        b.set(2, 4, -21, storage(ModBlocks.TRAIN_CRATE.get(), Direction.WEST));
        b.set(2, 4, -22, storage(ModBlocks.TRAIN_CRATE.get(), Direction.WEST));
        // Starter workshop supply crate at (+2, 2, -23)
        b.set(2, 2, -23, storage(ModBlocks.TRAIN_CRATE.get(), Direction.WEST));
        b.set(2, 3, -24, facing(ModBlocks.TRAIN_COAT_RACK.get(), Direction.SOUTH));

        // Flickering caged workshop lamps
        b.set(0, 4, -18, ceilingLamp());
        b.set(0, 4, -22, ceilingLamp());

        // === OPEN SNOWY REAR OBSERVATION BALCONY (z = -27 .. -26, outside cozy aura!) ===
        BlockState deck = ModBlocks.HULL_FLOOR_WOOD.get().defaultBlockState();
        BlockState brass = ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState();
        BlockState chassis = ModBlocks.HULL_CHASSIS.get().defaultBlockState();
        // Icicles end at the top of their block. A top-half ceiling slab one block
        // above leaves a visible half-block air gap, so use the matching full roof here.
        BlockState roofAwning = ModBlocks.HULL_ROOF.get().defaultBlockState();
        BlockState roofSnow = ModBlocks.HULL_ROOF_SNOW.get().defaultBlockState();

        for (int z = -27; z <= -26; z++) {
            b.set(-1, 0, z, chassis);
            b.set(0, 0, z, z == -27 ? facing(ModBlocks.TRAIN_COUPLER.get(), Direction.NORTH) : chassis);
            b.set(1, 0, z, chassis);
            for (int x = -3; x <= 3; x++) {
                b.set(x, 1, z, Math.abs(x) == 3 ? brass : deck);
            }
        }
        // Side & rear riveted dark-iron balcony handrails (center gate opening at x=0 for boarding ladder!)
        b.set(-3, 2, -26, facing(ModBlocks.TRAIN_RAILING.get(), Direction.WEST));
        b.set(3, 2, -26, facing(ModBlocks.TRAIN_RAILING.get(), Direction.EAST));
        for (int x = -2; x <= 2; x++) {
            if (x == 0) {
                continue;
            }
            b.set(x, 2, -27, facing(ModBlocks.TRAIN_RAILING.get(), Direction.NORTH));
        }
        // Functional rear boarding ladder from ground up onto the open rear balcony
        BlockState ladderNorth = ModBlocks.TRAIN_LADDER.get().defaultBlockState()
                .setValue(TrainLadderBlock.FACING, Direction.NORTH);
        b.set(0, 0, -28, ladderNorth);
        b.set(0, 1, -28, ladderNorth);
        b.set(-3, 2, -27, facing(ModBlocks.TRAIN_RAILING_CORNER.get(), Direction.NORTH));
        b.set(3, 2, -27, facing(ModBlocks.TRAIN_RAILING_CORNER.get(), Direction.EAST));
        // Twin glowing ruby-red Soviet railway marker taillights
        b.set(-3, 3, -27, facing(ModBlocks.TRAIN_TAILLIGHT.get(), Direction.NORTH));
        b.set(3, 3, -27, facing(ModBlocks.TRAIN_TAILLIGHT.get(), Direction.NORTH));

        // Overhang snowy awning + delicate hanging icicles along corners
        for (int x = -3; x <= 3; x++) {
            b.set(x, 5, -26, roofAwning);
            if (Math.abs(x) <= 2) {
                b.set(x, 6, -26, roofSnow);
            }
        }
        b.set(-3, 4, -26, facing(ModBlocks.TRAIN_ICICLES.get(), Direction.SOUTH));
        b.set(-2, 4, -26, facing(ModBlocks.TRAIN_ICICLES.get(), Direction.SOUTH));
        b.set(2, 4, -26, facing(ModBlocks.TRAIN_ICICLES.get(), Direction.SOUTH));
        b.set(3, 4, -26, facing(ModBlocks.TRAIN_ICICLES.get(), Direction.SOUTH));
    }

    private static void stockStarterContainers(ServerLevel level, int ox, int by, int oz) {
        // Cab coal bunker bin: starter coal + high-grade train coal
        putItems(level, new BlockPos(ox - 2, by + 2, oz + 22),
                new ItemStack(ModItems.TRAIN_COAL.get(), 8),
                new ItemStack(Items.COAL, 24),
                new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                new ItemStack(Items.CHARCOAL, 12)
        );

        // Kitchen pantry cabinet: cozy winter travel provisions + starter bandages
        putItems(level, new BlockPos(ox - 2, by + 2, oz + 6),
                new ItemStack(Items.BREAD, 16),
                new ItemStack(Items.COOKED_BEEF, 8),
                new ItemStack(Items.BAKED_POTATO, 12),
                new ItemStack(Items.COOKIE, 16),
                new ItemStack(ModItems.BANDAGE.get(), 4)
        );

        // Workshop supply crate: starter iron, wood & emergency crowbar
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

    static final class Builder {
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
