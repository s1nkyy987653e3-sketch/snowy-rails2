package com.snowyrails.world;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class TutorialProgress {
    private TutorialProgress(){}
    private static net.minecraft.nbt.CompoundTag saved(ServerPlayer p){return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);}
    public static boolean enabled(ServerPlayer p){return saved(p).getBoolean("SnowyTutorialEnabled");}
    public static void choose(ServerPlayer p,boolean enabled){
        var data=saved(p);data.putBoolean("SnowyTutorialEnabled",enabled);p.getPersistentData().put(Player.PERSISTED_NBT_TAG,data);
        ModNetwork.sendToPlayer(p,new TrainingPackets.TutorialS2C(enabled?1:0));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p){var d=saved(p);ModNetwork.sendToPlayer(p,new TrainingPackets.TutorialS2C(d.contains("SnowyTutorialEnabled")?(enabled(p)?1:0):-1));}}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.tickCount%20!=0||!enabled(p)
                ||!p.isAlive()||p.isSpectator()||p.isPassenger()||p.level().dimension()!=net.minecraft.world.level.Level.OVERWORLD
                ||com.snowyrails.train.TrainManager.isPlayerInsideTrain(p,p.serverLevel()))return;
        var route=RouteSavedData.get(p.serverLevel());if(!route.isInitialized())return;
        for(int station=1;station<=3;station++){
            if(!route.isStationBuilt(station))continue;
            int x=route.getOriginX()+(station==1?33:38),z=RouteConstants.getStation(station).worldZ(route.getOriginZ());
            if(Math.abs(p.getX()-x)<28&&Math.abs(p.getZ()-z)<35&&Math.abs(p.getY()-route.getBedY())<12){
                notifyOnce(p,"station_"+station,"brief.snowyrails.station."+station);return;
            }
        }
        for(var poi:route.getPois()){
            if(poi.distant()||!route.isPoiBuilt(poi.id()))continue;
            if(Math.abs(p.getX()-route.getOriginX()-poi.sideX())<poi.depthOutwardX()+12
                    &&Math.abs(p.getZ()-poi.worldZ(route.getOriginZ()))<poi.clearHalfZ()+12
                    &&Math.abs(p.getY()-route.getBedY())<18){
                notifyOnce(p,"poi_"+poi.id(),"brief.snowyrails.poi."+poi.kind());return;
            }
        }
    }
    private static void notifyOnce(ServerPlayer p,String id,String key){
        var d=saved(p);var seen=d.getCompound("SnowySeenHints");
        if(seen.getBoolean(id))return;
        // Avoid overlapping cards when two interiors share an approach.
        if(p.level().getGameTime()<d.getLong("SnowyNextHint"))return;
        seen.putBoolean(id,true);d.put("SnowySeenHints",seen);d.putLong("SnowyNextHint",p.level().getGameTime()+400);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG,d);ModNetwork.sendToPlayer(p,new TrainingPackets.HintS2C(key));
    }
}
