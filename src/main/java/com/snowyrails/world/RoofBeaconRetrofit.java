package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds the new roof lights to already-built preset POIs without rebuilding buildings,
 * loading chunks, replacing inventories or undoing a player's later edits. A site with
 * a changed/blocked roof is skipped; a missing chunk is retried when it is loaded.
 */
final class RoofBeaconRetrofit {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private enum Mount { PANEL, CHIMNEY, SHACK, VILLAGE_RIDGE }
    /** The intended new beacon position; a village ridge may need a solid mount here. */
    private record Site(BlockPos pos, Mount mount) { }

    private RoofBeaconRetrofit() { }

    static boolean restorePoiIfLoaded(ServerLevel level, RouteSavedData route, RouteConstants.PoiSpec poi) {
        int ox = route.getOriginX(), by = route.getBedY(), pz = poi.worldZ(route.getOriginZ());
        int sign = poi.sideX() >= 0 ? 1 : -1;
        int front = ox + poi.sideX();
        List<Site> sites = new ArrayList<>();
        switch (poi.kind()) {
            case RouteConstants.POI_KIND_RUINED_HOUSE ->
                    sites.add(new Site(new BlockPos(front + sign * 5, by + 10, pz - 2), Mount.CHIMNEY));
            case RouteConstants.POI_KIND_PANEL_BLOCK ->
                    addPanel(sites, front, sign, pz, poi.distant() ? 15 : 17, by + 15);
            case RouteConstants.POI_KIND_RUINED_CITY -> {
                addPanel(sites, front, sign, pz - 14, 15, by + 15);
                addPanel(sites, front, sign, pz + 14, 15, by + 15);
                int rear = front + sign * 19;
                if (poi.variant() >= 4) {
                    addPanel(sites, rear, sign, pz - 12, 15, by + 15);
                    addPanel(sites, rear, sign, pz + 12, 15, by + 15);
                } else {
                    addPanel(sites, rear, sign, pz, 19, by + 15);
                }
            }
            case RouteConstants.POI_KIND_MICRO_RUIN -> {
                if (Math.floorMod(poi.variant(), 4) == 0) {
                    int cx = front + sign * 3;
                    sites.add(new Site(new BlockPos(cx + sign, by + 5, pz - 1), Mount.SHACK));
                }
            }
            default -> { /* Survivor houses are already lit; non-house POIs stay unchanged. */ }
        }
        return restore(level, sites);
    }

    static boolean restoreStationIfLoaded(ServerLevel level, RouteSavedData route, int station) {
        int ox = route.getOriginX(), by = route.getBedY(), z = route.getOriginZ() + station * 5000;
        List<Site> sites = new ArrayList<>();
        switch (station) {
            case 1 -> sites.add(new Site(new BlockPos(ox + 10, by + 17, z - 15), Mount.PANEL));
            case 2 -> {
                addVillage(sites, ox, by, z, -17, -46, 8, 9);
                addDiamond(sites, ox, by, z, -33, -24);
                addVillage(sites, ox, by, z, -16, -4, 8, 11);
                addVillage(sites, ox, by, z, -36, 22, 9, 8);
                addDiamond(sites, ox, by, z, -20, 47);
                addDiamond(sites, ox, by, z, 20, -49);
                addVillage(sites, ox, by, z, 35, -21, 9, 9);
                addVillage(sites, ox, by, z, 17, 6, 8, 10);
                addDiamond(sites, ox, by, z, 36, 29);
                addVillage(sites, ox, by, z, 17, 51, 8, 8);
            }
            case 3 -> {
                addPanel(sites, ox - 24, -1, z - 52, 23, by + 15);
                addPanel(sites, ox + 24, 1, z - 52, 21, by + 16);
                addPanel(sites, ox - 24, -1, z + 1, 27, by + 15);
                addPanel(sites, ox + 24, 1, z + 1, 25, by + 15);
                addPanel(sites, ox - 24, -1, z + 54, 21, by + 16);
            }
            default -> { /* Warm final depot already has lights. */ }
        }
        return restore(level, sites);
    }

    private static void addPanel(List<Site> sites, int front, int sign, int centerZ, int length, int roofY) {
        sites.add(new Site(new BlockPos(front + sign, roofY + 1, centerZ - length / 2 + 1), Mount.PANEL));
    }

    private static void addVillage(List<Site> sites, int ox, int by, int oz,
                                   int cx, int cz, int sizeX, int sizeZ) {
        int x0 = cx - sizeX / 2, z0 = cz - sizeZ / 2;
        // Match Java's integer division in the structure builder, including negative coordinates.
        int ridgeX = (x0 + (x0 + sizeX - 1)) / 2;
        int ridgeZ = (z0 + (z0 + sizeZ - 1)) / 2;
        int ridgeY = 4 + (Math.min(sizeX, sizeZ) + 1) / 2;
        sites.add(new Site(new BlockPos(ox + ridgeX, by + ridgeY + 1, oz + ridgeZ), Mount.VILLAGE_RIDGE));
    }

    private static void addDiamond(List<Site> sites, int ox, int by, int oz, int cx, int cz) {
        // All four diagonal village houses have halfU=4, hence roof ridge y=7.
        sites.add(new Site(new BlockPos(ox + cx, by + 8, oz + cz), Mount.VILLAGE_RIDGE));
    }

    private static boolean restore(ServerLevel level, List<Site> sites) {
        // Preflight every site: do not mark a complex POI as done while a roof chunk is absent.
        for (Site site : sites) {
            BlockPos p = site.pos();
            if (p.getY() <= level.getMinBuildHeight() + 1 || p.getY() + 1 >= level.getMaxBuildHeight()
                    || level.getChunkSource().getChunkNow(Math.floorDiv(p.getX(), 16), Math.floorDiv(p.getZ(), 16)) == null) {
                return false;
            }
        }
        BlockState beacon = ModBlocks.ROOF_RED_BEACON.get().defaultBlockState();
        for (Site site : sites) {
            BlockPos p = site.pos();
            LevelChunk chunk = level.getChunkSource().getChunkNow(Math.floorDiv(p.getX(), 16), Math.floorDiv(p.getZ(), 16));
            if (chunk == null) return false;
            BlockState current = chunk.getBlockState(p);
            if (current.is(ModBlocks.ROOF_RED_BEACON.get())) continue;
            if (!(current.isAir() || current.is(Blocks.SNOW))) continue;
            BlockState support = chunk.getBlockState(p.below());
            switch (site.mount()) {
                case PANEL -> {
                    if ((support.is(Blocks.ANDESITE) || support.is(Blocks.GRAY_CONCRETE))
                            && beacon.canSurvive(level, p)) level.setBlock(p, beacon, FLAGS);
                }
                case CHIMNEY -> {
                    if ((support.is(Blocks.BRICKS) || support.is(Blocks.COBBLESTONE))
                            && beacon.canSurvive(level, p)) level.setBlock(p, beacon, FLAGS);
                }
                case SHACK -> {
                    if ((support.is(Blocks.SPRUCE_SLAB) || support.is(Blocks.SPRUCE_PLANKS))
                            && beacon.canSurvive(level, p)) level.setBlock(p, beacon, FLAGS);
                }
                case VILLAGE_RIDGE -> {
                    // Old randomized roofs used stairs/slabs, sometimes with a hole at
                    // the ridge. Only add a mount over a known roof with two empty cells.
                    if (!(support.is(Blocks.SPRUCE_STAIRS) || support.is(Blocks.SPRUCE_SLAB)
                            || support.is(Blocks.DARK_OAK_SLAB))) continue;
                    BlockState above = chunk.getBlockState(p.above());
                    if (!(above.isAir() || above.is(Blocks.SNOW))) continue;
                    level.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), FLAGS);
                    level.setBlock(p.above(), beacon, FLAGS);
                }
            }
        }
        return true;
    }
}
