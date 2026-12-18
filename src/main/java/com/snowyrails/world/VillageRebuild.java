package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;

/** Explicit admin-only replacement, never run on loading a saved station. Make a world backup first. */
public final class VillageRebuild {
    private VillageRebuild() { }
    private record Stored(BlockPos pos,BlockState state,CompoundTag tag) { }
    public static boolean rebuild(ServerLevel level) {
        RouteSavedData route=RouteSavedData.get(level);
        if(!route.isInitialized()||!route.isStationBuilt(2))return false;
        return rebuildLoadedArea(level,route.getOriginX(),route.getBedY(),route.getOriginZ()+10000);
    }
    /** Explicit replacement entry point also used by the inventory-preservation regression test. */
    public static boolean rebuildLoadedArea(ServerLevel level,int ox,int by,int sz) {
        // Require the whole reservation to be loaded. No synchronous chunk generation.
        for(int cx=Math.floorDiv(ox-55,16);cx<=Math.floorDiv(ox+55,16);cx++)
            for(int cz=Math.floorDiv(sz-70,16);cz<=Math.floorDiv(sz+70,16);cz++)
                if(!level.hasChunk(cx,cz))return false;
        var stored=new ArrayList<Stored>();
        for(int x=-55;x<=55;x++) {
            if(x>=-12&&x<=8)continue;
            for(int z=-70;z<=70;z++)for(int y=0;y<=27;y++) {
                BlockPos pos=new BlockPos(ox+x,by+y,sz+z);
                var be=level.getBlockEntity(pos);
                if(be!=null&&!(be instanceof SignBlockEntity))stored.add(new Stored(pos,level.getBlockState(pos),be.saveWithFullMetadata()));
            }
        }
        // Detach inventories before removing shells, so onRemove cannot drop/duplicate their contents.
        for(var item:stored)level.removeBlockEntity(item.pos());
        for(int x=-55;x<=55;x++) {
            if(x>=-12&&x<=8)continue;
            for(int z=-70;z<=70;z++)for(int y=0;y<=27;y++)
                level.setBlock(new BlockPos(ox+x,by+y,sz+z),(y==0?Blocks.SNOW_BLOCK:Blocks.AIR).defaultBlockState(),2);
        }
        for(var bandit:level.getEntitiesOfClass(com.snowyrails.entity.BanditEntity.class,
                new AABB(ox-55,by,sz-70,ox+55,by+28,sz+70)))bandit.discard();
        StationTwoVillage.build(level,ox,by,sz,new ArrayList<>());
        for(var item:stored) {
            level.removeBlockEntity(item.pos());
            level.setBlock(item.pos(),Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
            level.setBlock(item.pos(),item.state(),Block.UPDATE_CLIENTS);
            var be=level.getBlockEntity(item.pos());
            if(be!=null){be.load(item.tag());be.setChanged();}
        }
        return true;
    }
}
