package com.snowyrails.client;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientTutorial {
    private static boolean enabled=true,requested;
    private static Boolean nextWorld;
    private ClientTutorial(){}
    public static boolean enabled(){return enabled;}
    public static void selectForNewWorld(boolean value){nextWorld=value;enabled=value;}
    public static void apply(int state){
        if(nextWorld!=null){boolean choice=nextWorld;nextWorld=null;choose(choice);return;}
        enabled=state==1;requested=state<0;
    }
    private static void choose(boolean value){enabled=value;requested=false;ModNetwork.sendToServer(new TrainingPackets.TutorialC2S(value));}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        var mc=Minecraft.getInstance();
        if(e.phase==TickEvent.Phase.END&&requested&&mc.player!=null&&mc.screen==null){
            mc.setScreen(new com.snowyrails.client.screen.TutorialChoiceScreen(value->{choose(value);mc.setScreen(null);}));
        }
    }
}
