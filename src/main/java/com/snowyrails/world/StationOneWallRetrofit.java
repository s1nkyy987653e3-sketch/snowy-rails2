package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * A narrowly scoped, one-time upgrade for the two 14-storey Station 1 layouts.
 * Only intact generated three-block brick strips between plaster neighbours are
 * replaced. Nothing is rebuilt, and absent chunks and modified columns are left
 * alone. Vanilla bricks placed in exactly the same pattern cannot be distinguished
 * from the original structure; see the save-compatibility notes in the README.
 */
final class StationOneWallRetrofit {
    private static final int FIRST_X = 46, LAST_X = 56;
    private static final int[] PARTITIONS = {-10, 0, 10};
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Layout(int base, int period) { }

    private StationOneWallRetrofit() { }

    static void applyNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        int stationZ = route.getOriginZ() + RouteConstants.STATION_SPACING;
        if (!route.isInitialized() || !route.isStationBuilt(1) || route.areStationOneWallsChecked()
                || Math.abs(anchorZ - stationZ) > 160.0D) {
            return;
        }
        int ox = route.getOriginX();
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        Layout layout = recognizedLayout(route, ox, by, stationZ);
        if (layout == null) {
            // Four-storey stations and unrecognised structures must never be modified.
            route.markStationOneWallsChecked();
            return;
        }
        for (int x = FIRST_X; x <= LAST_X; x++) {
            int wx = ox + x;
            for (int section = 0; section < PARTITIONS.length; section++) {
                int column = (x - FIRST_X) * PARTITIONS.length + section;
                if (route.isStationOneWallColumnChecked(column)) continue;
                int relativeZ = PARTITIONS[section], wz = stationZ + relativeZ;
                LevelChunk center = loaded(level, wx, wz);
                LevelChunk left = x > FIRST_X ? loaded(level, wx - 1, wz) : null;
                LevelChunk right = x < LAST_X ? loaded(level, wx + 1, wz) : null;
                if (center == null || (x > FIRST_X && left == null) || (x < LAST_X && right == null)) {
                    continue; // Never load or generate a chunk just to perform the upgrade.
                }
                for (int floor = 0; floor < StationOneDistrict.FLOORS; floor++) {
                    if (Math.floorMod(x + floor, layout.period()) != 0) continue;
                    int fy = by + layout.base() + floor * StationOneDistrict.FLOOR_HEIGHT;
                    replaceIntactStrip(level, center, left, right, x, wx, fy, relativeZ, wz, floor);
                }
                // A blocked or edited strip is deliberately skipped, not retried later.
                route.markStationOneWallColumnChecked(column);
            }
        }
    }

    private static Layout recognizedLayout(RouteSavedData route, int ox, int by, int sz) {
        // These exact cold-ruin boxes were recorded by the 0.12.0 and 0.12.1 builders.
        // Matching them avoids applying the brick pattern to older four-storey stations
        // or to an unrelated building near the railway.
        if (route.getColdRuins().contains(districtBox(ox, by, sz, 0))) return new Layout(0, 11);
        if (route.getColdRuins().contains(districtBox(ox, by, sz, -3))) return new Layout(-3, 6);
        return null;
    }

    private static ShelterBox districtBox(int ox, int by, int sz, int base) {
        return new ShelterBox(ox + StationOneDistrict.X_FRONT, by + base + 1, sz + StationOneDistrict.Z_FRONT,
                ox + StationOneDistrict.X_BACK, by + base + StationOneDistrict.FLOORS * StationOneDistrict.FLOOR_HEIGHT + 3,
                sz + StationOneDistrict.Z_BACK);
    }

    private static LevelChunk loaded(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
    }

    private static void replaceIntactStrip(ServerLevel level, LevelChunk center, LevelChunk left, LevelChunk right,
                                           int relativeX, int wx, int fy, int relativeZ, int wz, int floor) {
        if (fy + 1 < level.getMinBuildHeight() || fy + 3 >= level.getMaxBuildHeight()) return;
        // Require the complete three-high original strip and its original plaster
        // neighbours. This intentionally skips walls that players have edited.
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos pos = new BlockPos(wx, fy + dy, wz);
            BlockState state = center.getBlockState(pos);
            if (!state.is(Blocks.CRACKED_STONE_BRICKS) || state.hasBlockEntity()
                    || level.getBlockEntity(pos) != null
                    || (left != null && !isPlaster(left.getBlockState(pos.west())))
                    || (right != null && !isPlaster(right.getBlockState(pos.east())))) {
                return;
            }
        }
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos pos = new BlockPos(wx, fy + dy, wz);
            level.setBlock(pos, StationOneDistrict.interior(floor, relativeX, dy, relativeZ), FLAGS);
        }
    }

    private static boolean isPlaster(BlockState state) {
        return state.is(ModBlocks.DISTRICT_PLASTER.get())
                || state.is(ModBlocks.DISTRICT_PLASTER_PLAIN.get())
                || state.is(ModBlocks.DISTRICT_PLASTER_PEELING.get());
    }
}
