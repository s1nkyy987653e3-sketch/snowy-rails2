package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.StartupReadyC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Honest local chunk progress, not a timed fake percentage or a preload of the whole route. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class StartupLoading {
    private static Integer pending;
    private StartupLoading() {}
    public static void begin(int token){pending=token;}
    @SubscribeEvent public static void unload(LevelEvent.Unload event){
        if(event.getLevel().isClientSide())pending=null;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||pending==null)return;
        var mc=Minecraft.getInstance();
        // Leave vanilla terrain negotiation intact; open only once its screen has gone.
        if(mc.player!=null&&mc.level!=null&&mc.screen==null){int token=pending;pending=null;mc.setScreen(new Loading(token));}
    }
    private static final class Loading extends Screen {
        private final int token;
        private int loaded,stable,ticks;
        Loading(int token){super(Component.translatable("loading.snowyrails.title"));this.token=token;}
        @Override public boolean isPauseScreen(){return false;}
        @Override public boolean shouldCloseOnEsc(){return false;}
        @Override public void tick(){
            if(minecraft.player==null||minecraft.level==null){minecraft.setScreen(null);return;}
            loaded=0;var center=minecraft.player.chunkPosition();
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
                if(minecraft.level.getChunkSource().hasChunk(center.x+x,center.z+z))loaded++;
            stable=loaded==9?stable+1:0;
            // Timeouts never strand an old/slow server in a permanent black screen.
            if(stable>=10||++ticks>=1100){ModNetwork.sendToServer(new StartupReadyC2SPacket(token));minecraft.setScreen(null);}
        }
        @Override public void render(GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xFF05090D);
            g.drawCenteredString(font,title,width/2,height/2-30,0xFFE5ECEF);
            g.drawCenteredString(font,Component.translatable("loading.snowyrails.chunks",loaded,9),width/2,height/2-8,0xFFAABDC6);
            int w=Math.min(240,width-40),left=(width-w)/2;
            g.fill(left,height/2+14,left+w,height/2+18,0xFF24313A);
            g.fill(left,height/2+14,left+w*loaded/9,height/2+18,0xFFD3AD70);
            g.drawCenteredString(font,Component.translatable("loading.snowyrails.safe"),width/2,height/2+36,0xFF8C9CA4);
        }
    }
}
