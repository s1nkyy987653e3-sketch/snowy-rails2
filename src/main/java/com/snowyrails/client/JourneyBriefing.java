package com.snowyrails.client;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/** Server-selected nearby POI only; smooth finite card, never a train-departure banner. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class JourneyBriefing {
    private static int remaining;private static String key;
    private JourneyBriefing(){}
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e){if(e.getLevel().isClientSide()){remaining=0;key=null;}}
    public static void show(String next){if(ClientTutorial.enabled()){key=next;remaining=240;}}
    public static float opacity(float remaining){return Mth.clamp(Math.min((240-remaining)/20F,remaining/30F),0,1);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        var mc=Minecraft.getInstance();if(e.phase==TickEvent.Phase.END&&remaining>0&&!mc.isPaused()&&mc.screen==null)remaining--;
    }
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterGuiOverlaysEvent e){
            e.registerAboveAll("journey_briefing",(gui,g,partial,w,h)->{
                var mc=Minecraft.getInstance();
                if(!ClientTutorial.enabled()||remaining<=0||key==null||mc.screen!=null||mc.options.hideGui||mc.player==null||!mc.player.isAlive())return;
                float alpha=opacity(remaining-partial);if(alpha<.02)return;
                var lines=mc.font.split(Component.translatable(key),Math.min(290,w-30));
                int y=70+(int)((1-alpha)*8),a=(int)(alpha*255);
                g.fill(6,y,Math.min(310,w-12),y+lines.size()*10+12,((int)(alpha*210)<<24)|0x101C23);
                for(int i=0;i<lines.size();i++)g.drawString(mc.font,lines.get(i),12,y+6+i*10,(a<<24)|0xF3E4C3,false);
            });
        }
    }
}
