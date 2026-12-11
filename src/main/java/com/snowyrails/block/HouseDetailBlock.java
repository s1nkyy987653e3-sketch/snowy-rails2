package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Small interior details have thin collision, unlike full-cube village fixtures. */
public final class HouseDetailBlock extends HorizontalDirectionalBlock {
    private final String kind;
    public HouseDetailBlock(String kind,Properties properties) {
        super(properties);this.kind=kind;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        VoxelShape shape=kind.startsWith("rug_")?Block.box(0,0,0,16,0.5,16):
                kind.startsWith("car_")?Block.box(-16,0,0,32,kind.equals("car_front")||kind.equals("car_rear")?12:23,16):
                kind.startsWith("gift_")?Block.box(1,0,1,15,14,15):
                kind.equals("place_setting")?Block.box(1,0,1,15,4,15):
                kind.equals("fir_bough")?Block.box(0,0,0,16,14,16):Block.box(0,0,14,16,16,16);
        int rotations=(state.getValue(FACING).get2DDataValue()+2)%4;
        for(int i=0;i<rotations;i++) {
            VoxelShape[] next={Shapes.empty()};
            shape.forAllBoxes((a,b,c,d,e,f)->next[0]=Shapes.or(next[0],Shapes.box(1-f,b,a,1-c,e,d)));
            shape=next[0];
        }
        return shape;
    }
}
