package com.snowyrails.network;

import com.snowyrails.client.ClientColdPackets;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.cold.PlayerColdData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncColdDataS2CPacket(
        int entityId,
        int coldTimerTicks,
        int maxColdTicks,
        byte cozyReasonId,
        boolean activeInCold,
        boolean knockedDown,
        int knockdownTicksLeft,
        int reviveProgressTicks,
        int mansionHeatTicks
) {
    public static SyncColdDataS2CPacket from(ServerPlayer player, PlayerColdData data) {
        return new SyncColdDataS2CPacket(
                player.getId(),
                data.getColdTimerTicks(),
                data.getMaxColdTicks(),
                data.getCozyReason().getId(),
                data.isActiveInCold(),
                data.isKnockedDown(),
                data.getKnockdownTicksLeft(),
                data.getReviveProgressTicks(),
                com.snowyrails.train.TrainManager.isPlayerInsideTrain(player,player.serverLevel())
                    ?com.snowyrails.train.TrainSavedData.get(player.serverLevel()).coolingTicks(player.serverLevel().getGameTime())
                    :com.snowyrails.world.StartingMansion.coolingTicks(player.serverLevel(),player.blockPosition())
        );
    }

    public CozyReason cozyReason() {
        return CozyReason.byId(cozyReasonId);
    }

    public boolean cozy() {
        return cozyReasonId != CozyReason.NONE.getId();
    }

    public static void encode(SyncColdDataS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.coldTimerTicks);
        buf.writeVarInt(msg.maxColdTicks);
        buf.writeByte(msg.cozyReasonId);
        buf.writeBoolean(msg.activeInCold);
        buf.writeBoolean(msg.knockedDown);
        buf.writeVarInt(msg.knockdownTicksLeft);
        buf.writeVarInt(msg.reviveProgressTicks);
        buf.writeVarInt(msg.mansionHeatTicks);
    }

    public static SyncColdDataS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncColdDataS2CPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readByte(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    public static void handle(SyncColdDataS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientColdPackets.handleSync(msg));
    }
}
