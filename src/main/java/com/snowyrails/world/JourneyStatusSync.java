package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.SyncJourneyS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Map;
import java.util.WeakHashMap;

/** One immutable overworld snapshot per second; send only changes or a new recipient. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class JourneyStatusSync {
    private static final Map<ServerPlayer,SyncJourneyS2CPacket> LAST=new WeakHashMap<>();
    private JourneyStatusSync(){}
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)
                ||level.dimension()!=Level.OVERWORLD||level.getGameTime()%20!=0)return;
        var players=level.getServer().getPlayerList().getPlayers();if(players.isEmpty())return;
        var snapshot=SyncJourneyS2CPacket.from(RouteSavedData.get(level));
        for(var player:players)if(!snapshot.equals(LAST.get(player))){
            ModNetwork.sendToPlayer(player,snapshot);LAST.put(player,snapshot);
        }
    }
    public static void syncPlayer(ServerPlayer player){
        var overworld=player.server.getLevel(Level.OVERWORLD);if(overworld==null)return;
        var snapshot=SyncJourneyS2CPacket.from(RouteSavedData.get(overworld));
        ModNetwork.sendToPlayer(player,snapshot);LAST.put(player,snapshot);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event){
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event){
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer player)LAST.remove(player);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){LAST.clear();}
}
