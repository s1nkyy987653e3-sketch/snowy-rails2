package com.snowyrails.blockentity;

import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.client.audio.ClientTvManager;
import com.snowyrails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * State holder of the dining-car TV. The channel list, the decoded frames and the
 * audio stream live on the client ({@link ClientTvManager}); the block entity only
 * relays the client tick so the renderer can animate the tube even when the player
 * is not looking directly at the TV.
 */
public class TrainTvBlockEntity extends BlockEntity {
    public TrainTvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAIN_TV.get(), pos, state);
    }

    public boolean isOn() {
        BlockState state = getBlockState();
        return state.hasProperty(TrainTvBlock.LIT) && state.getValue(TrainTvBlock.LIT);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TrainTvBlockEntity be) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTvManager.clientTick(pos, state));
        }
    }
}
