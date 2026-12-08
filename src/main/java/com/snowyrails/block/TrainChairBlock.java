package com.snowyrails.block;

import com.snowyrails.entity.TrainSeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Custom vintage Pullman-style wooden & burgundy-velvet railway armchair.
 * Right-click to sit down (works seamlessly both on moving VS2 trains and in normal builds).
 */
public class TrainChairBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SEAT_BASE = Block.box(1.5, 0.0, 1.5, 14.5, 8.0, 14.5);
    private static final VoxelShape SHAPE_NORTH = Shapes.or(SEAT_BASE, Block.box(1.5, 8.0, 11.5, 14.5, 16.0, 14.5));
    private static final VoxelShape SHAPE_SOUTH = Shapes.or(SEAT_BASE, Block.box(1.5, 8.0, 1.5, 14.5, 16.0, 4.5));
    private static final VoxelShape SHAPE_WEST = Shapes.or(SEAT_BASE, Block.box(11.5, 8.0, 1.5, 14.5, 16.0, 14.5));
    private static final VoxelShape SHAPE_EAST = Shapes.or(SEAT_BASE, Block.box(1.5, 8.0, 1.5, 4.5, 16.0, 14.5));

    public TrainChairBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel) {
            return TrainSeatEntity.trySit(serverLevel, pos, state.getValue(FACING), player, 0.24, 0.04);
        }
        return InteractionResult.PASS;
    }
}
