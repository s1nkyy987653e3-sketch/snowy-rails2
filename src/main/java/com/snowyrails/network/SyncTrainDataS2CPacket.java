package com.snowyrails.network;

import com.snowyrails.client.ClientTrainPackets;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import com.snowyrails.world.RouteSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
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
        boolean brakeEngaged,
        float trainWorldZ,
        int trackOriginX,
        boolean routeInitialized,
        int routeOriginZ,
        boolean snowfallEnabled
) {
    public static SyncTrainDataS2CPacket from(ServerLevel level, TrainSavedData data) {
        RouteSavedData route = RouteSavedData.get(level);
        return new SyncTrainDataS2CPacket(
                data.hasTrain(),
                data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable(),
                (float) data.getCurrentSpeed(),
                (float) TrainConstants.MAX_FORWARD_SPEED,
                data.getCoalTicks(),
                TrainConstants.MAX_COAL_TICKS,
                (byte) data.getThrottleLevel(),
                data.isBrakeEngaged(),
                (float) data.getLastShipWorldZ(),
                data.getTrackOriginX(),
                route.isInitialized(),
                route.getOriginZ(),
                route.isSnowfallEnabled()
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
        buf.writeFloat(msg.trainWorldZ);
        buf.writeVarInt(msg.trackOriginX);
        buf.writeBoolean(msg.routeInitialized);
        buf.writeVarInt(msg.routeOriginZ);
        buf.writeBoolean(msg.snowfallEnabled);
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
                buf.readBoolean(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }

    public static void handle(SyncTrainDataS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTrainPackets.handleSync(msg));
    }
}
