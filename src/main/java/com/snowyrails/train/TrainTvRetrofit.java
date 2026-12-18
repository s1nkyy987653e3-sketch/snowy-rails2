package com.snowyrails.train;

import com.snowyrails.registry.ModBlocks;
import com.snowyrails.train.TrainBuilder.Builder;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

/**
 * Adds the dining-car TV to a train that was built before 0.14.0.
 *
 * <p>Two situations exist and both are handled without touching anything the
 * player placed:</p>
 * <ol>
 *   <li><b>Static (no Valkyrien Skies) train</b> — the cabinet slot in the kitchen
 *       wall is still the plain {@code hull_green} block that the old builder put
 *       there, so exactly that one block is swapped for the TV.</li>
 *   <li><b>Assembled VS2 ship</b> — the hull lives in the shipyard at the ship's
 *       own origin; the TV block is written into that shipyard position, which
 *       then moves with the ship exactly like the radio does.</li>
 * </ol>
 *
 * Only loaded chunks are touched, the swap happens once per save, and a slot that
 * is not the expected intact hull block is left alone (it may hold player items).
 */
public final class TrainTvRetrofit {
    private static final int TV_X = -2;
    private static final int TV_Y = 3;
    private static final int TV_Z = 5;

    private TrainTvRetrofit() {
    }

    /** @return true when the save should not be retried (done, or deliberately skipped). */
    public static boolean apply(ServerLevel level, TrainSavedData data) {
        if (!data.hasTrain()) {
            return false;
        }
        BlockPos pos = resolveShipyardPos(level, data);
        if (pos == null) {
            // Chunk not loaded / ship missing: try again on a later tick, never force-load.
            return false;
        }
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() == ModBlocks.TRAIN_TV.get()) {
            data.markTvRetrofitted();
            return true;
        }
        // Only the untouched kitchen wall panel is upgraded. Anything else (a player's
        // block, a broken wall, air) means "leave this train alone for good".
        boolean intactPanel = current.getBlock() == ModBlocks.HULL_GREEN.get();
        boolean emptySlot = current.isAir() || current.getBlock() == Blocks.CAVE_AIR;
        if (!intactPanel && !emptySlot) {
            data.markTvRetrofitted();
            return true;
        }
        BlockState tv = ModBlocks.TRAIN_TV.get().defaultBlockState()
                .setValue(com.snowyrails.block.TrainTvBlock.FACING, Direction.EAST)
                .setValue(com.snowyrails.block.TrainTvBlock.LIT, false);
        level.setBlock(pos, tv, 3);
        data.markTvRetrofitted();
        return true;
    }

    /** Shipyard-space position of the TV, or null while its chunk/ship is not available. */
    private static BlockPos resolveShipyardPos(ServerLevel level, TrainSavedData data) {
        if (data.isVsAssembled()) {
            // The hull of an assembled ship lives in the shipyard at the world anchor the
            // builder wrote, so the kitchen slot is still addressed with plain ship-space
            // offsets. If VS2 reports a ship but its blocks are gone, skip (never guess).
            Vector3d shipWorld = ValkyrienSkiesBridge.getShipWorldPosition(level, data.getShipId());
            if (shipWorld == null) {
                return null;
            }
        }
        BlockPos pos = data.localToShipBlock(TV_X, TV_Y, TV_Z);
        return level.isLoaded(pos) ? pos : null;
    }

    /** Same helper the builder uses, exposed for the regression test. */
    static BlockPos tvPosForTest(TrainSavedData data) {
        return data.localToShipBlock(TV_X, TV_Y, TV_Z);
    }
}
