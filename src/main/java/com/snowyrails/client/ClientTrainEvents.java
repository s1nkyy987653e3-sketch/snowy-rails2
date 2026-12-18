package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.client.audio.ClientRadioManager;
import com.snowyrails.client.audio.ClientTvManager;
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
 * Intercepts mouse wheel scrolling when the player's crosshair is aimed at:
 * <ul>
 *   <li>the locomotive Throttle or Brake lever (sends {@link LeverScrollC2SPacket}), or</li>
 *   <li>the vintage tube radio ("ВЭФ") to smoothly adjust music volume (10%..100%).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientTrainEvents {
    private static double scrollAccumulator = 0.0;
    private static BlockPos lastTargetPos = null;

    private ClientTrainEvents() {
    }

    @SubscribeEvent
    public static void unload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if(event.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel){
            scrollAccumulator=0.0;lastTargetPos=null;
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.isPaused() || !mc.player.isAlive() || mc.player.isSpectator()) {
            scrollAccumulator = 0.0;
            lastTargetPos = null;
            return;
        }
        if (!Double.isFinite(event.getScrollDelta()) || ClientColdState.isKnockedDown(mc.player.getId())
                || com.snowyrails.cold.PlayerActionState.isIncapacitated(mc.player)) {
            scrollAccumulator = 0.0;
            lastTargetPos = null;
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
        boolean isLever = block instanceof ThrottleLeverBlock || block instanceof BrakeLeverBlock;
        boolean isRadio = block instanceof TrainRadioBlock;
        boolean isTv = block instanceof com.snowyrails.block.TrainTvBlock;
        if (!isLever && !isRadio && !isTv) {
            scrollAccumulator = 0.0;
            lastTargetPos = null;
            return;
        }

        // Cancel vanilla hotbar scroll while controlling a lever or radio knob!
        event.setCanceled(true);

        if (lastTargetPos == null || !lastTargetPos.equals(pos)) {
            lastTargetPos = pos.immutable();
            scrollAccumulator = 0.0;
        }

        scrollAccumulator += event.getScrollDelta();
        int step = 0;
        if (scrollAccumulator >= 0.5) {
            step = 1;
            scrollAccumulator = 0.0;
        } else if (scrollAccumulator <= -0.5) {
            step = -1;
            scrollAccumulator = 0.0;
        }

        if (step != 0) {
            if (isTv) {
                ClientTvManager.adjustVolume(step);
            } else if (isRadio) {
                ClientRadioManager.adjustVolume(step);
            } else {
                ModNetwork.sendToServer(new LeverScrollC2SPacket(pos, (byte) step));
            }
        }
    }
}
