package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Vintage brass-rimmed walnut pedestal railway table (flat full-height top so coffee mugs rest flush).
 */
public class TrainTableBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.5, 13.5, 0.5, 15.5, 16.0, 15.5), // tabletop
            Block.box(6.0, 1.5, 6.0, 10.0, 13.5, 10.0),  // pedestal column
            Block.box(3.0, 0.0, 6.0, 13.0, 1.5, 10.0),   // iron base X-bar
            Block.box(6.0, 0.0, 3.0, 10.0, 1.5, 13.0)    // iron base Z-bar
    );

    public TrainTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }
}
