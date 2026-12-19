package com.snowyrails.network;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "30";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SnowyRailsMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(TrainingPackets.TutorialC2S.class,nextId(),NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrainingPackets.TutorialC2S::encode).decoder(TrainingPackets.TutorialC2S::decode)
                .consumerMainThread(TrainingPackets.TutorialC2S::handle).add();
        CHANNEL.messageBuilder(TrainingPackets.TutorialS2C.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrainingPackets.TutorialS2C::encode).decoder(TrainingPackets.TutorialS2C::decode)
                .consumerMainThread(TrainingPackets.TutorialS2C::handle).add();
        CHANNEL.messageBuilder(TrainingPackets.HintS2C.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrainingPackets.HintS2C::encode).decoder(TrainingPackets.HintS2C::decode)
                .consumerMainThread(TrainingPackets.HintS2C::handle).add();
        CHANNEL.messageBuilder(TrainingPackets.ExerciseC2S.class,nextId(),NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrainingPackets.ExerciseC2S::encode).decoder(TrainingPackets.ExerciseC2S::decode)
                .consumerMainThread(TrainingPackets.ExerciseC2S::handle).add();
        CHANNEL.messageBuilder(TrainingPackets.ExerciseS2C.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrainingPackets.ExerciseS2C::encode).decoder(TrainingPackets.ExerciseS2C::decode)
                .consumerMainThread(TrainingPackets.ExerciseS2C::handle).add();
        CHANNEL.messageBuilder(WorkbenchVisitedS2CPacket.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WorkbenchVisitedS2CPacket::encode).decoder(WorkbenchVisitedS2CPacket::decode)
                .consumerMainThread(WorkbenchVisitedS2CPacket::handle).add();
        CHANNEL.messageBuilder(StartupPreparationPacket.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StartupPreparationPacket::encode).decoder(StartupPreparationPacket::decode)
                .consumerMainThread(StartupPreparationPacket::client).add();
        CHANNEL.messageBuilder(StartupReadyC2SPacket.class,nextId(),NetworkDirection.PLAY_TO_SERVER)
                .encoder(StartupReadyC2SPacket::encode).decoder(StartupReadyC2SPacket::decode)
                .consumerMainThread(StartupReadyC2SPacket::handle).add();
        CHANNEL.messageBuilder(SyncJourneyS2CPacket.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncJourneyS2CPacket::encode).decoder(SyncJourneyS2CPacket::decode)
                .consumerMainThread(SyncJourneyS2CPacket::handle).add();
        CHANNEL.messageBuilder(WeaponShotS2CPacket.class,nextId(),NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WeaponShotS2CPacket::encode).decoder(WeaponShotS2CPacket::decode)
                .consumerMainThread(WeaponShotS2CPacket::handle).add();
        CHANNEL.messageBuilder(FireWeaponC2SPacket.class,nextId(),NetworkDirection.PLAY_TO_SERVER)
                .encoder(FireWeaponC2SPacket::encode).decoder(FireWeaponC2SPacket::decode)
                .consumerMainThread(FireWeaponC2SPacket::handle).add();
        CHANNEL.messageBuilder(SyncColdDataS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncColdDataS2CPacket::encode)
                .decoder(SyncColdDataS2CPacket::decode)
                .consumerMainThread(SyncColdDataS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(ReviveInputC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(ReviveInputC2SPacket::encode)
                .decoder(ReviveInputC2SPacket::decode)
                .consumerMainThread(ReviveInputC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncTrainDataS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncTrainDataS2CPacket::encode)
                .decoder(SyncTrainDataS2CPacket::decode)
                .consumerMainThread(SyncTrainDataS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(LeverScrollC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(LeverScrollC2SPacket::encode)
                .decoder(LeverScrollC2SPacket::decode)
                .consumerMainThread(LeverScrollC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncProgressionS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncProgressionS2CPacket::encode)
                .decoder(SyncProgressionS2CPacket::decode)
                .consumerMainThread(SyncProgressionS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(CraftRecipeC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(CraftRecipeC2SPacket::encode)
                .decoder(CraftRecipeC2SPacket::decode)
                .consumerMainThread(CraftRecipeC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(RadioActionC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(RadioActionC2SPacket::encode)
                .decoder(RadioActionC2SPacket::decode)
                .consumerMainThread(RadioActionC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(RadioStateS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RadioStateS2CPacket::encode)
                .decoder(RadioStateS2CPacket::decode)
                .consumerMainThread(RadioStateS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(TvActionC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(TvActionC2SPacket::encode)
                .decoder(TvActionC2SPacket::decode)
                .consumerMainThread(TvActionC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(TvStateS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TvStateS2CPacket::encode)
                .decoder(TvStateS2CPacket::decode)
                .consumerMainThread(TvStateS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(TvCommandS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TvCommandS2CPacket::encode)
                .decoder(TvCommandS2CPacket::decode)
                .consumerMainThread(TvCommandS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(RadioCommandS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RadioCommandS2CPacket::encode)
                .decoder(RadioCommandS2CPacket::decode)
                .consumerMainThread(RadioCommandS2CPacket::handle)
                .add();
    }

    private static int nextId() {
        return packetId++;
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTrackingAndSelf(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
