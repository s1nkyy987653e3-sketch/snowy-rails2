package com.snowyrails.block;

import com.snowyrails.train.TrainManager;
import com.snowyrails.train.TrainSavedData;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BrakeLeverBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty ENGAGED = BooleanProperty.create("engaged");
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 15.0, 13.0);

    public BrakeLeverBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ENGAGED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENGAGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(ENGAGED, true);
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
            boolean engaged = TrainSavedData.get(serverLevel).isBrakeEngaged();
            Component brakeState = Component.translatable(engaged
                    ? "train.snowyrails.brake.on" : "train.snowyrails.brake.off");
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.train.brake_scroll_hint", brakeState)
                            .withStyle(ChatFormatting.GRAY),
                    true
            );
        }
        return InteractionResult.CONSUME;
    }

    public static void applyScroll(ServerLevel serverLevel, BlockPos pos, BlockState state, ServerPlayer player, boolean engage) {
        if(!com.snowyrails.train.TrainControlAccess.canUse(serverLevel,player,pos,
                com.snowyrails.train.TrainControlAccess.Control.BRAKE))return;
        state=serverLevel.getBlockState(pos); // Never write a caller's stale facing/state back into the world.
        TrainSavedData data = TrainSavedData.get(serverLevel);
        boolean wasEngaged = data.isBrakeEngaged();
        if (wasEngaged == engage) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.35F, 0.65F);
            return;
        }

        data.setBrakeEngaged(engage);
        TrainManager.syncCabControlBlocks(serverLevel, data);
        TrainManager.broadcastTrainState(serverLevel, data);

        if (state.getValue(ENGAGED) != engage) {
            serverLevel.setBlock(pos, state.setValue(ENGAGED, engage), 3);
        }

        // Authentic iron lever clunk + pneumatic steam-brake hiss
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, engage ? 0.65F : 1.15F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, engage ? 1.4F : 1.85F);

        player.displayClientMessage(
                Component.translatable(engage
                                ? "message.snowyrails.train.brake_on"
                                : "message.snowyrails.train.brake_off")
                        .withStyle(engage ? ChatFormatting.RED : ChatFormatting.GREEN),
                true
        );
    }
}
