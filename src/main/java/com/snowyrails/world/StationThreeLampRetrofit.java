package com.snowyrails.world;

import com.snowyrails.world.StationBuilder.Canvas;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Upgrade each intact 0.12.4–0.12.6 generated streetlight once, not the city.
 * No unloaded chunk is requested and no partially edited lamp is demolished.
 */
final class StationThreeLampRetrofit {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private StationThreeLampRetrofit() { }

    static void applyNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        int sz = route.getOriginZ() + CityLayout.STATION_Z;
        if (!route.isInitialized() || !route.isStationBuilt(3) || route.areStationThreeLampsChecked()
                || Math.abs(anchorZ - sz) > 160.0D) return;
        int ox = route.getOriginX();
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        if (by + 1 <= level.getMinBuildHeight() + 1 || by + 6 >= level.getMaxBuildHeight() - 1
                || !StationThreeRoadRetrofit.recognizedCity(route, ox, by, sz)) {
            route.markStationThreeLampsChecked();
            return;
        }
        for (int i = 0; i < CityLayout.streetLamps().size(); i++) {
            if (route.isStationThreeLampChecked(i)) continue;
            if (upgradeIfLoaded(level, ox, by, sz, CityLayout.streetLamps().get(i))) {
                // A blocked or modified lamp is deliberately never retried.
                route.markStationThreeLampChecked(i);
            }
        }
    }

    private static boolean upgradeIfLoaded(ServerLevel level, int ox, int by, int sz, CityLayout.StreetLamp lamp) {
        BlockPos base = new BlockPos(ox + lamp.x(), by + 1, sz + lamp.z());
        BlockPos arm = base.offset(lamp.mirrorArm() ? 1 : -1, 0, 0);
        // All old blocks and both cells above the planned head must be loaded.
        // This is also sufficient for the head's one-cell horizontal overhang.
        for (BlockPos pos : new BlockPos[]{base, arm}) {
            if (level.getChunkSource().getChunkNow(Math.floorDiv(pos.getX(), 16),
                    Math.floorDiv(pos.getZ(), 16)) == null) return false;
        }

        BlockState wall = level.getBlockState(base);
        BlockState trapdoor = level.getBlockState(arm.above(3));
        BlockState slab = level.getBlockState(arm.above(4));
        if (!wall.equals(Blocks.COBBLESTONE_WALL.defaultBlockState())
                || !trapdoor.equals(Blocks.IRON_TRAPDOOR.defaultBlockState())
                || !slab.equals(Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)))
            return true;
        for (int y = 1; y <= 4; y++) {
            BlockState bars = level.getBlockState(base.above(y));
            // Original bars can connect to the generated facade on the side
            // opposite the road. All other connections or waterlogging mean
            // the lamp has been altered or attached to an unrelated object.
            if (!bars.is(Blocks.IRON_BARS) || bars.getValue(BlockStateProperties.WATERLOGGED)
                    || bars.getValue(BlockStateProperties.NORTH) || bars.getValue(BlockStateProperties.SOUTH)
                    || bars.getValue(lamp.mirrorArm() ? BlockStateProperties.EAST : BlockStateProperties.WEST))
                return true;
        }
        for (int y = 0; y <= 4; y++) if (hasBlockEntity(level, base.above(y))) return true;
        if (hasBlockEntity(level, arm.above(3)) || hasBlockEntity(level, arm.above(4))) return true;
        for (BlockPos pos : new BlockPos[]{base.above(5), arm.above(5)}) {
            if (!level.getBlockState(pos).isAir() || hasBlockEntity(level, pos)) return true;
        }

        // Validate the complete pattern first; then replace it in one server tick.
        for (int y = 0; y <= 4; y++) level.setBlock(base.above(y), Blocks.AIR.defaultBlockState(), FLAGS);
        level.setBlock(arm.above(3), Blocks.AIR.defaultBlockState(), FLAGS);
        level.setBlock(arm.above(4), Blocks.AIR.defaultBlockState(), FLAGS);
        StationCityDistrict.placeStreetLamp(new Canvas(level, ox, by, sz, 0x3300C177L), lamp);
        return true;
    }

    private static boolean hasBlockEntity(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).hasBlockEntity() || level.getBlockEntity(pos) != null;
    }
}
