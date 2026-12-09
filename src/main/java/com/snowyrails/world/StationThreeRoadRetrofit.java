package com.snowyrails.world;

import com.snowyrails.block.CityRoadFixtureBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.StationBuilder.Canvas;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A conservative upgrade for the 0.12.4/0.12.5 city, not a city rebuild.
 * An intersection is changed only when every one of its old generated supports
 * and heads is still intact and every new position and overhang is clear. Missing
 * chunks are never requested; edited intersections are recorded and left alone.
 */
final class StationThreeRoadRetrofit {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record OldPiece(BlockPos pos, Block block, Direction facing, boolean topSlab) {
        boolean matches(ServerLevel level) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(block) || state.hasBlockEntity() || level.getBlockEntity(pos) != null) return false;
            if (topSlab && state.getValue(SlabBlock.TYPE) != SlabType.TOP) return false;
            return facing == null || state.getValue(TrainDecoBlock.FACING) == facing
                    && state.getValue(CityRoadFixtureBlock.VARIANT) == CityRoadFixtureBlock.LEGACY
                    && !state.getValue(CityRoadFixtureBlock.MIRROR);
        }
    }

    private StationThreeRoadRetrofit() { }

    static void applyNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        int sz = route.getOriginZ() + CityLayout.STATION_Z;
        if (!route.isInitialized() || !route.isStationBuilt(3) || route.areStationThreeRoadsChecked()
                || Math.abs(anchorZ - sz) > 160.0D) return;
        int ox = route.getOriginX();
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        if (by + 1 <= level.getMinBuildHeight() + 1 || by + 5 >= level.getMaxBuildHeight() - 1
                || !recognizedCity(route, ox, by, sz)) {
            // Earlier/non-city station layouts are deliberately not touched.
            route.markStationThreeRoadsChecked();
            return;
        }
        for (int row = 0; row < CityLayout.CROSS_STREETS.size(); row++) {
            for (int column = 0; column < CityLayout.LONGITUDINAL_ROADS.size(); column++) {
                int index = row * CityLayout.LONGITUDINAL_ROADS.size() + column;
                if (route.isStationThreeRoadIntersectionChecked(index)) continue;
                if (upgradeIfLoaded(level, ox, by, sz, row, column)) {
                    // Includes blocked/edited intersections: never undo a later edit.
                    route.markStationThreeRoadIntersectionChecked(index);
                }
            }
        }
    }

    private static boolean recognizedCity(RouteSavedData route, int ox, int by, int sz) {
        // Both stable, saved cold-ruin boxes identify the widened city. Merely
        // building similar blocks near an older station is not sufficient.
        for (int index : new int[]{0, 1}) {
            CityLayout.Building b = CityLayout.buildings().get(index);
            ShelterBox box = new ShelterBox(ox + b.minX(), by + 1, sz + b.minZ(),
                    ox + b.maxX(), by + b.roofY() + 1, sz + b.maxZ());
            if (!route.getColdRuins().contains(box)) return false;
        }
        return true;
    }

    private static boolean upgradeIfLoaded(ServerLevel level, int ox, int by, int sz, int row, int column) {
        int street = CityLayout.CROSS_STREETS.get(row);
        int avenue = CityLayout.LONGITUDINAL_ROADS.get(column);
        int east = CityLayout.roadMaxX(avenue) + 1;
        int west = avenue == CityLayout.MAIN_ROAD_CENTRE_X ? east : CityLayout.roadMinX(avenue) - 1;
        List<OldPiece> old = new ArrayList<>();
        oldSign(old, ox, by, sz, east, street - 2, Direction.NORTH, ModBlocks.CITY_PEDESTRIAN_SIGN.get());
        if (Math.floorMod(street + avenue, 3) == 0) oldSignal(old, ox, by, sz, west, street + 2);
        else oldSign(old, ox, by, sz, west, street + 2, Direction.SOUTH, ModBlocks.CITY_STOP_SIGN.get());
        if (Math.floorMod(street + avenue, 2) == 0) {
            int signZ = avenue == CityLayout.MAIN_ROAD_CENTRE_X ? street + 4 : street + 2;
            oldSign(old, ox, by, sz, east, signZ, Direction.SOUTH, ModBlocks.CITY_MAIN_ROAD_SIGN.get());
        }
        List<CityLayout.StreetFixture> planned = CityLayout.intersectionFurniture(row, column);
        Map<BlockPos, OldPiece> oldByPosition = new HashMap<>();
        Set<BlockPos> required = new HashSet<>();
        for (OldPiece piece : old) {
            if (oldByPosition.put(piece.pos(), piece) != null) return true; // ambiguous; leave it alone
            required.add(piece.pos());
        }
        Set<BlockPos> clear = new HashSet<>();
        for (CityLayout.StreetFixture fixture : planned) addClearance(clear, fixture, ox, by, sz);
        required.addAll(clear);
        BlockPos originalSnow = new BlockPos(ox + 19, by + 1, sz + street - 3);
        if (avenue == CityLayout.MAIN_ROAD_CENTRE_X) required.add(originalSnow);
        for (BlockPos pos : required) {
            if (level.getChunkSource().getChunkNow(Math.floorDiv(pos.getX(), 16),
                    Math.floorDiv(pos.getZ(), 16)) == null) return false;
        }
        for (OldPiece piece : old) if (!piece.matches(level)) return true;
        for (BlockPos pos : clear) {
            if (oldByPosition.containsKey(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() || state.hasBlockEntity() || level.getBlockEntity(pos) != null) return true;
        }

        for (OldPiece piece : old) level.setBlock(piece.pos(), Blocks.AIR.defaultBlockState(), FLAGS);
        // The old builder placed this exact low snow layer on a zebra approach.
        // Do not remove later/different snow or anything a player put in its place.
        if (avenue == CityLayout.MAIN_ROAD_CENTRE_X) {
            BlockState snow = level.getBlockState(originalSnow);
            if (snow.is(Blocks.SNOW) && snow.getValue(SnowLayerBlock.LAYERS) == 1 + row % 2
                    && level.getBlockEntity(originalSnow) == null) {
                level.setBlock(originalSnow, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
        Canvas canvas = new Canvas(level, ox, by, sz, 0x3300C177L);
        for (CityLayout.StreetFixture fixture : planned) StationCityDistrict.placeRoadFixture(canvas, fixture);
        return true;
    }

    private static void oldSign(List<OldPiece> out, int ox, int by, int sz,
                                int x, int z, Direction facing, Block sign) {
        out.add(new OldPiece(new BlockPos(ox + x, by + 1, sz + z), Blocks.COBBLESTONE_WALL, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 2, sz + z), Blocks.IRON_BARS, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 3, sz + z), Blocks.IRON_BLOCK, null, false));
        out.add(new OldPiece(new BlockPos(ox + x + facing.getStepX(), by + 3, sz + z + facing.getStepZ()),
                sign, facing, false));
    }

    private static void oldSignal(List<OldPiece> out, int ox, int by, int sz, int x, int z) {
        out.add(new OldPiece(new BlockPos(ox + x, by + 1, sz + z), Blocks.COBBLESTONE_WALL, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 2, sz + z), Blocks.IRON_BARS, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 3, sz + z), Blocks.IRON_BARS, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 4, sz + z), Blocks.BLACK_CONCRETE, null, false));
        out.add(new OldPiece(new BlockPos(ox + x, by + 5, sz + z), Blocks.POLISHED_BLACKSTONE_SLAB, null, true));
        out.add(new OldPiece(new BlockPos(ox + x, by + 4, sz + z + 1),
                ModBlocks.CITY_TRAFFIC_LIGHT.get(), Direction.SOUTH, false));
    }

    private static void addClearance(Set<BlockPos> out, CityLayout.StreetFixture fixture, int ox, int by, int sz) {
        BlockPos base = new BlockPos(ox + fixture.x(), by, sz + fixture.z());
        boolean signal = fixture.kind() == CityLayout.StreetFixtureKind.SIGNAL;
        for (int y = 1; y <= (signal || fixture.variant() >= 3 ? 4 : 3); y++) out.add(base.above(y));
        // A bent sheet leans into one adjacent cell; suspended signal heads
        // extend into the road. Check only the side actually occupied by the
        // model: a building can legitimately stand on the opposite side.
        Direction left = switch (fixture.facing()) {
            case NORTH -> Direction.WEST;
            case EAST -> Direction.NORTH;
            case SOUTH -> Direction.EAST;
            case WEST -> Direction.SOUTH;
        };
        if (signal) {
            Direction arm = fixture.mirrorArm() ? left.getOpposite() : left;
            out.add(base.relative(arm).above(3));
            out.add(base.relative(arm).above(4));
        } else if (fixture.variant() == CityRoadFixtureBlock.BENT_LEFT
                || fixture.variant() == CityRoadFixtureBlock.BENT_RIGHT_BROKEN) {
            Direction bend = fixture.variant() == CityRoadFixtureBlock.BENT_LEFT ? left : left.getOpposite();
            out.add(base.relative(bend).above(3));
            out.add(base.relative(bend).above(4));
        }
    }
}
