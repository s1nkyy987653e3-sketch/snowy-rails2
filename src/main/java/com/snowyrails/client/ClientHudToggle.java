package com.snowyrails.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** HUD-only visibility: deliberately never changes Options.hideGui or hand rendering. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID, value=Dist.CLIENT)
public final class ClientHudToggle {
    private static boolean hidden;
    private static final KeyMapping TOGGLE=new KeyMapping("key.snowyrails.toggle_hud",
            KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F8,"key.categories.snowyrails");
    private static final ResourceLocation ATMOSPHERE=new ResourceLocation(SnowyRailsMod.MOD_ID,"atmosphere_vignette");
    private static final ResourceLocation BLACKOUT=new ResourceLocation(SnowyRailsMod.MOD_ID,"knockdown_blackout");
    private ClientHudToggle() {}

    public static boolean isHidden() { return hidden; }

    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        private Registration() {}
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) { event.register(TOGGLE); }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        while(TOGGLE.consumeClick()) {
            if(mc.player!=null&&mc.level!=null&&mc.screen==null)hidden=!hidden;
        }
        if(mc.level==null)hidden=false;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { hidden=false; }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void overlay(RenderGuiOverlayEvent.Pre event) {
        if(!hidden)return;
        var id=event.getOverlay().id();
        // Keep actual screen-space environmental effects; cancel interface overlays,
        // including other mods' Forge HUD overlays. Never cancel rendering the world/hand.
        if(!id.equals(ATMOSPHERE)&&!id.equals(BLACKOUT)
                &&!id.equals(VanillaGuiOverlay.FROSTBITE.id())
                &&!id.equals(VanillaGuiOverlay.VIGNETTE.id()))event.setCanceled(true);
    }
}
