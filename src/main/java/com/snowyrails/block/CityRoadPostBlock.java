package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thin, custom-modelled metal footing and shaft for roadside signs and signals. */
public final class CityRoadPostBlock extends TrainDecoBlock {
    public static final int BASE = 0;
    public static final int SHAFT = 1;
    public static final IntegerProperty SEGMENT = IntegerProperty.create("segment", BASE, SHAFT);

    public CityRoadPostBlock(Properties properties) {
        super(ShapePreset.FULL, properties);
        registerDefaultState(defaultBlockState().setValue(SEGMENT, BASE)
                .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.WEATHERED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SEGMENT, CityRoadFixtureBlock.VARIANT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
        if (below.getBlock() instanceof CityRoadPostBlock) {
            // A player can stack the creative-item post without needing block
            // commands: the upper section continues the same bend and facing.
            return defaultBlockState().setValue(FACING, below.getValue(FACING))
                    .setValue(SEGMENT, SHAFT)
                    .setValue(CityRoadFixtureBlock.VARIANT, below.getValue(CityRoadFixtureBlock.VARIANT));
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        double shift = CityRoadFixtureBlock.offset(state.getValue(CityRoadFixtureBlock.VARIANT));
        if (state.getValue(SEGMENT) == SHAFT)
            return CityRoadFixtureBlock.rotateBox(facing, 6.7 + shift, 0, 6.7, 9.3 + shift, 16, 9.3);
        VoxelShape result = CityRoadFixtureBlock.rotateBox(facing, 4, 0, 4, 12, 1.5, 12);
        result = Shapes.or(result, CityRoadFixtureBlock.rotateBox(facing, 6.7, 1, 6.7, 9.3, 8, 9.3));
        // Four narrow steps approximate the rotated lower part of a bent pole.
        for (int i = 0; i < 4; i++) {
            double center = 8 + shift * (i + 0.5) / 4;
            result = Shapes.or(result, CityRoadFixtureBlock.rotateBox(facing,
                    center - 1.3, 8 + 2 * i, 6.7, center + 1.3, 10 + 2 * i, 9.3));
        }
        return result;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }
}
