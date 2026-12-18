package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rural-only outline; retains TrainChairBlock sitting and all saved block identities. */
public final class RuralChairBlock extends TrainChairBlock {
    public RuralChairBlock(Properties p){super(p);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        VoxelShape shape=Shapes.or(Block.box(1,0,1,15,9.5,15),Block.box(1,9.5,13,15,22,14.5));
        for(int i=0,n=(s.getValue(FACING).get2DDataValue()+2)%4;i<n;i++) {
            VoxelShape[] next={Shapes.empty()};
            shape.forAllBoxes((a,b,d,e,f,g)->next[0]=Shapes.or(next[0],Shapes.box(1-g,b,a,1-d,f,e)));
            shape=next[0];
        }
        return shape;
    }
}
