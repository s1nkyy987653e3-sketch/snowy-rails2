package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.CozyReason;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Finite, once-per-stage preparation/arrival cards, not another permanent tutorial banner. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class JourneyBriefing {
    private static int prepared,arrived,remaining;
    private static String key;
    private JourneyBriefing(){}
    @SubscribeEvent public static void unload(LevelEvent.Unload event){
        if(event.getLevel().isClientSide()){prepared=arrived=remaining=0;key=null;}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||mc.level==null||mc.isPaused()||mc.screen!=null||!p.isAlive()||p.isSpectator())return;
        if(remaining>0){remaining--;return;}
        int stage=ClientProgressionState.getStageLevel();
        var snapshot=ClientColdState.get(p.getId());if(snapshot==null||snapshot.knockedDown())return;
        int station=ClientJourneyState.stationAt(p.getBlockX(),p.getBlockY(),p.getBlockZ());
        if(station>0&&(arrived&(1<<station))==0){arrived|=1<<station;show("brief.snowyrails.station."+station);return;}
        if(StartupObjective.hasVisitedWorkbench()&&snapshot.cozyReason()==CozyReason.TRAIN_AURA&&(prepared&(1<<stage))==0){
            prepared|=1<<stage;show("brief.snowyrails.prepare."+stage);
        }
    }
    private static void show(String next){key=next;remaining=300;}
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterGuiOverlaysEvent event){
            event.registerAboveAll("journey_briefing",(gui,g,partial,w,h)->{
                var mc=Minecraft.getInstance();
                if(remaining<=0||key==null||mc.screen!=null||mc.options.hideGui||mc.player==null||!mc.player.isAlive())return;
                var text=Component.translatable(key).append(" ").append(Component.translatable("hud.snowyrails.start.guide",Component.keybind("key.snowyrails.guide")));
                var lines=mc.font.split(text,Math.min(290,w-30));
                int width=Math.min(310,w-12),height=lines.size()*10+12;
                g.fill(6,112,width,112+height,0xD0101C23);
                for(int i=0;i<lines.size();i++)g.drawString(mc.font,lines.get(i),12,118+i*10,0xFFF3E4C3,false);
            });
        }
    }
}
