package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A narrow metal mast with a cap that can support a roof warning light. */
public final class DistrictBeaconPostBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);
    // Only the upper face is considered sturdy. This lets the small beacon sit
    // on the mast without turning the collision/visual model into a full cube.
    private static final VoxelShape SUPPORT = Block.box(0, 15, 0, 16, 16, 16);

    public DistrictBeaconPostBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SUPPORT;
    }
}
