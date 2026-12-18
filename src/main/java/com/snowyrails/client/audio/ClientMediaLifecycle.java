package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.tv.TvScreenState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Coordinates are level-local: dispose before another world's playback packets arrive. */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, value = Dist.CLIENT)
public final class ClientMediaLifecycle {
    private ClientMediaLifecycle() {}
    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        ClientRadioManager.pruneStopped();
        ClientTvManager.pruneRemoved();
    }
    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ClientLevel)) return;
        ClientRadioManager.stopAllLocal();
        ClientTvManager.stopAllLocal();
        TvScreenState.clearSessionCache();
    }
}
