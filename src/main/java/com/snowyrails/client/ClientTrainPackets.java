package com.snowyrails.client;

import com.snowyrails.network.SyncTrainDataS2CPacket;

public final class ClientTrainPackets {
    private ClientTrainPackets() {
    }

    public static void handleSync(SyncTrainDataS2CPacket pkt) {
        ClientTrainState.update(pkt);
    }
}
