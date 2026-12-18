package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.StartupPreparationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Map;
import java.util.WeakHashMap;

/** Per-connection, bounded cold suspension; a client cannot start or extend it by sending packets. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class StartupPreparation {
    private record Session(int token,int expires) {}
    private static final Map<ServerPlayer,Session> WAITING=new WeakHashMap<>();
    private static int nextToken;
    private StartupPreparation() {}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer player)begin(player);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event){
        if(event.getEntity() instanceof ServerPlayer player)begin(player);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){WAITING.remove(event.getEntity());}
    private static void begin(ServerPlayer player){
        if(player.isCreative()||player.isSpectator())return;
        int token=++nextToken;
        WAITING.put(player,new Session(token,player.server.getTickCount()+1200));
        ModNetwork.sendToPlayer(player,new StartupPreparationPacket(token));
    }
    public static boolean pending(ServerPlayer player){
        var session=WAITING.get(player);
        if(session==null)return false;
        if(player.server.getTickCount()>=session.expires){WAITING.remove(player);return false;}
        return true;
    }
    public static void ready(ServerPlayer player,int token){
        var session=WAITING.get(player);
        if(session!=null&&session.token==token)WAITING.remove(player);
    }
}
