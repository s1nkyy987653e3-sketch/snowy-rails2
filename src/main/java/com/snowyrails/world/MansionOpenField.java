package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** One-time restoration of a level snowy field, including old natural hills and generated trees. */
public final class MansionOpenField {
    private static boolean replaceable(BlockState s){
        return s.isAir()||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)
            ||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)
            ||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY)||s.is(Blocks.ICE)
            ||s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)||s.is(Blocks.WATER)||s.is(Blocks.DIRT_PATH)
            ||s.is(Blocks.GRASS)||s.is(Blocks.FERN)||s.is(Blocks.DEAD_BUSH);
    }
    public static void column(ServerLevel l,RouteSavedData r,int x,int z){
        if(!MansionFieldMath.contains(x,z)||MansionFieldMath.house(x,z))return;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z,by=r.getBedY();
        int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,wx,wz)-1;
        int high=Math.max(by+1,top),low=Math.max(l.getMinBuildHeight()+1,by-16);
        // Protect the entire column when any non-terrain build/container occupies it.
        for(int y=low;y<=high;y++){
            var p=new BlockPos(wx,y,wz);
            if(l.getBlockEntity(p)!=null||!replaceable(l.getBlockState(p)))return;
        }
        for(int y=low;y<=high;y++){
            var p=new BlockPos(wx,y,wz);
            var target=y<by?Blocks.DIRT.defaultBlockState():y==by?Blocks.SNOW_BLOCK.defaultBlockState():Blocks.AIR.defaultBlockState();
            if(!l.getBlockState(p).equals(target))l.setBlock(p,target,2|16);
        }
    }
    public static void prepareComplete(ServerLevel l,RouteSavedData r){
        for(int cx=Math.floorDiv(r.getOriginX()+MansionFieldMath.X0,16);cx<=Math.floorDiv(r.getOriginX()+MansionFieldMath.X1,16);cx++)
            for(int cz=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z0,16);cz<=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z1,16);cz++)l.getChunk(cx,cz);
        for(int x=MansionFieldMath.X0;x<=MansionFieldMath.X1;x++)for(int z=MansionFieldMath.Z0;z<=MansionFieldMath.Z1;z++)column(l,r,x,z);
    }
}
