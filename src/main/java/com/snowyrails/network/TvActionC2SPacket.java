package com.snowyrails.network;

import com.snowyrails.train.ServerTvManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from the client when a player switches the dining-car TV on, tunes the next
 * channel or turns it off. {@code channelFile} is the bare file name of the clip in
 * {@code config/snowyrails/tv/} (empty for the built-in test card).
 */
public record TvActionC2SPacket(BlockPos pos, boolean playing, boolean powerOff, String channelFile) {
    private static final int MAX_FILENAME_LEN = 160;

    public static void encode(TvActionC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.playing);
        buf.writeBoolean(msg.powerOff);
        buf.writeUtf(RadioActionC2SPacket.sanitizeFileName(msg.channelFile), MAX_FILENAME_LEN);
    }

    public static TvActionC2SPacket decode(FriendlyByteBuf buf) {
        return new TvActionC2SPacket(
                buf.readBlockPos(),
                buf.readBoolean(),
                buf.readBoolean(),
                RadioActionC2SPacket.sanitizeFileName(buf.readUtf(MAX_FILENAME_LEN))
        );
    }

    public static void handle(TvActionC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            ServerTvManager.handleAction(sender, msg);
        }
    }
}
