package com.snowyrails.world;

import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** One protected stationary merchant per built station; UUIDs prevent duplication on chunk reloads. */
public final class StationTraders {
    private StationTraders() { }
    private static final class Progress extends SavedData {
        final CompoundTag traders=new CompoundTag();
        static Progress load(CompoundTag tag){Progress p=new Progress();p.traders.merge(tag.getCompound("Traders"));return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.put("Traders",traders.copy());return tag;}
    }
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(level.getGameTime()%40!=0)return;
        for(int station=1;station<=4;station++) {
            int z=route.getOriginZ()+station*5000;
            if(route.isStationBuilt(station)&&level.players().stream().anyMatch(p->Math.abs(p.getX()-route.getOriginX())<128&&Math.abs(p.getZ()-z)<128))
                ensure(level,route,station);
        }
    }
    public static SurvivorEntity ensure(ServerLevel level,RouteSavedData route,int station) {
        if(station<1||station>4||!route.isStationBuilt(station))return null;
        Progress p=level.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_station_traders_v1");
        String key=route.getOriginX()+","+route.getOriginZ()+","+station+((station==1||station==2)?",restored-v1":"");
        if(station==3) {
            if(p.traders.hasUUID(key)) {
                var old=level.getEntity(p.traders.getUUID(key));if(old instanceof SurvivorEntity)old.discard();
            }
            var sign=new BlockPos(route.getOriginX()+14,route.getBedY()+2,route.getOriginZ()+14965);
            String notice=key+",notice";
            if(!p.traders.getBoolean(notice)&&level.hasChunkAt(sign)) {
                var state=level.getBlockState(sign);
                if(state.isAir()||state.is(Blocks.SNOW)) {
                    level.setBlock(sign,com.snowyrails.registry.ModBlocks.CITY_TRADER_NOTICE.get().defaultBlockState()
                            .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,Direction.NORTH),3);
                    p.traders.putBoolean(notice,true);p.setDirty();
                }
            }
            return null;
        }
        if(p.traders.hasUUID(key)) {
            var existing=level.getEntity(p.traders.getUUID(key));
            // An unloaded merchant is not a missing merchant. Never spawn a second copy.
            return existing instanceof SurvivorEntity resident?resident:null;
        }
        int x=14,z=station*5000+2,dy=1;
        if(station==2) {
            var shop=VillageLayout.houses().stream().filter(h->h.type()==VillageLayout.HouseType.SHOP_HOUSE).findFirst().orElseThrow();
            x=shop.x()+1;z=10000+shop.z()+2;
        } else if(station==3){x=14;z=15000-25;}
        else if(station==4){x=12;z=20000-10;dy=3;}
        BlockPos spot=findSpot(level,new BlockPos(route.getOriginX()+x,route.getBedY()+dy,route.getOriginZ()+z),station==2?1:6);
        if(spot==null)return null;
        SurvivorEntity trader=ModEntities.SURVIVOR.get().create(level);if(trader==null)return null;
        trader.configureForDepot(spot,1,(station-1)%3,SurvivorEntity.ROLE_STATION_TRADER);
        trader.setNoAi(true);trader.setInvulnerable(true);trader.setPersistenceRequired();
        trader.moveTo(spot.getX()+0.5,spot.getY(),spot.getZ()+0.5,90,0);trader.setYHeadRot(90);
        trader.getPersistentData().putInt("DoublesStation",station);
        trader.getPersistentData().putInt("DoublesStationRevision",1);
        if(!level.addFreshEntity(trader))return null;
        p.traders.putUUID(key,trader.getUUID());p.setDirty();return trader;
    }
    private static BlockPos findSpot(ServerLevel level,BlockPos centre,int radius) {
        for(int ring=0;ring<=radius;ring++)for(int dz=-ring;dz<=ring;dz++)for(int dx=-ring;dx<=ring;dx++) {
            if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;
            for(int dy=0;dy<=3;dy++) {
                BlockPos pos=centre.offset(dx,dy,dz);
                if(!level.hasChunkAt(pos))continue;
                var floor=level.getBlockState(pos.below());var feet=level.getBlockState(pos);var head=level.getBlockState(pos.above());
                if(!floor.isFaceSturdy(level,pos.below(),Direction.UP)||!(feet.isAir()||feet.is(Blocks.SNOW))||!head.isAir())continue;
                if(feet.is(Blocks.SNOW))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
                return pos;
            }
        }
        return null;
    }
}
