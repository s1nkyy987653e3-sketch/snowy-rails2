package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.progression.ProgressionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Arrival milestone only: no chunk/block reads, rewards, teleports, input locks or new packets. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class CampaignCompletion {
    private CampaignCompletion(){}
    /** Inside the authored heated depot, not its outside PA/streaming radius or roof. */
    public static boolean insideDepot(double x,double y,double z) {
        return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)
                &&x>=-NorthernDepot.HALF_WIDTH&&x<=NorthernDepot.HALF_WIDTH
                &&y>=0&&y<=27&&z>=NorthernDepot.FRONT&&z<=NorthernDepot.BACK;
    }
    public static boolean eligiblePlayer(boolean alive,boolean spectator,double x,double y,double z) {
        return alive&&!spectator&&insideDepot(x,y,z);
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)
                ||level.dimension()!=Level.OVERWORLD||level.getGameTime()%20!=0)return;
        tryCompleteLoadedArrival(level);
    }
    /** Shared production decision/notification path; uses real level players, never a supplied arrival flag. */
    public static boolean tryCompleteLoadedArrival(ServerLevel level) {
        if(level.dimension()!=Level.OVERWORLD)return false;
        var route=RouteSavedData.get(level);
        if(!route.isInitialized()||route.isCampaignCompleted()||!route.isStationBuilt(4)||!route.isYetiDefeated()
                ||!ProgressionManager.isFinaleUnlocked(level))return false;
        int sz=RouteConstants.getStation(4).worldZ(route.getOriginZ());
        boolean arrived=level.players().stream().anyMatch(p->eligiblePlayer(p.isAlive(),p.isSpectator(),
                p.getX()-route.getOriginX(),p.getY()-route.getBedY(),p.getZ()-sz));
        if(!route.tryCompleteCampaign(true,arrived))return false;
        for(var player:level.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.translatable("message.snowyrails.campaign.completed").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD));
            player.sendSystemMessage(Component.translatable("message.snowyrails.campaign.continue").withStyle(ChatFormatting.GREEN));
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,SoundSource.PLAYERS,.8F,1F);
        }
        SnowyRailsMod.LOGGER.info("Team campaign completed on arrival at final depot, route {},{}",route.getOriginX(),route.getOriginZ());
        return true;
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var overworld=player.server.getLevel(Level.OVERWORLD);
        if(overworld!=null&&RouteSavedData.get(overworld).isCampaignCompleted())
            player.sendSystemMessage(Component.translatable("message.snowyrails.campaign.saved").withStyle(ChatFormatting.GOLD));
    }
}
