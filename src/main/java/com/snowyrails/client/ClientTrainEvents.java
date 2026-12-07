package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.network.LeverScrollC2SPacket;
import com.snowyrails.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Intercepts mouse wheel scrolling when the player's crosshair is aimed at the locomotive
 * Throttle or Brake lever, preventing hotbar slot cycling and sending LeverScrollC2SPacket.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientTrainEvents {
    private static double scrollAccumulator = 0.0;
    private static BlockPos lastTargetPos = null;

    private ClientTrainEvents() {
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isSpectator()) {
            scrollAccumulator = 0.0;
            return;
        }
        if (ClientColdState.isKnockedDown(mc.player.getId())) {
            scrollAccumulator = 0.0;
            return;
        }

        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            scrollAccumulator = 0.0;
            lastTargetPos = null;
            return;
        }

        BlockPos pos = blockHit.getBlockPos();
        Block block = mc.level.getBlockState(pos).getBlock();
        if (!(block instanceof ThrottleLeverBlock) && !(block instanceof BrakeLeverBlock)) {
            scrollAccumulator = 0.0;
            lastTargetPos = null;
            return;
        }

        // Cancel vanilla hotbar scroll while controlling a locomotive lever!
        event.setCanceled(true);

        if (lastTargetPos == null || !lastTargetPos.equals(pos)) {
            lastTargetPos = pos.immutable();
            scrollAccumulator = 0.0;
        }

        scrollAccumulator += event.getScrollDelta();
        if (scrollAccumulator >= 0.5) {
            ModNetwork.sendToServer(new LeverScrollC2SPacket(pos, (byte) 1));
            scrollAccumulator = 0.0;
        } else if (scrollAccumulator <= -0.5) {
            ModNetwork.sendToServer(new LeverScrollC2SPacket(pos, (byte) -1));
            scrollAccumulator = 0.0;
        }
    }
}
