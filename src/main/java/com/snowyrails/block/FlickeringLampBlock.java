package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Vintage Soviet caged ceiling railway lightbulb & green-glass bedside table lamp.
 * Onboard train ceiling lamps are ticked by TrainManager for synchronized, tasteful,
 * occasional flickering bursts with soft warm relay/hum audio (no spammy client crackles).
 * Players can also toggle any lamp manually with RMB.
 */
public class FlickeringLampBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    private static final VoxelShape CEILING_SHAPE = Block.box(4.0, 10.2, 4.0, 12.0, 16.0, 12.0);
    private static final VoxelShape DESK_SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 12.0, 12.0);

    private final boolean hanging;

    public FlickeringLampBlock(boolean hanging, Properties properties) {
        super(properties);
        this.hanging = hanging;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(LIT, true)
                .setValue(ENABLED, true));
    }

    public boolean isHanging() {
        return hanging;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, ENABLED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return hanging ? CEILING_SHAPE : DESK_SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean nextEnabled = !state.getValue(ENABLED);
            level.setBlock(pos, state.setValue(ENABLED, nextEnabled).setValue(LIT, nextEnabled), 3);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS,
                    0.42F, nextEnabled ? 1.32F : 0.95F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (hanging && state.getValue(ENABLED) && !state.getValue(LIT) && random.nextFloat() < 0.25F) {
            level.addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.14,
                    pos.getY() + 0.72,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.14,
                    0.0, -0.015, 0.0
            );
        }
    }
}
