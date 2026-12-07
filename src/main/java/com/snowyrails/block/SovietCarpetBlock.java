package com.snowyrails.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Seamless 3x2 ornate Soviet crimson-gold wall carpet ("бабушкин ковёр") mounted on a brass rod
 * over lacquered train wood paneling, backed by green riveted exterior railway steel so it can
 * sit directly behind beds in the sleeper wagon without encroaching on interior block space.
 * <p>
 * FACING is the direction the carpet artwork faces (inward toward the bedroom).
 * COL (0..2) goes left-to-right when standing in front of the carpet looking at it.
 * ROW (0..1): 0 = lower edge with cream fringe tassels, 1 = upper edge with brass hanging rod.
 */
public class SovietCarpetBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 1);

    public SovietCarpetBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(COL, 1)
                .setValue(ROW, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COL, ROW);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(COL, 1)
                .setValue(ROW, 1);
    }
}
