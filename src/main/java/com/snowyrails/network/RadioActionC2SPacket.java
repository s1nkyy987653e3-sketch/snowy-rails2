package com.snowyrails.network;

import com.snowyrails.train.ServerRadioManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from client when a player tunes or toggles a vintage tube radio ("ВЭФ").
 */
public record RadioActionC2SPacket(BlockPos pos, boolean playing, byte builtinIndex, String customFile) {
    private static final int MAX_FILENAME_LEN = 160;

    public static String sanitizeFileName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String s = raw.trim();
        // Strip any directory separators or control chars to strictly prevent path traversal
        for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i)))return "";
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) {
            s = s.substring(slash + 1);
        }
        if (s.equals(".") || s.equals("..") || s.contains("..") || s.contains(":")) {
            return "";
        }
        if (s.length() > MAX_FILENAME_LEN) {
            return "";
        }
        return s;
    }

    public static void encode(RadioActionC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.playing);
        buf.writeByte(msg.builtinIndex);
        buf.writeUtf(sanitizeFileName(msg.customFile), MAX_FILENAME_LEN);
    }

    public static RadioActionC2SPacket decode(FriendlyByteBuf buf) {
        return new RadioActionC2SPacket(
                buf.readBlockPos(),
                buf.readBoolean(),
                buf.readByte(),
                sanitizeFileName(buf.readUtf(MAX_FILENAME_LEN))
        );
    }

    public static void handle(RadioActionC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            ServerRadioManager.handleAction(sender, msg);
        }
    }
}
