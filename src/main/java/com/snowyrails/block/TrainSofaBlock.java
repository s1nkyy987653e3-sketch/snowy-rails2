package com.snowyrails.block;

import com.snowyrails.entity.TrainSeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Plush modular vintage crimson-velvet railway sofa that auto-connects side-by-side
 * and lets players sit down (even right beside the sleeping black cat in Wagon 2!).
 */
public class TrainSofaBlock extends HorizontalDirectionalBlock {
    public enum SofaPart implements StringRepresentable {
        SINGLE("single"),
        LEFT("left"),
        MIDDLE("middle"),
        RIGHT("right");

        private final String id;

        SofaPart(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return this.id;
        }
    }

    public static final EnumProperty<SofaPart> PART = EnumProperty.create("part", SofaPart.class);

    private static final VoxelShape SEAT_BASE = Block.box(0.0, 0.0, 0.0, 16.0, 7.6, 16.0);
    private static final VoxelShape SHAPE_NORTH = Shapes.or(SEAT_BASE, Block.box(0.0, 7.6, 12.0, 16.0, 16.0, 16.0));
    private static final VoxelShape SHAPE_SOUTH = Shapes.or(SEAT_BASE, Block.box(0.0, 7.6, 0.0, 16.0, 16.0, 4.0));
    private static final VoxelShape SHAPE_WEST = Shapes.or(SEAT_BASE, Block.box(12.0, 7.6, 0.0, 16.0, 16.0, 16.0));
    private static final VoxelShape SHAPE_EAST = Shapes.or(SEAT_BASE, Block.box(0.0, 7.6, 0.0, 4.0, 16.0, 16.0));

    public TrainSofaBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, SofaPart.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(PART, computePart(ctx.getLevel(), ctx.getClickedPos(), facing));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        if (dir == facing.getClockWise() || dir == facing.getCounterClockWise()) {
            return state.setValue(PART, computePart(level, pos, facing));
        }
        return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    private SofaPart computePart(BlockGetter level, BlockPos pos, Direction facing) {
        // Sitter's left is counter-clockwise from facing; sitter's right is clockwise from facing
        BlockState onLeft = level.getBlockState(pos.relative(facing.getCounterClockWise()));
        BlockState onRight = level.getBlockState(pos.relative(facing.getClockWise()));
        boolean connLeft = onLeft.getBlock() instanceof TrainSofaBlock && onLeft.getValue(FACING) == facing;
        boolean connRight = onRight.getBlock() instanceof TrainSofaBlock && onRight.getValue(FACING) == facing;
        if (connLeft && connRight) return SofaPart.MIDDLE;
        if (connLeft) return SofaPart.RIGHT;
        if (connRight) return SofaPart.LEFT;
        return SofaPart.SINGLE;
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
            return TrainSeatEntity.trySit(serverLevel, pos, state.getValue(FACING), player, 0.24, 0.06);
        }
        return InteractionResult.PASS;
    }
}
