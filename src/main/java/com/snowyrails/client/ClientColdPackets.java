package com.snowyrails.client;

import com.snowyrails.network.SyncColdDataS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/**
 * Isolated client-only packet handlers invoked through DistExecutor.
 */
public final class ClientColdPackets {
    private ClientColdPackets() {
    }

    public static void handleSync(SyncColdDataS2CPacket msg) {
        ClientColdState.update(msg);

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(msg.entityId());
        if (entity instanceof Player player) {
            if (msg.knockedDown()) {
                player.setForcedPose(Pose.SWIMMING);
            } else if (player.getForcedPose() == Pose.SWIMMING) {
                player.setForcedPose(null);
            }
        }
    }
}
