package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Same shape/model as existing fixture, with a saved dark state and no off-state embers. */
public class PoweredTrainDecoBlock extends TrainDecoBlock {
    public PoweredTrainDecoBlock(ShapePreset s,Properties p){this(s,InteractionKind.NONE,ParticleKind.NONE,p);}
    public PoweredTrainDecoBlock(ShapePreset s,InteractionKind i,ParticleKind k,Properties p){super(s,i,k,p);registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,true));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(BlockStateProperties.LIT);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){if(s.getValue(BlockStateProperties.LIT))super.animateTick(s,l,p,r);}
}
