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

/** Village-only geometry; transparent packages still have a physical wooden rack. */
public final class RuralFixtureBlock extends HorizontalDirectionalBlock {
    private final String kind;
    public RuralFixtureBlock(String kind,Properties properties) {
        super(properties);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        VoxelShape shape;
        if(kind.equals("flue_sleeve"))shape=Shapes.block();
        else if(kind.equals("flue"))shape=Shapes.or(Block.box(10,0,11,14,16,15),Block.box(9,0,10,15,2,16));
        else if(kind.equals("wall_clock"))shape=Block.box(3,1,12.3,13,16.5,16);
        else if(kind.equals("stove"))shape=Shapes.or(Block.box(0,0,1,16,14.3,16),Block.box(9,14.3,11,13,16,15));
        else if(kind.equals("wood_basket"))shape=Block.box(1,0,2,15,9,14);
        else if(kind.equals("shop_sign"))shape=Block.box(-16,0,14,32,14,16);
        else if(kind.startsWith("address"))shape=Shapes.or(Block.box(6,0,8,10,30,12),Block.box(-5,14,4,23,31,9));
        else if(kind.equals("till"))shape=Block.box(2,0,3,14,11,14);
        else if(kind.equals("drink_fridge"))shape=Block.box(0,0,0,16,29,16);
        else if(kind.equals("table")||kind.equals("washstand"))shape=Block.box(0,0,1,16,14,15);
        else if(kind.equals("freezer"))shape=Block.box(0,0,1,16,13,15);
        else shape=Block.box(0,0,1,16,16,16);
        int rotations=state.getValue(FACING).get2DDataValue();
        // Direction's numeric order is south/west/north/east; models start north.
        rotations=(rotations+2)%4;
        for(int i=0;i<rotations;i++) {
            VoxelShape[] next={Shapes.empty()};
            shape.forAllBoxes((a,b,c,d,e,f)->next[0]=Shapes.or(next[0],Shapes.box(1-f,b,a,1-c,e,d)));
            shape=next[0];
        }
        return shape;
    }
}
