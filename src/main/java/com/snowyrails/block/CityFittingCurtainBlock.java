package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** A two-block-high changing-room curtain which slides aside on right click. */
public final class CityFittingCurtainBlock extends DoorBlock {
    // Missing properties in a saved 0.12.3 block state use the default: a
    // one-block legacy curtain must not vanish on a neighbour update. Newly
    // placed curtains have two real halves and ordinary door removal rules.
    public static final BooleanProperty LEGACY = BooleanProperty.create("legacy");

    public CityFittingCurtainBlock(Properties properties) {
        super(properties, BlockSetType.OAK);
        registerDefaultState(defaultBlockState().setValue(LEGACY, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEGACY);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(LEGACY, false);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                  LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(LEGACY) && state.getValue(HALF) == DoubleBlockHalf.LOWER
                && direction == Direction.UP && !neighbour.is(this)) return state;
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    private static VoxelShape curtain(Direction facing, boolean open, boolean upper) {
        // The closed cloth fills the doorway; open cloth gathers at its left
        // edge. These boxes match the rotations in the blockstate JSON.
        VoxelShape fabric = switch (facing) {
            case EAST -> Block.box(7, 0, 0, 9, upper ? 14 : 16, open ? 3 : 16);
            case SOUTH -> Block.box(open ? 13 : 0, 0, 7, 16, upper ? 14 : 16, 9);
            case WEST -> Block.box(7, 0, open ? 13 : 0, 9, upper ? 14 : 16, 16);
            default -> Block.box(0, 0, 7, open ? 3 : 16, upper ? 14 : 16, 9);
        };
        if (!upper) return fabric;
        // The rail is above a standing player's head and remains in place when open.
        VoxelShape rail = facing.getAxis() == Direction.Axis.X
                ? Block.box(6, 14, 0, 10, 16, 16) : Block.box(0, 14, 6, 16, 16, 10);
        return Shapes.or(fabric, rail);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return curtain(state.getValue(FACING), state.getValue(OPEN), state.getValue(HALF) == DoubleBlockHalf.UPPER);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            BlockPos upperPos = lowerPos.above();
            BlockState lower = level.getBlockState(lowerPos);
            BlockState upper = level.getBlockState(upperPos);
            boolean open = !state.getValue(OPEN);
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            // When the player explicitly uses a legacy decoration, complete it
            // only if the space above is empty. Never overwrite a placed block.
            if (lower.is(this) && lower.getValue(LEGACY) && upper.isAir()
                    && upperPos.getY() < level.getMaxBuildHeight()) {
                lower = lower.setValue(LEGACY, false);
                upper = lower.setValue(HALF, DoubleBlockHalf.UPPER);
                level.setBlock(upperPos, upper, flags);
            }
            // Explicitly synchronize both halves, regardless of which was
            // clicked. A legacy curtain with an occupied upper space remains as-is.
            if (lower.is(this)) level.setBlock(lowerPos, lower.setValue(OPEN, open), flags);
            if (upper.is(this) && upper.getValue(HALF) == DoubleBlockHalf.UPPER)
                level.setBlock(upperPos, upper.setValue(OPEN, open), flags);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.55F, open ? 1.1F : 0.9F);
            level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
