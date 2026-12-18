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
 * A tyre and the body panel behind it share a cell. Old saved wheels did not
 * record the car colour; value 6 deliberately preserves an unpainted legacy
 * wheel instead of guessing the colour or rewriting a player's world.
 */
public final class CityCarWheelBlock extends TrainDecoBlock {
    public static final int LEGACY_PAINT = 6;
    public static final IntegerProperty PAINT = IntegerProperty.create("paint", 0, LEGACY_PAINT);

    // The seven rubber steps and three hub steps match the block model, including
    // the part of the wheel that projects into the neighbouring air cell. Painted
    // wheels add the solid car body; legacy wheels have no invisible body panel.
    private static final VoxelShape[] TYRES = {
            tyre(Direction.NORTH), tyre(Direction.EAST), tyre(Direction.SOUTH), tyre(Direction.WEST)
    };
    private static final VoxelShape[] PAINTED = {
            Shapes.or(Shapes.block(), TYRES[0]), Shapes.or(Shapes.block(), TYRES[1]),
            Shapes.or(Shapes.block(), TYRES[2]), Shapes.or(Shapes.block(), TYRES[3])
    };

    public CityCarWheelBlock(Properties properties) {
        super(ShapePreset.FULL, properties);
        registerDefaultState(defaultBlockState().setValue(PAINT, LEGACY_PAINT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PAINT);
    }

    private static VoxelShape tyre(Direction facing) {
        VoxelShape result = Shapes.empty();
        int[][] steps = {{0, 1, 5, 11}, {1, 2, 3, 13}, {2, 4, 2, 14},
                         {4, 11, 1, 15}, {11, 13, 2, 14}, {13, 14, 3, 13}, {14, 15, 5, 11}};
        for (int[] step : steps)
            result = Shapes.or(result, rotatedBox(facing, step[2], step[0], -3, step[3], step[1], 2));
        for (int[] step : new int[][]{{6, 7, 7, 9}, {7, 9, 6, 10}, {9, 10, 7, 9}})
            result = Shapes.or(result, rotatedBox(facing, step[2], step[0], -3.7, step[3], step[1], -3));
        return result;
    }

    private static VoxelShape rotatedBox(Direction facing, double x1, double y1, double z1,
                                         double x2, double y2, double z2) {
        return switch (facing) {
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int facing = switch (state.getValue(FACING)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        return (state.getValue(PAINT) == LEGACY_PAINT ? TYRES : PAINTED)[facing];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }
}
