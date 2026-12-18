package com.snowyrails.entity;

import com.snowyrails.SnowyRailsMod;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cancel left-click attack before combat effects. Right-click interaction is untouched. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class TraderProtection {
    private TraderProtection(){}
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if(event.getTarget() instanceof SurvivorEntity survivor&&survivor.isTrader())event.setCanceled(true);
    }
}
