package com.snowyrails.network;

import com.snowyrails.client.ClientProgressionPackets;
import com.snowyrails.progression.ProgressionSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncProgressionS2CPacket(
        byte stageLevel,
        byte tier2Mask,
        byte tier3Mask,
        byte tier4Mask
) {
    public static SyncProgressionS2CPacket from(ProgressionSavedData data) {
        return new SyncProgressionS2CPacket(
                (byte) data.getStageLevel(),
                (byte) data.getTier2Mask(),
                (byte) data.getTier3Mask(),
                (byte) data.getTier4Mask()
        );
    }

    public static void encode(SyncProgressionS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.stageLevel);
        buf.writeByte(msg.tier2Mask);
        buf.writeByte(msg.tier3Mask);
        buf.writeByte(msg.tier4Mask);
    }

    public static SyncProgressionS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncProgressionS2CPacket(
                buf.readByte(),
                buf.readByte(),
                buf.readByte(),
                buf.readByte()
        );
    }

    public static void handle(SyncProgressionS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientProgressionPackets.handleSync(msg));
    }
}
