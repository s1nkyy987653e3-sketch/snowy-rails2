package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Unlit streetlight head and arm. Its separately modelled post is solid. */
public final class CityStreetLampBlock extends TrainDecoBlock {
    public CityStreetLampBlock(Properties properties) {
        super(ShapePreset.FULL, properties);
        registerDefaultState(defaultBlockState().setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.WEATHERED)
                .setValue(CityRoadFixtureBlock.MIRROR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.MIRROR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
        BlockState result = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        if (below.getBlock() instanceof CityRoadPostBlock) {
            int variant = below.getValue(CityRoadFixtureBlock.VARIANT);
            result = result.setValue(FACING, below.getValue(FACING))
                    .setValue(CityRoadFixtureBlock.VARIANT,
                            variant >= CityRoadFixtureBlock.WEATHERED && variant <= CityRoadFixtureBlock.BENT_RIGHT_BROKEN
                                    ? variant : CityRoadFixtureBlock.WEATHERED);
        }
        return result.setValue(CityRoadFixtureBlock.MIRROR,
                context.getPlayer() != null && context.getPlayer().isShiftKeyDown());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        double center = 8 + CityRoadFixtureBlock.offset(state.getValue(CityRoadFixtureBlock.VARIANT));
        boolean mirror = state.getValue(CityRoadFixtureBlock.MIRROR);
        double head = center + (mirror ? 16 : -16);
        VoxelShape pole = CityRoadFixtureBlock.rotateBox(facing, center - 1.9, 0, 6.2,
                center + 1.9, 10.8, 9.8);
        VoxelShape arm = CityRoadFixtureBlock.rotateBox(facing,
                mirror ? center : center - 13, 8.5, 6.2,
                mirror ? center + 13 : center, 16, 9.8);
        VoxelShape housing = CityRoadFixtureBlock.rotateBox(facing, head - 4.4, 8, 4.6,
                head + 4.4, 15, 11.4);
        return Shapes.or(pole, arm, housing);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Overhead housing/arm never obstruct the pavement; post segments remain tangible.
        return Shapes.empty();
    }
}
