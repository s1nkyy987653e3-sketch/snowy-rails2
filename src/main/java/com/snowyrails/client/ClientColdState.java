package com.snowyrails.client;

import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.network.SyncColdDataS2CPacket;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side synced cold/knockdown state and smooth HUD animation parameters.
 */
public final class ClientColdState {
    public record Snapshot(
            int coldTimerTicks,
            int maxColdTicks,
            CozyReason cozyReason,
            boolean activeInCold,
            boolean knockedDown,
            int knockdownTicksLeft,
            int reviveProgressTicks,
            int mansionHeatTicks
    ) {
        public Snapshot {
            maxColdTicks = Math.max(1, maxColdTicks);
            coldTimerTicks = Mth.clamp(coldTimerTicks, 0, maxColdTicks);
            cozyReason = cozyReason == null ? CozyReason.NONE : cozyReason;
            knockdownTicksLeft = knockedDown ? Mth.clamp(knockdownTicksLeft, 0, ColdConstants.KNOCKDOWN_DURATION_TICKS) : 0;
            reviveProgressTicks = knockedDown ? Mth.clamp(reviveProgressTicks, 0, ColdConstants.REVIVE_HOLD_TICKS) : 0;
            mansionHeatTicks = Mth.clamp(mansionHeatTicks, 0, 60 * ColdConstants.TICKS_PER_SECOND);
        }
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

    // Smooth visual interpolation fields for the local player HUD
    private static float knockdownDarkenAlpha = 0.0F;
    private static float prevColdBlend = 0.0F;
    private static float coldBlend = 0.0F;
    private static float prevDisplayColdTicks = ColdConstants.BASE_COLD_SECONDS * ColdConstants.TICKS_PER_SECOND;
    private static float displayColdTicks = prevDisplayColdTicks;
    private static boolean displayInitialized = false;
    private static boolean wasFreezingLastTick = false;
    private static float thawFlash = 0.0F;
    private static float animTicks = 0.0F;
    private static int bossBarCount = 0;

    private ClientColdState() {
    }

    public static void update(SyncColdDataS2CPacket pkt) {
        if (pkt.entityId() < 0) return;
        STATES.put(pkt.entityId(), new Snapshot(
                pkt.coldTimerTicks(),
                pkt.maxColdTicks(),
                pkt.cozyReason(),
                pkt.activeInCold(),
                pkt.knockedDown(),
                pkt.knockdownTicksLeft(),
                pkt.reviveProgressTicks(),
                pkt.mansionHeatTicks()
        ));
    }

    @Nullable
    public static Snapshot get(int entityId) {
        return STATES.get(entityId);
    }

    /** Entity IDs are scoped to a level/tracking lifetime, not a login session. */
    public static void forget(int entityId) {
        STATES.remove(entityId);
        if (hoveredDownedPlayerId == entityId) {
            hoveredDownedPlayerId = -1;
            holdingRevive = false;
        }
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

    public static float getColdBlend(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, prevColdBlend, coldBlend), 0.0F, 1.0F);
    }

    public static float getDisplayColdTicks(float partialTick) {
        return Math.max(0.0F, Mth.lerp(partialTick, prevDisplayColdTicks, displayColdTicks));
    }

    public static float getThawFlash() {
        return thawFlash;
    }

    public static float getAnimTime(float partialTick) {
        return animTicks + partialTick;
    }

    public static void resetBossBarCount() {
        bossBarCount = 0;
    }

    public static void incrementBossBarCount() {
        bossBarCount++;
    }

    public static int getBossBarCount() {
        return bossBarCount;
    }

    public static void tickLocalAnimations(@Nullable Snapshot self) {
        animTicks += 1.0F;
        prevColdBlend = coldBlend;
        prevDisplayColdTicks = displayColdTicks;

        boolean active = self != null && self.activeInCold();
        boolean knockedDown = self != null && self.knockedDown();
        boolean freezing = active && (knockedDown || !self.isCozy());

        // Trigger a gentle golden thaw flash when returning from freezing outdoors into warmth
        if (wasFreezingLastTick && active && !freezing && !knockedDown) {
            thawFlash = 1.0F;
        }
        wasFreezingLastTick = freezing && !knockedDown;
        if (thawFlash > 0.0F) {
            thawFlash = Math.max(0.0F, thawFlash - 0.065F);
        }

        // Smooth transition between warm cozy (0.0) and bitter frost (1.0)
        float targetBlend = freezing ? 1.0F : 0.0F;
        float blendSpeed = freezing ? 0.14F : 0.18F;
        coldBlend += (targetBlend - coldBlend) * blendSpeed;
        if (Math.abs(targetBlend - coldBlend) < 0.005F) {
            coldBlend = targetBlend;
        }

        // Knockdown screen darkening
        if (knockedDown) {
            float progressToDeath = 1.0F - self.knockdownFractionRemaining();
            // Still signal the knockdown, but keep the surroundings discernible for co-op.
            float targetDarkness = 0.42F + 0.18F * progressToDeath;
            knockdownDarkenAlpha += (targetDarkness - knockdownDarkenAlpha) * 0.14F;
        } else {
            knockdownDarkenAlpha += (0.0F - knockdownDarkenAlpha) * 0.25F;
            if (knockdownDarkenAlpha < 0.01F) {
                knockdownDarkenAlpha = 0.0F;
            }
        }

        // Smoothly glide displayed cold timer between 5-tick server sync packets
        if (self != null) {
            float serverTicks = self.coldTimerTicks();
            if (!displayInitialized) {
                displayColdTicks = serverTicks;
                prevDisplayColdTicks = serverTicks;
                displayInitialized = true;
            } else if (!active) {
                displayColdTicks = Mth.lerp(0.45F, displayColdTicks, self.maxColdTicks());
                if (Math.abs(self.maxColdTicks() - displayColdTicks) < 0.8F) {
                    displayColdTicks = self.maxColdTicks();
                }
            } else if (self.isCozy()) {
                if (self.coldTimerTicks() >= self.maxColdTicks()) {
                    displayColdTicks = Mth.lerp(0.45F, displayColdTicks, self.maxColdTicks());
                    if (Math.abs(self.maxColdTicks() - displayColdTicks) < 0.8F) {
                        displayColdTicks = self.maxColdTicks();
                    }
                } else {
                    float predicted = Math.min(self.maxColdTicks(), displayColdTicks + 1.0F);
                    float diff = serverTicks - predicted;
                    if (Math.abs(diff) > 12.0F) {
                        displayColdTicks = Mth.lerp(0.5F, predicted, serverTicks);
                    } else {
                        displayColdTicks = predicted + diff * 0.25F;
                    }
                }
            } else if (knockedDown) {
                displayColdTicks = 0.0F;
            } else {
                float predicted = Math.max(0.0F, displayColdTicks - 1.0F);
                float diff = serverTicks - predicted;
                if (Math.abs(diff) > 10.0F) {
                    // Large jump (e.g., armor swapped or /snowyrails cold set)
                    displayColdTicks = Mth.lerp(0.5F, predicted, serverTicks);
                } else {
                    displayColdTicks = predicted + diff * 0.25F;
                }
            }
            displayColdTicks = Mth.clamp(displayColdTicks, 0.0F, self.maxColdTicks());
        }
    }

    public static void clear() {
        STATES.clear();
        hoveredDownedPlayerId = -1;
        holdingRevive = false;
        knockdownDarkenAlpha = 0.0F;
        prevColdBlend = 0.0F;
        coldBlend = 0.0F;
        displayInitialized = false;
        prevDisplayColdTicks = ColdConstants.BASE_COLD_SECONDS * ColdConstants.TICKS_PER_SECOND;
        displayColdTicks = prevDisplayColdTicks;
        wasFreezingLastTick = false;
        thawFlash = 0.0F;
        animTicks = 0.0F;
        bossBarCount = 0;
    }
}
