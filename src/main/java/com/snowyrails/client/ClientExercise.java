package com.snowyrails.client;
import com.mojang.blaze3d.platform.InputConstants;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientExercise {
    private static final KeyMapping KEY=new KeyMapping("key.snowyrails.exercise",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.snowyrails");
    private static int score,ticks,hint,nextHint;
    private ClientExercise(){}
    public static void receive(TrainingPackets.ExerciseS2C packet){
        var mc=Minecraft.getInstance();score=packet.score();ticks=packet.ticks();
        if(packet.active()){
            hint=0;if(mc.player!=null)nextHint=mc.player.tickCount+1200;
            if(!(mc.screen instanceof ExerciseScreen))mc.setScreen(new ExerciseScreen());
        }else{
            if(mc.screen instanceof ExerciseScreen)mc.setScreen(null);
            if(mc.player!=null)mc.player.displayClientMessage(Component.translatable(packet.success()?"exercise.snowyrails.success":"exercise.snowyrails.end"),true);
        }
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e){if(e.getLevel().isClientSide()){score=ticks=hint=nextHint=0;}}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        var mc=Minecraft.getInstance();if(e.phase!=TickEvent.Phase.END||mc.player==null||mc.isPaused())return;
        if(hint>0)hint--;
        while(KEY.consumeClick())if(mc.screen==null)ModNetwork.sendToServer(new TrainingPackets.ExerciseC2S((byte)0));
        var cold=ClientColdState.get(mc.player.getId());
        if(mc.screen==null&&cold!=null&&cold.activeInCold()&&!cold.isCozy()&&!cold.knockedDown()
                &&cold.coldTimerTicks()<cold.maxColdTicks()*3/4&&mc.player.tickCount>=nextHint
                &&mc.player.tickCount%20==0&&mc.player.getRandom().nextInt(3)==0){hint=160;nextHint=mc.player.tickCount+1200;}
    }
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);}
        @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent e){
            e.registerAboveAll("exercise_hint",(gui,g,partial,w,h)->{
                var mc=Minecraft.getInstance();if(hint<=0||mc.screen!=null||mc.options.hideGui||mc.player==null)return;
                var cold=ClientColdState.get(mc.player.getId());if(cold==null||cold.isCozy()||cold.knockedDown())return;
                var text=Component.translatable("exercise.snowyrails.hint",KEY.getTranslatedKeyMessage());
                g.drawCenteredString(mc.font,text,w/2,h-65,0xFFFFD88C);
            });
        }
    }
    private static final class ExerciseScreen extends Screen {
        ExerciseScreen(){super(Component.translatable("exercise.snowyrails.title"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void tick(){if(ticks>0)ticks--;}
        @Override public void onClose(){ModNetwork.sendToServer(new TrainingPackets.ExerciseC2S((byte)3));super.onClose();}
        @Override public boolean keyPressed(int key,int scan,int modifiers){
            if(minecraft.options.keyLeft.matches(key,scan)){ModNetwork.sendToServer(new TrainingPackets.ExerciseC2S((byte)1));return true;}
            if(minecraft.options.keyRight.matches(key,scan)){ModNetwork.sendToServer(new TrainingPackets.ExerciseC2S((byte)2));return true;}
            return super.keyPressed(key,scan,modifiers);
        }
        @Override public void render(GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xA0101C23);
            g.drawCenteredString(font,title,width/2,height/2-55,0xFFF3DCAC);
            var expected=score%2==0?minecraft.options.keyLeft:minecraft.options.keyRight;
            g.drawCenteredString(font,expected.getTranslatedKeyMessage(),width/2,height/2-18,0xFFFFD36A);
            g.drawCenteredString(font,Component.translatable("exercise.snowyrails.progress",score,12,(ticks+19)/20),width/2,height/2+5,0xFFFFFFFF);
            g.drawCenteredString(font,Component.translatable("exercise.snowyrails.safe"),width/2,height/2+27,0xFFAFC5CA);
            super.render(g,x,y,partial);
        }
    }
}
