package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** Additive only: two tree rings. Never grades, clears, fills or resurfaces terrain. */
public final class MansionForestApproach {
    public static final int TREES=MansionApproachMath.TREES;
    public static boolean tree(ServerLevel l,RouteSavedData r,int index){
        int x=MansionApproachMath.treeX(index),z=MansionApproachMath.treeZ(index);
        if(MansionApproachMath.opening(x,z))return true;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)
            if(!l.hasChunkAt(new BlockPos(wx+dx,r.getBedY(),wz+dz)))return false;
        int ground=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
        var base=new BlockPos(wx,ground,wz);var support=l.getBlockState(base);
        if(!(support.is(BlockTags.DIRT)||support.is(Blocks.SNOW_BLOCK)||support.is(Blocks.SNOW)))return true;
        if(!support.is(Blocks.SNOW)&&!support.isFaceSturdy(l,base,Direction.UP))return true;
        int height=9+Math.floorMod(index*17,4);
        if(ground+height>=l.getMaxBuildHeight())return true;
        // Reject the entire candidate if any occupied cell would be replaced, even a snow layer.
        for(int dy=1;dy<=height;dy++)for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
            var p=new BlockPos(wx+dx,ground+dy,wz+dz);
            if(l.getBlockEntity(p)!=null||!l.getBlockState(p).isAir())return true;
        }
        for(int dy=2;dy<=height;dy++){
            int radius=dy>=height-1?1:dy%2==0?3:2;
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)
                if((dx!=0||dz!=0)&&Math.abs(dx)+Math.abs(dz)<=radius+1)
                    l.setBlock(new BlockPos(wx+dx,ground+dy,wz+dz),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2|16);
        }
        for(int dy=1;dy<height;dy++)l.setBlock(new BlockPos(wx,ground+dy,wz),Blocks.SPRUCE_LOG.defaultBlockState(),2|16);
        return true;
    }
    /** Preload and add trees before entry; no old grading or path migration is run. */
    public static void prepareComplete(ServerLevel l,RouteSavedData r){
        for(int cx=Math.floorDiv(r.getOriginX()-167,16);cx<=Math.floorDiv(r.getOriginX()-77,16);cx++)
            for(int cz=Math.floorDiv(r.getOriginZ()-45,16);cz<=Math.floorDiv(r.getOriginZ()+45,16);cz++)l.getChunk(cx,cz);
        for(int i=0;i<TREES;i++)if(!tree(l,r,i))throw new IllegalStateException("Tree ring chunk not ready");
    }
}
