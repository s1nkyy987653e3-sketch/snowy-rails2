package com.snowyrails.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.shapes.VoxelShape;

public class CoffeeMugBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 7.0, 11.0);
    private static final String LAST_SIP_TAG = "snowyrails_last_coffee_tick";
    private static final long SIP_COOLDOWN_TICKS = 200L; // 10 seconds

    public CoffeeMugBlock(Properties properties) {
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
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
            double y = pos.getY() + 0.48;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.14;
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.015, 0.0);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        long now = level.getGameTime();
        long last = player.getPersistentData().getLong(LAST_SIP_TAG);
        if (now - last < SIP_COOLDOWN_TICKS) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.coffee.warm").withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResult.CONSUME;
        }

        player.getPersistentData().putLong(LAST_SIP_TAG, now);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.7F, 1.05F);
        player.getFoodData().eat(1, 0.4F);
        player.displayClientMessage(
                Component.translatable("message.snowyrails.coffee.sip").withStyle(ChatFormatting.GOLD),
                true
        );
        return InteractionResult.CONSUME;
    }
}
