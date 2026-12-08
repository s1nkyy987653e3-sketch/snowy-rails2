package com.snowyrails.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A solid, permanently jammed decorative lift facade, not an operable door or shaft. */
public final class StationElevatorDoorBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty UPPER = BooleanProperty.create("upper");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    public StationElevatorDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(UPPER, false).setValue(RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UPPER, RIGHT);
    }
}
