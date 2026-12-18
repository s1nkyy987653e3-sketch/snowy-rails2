package com.snowyrails.network;

import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;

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
        apply(player,msg);
    }

    /** Same main-thread path used by the network handler; revalidates live player, anchor and block. */
    public static void apply(ServerPlayer player,LeverScrollC2SPacket msg){
        if (player == null || !player.isAlive() || player.isSpectator() || msg.direction == 0) {
            return;
        }
        if (com.snowyrails.cold.PlayerActionState.isIncapacitated(player)) return;

        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(msg.pos)) {
            return;
        }

        if (!com.snowyrails.train.ShipInteractionReach.canReach(player, level, msg.pos, .5, MAX_INTERACT_DIST_SQ)) return;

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
