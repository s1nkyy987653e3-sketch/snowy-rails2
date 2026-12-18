package com.snowyrails.block;

import com.snowyrails.item.TrainCoalItem;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainManager;
import com.snowyrails.train.TrainSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class TrainFireboxBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public TrainFireboxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.35 + random.nextDouble() * 0.25;
        double cz = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.08) {
            level.playLocalSound(cx, cy, cz, SoundEvents.BLASTFURNACE_FIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.55F, 0.9F + random.nextFloat() * 0.2F, false);
        }
        Direction dir = state.getValue(FACING);
        double ox = dir.getStepX() * 0.54 + (random.nextDouble() - 0.5) * 0.32 * Math.abs(dir.getStepZ());
        double oz = dir.getStepZ() * 0.54 + (random.nextDouble() - 0.5) * 0.32 * Math.abs(dir.getStepX());
        if (random.nextInt(2) == 0) {
            com.snowyrails.client.ShipAttachedParticles.add(level,pos,ParticleTypes.FLAME, cx + ox, cy, cz + oz, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(4) == 0) {
            com.snowyrails.client.ShipAttachedParticles.add(level,pos,ParticleTypes.SMOKE, cx + ox, cy + 0.1, cz + oz, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.isAlive() || player.isRemoved()
                || player.isSpectator() || com.snowyrails.cold.PlayerActionState.isIncapacitated(player)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        TrainSavedData data = TrainSavedData.get(serverLevel);
        if(!canRefuel(data,pos)) {
            player.displayClientMessage(Component.translatable("message.snowyrails.firebox.not_train"),true);
            return InteractionResult.CONSUME;
        }
        if(!com.snowyrails.train.TrainControlAccess.canUse(serverLevel,player,pos,
                com.snowyrails.train.TrainControlAccess.Control.FIREBOX))return InteractionResult.CONSUME;
        state=serverLevel.getBlockState(pos);
        ItemStack stack = player.getItemInHand(hand);
        int fuelPerItem = fuelValueTicks(stack);

        if (fuelPerItem <= 0) {
            int pct = Math.round(data.getCoalFraction() * 100.0F);
            double units = data.getCoalTicks() / (double) TrainConstants.COAL_ITEM_TICKS;
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.firebox.hint",
                            pct,
                            String.format("%.1f", units),
                            TrainConstants.MAX_COAL_UNITS).withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResult.CONSUME;
        }

        if (data.getCoalTicks() >= TrainConstants.MAX_COAL_TICKS) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.firebox.full").withStyle(ChatFormatting.YELLOW),
                    true
            );
            return InteractionResult.CONSUME;
        }

        var loaded=com.snowyrails.train.TrainFuelLoading.load(data,stack,fuelPerItem,
                player.isShiftKeyDown(),player.getAbilities().instabuild);
        int consumed=loaded.items();
        if (consumed > 0) {
            TrainManager.syncFuelState(serverLevel,data);
            if (!state.getValue(LIT)&&com.snowyrails.train.TrainSavedData.get(serverLevel).isEngineRunning()) {
                serverLevel.setBlock(pos, state.setValue(LIT, true), 3);
            }
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.55F, 0.85F + serverLevel.random.nextFloat() * 0.25F);
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    player.getX() + player.getLookAngle().x * 1.1,
                    player.getEyeY() - 0.35,
                    player.getZ() + player.getLookAngle().z * 1.1,
                    8, 0.18, 0.15, 0.18, 0.02);

            int pct = Math.round(data.getCoalFraction() * 100.0F);
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.firebox.loaded", consumed, pct)
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        }
        return InteractionResult.CONSUME;
    }

    /** Uses ship-space block coordinates, same as authored train bounds and ignition. */
    public static boolean canRefuel(TrainSavedData data, BlockPos pos) {
        return com.snowyrails.train.TrainPower.aboard(data,pos);
    }

    private static int fuelValueTicks(ItemStack stack) {
        if (stack.getItem() instanceof TrainCoalItem trainCoal) {
            return trainCoal.getFireboxTicks();
        }
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            return TrainConstants.COAL_ITEM_TICKS;
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return TrainConstants.COAL_BLOCK_TICKS;
        }
        return 0;
    }
}
