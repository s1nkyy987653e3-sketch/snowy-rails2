package com.snowyrails.blockentity;

import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TrainGaugeBlockEntity extends BlockEntity {
    public TrainGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAIN_GAUGE.get(), pos, state);
    }

    public TrainGaugeBlock.GaugeKind getKind() {
        if (getBlockState().getBlock() instanceof TrainGaugeBlock gauge) {
            return gauge.getKind();
        }
        return TrainGaugeBlock.GaugeKind.SPEED;
    }
}
