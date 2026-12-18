package com.snowyrails.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Static modelled depot furniture; no ticking block entities. Model front is north. */
public final class DepotFixtureBlock extends HorizontalDirectionalBlock {
    public DepotFixtureBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        String id = getDescriptionId();
        if (id.endsWith("depot_column")) return net.minecraft.world.phys.shapes.Shapes.or(
                Block.box(5,0,5,11,16,11), Block.box(2,0,2,14,2,14), Block.box(2,14,2,14,16,14));
        if (id.endsWith("depot_truss")) return Block.box(0,1,5,16,15,11);
        if (id.endsWith("depot_ornament_red") || id.endsWith("depot_ornament_gold")) return Block.box(3,3,3,13,16,13);
        return super.getShape(state, level, pos, context);
    }
}
