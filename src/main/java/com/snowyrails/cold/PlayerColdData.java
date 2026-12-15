package com.snowyrails.cold;

import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class PlayerColdData {
    private static final String TAG_COLD_TIMER = "ColdTimerTicks";
    private static final String TAG_MAX_COLD = "MaxColdTicks";
    private static final String TAG_KNOCKED_DOWN = "KnockedDown";
    private static final String TAG_KNOCKDOWN_LEFT = "KnockdownTicksLeft";
    private static final String TAG_DOWN_X = "DownX";
    private static final String TAG_DOWN_Z = "DownZ";
    private static final String TAG_RECEIVED_STARTER = "ReceivedStarterGear";

    private int maxColdTicks = ColdConstants.BASE_COLD_SECONDS * ColdConstants.TICKS_PER_SECOND;
    private int coldTimerTicks = maxColdTicks;
    private boolean initialized = false;
    private boolean receivedStarterGear = false;

    private CozyReason cozyReason = CozyReason.NONE;
    private boolean activeInCold = false;
    private boolean needsWarmthRecheck = true;

    // Timed warmth source (energy drink). 0 = inactive; a positive value keeps the gauge rising
    // even outdoors, so a player can run through the blizzard for a few seconds.
    private int warmthSourceTicks = 0;
    private int warmthSourceRate = 0;

    private boolean knockedDown = false;
    private int knockdownTicksLeft = 0;
    private double downX = 0.0;
    private double downZ = 0.0;

    @Nullable
    private UUID activeRescuer = null;
    private long lastReviveInputTick = 0L;
    private int reviveProgressTicks = 0;

    public int getColdTimerTicks() {
        return coldTimerTicks;
    }

    public void setColdTimerTicks(int coldTimerTicks) {
        this.coldTimerTicks = Math.max(0, Math.min(coldTimerTicks, maxColdTicks));
    }

    public int getMaxColdTicks() {
        return maxColdTicks;
    }

    public void setMaxColdTicks(int maxColdTicks) {
        this.maxColdTicks = Math.max(ColdConstants.TICKS_PER_SECOND, maxColdTicks);
        this.coldTimerTicks = Math.min(this.coldTimerTicks, this.maxColdTicks);
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
    }

    public boolean hasReceivedStarterGear() {
        return receivedStarterGear;
    }

    public void setReceivedStarterGear(boolean receivedStarterGear) {
        this.receivedStarterGear = receivedStarterGear;
    }

    public CozyReason getCozyReason() {
        return cozyReason;
    }

    public void setCozyReason(CozyReason cozyReason) {
        this.cozyReason = cozyReason == null ? CozyReason.NONE : cozyReason;
    }

    public boolean isCozy() {
        return cozyReason != CozyReason.NONE;
    }

    public boolean isActiveInCold() {
        return activeInCold;
    }

    public void setActiveInCold(boolean activeInCold) {
        this.activeInCold = activeInCold;
    }

    public boolean needsWarmthRecheck() {
        return needsWarmthRecheck;
    }

    public void setNeedsWarmthRecheck(boolean needsWarmthRecheck) {
        this.needsWarmthRecheck = needsWarmthRecheck;
    }

    public int getWarmthSourceTicks() {
        return warmthSourceTicks;
    }

    public int getWarmthSourceRate() {
        return warmthSourceRate;
    }

    /** Starts (or refreshes) a timed warmth source: {@code ticks} long, {@code rate} warmth ticks per second. */
    public void startWarmthSource(int ticks, int rate) {
        this.warmthSourceTicks = Math.max(this.warmthSourceTicks, Math.max(0, ticks));
        this.warmthSourceRate = Math.max(0, rate);
    }

    public boolean hasWarmthSource() {
        return warmthSourceTicks > 0 && warmthSourceRate > 0;
    }

    /** Advances the source by one tick and returns the warmth to add this tick. */
    public int tickWarmthSource() {
        if (warmthSourceTicks <= 0) {
            return 0;
        }
        warmthSourceTicks--;
        if (warmthSourceTicks <= 0 || warmthSourceRate <= 0) {
            warmthSourceTicks = 0;
            warmthSourceRate = 0;
            return 0;
        }
        // Spread the whole bonus evenly across the duration (rate * seconds / ticks).
        return Math.max(1, warmthSourceRate / ColdConstants.TICKS_PER_SECOND);
    }

    public void clearWarmthSource() {
        this.warmthSourceTicks = 0;
        this.warmthSourceRate = 0;
    }

    public boolean isKnockedDown() {
        return knockedDown;
    }

    public void setKnockedDown(boolean knockedDown) {
        this.knockedDown = knockedDown;
    }

    public int getKnockdownTicksLeft() {
        return knockdownTicksLeft;
    }

    public void setKnockdownTicksLeft(int knockdownTicksLeft) {
        this.knockdownTicksLeft = Math.max(0, knockdownTicksLeft);
    }

    public double getDownX() {
        return downX;
    }

    public double getDownZ() {
        return downZ;
    }

    public void setDownPosition(double x, double z) {
        this.downX = x;
        this.downZ = z;
    }

    @Nullable
    public UUID getActiveRescuer() {
        return activeRescuer;
    }

    public void setActiveRescuer(@Nullable UUID activeRescuer) {
        if (!java.util.Objects.equals(this.activeRescuer, activeRescuer)) {
            // A new helper must hold for the full interval; never inherit stale progress.
            this.reviveProgressTicks = 0;
            this.lastReviveInputTick = 0L;
        }
        this.activeRescuer = activeRescuer;
    }

    public long getLastReviveInputTick() {
        return lastReviveInputTick;
    }

    public void setLastReviveInputTick(long lastReviveInputTick) {
        this.lastReviveInputTick = lastReviveInputTick;
    }

    public int getReviveProgressTicks() {
        return reviveProgressTicks;
    }

    public void setReviveProgressTicks(int reviveProgressTicks) {
        this.reviveProgressTicks = Math.max(0, Math.min(reviveProgressTicks, ColdConstants.REVIVE_HOLD_TICKS));
    }

    public void resetRevive() {
        this.activeRescuer = null;
        this.lastReviveInputTick = 0L;
        this.reviveProgressTicks = 0;
    }

    public void resetKnockdown() {
        this.knockedDown = false;
        this.clearWarmthSource();
        this.knockdownTicksLeft = 0;
        resetRevive();
    }

    public void copyFrom(PlayerColdData other, boolean wasDeath) {
        resetRevive();
        this.receivedStarterGear = other.receivedStarterGear;
        if (wasDeath) {
            this.initialized = false;
            this.resetKnockdown();
            this.needsWarmthRecheck = true;
        } else {
            this.maxColdTicks = other.maxColdTicks;
            this.coldTimerTicks = other.coldTimerTicks;
            this.initialized = other.initialized;
            this.knockedDown = other.knockedDown;
            this.knockdownTicksLeft = other.knockdownTicksLeft;
            this.downX = other.downX;
            this.downZ = other.downZ;
            this.needsWarmthRecheck = true;
        }
    }

    public void saveNBT(CompoundTag tag) {
        tag.putInt(TAG_COLD_TIMER, coldTimerTicks);
        tag.putInt(TAG_MAX_COLD, maxColdTicks);
        tag.putBoolean(TAG_KNOCKED_DOWN, knockedDown);
        tag.putInt(TAG_KNOCKDOWN_LEFT, knockdownTicksLeft);
        tag.putDouble(TAG_DOWN_X, downX);
        tag.putDouble(TAG_DOWN_Z, downZ);
        tag.putBoolean(TAG_RECEIVED_STARTER, receivedStarterGear);
        tag.putInt("WarmthSourceTicks", warmthSourceTicks);
        tag.putInt("WarmthSourceRate", warmthSourceRate);
    }

    public void loadNBT(CompoundTag tag) {
        resetRevive();
        if (tag.contains(TAG_MAX_COLD)) {
            this.maxColdTicks = Math.max(ColdConstants.TICKS_PER_SECOND, tag.getInt(TAG_MAX_COLD));
            this.coldTimerTicks = Math.max(0, Math.min(tag.getInt(TAG_COLD_TIMER), this.maxColdTicks));
            this.initialized = true;
        }
        this.knockedDown = tag.getBoolean(TAG_KNOCKED_DOWN);
        this.knockdownTicksLeft = Math.max(0, tag.getInt(TAG_KNOCKDOWN_LEFT));
        this.downX = tag.getDouble(TAG_DOWN_X);
        this.downZ = tag.getDouble(TAG_DOWN_Z);
        this.receivedStarterGear = tag.getBoolean(TAG_RECEIVED_STARTER);
        this.warmthSourceTicks = Math.max(0, tag.getInt("WarmthSourceTicks"));
        this.warmthSourceRate = Math.max(0, tag.getInt("WarmthSourceRate"));
        this.needsWarmthRecheck = true;
    }
}
