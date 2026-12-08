package com.snowyrails.audio;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Collision-shape line of sight; independent of where the listener is looking. */
public final class RadioOcclusion {
    private static final float MAX_WALLS = 5.0F;

    private RadioOcclusion() {
    }

    /**
     * Trace in a single coordinate space. Only loaded chunks are inspected; unloaded
     * chunks are never forced to load. Call separately in world and shipyard space
     * when the source is on a VS2 ship.
     */
    public static float trace(Level level, Vec3 from, Vec3 to, @Nullable BlockPos sourceBlock) {
        if (from.distanceToSqr(to) < 1.0E-8 || from.distanceToSqr(to) > 64.0 * 64.0) return 0.0F;
        float[] walls = {0.0F};
        BlockGetter.traverseBlocks(from, to, walls, (acc, pos) -> {
            if ((sourceBlock != null && sourceBlock.equals(pos)) || !level.isLoaded(pos)) return null;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) return null;
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty() || shape.clip(from, to, pos) == null) return null;
            // Closed doors are thin but meaningful barriers. Open doors only count
            // when the actual swung collision shape intersects the sound path.
            float weight = state.getBlock() instanceof DoorBlock ? 0.9F
                    : (Block.isShapeFullBlock(shape) ? 1.0F : 0.45F);
            acc[0] = Math.min(MAX_WALLS, acc[0] + weight);
            return acc[0] >= MAX_WALLS ? Boolean.TRUE : null;
        }, acc -> Boolean.FALSE);
        return walls[0];
    }
}
