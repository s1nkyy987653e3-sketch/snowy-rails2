package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** Exterior reconstruction of the supplied photograph. u=front width, v=depth from railway. */
public final class ReferenceHouse {
    private ReferenceHouse(){}
    public static BlockState state(int x,int y,int z) {
        int u=z+17,v=x-25;
        BlockState air=Blocks.AIR.defaultBlockState();
        if(y<0)return Blocks.STONE_BRICKS.defaultBlockState();
        if(y==0)return (v<13?ModBlocks.REFERENCE_PAVING.get():Blocks.SMOOTH_QUARTZ).defaultBlockState();
        BlockState result=air;
        boolean right=u>=20&&u<=33&&v>=1&&v<=28;
        boolean left=u>=1&&u<=24&&v>=13&&v<=31;
        // Right projecting gable: white ground floor and front, slate side return.
        if(right) {
            int roof=10+Math.min(u-20,33-u);
            boolean front=v==1,back=v==28,side=u==20||u==33;
            if((front||back||side)&&y<roof) {
                result=(front||y<7?ModBlocks.REFERENCE_STUCCO.get():ModBlocks.REFERENCE_SLATE.get()).defaultBlockState();
                boolean frontLower=front&&u>=22&&u<=31&&y<=5;
                boolean frontTall=front&&u>=25&&u<=28&&y>=7&&y<=12;
                boolean frontUpper=front&&false;
                boolean sideCorner=false;
                boolean sideWindows=u==33&&(v>=12&&v<=17)&&y>=2&&y<=5;
                if(frontLower||frontTall||frontUpper||sideCorner||sideWindows)result=ModBlocks.REFERENCE_GLASS.get().defaultBlockState();
                if(front&&false)result=ModBlocks.REFERENCE_FRAME.get().defaultBlockState();
            }
        }
        // Perpendicular rear wing: dark tile facing above a clean white plinth.
        if(left) {
            int roof=8+Math.min(v-13,31-v);
            if((v==13||v==31||u==1||u==24)&&y<roof) {
                result=(y<=4?ModBlocks.REFERENCE_STUCCO.get():ModBlocks.REFERENCE_SLATE.get()).defaultBlockState();
                if(v==13&&u>=15&&u<=18&&y<=7||u==1&&(v>=20&&v<=24)&&y>=2&&y<=5)
                    result=ModBlocks.REFERENCE_GLASS.get().defaultBlockState();
            }
        }
        // Double-height glazed link between the carport and the projecting gable.
        if(u>=14&&u<=19&&v>=5&&v<=13) {
            if((v==5||v==13||u==14||u==19)&&y<=10)result=ModBlocks.REFERENCE_GLASS.get().defaultBlockState();
            if(y==11)result=ModBlocks.REFERENCE_FRAME.get().defaultBlockState();
            if((u==14||u==19)&&v==5&&y<=10)result=ModBlocks.REFERENCE_FRAME.get().defaultBlockState();
            if(v==5&&u==16&&y<=2)result=air; // actual entrance fitted after construction
        }
        // Low garage/carport frame, garage door set back from the front portico.
        if(u>=0&&u<=13&&v<=12) {
            if((u==0||u==13)&&v==1&&y<=5)result=ModBlocks.REFERENCE_STUCCO.get().defaultBlockState();
            if(y==5&&(v==1||u==0||u==13))result=ModBlocks.REFERENCE_STUCCO.get().defaultBlockState();
            if(y==6)result=Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.BOTTOM);
            if(v==8&&u>=5&&u<=12&&y<=4)result=ModBlocks.REFERENCE_GARAGE.get().defaultBlockState();
            if((v==8&&u==4||u==12&&v>=9)&&y<=5)result=ModBlocks.REFERENCE_FRAME.get().defaultBlockState();
        }
        if(right&&left&&u>20&&u<24&&v>13&&v<28)result=air; // no partition or buried wall at the wing intersection
        // Roof unions are evaluated last, suppressing internal roof/wall fragments.
        int rightHeight=u>=19&&u<=34?10+Math.min(u-20,33-u):-100;
        int leftHeight=v>=12&&v<=32?8+Math.min(v-13,31-v):-100;
        boolean rr=u>=19&&u<=34&&v>=0&&v<=29;
        boolean lr=v>=12&&v<=32&&u>=0&&u<=25;
        int envelope=Math.max(rr?rightHeight:-100,lr?leftHeight:-100);
        if((right||left)&&result!=air&&y>=envelope&&envelope>0)result=air;
        if(rr&&y==rightHeight&&(!lr||rightHeight>=leftHeight)) {
            boolean fascia=v==0||v==29;
            result=stairs(fascia?ModBlocks.REFERENCE_WHITE_STAIRS.get():ModBlocks.REFERENCE_ROOF_STAIRS.get(),u<=26?Direction.SOUTH:Direction.NORTH,Half.BOTTOM);
        }
        if(lr&&y==leftHeight&&(!rr||leftHeight>rightHeight))
            result=stairs((u==0||u==25)?ModBlocks.REFERENCE_WHITE_STAIRS.get():ModBlocks.REFERENCE_ROOF_STAIRS.get(),v<=22?Direction.EAST:Direction.WEST,Half.BOTTOM);
        // Continuous full-block roof backing closes stair half-voxel gaps and roof valleys.
        if(envelope>0&&y==envelope-1)
            result=ModBlocks.REFERENCE_TILE.get().defaultBlockState();
        // Vertical valley/overhang closures where one roof ends above the other.
        int adjacent=Math.min(Math.min(envelope(u-1,v),envelope(u+1,v)),
                Math.min(envelope(u,v-1),envelope(u,v+1)));
        if(envelope>0&&adjacent>0&&y>=adjacent&&y<envelope)
            result=ModBlocks.REFERENCE_TILE.get().defaultBlockState();
        // Full gable boundary to the underside of the roof, including wing junctions.
        boolean boundaryRight=right&&(u==20||u==33||v==1||v==28);
        boolean boundaryLeft=left&&(u==1||u==24||v==13||v==31);
        boolean insideRight=u>20&&u<33&&v>1&&v<28;
        boolean insideLeft=u>1&&u<24&&v>13&&v<31;
        if(y<envelope-1&&result.isAir()&&((boundaryRight&&!insideLeft)||(boundaryLeft&&!insideRight)))
            result=ModBlocks.REFERENCE_STUCCO.get().defaultBlockState();
        // Enclose the recessed garage behind the open carport.
        if(u>=0&&u<=13&&v>=8&&v<=12&&y<=5&&
                (u==0||u==13||v==12||(v==8&&(u<5||u>12||y==5))))
            result=ModBlocks.REFERENCE_STUCCO.get().defaultBlockState();
        // The tall link intersects both roof overhangs. Roof stairs must NOT replace
        // its glazing with a half-block air slot; reassert the continuous glass skin.
        if(u>=14&&u<=19&&v>=5&&v<=13&&y<=10&&(v==5||v==13||u==14||u==19)) {
            result=((u==14||u==19)&&v==5?ModBlocks.REFERENCE_FRAME.get():ModBlocks.REFERENCE_GLASS.get()).defaultBlockState();
            if(v==5&&u==16&&y<=2)result=air;
        }
        return result;
    }
    private static int envelope(int u,int v) {
        int right=u>=19&&u<=34&&v>=0&&v<=29?10+Math.min(u-20,33-u):1000;
        int left=v>=12&&v<=32&&u>=0&&u<=25?8+Math.min(v-13,31-v):1000;
        if(right==1000)return left;
        if(left==1000)return right;
        return Math.max(right,left);
    }
    public static BlockState stairs(Block block,Direction facing,Half half) {
        return block.defaultBlockState().setValue(StairBlock.FACING,facing).setValue(StairBlock.HALF,half).setValue(StairBlock.SHAPE,StairsShape.STRAIGHT);
    }
}
