package com.snowyrails.network;

import com.snowyrails.client.audio.ClientRadioManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Instructs the client to inspect or reload its local config/snowyrails/radio/ music folder.
 */
public record RadioCommandS2CPacket(byte action) {
    public static final byte ACTION_FOLDER = 0;
    public static final byte ACTION_RELOAD = 1;
    public static final byte ACTION_LIST = 2;
    public static final byte ACTION_STOP_ALL = 3;

    public static void encode(RadioCommandS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static RadioCommandS2CPacket decode(FriendlyByteBuf buf) {
        return new RadioCommandS2CPacket(buf.readByte());
    }

    public static void handle(RadioCommandS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRadioManager.handleCommand(msg.action()));
    }
}
