package com.snowyrails.world;

import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Budgeted migration of untouched, already explored scenery. Never requests chunks. */
final class DepotApproachRetrofit {
    private static final class Progress extends net.minecraft.world.level.saveddata.SavedData {
        private final net.minecraft.nbt.CompoundTag chunks = new net.minecraft.nbt.CompoundTag();
        static Progress load(net.minecraft.nbt.CompoundTag tag) {
            Progress p = new Progress();
            p.chunks.merge(tag.getCompound("Chunks"));
            return p;
        }
        @Override
        public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag) {
            tag.put("Chunks", chunks.copy());
            return tag;
        }
        void mark(String key, int value) {
            chunks.putInt(key, value);
            setDirty();
        }
    }
    private DepotApproachRetrofit() { }

    static void applyNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        if (!route.isFlatWorld() || route.getOriginX() != 0 || route.getOriginZ() != 0
                || anchorZ < DepotApproachLayout.START_Z - 180 || anchorZ > DepotApproachLayout.END_Z + 180) return;
        Progress saved = level.getDataStorage().computeIfAbsent(Progress::load, Progress::new,
                "snowyrails_depot_skyline_v2");
        int centre = Math.floorDiv((int) anchorZ, 16);
        for (int offset = 0; offset <= 10; offset++) {
            for (int sign : new int[]{1, -1}) {
                int cz = centre + offset * sign;
                if (cz * 16 > DepotApproachLayout.END_Z || cz * 16 + 15 < DepotApproachLayout.START_Z) continue;
                int minChunkX = cz * 16 + 15 >= DepotApproachLayout.TERMINAL_START_Z ? -18 : 0;
                for (int cx = minChunkX; cx <= 17; cx++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    String key = cx + "," + cz;
                    int progress = saved.chunks.getInt(key);
                    if (progress >= 256) continue;
                    int ground = SnowyPlainsChunkGenerator.GROUND_Y;
                    int bx = cx * 16, bz = cz * 16;
                    var houses = DepotApproachLayout.inChunk(DepotApproachLayout.houses(level.getSeed()), bx, bz);
                    var legacy = new java.util.ArrayList<>(DepotApproachLayout.legacyHouses(level.getSeed()));
                    legacy.addAll(DepotApproachLayout.legacyTerminalHouses(level.getSeed()));
                    var oldHouses = DepotApproachLayout.inChunk(legacy, bx, bz);
                    // Only replace terrain or EXACT generated facades at their known old/new coordinates.
                    if (progress == 0 && !untouched(chunk, ground, oldHouses, houses)) {
                        saved.mark(key, 256);
                        return;
                    }
                    int end = Math.min(256, progress + 32);
                    for (int i = progress; i < end; i++) {
                        int x = cx * 16 + i % 16, z = cz * 16 + i / 16;
                        if (!DepotApproachLayout.district(x, z)) {
                            // The last three blocks before the reserved clearing may contain
                            // old crowns. Remove vegetation only, not the track embankment.
                            if (DepotApproachLayout.noTrees(x, z)) clearVegetation(level, x, z, ground);
                            continue;
                        }
                        for (int y = -14; y <= 64; y++) {
                            BlockState state = y < 0 ? Blocks.DIRT.defaultBlockState()
                                    : y == 0 ? Blocks.SNOW_BLOCK.defaultBlockState()
                                    : DepotApproachDistrict.blockAt(houses, x, y, z);
                            if (y == 1 && state.isAir()) state = Blocks.SNOW.defaultBlockState();
                            BlockPos pos = new BlockPos(x, ground + y, z);
                            if (!level.getBlockState(pos).equals(state)) level.setBlock(pos, state, 2);
                        }
                    }
                    saved.mark(key, end);
                    return;
                }
            }
        }
    }

    private static void clearVegetation(ServerLevel level, int x, int z, int ground) {
        for (int y = ground + 1; y <= ground + 64; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(pos);
            if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Older procedural pines used spruce fences for twigs beside their trunks.
     * Do not mistake those for a player building and leave the whole forest intact. */
    private static boolean isNaturalTwig(LevelChunk chunk, int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int nx = x + dx, nz = z + dz;
            if (nx < chunk.getPos().getMinBlockX() || nx > chunk.getPos().getMaxBlockX()
                    || nz < chunk.getPos().getMinBlockZ() || nz > chunk.getPos().getMaxBlockZ()) continue;
            if (chunk.getBlockState(new BlockPos(nx, y, nz)).is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    private static boolean untouched(LevelChunk chunk, int ground,
            java.util.List<DepotApproachLayout.House> oldHouses, java.util.List<DepotApproachLayout.House> houses) {
        if (!chunk.getBlockEntities().isEmpty()) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++) {
            for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
                if (!DepotApproachLayout.district(x, z)) continue;
                for (int y = ground - 14; y <= ground + 64; y++) {
                    BlockState s = chunk.getBlockState(pos.set(x, y, z));
                    if (!(s.isAir() || s.canBeReplaced() || s.is(BlockTags.DIRT) || s.is(BlockTags.LOGS)
                            || s.is(BlockTags.LEAVES) || s.is(Blocks.STONE) || s.is(Blocks.GRAVEL)
                            || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE)
                            || s.is(Blocks.BLUE_ICE) || s.is(Blocks.WATER) || s.is(Blocks.CLAY)
                            || s.is(Blocks.SPRUCE_FENCE) && isNaturalTwig(chunk, x, y, z)
                            || y > ground && !s.isAir() && (s.equals(DepotApproachDistrict.blockAt(oldHouses, x, y - ground, z))
                            || s.equals(DepotApproachDistrict.blockAt(houses, x, y - ground, z))))) return false;
                }
            }
        }
        return true;
    }
}
