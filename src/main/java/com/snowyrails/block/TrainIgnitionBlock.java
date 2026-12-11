package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.*;

/** Fixed cab ignition key; real block interaction supplies server reach/ship interaction checks. */
public class TrainIgnitionBlock extends HorizontalDirectionalBlock {
    public TrainIgnitionBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(BlockStateProperties.LIT,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,BlockStateProperties.LIT);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return switch(s.getValue(FACING)){
        case NORTH -> Block.box(3,2,6,13,13,16);
        case SOUTH -> Block.box(3,2,0,13,13,10);
        case EAST -> Block.box(0,2,3,10,13,13);
        default -> Block.box(6,2,3,16,13,13);
    };}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!l.isClientSide&&l instanceof ServerLevel server&&!player.isSpectator())com.snowyrails.train.TrainPower.turnKey(server,p,player);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
