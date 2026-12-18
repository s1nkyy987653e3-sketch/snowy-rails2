package com.snowyrails.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.screen.FieldGuideScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Read-only, rebindable manual: no attack, movement, teleport or progression packets. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientFieldGuide {
    private static final KeyMapping GUIDE=new KeyMapping("key.snowyrails.guide",KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_J,"key.categories.snowyrails");
    private ClientFieldGuide(){}
    public static boolean matches(int key,int scan){return GUIDE.matches(key,scan);}
    public static Component keyName(){return GUIDE.getTranslatedKeyMessage();}
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(GUIDE);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        while(GUIDE.consumeClick()){
            if(mc.player!=null&&mc.level!=null&&mc.screen==null&&mc.player.isAlive()&&!mc.player.isSpectator())
                mc.setScreen(new FieldGuideScreen());
        }
    }
}
