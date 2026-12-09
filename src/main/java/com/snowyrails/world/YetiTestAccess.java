package com.snowyrails.world;

import com.snowyrails.entity.YetiBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thin, package-visible bridge for Forge GameTests: lets the headless tests build and tear down
 * the yeti encounter without exposing the internals to gameplay code.
 */
public final class YetiTestAccess {

    private YetiTestAccess() {
    }

    public static void buildDrift(ServerLevel level, RouteSavedData route) {
        YetiEncounter.buildDrift(level, route, false);
    }

    public static boolean isDriftMissing(ServerLevel level, RouteSavedData route) {
        return YetiEncounter.isDriftMissing(level, route);
    }

    public static boolean isTrackBlocked(ServerLevel level, RouteSavedData route, double frontZ) {
        return YetiEncounter.isTrackBlocked(level, route, frontZ);
    }

    public static YetiBossEntity spawnGuardian(ServerLevel level, RouteSavedData route) {
        YetiEncounter.spawnGuardianForTests(level, route);
        return YetiEncounter.findGuardian(level, route);
    }

    public static void defeatGuardian(ServerLevel level, RouteSavedData route) {
        YetiBossEntity guardian = YetiEncounter.findGuardian(level, route);
        if (guardian != null) {
            YetiEncounter.onGuardianDefeated(level, route, guardian);
            guardian.discard();
        }
    }

    public static int driftOffset() {
        return YetiEncounter.DRIFT_OFFSET;
    }

    public static void cleanup(ServerLevel level, RouteSavedData route) {
        try {
            var method = YetiEncounter.class.getDeclaredMethod("resetForTests",
                    ServerLevel.class, RouteSavedData.class);
            method.setAccessible(true);
            method.invoke(null, level, route);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot reset the yeti encounter for tests", e);
        }
        YetiEncounter.removeLeftoverDrifts(level, route);
        YetiBossEntity guardian = YetiEncounter.findGuardian(level, route);
        if (guardian != null) {
            guardian.discard();
        }
    }

    /** True when every carried rail block at the drift is gone. */
    public static boolean railsClearAtDrift(ServerLevel level, RouteSavedData route) {
        int ox = route.getOriginX();
        int by = route.getBedY();
        int wz = YetiEncounter.driftWorldZ(route.getOriginZ());
        for (int dz = 0; dz < YetiEncounter.DRIFT_DEPTH; dz++) {
            for (int dx = -2; dx <= 2; dx += 4) {
                BlockPos pos = new BlockPos(ox + dx, by + 1, wz + dz);
                BlockState state = level.getBlockState(pos);
                if (level.getBlockEntity(pos) != null) {
                    return false;
                }
                if (state.is(com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get())) {
                    return false;
                }
                if (state.isAir()) {
                    continue;
                }
                // Snow layers over the rails are acceptable decor, solid snow is not.
                if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.ICE)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void forceBlock(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }
}
