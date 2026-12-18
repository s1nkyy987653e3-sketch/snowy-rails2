package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import java.util.List;

/** Low-detail silhouettes only: no ticking entities, interiors or dynamic lights. */
public final class DepotApproachDistrict {
    private DepotApproachDistrict() { }

    public static void decorate(long seed, ChunkAccess chunk, int groundY) {
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        if (DepotApproachLayout.distance(bx + 8, bz + 8) > 16) return;
        List<DepotApproachLayout.House> houses = DepotApproachLayout.inChunk(DepotApproachLayout.houses(seed), bx, bz);
        for (int x = bx; x < bx + 16; x++) {
            for (int z = bz; z < bz + 16; z++) {
                if (!DepotApproachLayout.district(x, z)) continue;
                DepotLandscape.Tree tree = DepotLandscape.tree(seed,x,z);
                for (int y = 1; y <= DepotApproachLayout.MAX_FLOORS * 4 + 2; y++) {
                    BlockState state = blockAt(houses, x, y, z);
                    if (state.isAir()) state = treeBlock(tree,y);
                    if (!state.isAir()) chunk.setBlockState(new BlockPos(x, groundY + y, z), state, false);
                }
            }
        }
    }

    public static BlockState treeBlock(DepotLandscape.Tree tree,int y) {
        return switch (tree.part(y)) {
            case 1 -> Blocks.SPRUCE_LOG.defaultBlockState();
            case 2 -> Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true);
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    public static BlockState blockAt(List<DepotApproachLayout.House> houses, int x, int y, int z) {
        for (DepotApproachLayout.House h : houses) {
            if (!h.contains(x, z)) continue;
            int top = h.floors() * 4 + 1;
            if (y > top + 1) return Blocks.AIR.defaultBlockState();
            if (y == top + 1) return Blocks.SNOW.defaultBlockState();
            if (y == top) return Blocks.GRAY_CONCRETE.defaultBlockState();
            int dx = x - h.x(), dz = z - h.z();
            boolean end = dz == 0 || dz == h.depth() - 1;
            boolean side = dx == 0 || dx == h.width() - 1;
            if (!end && !side) return Blocks.AIR.defaultBlockState();
            int along = side ? dz : dx;
            int span = side ? h.depth() : h.width();
            boolean window = along >= 2 && along < span - 2
                    && (along % 4 == 2 || along % 4 == 3)
                    && ((y - 1) % 4 == 1 || (y - 1) % 4 == 2);
            if (window) {
                int face = side ? (dx == 0 ? 0 : 1) : (dz == 0 ? 2 : 3);
                return switch (DepotApproachLayout.window(h, face, (y - 1) / 4, along / 4)) {
                    case DARK -> ModBlocks.DEPOT_WINDOW_DARK.get().defaultBlockState();
                    case WARM -> ModBlocks.DEPOT_WINDOW_WARM.get().defaultBlockState();
                    case VIOLET -> ModBlocks.DEPOT_WINDOW_VIOLET.get().defaultBlockState();
                };
            }
            if (y == 1 || y % 4 == 0) return Blocks.STONE_BRICKS.defaultBlockState();
            return switch (h.palette()) {
                case 0 -> Blocks.TERRACOTTA.defaultBlockState();
                case 1 -> Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState();
                case 2 -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
                default -> Blocks.BRICKS.defaultBlockState();
            };
        }
        return Blocks.AIR.defaultBlockState();
    }
}
