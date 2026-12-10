package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.screen.StationMerchantScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Replace the client screen only, never re-register vanilla MenuType.MERCHANT. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class StationTradingEvents {
    @SubscribeEvent public static void opening(ScreenEvent.Opening event) {
        if(event.getNewScreen() instanceof MerchantScreen screen&&!(screen instanceof StationMerchantScreen)
                &&Minecraft.getInstance().player!=null)
            event.setNewScreen(new StationMerchantScreen(screen.getMenu(),Minecraft.getInstance().player.getInventory(),screen.getTitle()));
    }
}
