package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** A six-tile, 3 by 2 billiard table. Breaking any tile removes the other tiles. */
public final class VillageBilliardTableBlock extends Block {
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 1);
    private static final VoxelShape TOP = Block.box(0, 11, 0, 16, 15, 16);

    public VillageBilliardTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COL, 0).setValue(ROW, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COL, ROW);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos origin = context.getClickedPos();
        Level level = context.getLevel();
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                BlockPos pos = origin.offset(col, 0, row);
                if (!level.getWorldBorder().isWithinBounds(pos)
                        || !level.getBlockState(pos).canBeReplaced(context)) return null;
            }
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                if (col == 0 && row == 0) continue;
                level.setBlock(pos.offset(col, 0, row), state.setValue(COL, col).setValue(ROW, row), 3);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!level.isClientSide && !state.is(replacement.getBlock())) {
            BlockPos origin = pos.offset(-state.getValue(COL), 0, -state.getValue(ROW));
            for (int col = 0; col < 3; col++) {
                for (int row = 0; row < 2; row++) {
                    BlockPos other = origin.offset(col, 0, row);
                    if (other.equals(pos)) continue;
                    BlockState piece = level.getBlockState(other);
                    if (piece.is(this) && piece.getValue(COL) == col && piece.getValue(ROW) == row) {
                        // Remove without drops: the piece the player broke is the single drop.
                        level.removeBlock(other, false);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int col = state.getValue(COL), row = state.getValue(ROW);
        if (col == 1) return TOP;
        double x0 = col == 0 ? 2 : 12;
        double z0 = row == 0 ? 2 : 12;
        return Shapes.or(TOP, Block.box(x0, 0, z0, x0 + 2, 11, z0 + 2));
    }
}
