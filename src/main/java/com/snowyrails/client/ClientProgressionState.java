package com.snowyrails.client;

import com.snowyrails.network.SyncProgressionS2CPacket;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.progression.ProgressionStage;

public final class ClientProgressionState {
    private static int stageLevel = 0;
    private static long revision;
    public static long revision(){return revision;}
    private static int tier2Mask = 0;
    private static int tier3Mask = 0;
    private static int tier4Mask = 0;

    private ClientProgressionState() {
    }

    public static void update(SyncProgressionS2CPacket pkt) {
        if(stageLevel==Math.max(0,Math.min(3,pkt.stageLevel()))
                &&tier2Mask==(pkt.tier2Mask()&ProgressionSavedData.FULL_SET_MASK)
                &&tier3Mask==(pkt.tier3Mask()&ProgressionSavedData.FULL_SET_MASK)
                &&tier4Mask==(pkt.tier4Mask()&ProgressionSavedData.FULL_SET_MASK))return;
        revision++;
        stageLevel = Math.max(0, Math.min(3, pkt.stageLevel()));
        tier2Mask = pkt.tier2Mask() & ProgressionSavedData.FULL_SET_MASK;
        tier3Mask = pkt.tier3Mask() & ProgressionSavedData.FULL_SET_MASK;
        tier4Mask = pkt.tier4Mask() & ProgressionSavedData.FULL_SET_MASK;
    }

    public static void clear() {
        revision++;
        stageLevel = 0;
        tier2Mask = 0;
        tier3Mask = 0;
        tier4Mask = 0;
    }

    public static int getStageLevel() { return stageLevel; }
    public static ProgressionStage getStage() { return ProgressionStage.byLevel(stageLevel); }
    public static int getTierMask(int tier) {
        return switch (tier) {
            case 2 -> tier2Mask;
            case 3 -> tier3Mask;
            case 4 -> tier4Mask;
            default -> 0;
        };
    }

    public static int getTierCount(int tier) {
        return ProgressionSavedData.countBits(getTierMask(tier));
    }

    public static boolean hasArmorPiece(int tier, int slotBit) {
        if (slotBit < 0 || slotBit > 3) {
            return false;
        }
        return (getTierMask(tier) & (1 << slotBit)) != 0;
    }
}
