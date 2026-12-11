package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Snapshot-based smoothing: never independently clips columns against an abrupt rectangular limit. */
public final class MansionOpenField {
    private static boolean replaceable(BlockState s){
        return s.isAir()||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)
            ||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)
            ||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY)||s.is(Blocks.ICE)
            ||s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)||s.is(Blocks.WATER)||s.is(Blocks.DIRT_PATH)
            ||s.is(Blocks.GRASS)||s.is(Blocks.FERN)||s.is(Blocks.DEAD_BUSH);
    }
    private static double groundHeight(ServerLevel l,int x,int z){
        int y=l.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1;
        // Do not mistake a tree crown or a detached snow shelf for terrain elevation.
        while(y>l.getMinBuildHeight()+1){
            var s=l.getBlockState(new BlockPos(x,y,z));
            if(s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)||s.is(Blocks.SNOW)||s.isAir()){y--;continue;}
            if(s.is(Blocks.SNOW_BLOCK)&&l.getBlockState(new BlockPos(x,y-1,z)).isAir()){y--;continue;}
            break;
        }
        return y;
    }
    public static void column(ServerLevel l,RouteSavedData r,int x,int z){
        apply(l,r,x,z,r.getBedY()); // Small core fixture and emergency-safe flat approach.
    }
    private static void apply(ServerLevel l,RouteSavedData r,int x,int z,double height){
        if(!MansionFieldMath.contains(x,z)||MansionFieldMath.house(x,z))return;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z,by=r.getBedY();
        int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,wx,wz)-1;
        int units=(int)Math.round((height+1)*8),full=Math.floorDiv(units,8)-1,layers=Math.floorMod(units,8);
        int high=Math.max(full+1,top),low=Math.max(l.getMinBuildHeight()+1,Math.min(by-16,full-3));
        for(int y=low;y<=high;y++){
            var p=new BlockPos(wx,y,wz);
            if(l.getBlockEntity(p)!=null||!replaceable(l.getBlockState(p)))return;
        }
        for(int y=low;y<=high;y++){
            var p=new BlockPos(wx,y,wz);
            var target=y<full?Blocks.DIRT.defaultBlockState():y==full?Blocks.SNOW_BLOCK.defaultBlockState():
                y==full+1&&layers>0?Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,layers):Blocks.AIR.defaultBlockState();
            if(!l.getBlockState(p).equals(target))l.setBlock(p,target,2|16);
        }
    }
    public static void prepareComplete(ServerLevel l,RouteSavedData r){
        for(int cx=Math.floorDiv(r.getOriginX()+MansionFieldMath.X0,16);cx<=Math.floorDiv(r.getOriginX()+MansionFieldMath.X1,16);cx++)
            for(int cz=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z0,16);cz<=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z1,16);cz++)l.getChunk(cx,cz);
        int w=MansionFieldMath.X1-MansionFieldMath.X0+1,h=MansionFieldMath.Z1-MansionFieldMath.Z0+1;
        double[] original=new double[w*h];
        for(int i=0;i<w;i++)for(int j=0;j<h;j++)original[i*h+j]=groundHeight(l,r.getOriginX()+MansionFieldMath.X0+i,r.getOriginZ()+MansionFieldMath.Z0+j);
        double[] smooth=MansionFieldMath.smooth(original,w,h);
        // Use the complete snapshot, not heights altered by earlier writes.
        for(int i=0;i<w;i++)for(int j=0;j<h;j++){
            int x=MansionFieldMath.X0+i,z=MansionFieldMath.Z0+j;
            double edge=MansionFieldMath.edgeWeight(x,z);
            if(edge==0)continue;
            double desired=r.getBedY()+(smooth[i*h+j]-r.getBedY())*MansionFieldMath.reliefWeight(x,z);
            apply(l,r,x,z,original[i*h+j]+(desired-original[i*h+j])*edge);
        }
    }
}
