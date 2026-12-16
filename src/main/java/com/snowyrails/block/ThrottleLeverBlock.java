package com.snowyrails.block;

import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainManager;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ThrottleLeverBlock extends HorizontalDirectionalBlock {
    // 0 = Reverse (-1), 1 = Stop (0), 2..5 = Forward 1..4
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, 5);
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 15.0, 13.0);

    public ThrottleLeverBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(STEP, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STEP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(STEP, 1);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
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
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.throttle_scroll_hint",
                            throttleLabel(data.getThrottleLevel())).withStyle(ChatFormatting.GRAY),
                    true
            );
        }
        return InteractionResult.CONSUME;
    }

    public static void applyScroll(ServerLevel serverLevel, BlockPos pos, BlockState state, ServerPlayer player, int delta) {
        if(!com.snowyrails.train.TrainControlAccess.canUse(serverLevel,player,pos,
                com.snowyrails.train.TrainControlAccess.Control.THROTTLE))return;
        state=serverLevel.getBlockState(pos); // Never write a caller's stale facing/state back into the world.
        TrainSavedData data = TrainSavedData.get(serverLevel);
        int prevThrottle = data.getThrottleLevel();
        if(delta==0)return;
        int nextThrottle = TrainManager.adjustThrottle(serverLevel, Integer.signum(delta));
        int nextStep = TrainConstants.throttleToBlockStep(nextThrottle);
        if (state.getValue(STEP) != nextStep) {
            serverLevel.setBlock(pos, state.setValue(STEP, nextStep), 3);
        }

        if (nextThrottle == prevThrottle) {
            // Subtle end-stop mechanical bump
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.35F, 0.65F);
            return;
        }

        float pitch = 0.72F + nextStep * 0.11F;
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.85F, pitch);

        Component label = throttleLabel(nextThrottle);
        if (!ValkyrienSkiesBridge.isAvailable() && nextThrottle != 0) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.vs_missing_short").withStyle(ChatFormatting.GOLD),
                    true
            );
        } else if (nextThrottle != 0 && !data.hasCoal()) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.throttle_no_coal", label).withStyle(ChatFormatting.RED),
                    true
            );
        } else if (nextThrottle != 0 && data.isBrakeEngaged()) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.throttle_brake_hint", label).withStyle(ChatFormatting.YELLOW),
                    true
            );
        } else {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.throttle_set", label).withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    public static Component throttleLabel(int throttle) {
        return switch (throttle) {
            case -1 -> Component.translatable("train.snowyrails.throttle.reverse");
            case 0 -> Component.translatable("train.snowyrails.throttle.stop");
            case 1 -> Component.translatable("train.snowyrails.throttle.1");
            case 2 -> Component.translatable("train.snowyrails.throttle.2");
            case 3 -> Component.translatable("train.snowyrails.throttle.3");
            default -> Component.translatable("train.snowyrails.throttle.4");
        };
    }
}
