package com.snowyrails.network;

import com.snowyrails.client.audio.ClientTvManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcasts the dining-car TV state (on/off and the chosen channel file) so every
 * co-op player watches and hears the same broadcast in sync.
 */
public record TvStateS2CPacket(BlockPos pos, boolean playing, String channelFile, boolean silent) {
    private static final int MAX_FILENAME_LEN = 160;

    public static void encode(TvStateS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.playing);
        buf.writeUtf(RadioActionC2SPacket.sanitizeFileName(msg.channelFile), MAX_FILENAME_LEN);
        buf.writeBoolean(msg.silent);
    }

    public static TvStateS2CPacket decode(FriendlyByteBuf buf) {
        return new TvStateS2CPacket(
                buf.readBlockPos(),
                buf.readBoolean(),
                RadioActionC2SPacket.sanitizeFileName(buf.readUtf(MAX_FILENAME_LEN)),
                buf.readBoolean()
        );
    }

    public static void handle(TvStateS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTvManager.handleRemoteState(msg));
    }
}
