package com.snowyrails.network;

import com.snowyrails.cold.ColdEventHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ReviveInputC2SPacket(int targetEntityId, boolean holding) {
    public static void encode(ReviveInputC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.targetEntityId);
        buf.writeBoolean(msg.holding);
    }

    public static ReviveInputC2SPacket decode(FriendlyByteBuf buf) {
        return new ReviveInputC2SPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(ReviveInputC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            ColdEventHandler.handleReviveInput(sender, msg.targetEntityId, msg.holding);
        }
    }
}
