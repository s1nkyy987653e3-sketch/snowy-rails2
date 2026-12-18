package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server authority for every container inside this plot, not train/station storage. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class MansionStorageEvents {
    private MansionStorageEvents() {}
    /** Sneak + empty-hand use avoids placing blocks or stealing furniture interactions. */
    @SubscribeEvent
    public static void switchLights(PlayerInteractEvent.RightClickBlock e) {
        if(e.isCanceled()||e.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND||!e.getEntity().isShiftKeyDown()
                ||!e.getEntity().getMainHandItem().isEmpty()||!e.getEntity().getOffhandItem().isEmpty())return;
        if(e.getLevel() instanceof ServerLevel l&&StartingMansion.toggleLightsFromFixture(l,e.getPos(),e.getEntity())) {
            e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock e) {
        if(e.getLevel() instanceof ServerLevel l&&l.getBlockEntity(e.getPos()) instanceof Container
                &&StartingMansion.storageLocked(l,e.getPos())) {
            e.setCanceled(true);e.setCancellationResult(InteractionResult.FAIL);
            e.getEntity().displayClientMessage(Component.translatable("message.snowyrails.mansion_locked"),true);
        }
    }
    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent e) {
        if(e.getLevel() instanceof ServerLevel l&&l.getBlockEntity(e.getPos()) instanceof Container
                &&StartingMansion.storageLocked(l,e.getPos())) {
            e.setCanceled(true);
            e.getPlayer().displayClientMessage(Component.translatable("message.snowyrails.mansion_locked"),true);
        }
    }
}
