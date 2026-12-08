package com.snowyrails.network;

import com.snowyrails.client.audio.ClientRadioManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcasts a tube radio's active playback state to clients for co-op synchronization.
 */
public record RadioStateS2CPacket(BlockPos pos, boolean playing, byte builtinIndex, String customFile, boolean silent) {
    private static final int MAX_FILENAME_LEN = 160;

    public static void encode(RadioStateS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.playing);
        buf.writeByte(msg.builtinIndex);
        buf.writeUtf(RadioActionC2SPacket.sanitizeFileName(msg.customFile), MAX_FILENAME_LEN);
        buf.writeBoolean(msg.silent);
    }

    public static RadioStateS2CPacket decode(FriendlyByteBuf buf) {
        return new RadioStateS2CPacket(
                buf.readBlockPos(),
                buf.readBoolean(),
                buf.readByte(),
                RadioActionC2SPacket.sanitizeFileName(buf.readUtf(MAX_FILENAME_LEN)),
                buf.readBoolean()
        );
    }

    public static void handle(RadioStateS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRadioManager.handleRemoteState(msg));
    }
}
