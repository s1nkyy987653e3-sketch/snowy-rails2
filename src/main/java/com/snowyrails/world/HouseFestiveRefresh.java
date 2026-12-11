package com.snowyrails.world;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Explicit requested edits layered over the unchanged author export. */
public final class HouseFestiveRefresh {
    public static final int[][] ENTRY={{22,5,16,0},{26,5,20,1},{21,5,20,2}};
    public static BlockState overlay(PlayerHouseTemplate t,int x,int y,int z){
        if(y<0)return null;
        var original=t.state(x,y,z);
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(original.getBlock()).getPath();
        if(id.startsWith("holiday_car_")||(x==0&&y==28&&z==0&&original.is(Blocks.DIRT))
                ||(y>=3&&(z==0||z==36||x==34)&&(original.is(Blocks.SNOW_BLOCK)||original.is(Blocks.SNOW))))return Blocks.AIR.defaultBlockState();
        for(var p:ENTRY)if(x==p[0]&&y==p[1]&&z==p[2])return ModBlocks.HOUSE_DETAILS.get(p[3]==2?"wreath":"stocking").get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING,p[3]==0?Direction.SOUTH:Direction.NORTH);
        return null;
    }
    public static boolean apply(ServerLevel l,RouteSavedData r){
        int ox=r.getOriginX()+StartingMansion.MIN_X,by=r.getBedY()-2,oz=r.getOriginZ()+StartingMansion.MIN_Z;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)if(!l.hasChunkAt(new BlockPos(ox+x,by,oz+z)))return false;
        var t=PlayerHouseTemplate.load(l);
        for(int y=3;y<29;y++)for(int z=0;z<37;z++)for(int x=0;x<35;x++){
            var target=overlay(t,x,y,z);if(target==null)target=t.treeGift(x,y,z);if(target==null)continue;
            var pos=new BlockPos(ox+x,by+y,oz+z);var actual=l.getBlockState(pos);
            boolean unchanged=actual.equals(t.state(x,y,z));
            // Previous refresh placed12 full gifts in these exact authored carpet cells.
            boolean previous=false;
            for(var p:PlayerHouseTemplate.EXTRA_TREE_GIFTS)if(x==p[0]&&y==p[1]&&z==p[2])
                previous=actual.is(ModBlocks.MANSION_FIXTURES.get("gift").get())||actual.is(ModBlocks.HOUSE_DETAILS.get("gift_green").get())||actual.is(ModBlocks.HOUSE_DETAILS.get("gift_gold").get());
            if(l.getBlockEntity(pos)==null&&(unchanged||previous))l.setBlock(pos,target,3);
        }
        return true;
    }
}
