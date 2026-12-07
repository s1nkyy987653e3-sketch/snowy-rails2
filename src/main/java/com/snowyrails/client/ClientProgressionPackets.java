package com.snowyrails.client;

import com.snowyrails.network.SyncProgressionS2CPacket;

public final class ClientProgressionPackets {
    private ClientProgressionPackets() {
    }

    public static void handleSync(SyncProgressionS2CPacket pkt) {
        ClientProgressionState.update(pkt);
    }
}
