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
                "snowyrails_depot_skyline_v1");
        int centre = Math.floorDiv((int) anchorZ, 16);
        for (int offset = 0; offset <= 10; offset++) {
            for (int sign : new int[]{1, -1}) {
                int cz = centre + offset * sign;
                if (cz * 16 > DepotApproachLayout.END_Z || cz * 16 + 15 < DepotApproachLayout.START_Z) continue;
                for (int cx = 3; cx <= 8; cx++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    String key = cx + "," + cz;
                    int progress = saved.chunks.getInt(key);
                    if (progress >= 256) continue;
                    int ground = SnowyPlainsChunkGenerator.GROUND_Y;
                    // Preserve player structures and existing POIs, including containers.
                    if (progress == 0 && !untouched(chunk, ground)) {
                        saved.mark(key, 256);
                        return;
                    }
                    var houses = DepotApproachLayout.houses(level.getSeed());
                    int end = Math.min(256, progress + 32);
                    for (int i = progress; i < end; i++) {
                        int x = cx * 16 + i % 16, z = cz * 16 + i / 16;
                        if (!DepotApproachLayout.district(x, z)) continue;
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

    private static boolean untouched(LevelChunk chunk, int ground) {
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
                            || s.is(Blocks.BLUE_ICE) || s.is(Blocks.WATER) || s.is(Blocks.CLAY))) return false;
                }
            }
        }
        return true;
    }
}
