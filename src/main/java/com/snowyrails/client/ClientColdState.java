package com.snowyrails.client;

import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.network.SyncColdDataS2CPacket;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side synced cold/knockdown state for the local player and tracked teammates.
 */
public final class ClientColdState {
    public record Snapshot(
            int coldTimerTicks,
            int maxColdTicks,
            CozyReason cozyReason,
            boolean activeInCold,
            boolean knockedDown,
            int knockdownTicksLeft,
            int reviveProgressTicks
    ) {
        public boolean isCozy() {
            return cozyReason != CozyReason.NONE;
        }

        public float reviveFraction() {
            return Math.min(1.0F, reviveProgressTicks / (float) ColdConstants.REVIVE_HOLD_TICKS);
        }

        public float knockdownFractionRemaining() {
            return Math.min(1.0F, knockdownTicksLeft / (float) ColdConstants.KNOCKDOWN_DURATION_TICKS);
        }
    }

    private static final Map<Integer, Snapshot> STATES = new ConcurrentHashMap<>();

    private static int hoveredDownedPlayerId = -1;
    private static boolean holdingRevive = false;
    private static float knockdownDarkenAlpha = 0.0F;

    private ClientColdState() {
    }

    public static void update(SyncColdDataS2CPacket pkt) {
        STATES.put(pkt.entityId(), new Snapshot(
                pkt.coldTimerTicks(),
                pkt.maxColdTicks(),
                pkt.cozyReason(),
                pkt.activeInCold(),
                pkt.knockedDown(),
                pkt.knockdownTicksLeft(),
                pkt.reviveProgressTicks()
        ));
    }

    @Nullable
    public static Snapshot get(int entityId) {
        return STATES.get(entityId);
    }

    public static boolean isKnockedDown(int entityId) {
        Snapshot snap = STATES.get(entityId);
        return snap != null && snap.knockedDown();
    }

    public static int getHoveredDownedPlayerId() {
        return hoveredDownedPlayerId;
    }

    public static void setHoveredDownedPlayerId(int entityId) {
        hoveredDownedPlayerId = entityId;
    }

    public static boolean isHoldingRevive() {
        return holdingRevive;
    }

    public static void setHoldingRevive(boolean holding) {
        holdingRevive = holding;
    }

    public static float getKnockdownDarkenAlpha() {
        return knockdownDarkenAlpha;
    }

    public static void stepKnockdownDarkenAlpha(boolean knockedDown, float targetWhenDowned) {
        float target = knockedDown ? targetWhenDowned : 0.0F;
        float speed = knockedDown ? 0.14F : 0.25F;
        knockdownDarkenAlpha += (target - knockdownDarkenAlpha) * speed;
        if (!knockedDown && knockdownDarkenAlpha < 0.01F) {
            knockdownDarkenAlpha = 0.0F;
        }
    }

    public static void clear() {
        STATES.clear();
        hoveredDownedPlayerId = -1;
        holdingRevive = false;
        knockdownDarkenAlpha = 0.0F;
    }
}
