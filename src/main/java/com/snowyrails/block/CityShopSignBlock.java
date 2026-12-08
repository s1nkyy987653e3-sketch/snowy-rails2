package com.snowyrails.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** One of the two independently placeable halves of a city storefront sign. */
public final class CityShopSignBlock extends TrainDecoBlock {
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    public CityShopSignBlock(Properties properties) {
        super(ShapePreset.WALL_PLAQUE, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RIGHT);
    }

    /** Sneak-place for the right half; ordinary placement gives the left half. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(RIGHT,
                context.getPlayer() != null && context.getPlayer().isShiftKeyDown());
    }
}
