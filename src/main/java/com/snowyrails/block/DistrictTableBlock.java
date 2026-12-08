package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small, worn four-legged kitchen table, rather than the ornate train table. */
public final class DistrictTableBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 13, 1, 15, 16, 15),
            Block.box(2, 0, 2, 4, 13, 4), Block.box(12, 0, 2, 14, 13, 4),
            Block.box(2, 0, 12, 4, 13, 14), Block.box(12, 0, 12, 14, 13, 14));

    public DistrictTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
