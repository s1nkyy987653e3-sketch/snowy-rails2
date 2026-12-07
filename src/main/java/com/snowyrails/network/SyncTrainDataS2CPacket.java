package com.snowyrails.network;

import com.snowyrails.client.ClientTrainPackets;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncTrainDataS2CPacket(
        boolean hasTrain,
        boolean vsActive,
        float currentSpeed,
        float maxSpeed,
        int coalTicks,
        int maxCoalTicks,
        byte throttleLevel,
        boolean brakeEngaged
) {
    public static SyncTrainDataS2CPacket from(TrainSavedData data) {
        return new SyncTrainDataS2CPacket(
                data.hasTrain(),
                data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable(),
                (float) data.getCurrentSpeed(),
                (float) TrainConstants.MAX_FORWARD_SPEED,
                data.getCoalTicks(),
                TrainConstants.MAX_COAL_TICKS,
                (byte) data.getThrottleLevel(),
                data.isBrakeEngaged()
        );
    }

    public static void encode(SyncTrainDataS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.hasTrain);
        buf.writeBoolean(msg.vsActive);
        buf.writeFloat(msg.currentSpeed);
        buf.writeFloat(msg.maxSpeed);
        buf.writeVarInt(msg.coalTicks);
        buf.writeVarInt(msg.maxCoalTicks);
        buf.writeByte(msg.throttleLevel);
        buf.writeBoolean(msg.brakeEngaged);
    }

    public static SyncTrainDataS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncTrainDataS2CPacket(
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readByte(),
                buf.readBoolean()
        );
    }

    public static void handle(SyncTrainDataS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTrainPackets.handleSync(msg));
    }
}
