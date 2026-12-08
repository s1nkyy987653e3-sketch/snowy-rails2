package com.snowyrails.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A weathered, non-emissive wall plaque with the actual floor number. */
public final class StationFloorPlaqueBlock extends TrainDecoBlock {
    public static final IntegerProperty FLOOR = IntegerProperty.create("floor", 1, 14);

    public StationFloorPlaqueBlock(Properties properties) {
        super(ShapePreset.WALL_PLAQUE, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FLOOR, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FLOOR);
    }
}
