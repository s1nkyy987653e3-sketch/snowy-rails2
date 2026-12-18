package com.snowyrails.block;

import com.snowyrails.blockentity.TrainGaugeBlockEntity;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class TrainGaugeBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public enum GaugeKind {
        SPEED,
        COAL
    }

    // Wall-mounted slim brass dials (flush against the wall behind FACING)
    private static final VoxelShape SHAPE_NORTH = Block.box(2.0, 2.0, 12.5, 14.0, 14.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(2.0, 2.0, 0.0, 14.0, 14.0, 3.5);
    private static final VoxelShape SHAPE_WEST = Block.box(12.5, 2.0, 2.0, 16.0, 14.0, 14.0);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0, 2.0, 2.0, 3.5, 14.0, 14.0);

    private final GaugeKind kind;

    public TrainGaugeBlock(GaugeKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true));
    }

    public GaugeKind getKind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING,net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainGaugeBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel) {
            TrainSavedData data = TrainSavedData.get(serverLevel);
            if (kind == GaugeKind.SPEED) {
                double kmh = TrainConstants.metersPerSecToKmh(data.getCurrentSpeed());
                String dirKey = data.getCurrentSpeed() < -0.05 ? "train.snowyrails.dir.reverse" : "train.snowyrails.dir.forward";
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.gauge.speed",
                                String.format("%.1f", kmh),
                                Component.translatable(dirKey),
                                ThrottleLeverBlock.throttleLabel(data.getThrottleLevel()))
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            } else {
                int pct = Math.round(data.getCoalFraction() * 100.0F);
                double units = data.getCoalTicks() / (double) TrainConstants.COAL_ITEM_TICKS;
                ChatFormatting color = pct <= 20 ? ChatFormatting.RED : (pct <= 45 ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.gauge.coal",
                                pct,
                                String.format("%.1f", units),
                                TrainConstants.MAX_COAL_UNITS)
                                .withStyle(color),
                        true
                );
            }
        }
        return InteractionResult.CONSUME;
    }
}
