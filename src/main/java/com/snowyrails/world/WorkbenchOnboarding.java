package com.snowyrails.world;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class WorkbenchOnboarding {
    private static final String KEY="SnowyEngineerWorkbenchVisited";
    private WorkbenchOnboarding(){}
    public static void opened(ServerPlayer player){
        var saved=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        saved.putBoolean(KEY,true);player.getPersistentData().put(Player.PERSISTED_NBT_TAG,saved);
        sync(player);
    }
    public static boolean visited(ServerPlayer player){return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);}
    private static void sync(ServerPlayer player){ModNetwork.sendToPlayer(player,new WorkbenchVisitedS2CPacket(visited(player)));}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)sync(p);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p)sync(p);}
}
