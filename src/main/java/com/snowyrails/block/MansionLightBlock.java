package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dedicated, non-redstone mansion fixtures. Off means zero emitted block light. */
public final class MansionLightBlock extends HorizontalDirectionalBlock {
    private final String kind;
    public MansionLightBlock(String kind,Properties props) {
        super(props);this.kind=kind;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(BlockStateProperties.LIT,true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,BlockStateProperties.LIT);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        return kind.equals("hearth")?Block.box(0,0,0,16,7,16):kind.equals("pendant")?Block.box(3,0,3,13,16,13):Block.box(0,0,0,16,16,16);
    }
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
        if(!kind.equals("hearth")||!s.getValue(BlockStateProperties.LIT))return;
        l.addParticle(ParticleTypes.FLAME,p.getX()+.25+r.nextDouble()*.5,p.getY()+.45,p.getZ()+.25+r.nextDouble()*.5,0,.015,0);
        if(r.nextInt(5)==0)l.addParticle(ParticleTypes.SMOKE,p.getX()+.5,p.getY()+.7,p.getZ()+.5,0,.03,0);
        if(r.nextInt(12)==0)l.playLocalSound(p.getX()+.5,p.getY()+.5,p.getZ()+.5,net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE,net.minecraft.sounds.SoundSource.BLOCKS,.4F,.8F+r.nextFloat()*.4F,false);
    }
}
