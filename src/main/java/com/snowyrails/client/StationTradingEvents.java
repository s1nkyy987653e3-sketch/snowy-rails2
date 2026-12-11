package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.screen.StationMerchantScreen;
import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only skin for our traders. Vanilla merchant menus/packets stay registered normally. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class StationTradingEvents {
    private static int pendingTrader=-1;
    private static long interactedAt;
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract event) {
        if(!event.getLevel().isClientSide)return;
        pendingTrader=event.getTarget() instanceof SurvivorEntity trader&&trader.isTrader()?trader.getId():-1;
        interactedAt=event.getLevel().getGameTime();
    }
    @SubscribeEvent public static void opening(ScreenEvent.Opening event) {
        var mc=Minecraft.getInstance();
        if(!(event.getNewScreen() instanceof MerchantScreen screen)||mc.player==null||mc.level==null)return;
        if(mc.level.getGameTime()-interactedAt>100||mc.level.getGameTime()<interactedAt)return;
        if(!(mc.level.getEntity(pendingTrader) instanceof SurvivorEntity trader)||!trader.isTrader()
                ||trader.distanceToSqr(mc.player)>64)return;
        pendingTrader=-1;
        event.setNewScreen(new StationMerchantScreen(screen.getMenu(),mc.player.getInventory(),screen.getTitle()));
    }
}
