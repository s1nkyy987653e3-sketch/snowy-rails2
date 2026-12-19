package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.CozyReason;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Persistent contextual start instructions, independent of expiring chat messages. Read-only. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class StartupObjective {
    private static boolean workbenchVisited;
    public static void setWorkbenchVisited(boolean visited){workbenchVisited=visited;}
    public static boolean hasVisitedWorkbench(){return workbenchVisited;}
    private StartupObjective() {}
    @SubscribeEvent public static void register(RegisterGuiOverlaysEvent event){
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(),"startup_objective",(gui,g,partial,w,h)->{
            var mc=Minecraft.getInstance();var p=mc.player;var journey=ClientJourneyState.get();
            if(p==null||mc.level==null||mc.screen!=null||mc.options.hideGui||p.isSpectator()||!p.isAlive()
                    ||mc.level.dimension()!=net.minecraft.world.level.Level.OVERWORLD||!journey.initialized()
                    ||ClientProgressionState.getStageLevel()!=0)return;
            var snap=ClientColdState.get(p.getId());if(snap==null||snap.knockedDown())return;
            boolean house=ClientJourneyState.mansionAt(p.getBlockX(),p.getBlockY(),p.getBlockZ());
            if((workbenchVisited||!ClientTutorial.enabled())&&!(house&&snap.cozyReason()==CozyReason.MANSION_COOLING))return;
            boolean train=snap.cozyReason()==CozyReason.TRAIN_AURA||snap.cozyReason()==CozyReason.TRAIN_COOLING;
            if(!house&&!train&&(Math.abs(p.getZ()-(double)journey.originZ())>180||Math.abs(p.getX()-(double)journey.originX())>180))return;
            String step=house?(snap.cozyReason()==CozyReason.MANSION_COOLING?"supplies":snap.cozyReason()==CozyReason.NONE?"leave":"lights"):train?"workbench":"train";
            var text=Component.translatable("hud.snowyrails.start."+step);
            if(house&&snap.cozyReason()==CozyReason.MANSION_COOLING)
                text.append(" ").append(Component.translatable("hud.snowyrails.start.countdown",
                        com.snowyrails.cold.ColdConstants.formatTicksAsTimer(snap.mansionHeatTicks())));
            text.append(" ").append(Component.translatable("hud.snowyrails.start.guide",Component.keybind("key.snowyrails.guide")));
            var lines=mc.font.split(text,Math.min(260,w-28));int height=lines.size()*10+10;
            boolean urgent=house&&snap.cozyReason()==CozyReason.MANSION_COOLING;
            g.fill(8,52,Math.min(280,w-8),52+height,urgent?0xE0471B12:0xD0101C23);
            for(int i=0;i<lines.size();i++)g.drawString(mc.font,lines.get(i),13,57+i*10,0xFFF3E4C3,false);
        });
    }
}
