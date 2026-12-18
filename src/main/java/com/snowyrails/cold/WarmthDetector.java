package com.snowyrails.cold;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.world.RouteManager;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.Tags;

/**
 * Determines whether a player is currently in a warm / cozy place:
 * 1. Custom cozy zone (hook for future train wagons).
 * 2. Near an active heat source (campfire, lit furnace, fire, lava, magma, or close lantern).
 * 3. Inside an enclosed indoor shelter (sealed walls, roof, glass windows, closed doors/trapdoors).
 */
public final class WarmthDetector {
    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(
            Registries.BLOCK,
            new ResourceLocation(SnowyRailsMod.MOD_ID, "heat_sources")
    );

    public static final TagKey<Block> MILD_HEAT_SOURCES = TagKey.create(
            Registries.BLOCK,
            new ResourceLocation(SnowyRailsMod.MOD_ID, "mild_heat_sources")
    );

    private static final int HEAT_SCAN_XZ = 5;
    private static final int HEAT_SCAN_DOWN = 3;
    private static final int HEAT_SCAN_UP = 4;
    private static final double STRONG_HEAT_DIST_SQR = 5.0 * 5.0;
    private static final double MILD_HEAT_DIST_SQR = 2.5 * 2.5;

    private static final int MAX_ROOF_HEIGHT = 12;
    private static final int INDOOR_BFS_MAX_CELLS = 384;
    private static final int INDOOR_BFS_RADIUS_XZ = 12;
    private static final int INDOOR_BFS_DOWN = 3;
    private static final int INDOOR_BFS_UP = 10;

    private WarmthDetector() {
    }

    public static CozyReason detectCozyReason(ServerPlayer player) {
        ServerLevel level = player.serverLevel();

        if(com.snowyrails.train.TrainManager.isPlayerInsideTrain(player,level)){
            var train=com.snowyrails.train.TrainSavedData.get(level);
            // Resolve train membership once: do not ask the registry to repeat a mutable VS lookup.
            if(!train.isEngineRunning())return train.coolingTicks(level.getGameTime())>0?CozyReason.TRAIN_COOLING:CozyReason.NONE;
            return CozyReason.TRAIN_AURA;
        }
        if (CozyZoneRegistry.isInsideCozyZone(player, level)) {
            return CozyReason.TRAIN_AURA;
        }

        // An unpowered mansion is a timed cold zone, even though geometrically enclosed.
        // Train aura above remains a safe escape and is deliberately not overridden.
        if (com.snowyrails.world.StartingMansion.contains(com.snowyrails.world.RouteSavedData.get(level),player.blockPosition())
                &&com.snowyrails.world.StartingMansion.lightsOff(level)) {
            return com.snowyrails.world.StartingMansion.coolingTicks(level,player.blockPosition())>0
                    ?CozyReason.MANSION_COOLING:CozyReason.NONE;
        }

        if(com.snowyrails.world.StartingMansion.isSheltered(level,player.blockPosition()))return CozyReason.INDOORS;

        if (isNearHeatSource(level, player)) {
            return CozyReason.HEAT_SOURCE;
        }

        // Inhabited warm survivor houses welcome travelers inside to thaw out safely
        if (RouteManager.isPlayerInWarmShelter(player, level)) {
            return CozyReason.INDOORS;
        }

        // Abandoned stations & grim POIs have broken windows and no heating — only lit 30s campfires warm them!
        if (!RouteManager.isPlayerInColdRuin(player, level) && isIndoors(level, player)) {
            return CozyReason.INDOORS;
        }

        return CozyReason.NONE;
    }

    private static boolean isNearHeatSource(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        double px = player.getX();
        double py = player.getY() + player.getBbHeight() * 0.5;
        double pz = player.getZ();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -HEAT_SCAN_DOWN; dy <= HEAT_SCAN_UP; dy++) {
            int y = origin.getY() + dy;
            if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
                continue;
            }
            for (int dx = -HEAT_SCAN_XZ; dx <= HEAT_SCAN_XZ; dx++) {
                for (int dz = -HEAT_SCAN_XZ; dz <= HEAT_SCAN_XZ; dz++) {
                    cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }

                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }

                    boolean strong = state.is(HEAT_SOURCES);
                    boolean mild = !strong && state.is(MILD_HEAT_SOURCES);
                    if (!strong && !mild) {
                        continue;
                    }

                    if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
                        continue;
                    }

                    double distSqr = distanceSqrToBlockCenter(px, py, pz, cursor);
                    if (strong && distSqr <= STRONG_HEAT_DIST_SQR) {
                        return true;
                    }
                    if (mild && distSqr <= MILD_HEAT_DIST_SQR) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static double distanceSqrToBlockCenter(double x, double y, double z, BlockPos pos) {
        double dx = (pos.getX() + 0.5) - x;
        double dy = (pos.getY() + 0.5) - y;
        double dz = (pos.getZ() + 0.5) - z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static boolean isIndoors(ServerLevel level, ServerPlayer player) {
        BlockPos start = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        if (!level.isLoaded(start)) {
            return false;
        }
        if (isInsulatingBlock(level, start, level.getBlockState(start))) {
            start = player.blockPosition();
        }

        // Must have an actual insulating roof within MAX_ROOF_HEIGHT blocks above the player.
        if (!hasRoofOverhead(level, start)) {
            return false;
        }

        if (isExposedToOutdoorSky(level, start.getX(), start.getY(), start.getZ())) {
            return false;
        }

        int startX = start.getX();
        int startY = start.getY();
        int startZ = start.getZ();

        LongOpenHashSet visited = new LongOpenHashSet(128);
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue(128);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        long startKey = start.asLong();
        visited.add(startKey);
        queue.enqueue(startKey);

        while (!queue.isEmpty() && visited.size() < INDOOR_BFS_MAX_CELLS) {
            long packed = queue.dequeueLong();
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);

            for (Direction dir : Direction.values()) {
                int nx = x + dir.getStepX();
                int ny = y + dir.getStepY();
                int nz = z + dir.getStepZ();

                if (Math.abs(nx - startX) > INDOOR_BFS_RADIUS_XZ
                        || Math.abs(nz - startZ) > INDOOR_BFS_RADIUS_XZ
                        || ny < startY - INDOOR_BFS_DOWN
                        || ny > startY + INDOOR_BFS_UP
                        || ny < level.getMinBuildHeight()
                        || ny >= level.getMaxBuildHeight()) {
                    continue;
                }

                long nextKey = BlockPos.asLong(nx, ny, nz);
                if (visited.contains(nextKey)) {
                    continue;
                }

                cursor.set(nx, ny, nz);
                if (!level.isLoaded(cursor)) {
                    continue;
                }

                BlockState state = level.getBlockState(cursor);
                if (isInsulatingBlock(level, cursor, state)) {
                    continue;
                }

                // Air leaked directly to outdoor sky -> drafty / not enclosed.
                if (isExposedToOutdoorSky(level, nx, ny, nz)) {
                    return false;
                }

                visited.add(nextKey);
                queue.enqueue(nextKey);
            }
        }

        return true;
    }

    private static boolean hasRoofOverhead(ServerLevel level, BlockPos start) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int maxY = Math.min(level.getMaxBuildHeight() - 1, start.getY() + MAX_ROOF_HEIGHT);
        for (int y = start.getY() + 1; y <= maxY; y++) {
            cursor.set(start.getX(), y, start.getZ());
            if (isInsulatingBlock(level, cursor, level.getBlockState(cursor))) {
                return true;
            }
        }
        return false;
    }

    /**
     * MOTION_BLOCKING_NO_LEAVES treats solid blocks and glass as roof blocks while ignoring leaves.
     */
    private static boolean isExposedToOutdoorSky(ServerLevel level, int x, int y, int z) {
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return y >= surfaceY;
    }

    private static boolean isInsulatingBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES)) {
            return false;
        }
        if (state.getBlock() instanceof DoorBlock) {
            return !state.getValue(DoorBlock.OPEN);
        }
        if (state.getBlock() instanceof TrapDoorBlock) {
            return !state.getValue(TrapDoorBlock.OPEN);
        }
        if (state.is(Tags.Blocks.GLASS) || state.is(Tags.Blocks.GLASS_PANES)) {
            return true;
        }
        if (state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock) {
            return true;
        }
        return state.isCollisionShapeFullBlock(level, pos);
    }
}
