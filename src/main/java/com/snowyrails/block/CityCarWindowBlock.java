package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Full-width vehicle glazing, independent of connectable-pane neighbour
 * updates. A corner window also closes one end of a van's windscreen.
 * CORNER 1/2 is the left/right end in the unrotated north-facing model.
 */
public final class CityCarWindowBlock extends TrainDecoBlock {
    public static final IntegerProperty CORNER = IntegerProperty.create("corner", 0, 2);
    private static final VoxelShape[] NORTH = shapes(
            Block.box(0, 0, 0, 16, 16, 1.5),
            Block.box(0, 0, 0, 1.5, 16, 16), Block.box(14.5, 0, 0, 16, 16, 16));
    private static final VoxelShape[] EAST = shapes(
            Block.box(14.5, 0, 0, 16, 16, 16),
            Block.box(0, 0, 0, 16, 16, 1.5), Block.box(0, 0, 14.5, 16, 16, 16));
    private static final VoxelShape[] SOUTH = shapes(
            Block.box(0, 0, 14.5, 16, 16, 16),
            Block.box(14.5, 0, 0, 16, 16, 16), Block.box(0, 0, 0, 1.5, 16, 16));
    private static final VoxelShape[] WEST = shapes(
            Block.box(0, 0, 0, 1.5, 16, 16),
            Block.box(0, 0, 14.5, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 1.5));

    private static VoxelShape[] shapes(VoxelShape straight, VoxelShape left, VoxelShape right) {
        return new VoxelShape[]{straight, Shapes.or(straight, left), Shapes.or(straight, right)};
    }

    public CityCarWindowBlock(Properties properties) {
        super(ShapePreset.FULL, properties);
        registerDefaultState(defaultBlockState().setValue(CORNER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CORNER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape[] choices = switch (state.getValue(FACING)) {
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> NORTH;
        };
        return choices[state.getValue(CORNER)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }
}
