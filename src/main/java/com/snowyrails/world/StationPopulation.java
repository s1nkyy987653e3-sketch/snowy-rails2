package com.snowyrails.world;

import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** Bounded, saved resident slots. An unloaded or dead resident is never automatically duplicated. */
public final class StationPopulation {
    public static final int RESIDENTS_PER_STATION=12;
    private StationPopulation(){}
    private static final class Progress extends SavedData {
        final CompoundTag slots=new CompoundTag();
        static Progress load(CompoundTag tag){var p=new Progress();p.slots.merge(tag);return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.merge(slots);return tag;}
    }
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(level.getGameTime()%40!=0)return;
        for(int station=1;station<=4;station++) {
            final int centre=route.getOriginZ()+station*5000;
            if(!route.isStationBuilt(station)||level.players().stream().noneMatch(p->
                    Math.abs(p.getX()-route.getOriginX())<180&&Math.abs(p.getZ()-centre)<150))continue;
            // At most two new residents per station per pulse.
            int added=0;
            for(int slot=0;slot<RESIDENTS_PER_STATION&&added<2;slot++)if(ensure(level,route,station,slot)!=null)added++;
        }
    }
    public static SurvivorEntity ensure(ServerLevel level,RouteSavedData route,int station,int slot) {
        if(station<1||station>4||slot<0||slot>=RESIDENTS_PER_STATION||!route.isStationBuilt(station))return null;
        var progress=level.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_station_population_v1");
        String key=route.getOriginX()+","+route.getOriginZ()+","+station+","+slot;
        if(progress.slots.hasUUID(key))return null;
        BlockPos preferred=preferred(route,station,slot);
        BlockPos spot=findFloor(level,preferred);
        if(spot==null)return null;
        var resident=ModEntities.SURVIVOR.get().create(level);if(resident==null)return null;
        resident.configureForHouse(spot,5,slot%3);
        resident.moveTo(spot.getX()+0.5,spot.getY(),spot.getZ()+0.5,(slot*73)%360,0);
        resident.getPersistentData().putInt("StationResident",station);
        if(!level.addFreshEntity(resident))return null;
        progress.slots.putUUID(key,resident.getUUID());progress.setDirty();return resident;
    }
    public static BlockPos preferred(RouteSavedData route,int station,int slot) {
        int x=14+(slot%3)*4,z=-24+(slot/3)*14,y=1;
        if(station==2) {
            var paths=new java.util.ArrayList<>(VillageLayout.paths());
            paths.sort(Long::compare);
            long p=paths.get(slot*paths.size()/RESIDENTS_PER_STATION);
            x=(int)(p>>32);z=(int)p;
        } else if(station==3){x=12+(slot%3)*21;z=-48+(slot/3)*32;}
        else if(station==4){x=12+(slot%3)*5;z=-18+(slot/3)*12;y=3;}
        return new BlockPos(route.getOriginX()+x,route.getBedY()+y,route.getOriginZ()+station*5000+z);
    }
    private static BlockPos findFloor(ServerLevel level,BlockPos preferred) {
        for(int r=0;r<=4;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++) {
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            for(int dy=0;dy<=1;dy++) {
                var p=preferred.offset(dx,dy,dz);
                if(!level.hasChunkAt(p)||Math.abs(p.getX()-preferred.getX())>4)continue;
                var floor=level.getBlockState(p.below());var feet=level.getBlockState(p);
                if(!floor.isFaceSturdy(level,p.below(),Direction.UP)||floor.is(Blocks.ICE)||floor.is(Blocks.MAGMA_BLOCK)
                        ||!(feet.isAir()||feet.is(Blocks.SNOW))||!level.getBlockState(p.above()).isAir())continue;
                if(!level.getEntitiesOfClass(SurvivorEntity.class,new net.minecraft.world.phys.AABB(p).inflate(1)).isEmpty())continue;
                if(feet.is(Blocks.SNOW))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
                return p;
            }
        }
        return null;
    }
}
