package com.snowyrails.network;

import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.entity.TrainSeatEntity;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Vector3d;

import java.util.function.Supplier;

/**
 * Sent when a player scrolls the mouse wheel while aiming at a locomotive Throttle or Brake lever.
 */
public record LeverScrollC2SPacket(BlockPos pos, byte direction) {
    private static final double MAX_INTERACT_DIST_SQ = 7.0 * 7.0;

    public static void encode(LeverScrollC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeByte(msg.direction);
    }

    public static LeverScrollC2SPacket decode(FriendlyByteBuf buf) {
        return new LeverScrollC2SPacket(buf.readBlockPos(), buf.readByte());
    }

    public static void handle(LeverScrollC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null || !player.isAlive() || player.isSpectator() || msg.direction == 0) {
            return;
        }
        boolean knockedDown = player.getCapability(PlayerColdProvider.PLAYER_COLD)
                .map(d -> d.isKnockedDown())
                .orElse(false);
        if (knockedDown) {
            return;
        }

        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(msg.pos)) {
            return;
        }

        // Compute real world-space reach (transforms shipyard BlockPos when on a VS2 ship!)
        Vec3 blockWorld = new Vec3(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5);
        long shipId = TrainSeatEntity.resolveShipId(level, msg.pos);
        if (shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
            Vector3d w = ValkyrienSkiesBridge.shipToWorld(level, shipId, blockWorld.x, blockWorld.y, blockWorld.z);
            if (w != null) {
                blockWorld = new Vec3(w.x, w.y, w.z);
            }
        }
        if (player.getEyePosition().distanceToSqr(blockWorld) > MAX_INTERACT_DIST_SQ) {
            return;
        }

        BlockState state = level.getBlockState(msg.pos);
        int delta = msg.direction > 0 ? 1 : -1;
        if (state.getBlock() instanceof ThrottleLeverBlock) {
            ThrottleLeverBlock.applyScroll(level, msg.pos, state, player, delta);
        } else if (state.getBlock() instanceof BrakeLeverBlock) {
            // Scroll forward (+1) pushes brake lever forward -> RELEASE; scroll back (-1) pulls -> ENGAGE
            BrakeLeverBlock.applyScroll(level, msg.pos, state, player, delta < 0);
        }
    }
}
