package com.snowyrails.client;

import com.snowyrails.network.SyncTrainDataS2CPacket;
import net.minecraft.util.Mth;

/**
 * Client-side synced train telemetry & winter route coordinates with smooth needle interpolation
 * for the 3D Cab Speedometer and Coal Gauge renderers plus the top-right Route HUD badge.
 */
public final class ClientTrainState {
    private static boolean hasTrain = false;
    private static boolean received;
    private static boolean vsActive = false;
    private static float targetSpeedFraction = 0.0F;
    private static float targetCoalFraction = 0.4F;
    private static float currentSpeed = 0.0F;
    private static int coalTicks = 0;
    private static int maxCoalTicks = 24000;
    private static int throttleLevel = 0;
    private static boolean brakeEngaged = true;
    private static float trainWorldZ = 0.0F;
    private static int trackOriginX = 0;
    private static boolean routeInitialized = false;
    private static int routeOriginZ = 0;
    private static boolean snowfallEnabled = true;

    private static float displaySpeedFraction = 0.0F;
    private static float prevSpeedFraction = 0.0F;
    private static float displayCoalFraction = 0.4F;
    private static float prevCoalFraction = 0.4F;

    private ClientTrainState() {
    }

    public static void update(SyncTrainDataS2CPacket pkt) {
        received = true;
        boolean first = !hasTrain && pkt.hasTrain();
        hasTrain = pkt.hasTrain();
        vsActive = pkt.vsActive();
        currentSpeed = Float.isFinite(pkt.currentSpeed()) ? pkt.currentSpeed() : 0.0F;
        maxCoalTicks = Math.max(1, pkt.maxCoalTicks());
        coalTicks = Mth.clamp(pkt.coalTicks(), 0, maxCoalTicks);
        throttleLevel = Mth.clamp(pkt.throttleLevel(), com.snowyrails.train.TrainConstants.MIN_THROTTLE,
                com.snowyrails.train.TrainConstants.MAX_THROTTLE);
        brakeEngaged = pkt.brakeEngaged();
        trainWorldZ = Float.isFinite(pkt.trainWorldZ()) ? pkt.trainWorldZ() : 0.0F;
        trackOriginX = pkt.trackOriginX();
        routeInitialized = pkt.routeInitialized();
        routeOriginZ = pkt.routeOriginZ();
        snowfallEnabled = pkt.snowfallEnabled();

        float maxSpd = Float.isFinite(pkt.maxSpeed()) ? Math.max(0.1F, pkt.maxSpeed()) : 14.0F;
        targetSpeedFraction = Mth.clamp(Math.abs(currentSpeed) / maxSpd, 0.0F, 1.0F);
        targetCoalFraction = Mth.clamp(coalTicks / (float) maxCoalTicks, 0.0F, 1.0F);

        if (first) {
            displaySpeedFraction = targetSpeedFraction;
            prevSpeedFraction = targetSpeedFraction;
            displayCoalFraction = targetCoalFraction;
            prevCoalFraction = targetCoalFraction;
        }
    }

    public static void tickLocalAnimations() {
        prevSpeedFraction = displaySpeedFraction;
        prevCoalFraction = displayCoalFraction;

        displaySpeedFraction = Mth.lerp(0.24F, displaySpeedFraction, targetSpeedFraction);
        displayCoalFraction = Mth.lerp(0.18F, displayCoalFraction, targetCoalFraction);
    }

    public static void clear() {
        received = false;
        hasTrain = false;
        vsActive = false;
        currentSpeed = 0.0F;
        coalTicks = 0;
        maxCoalTicks = com.snowyrails.train.TrainConstants.MAX_COAL_TICKS;
        targetSpeedFraction = 0.0F;
        targetCoalFraction = 0.0F;
        displaySpeedFraction = 0.0F;
        prevSpeedFraction = 0.0F;
        displayCoalFraction = 0.0F;
        prevCoalFraction = 0.0F;
        throttleLevel = 0;
        brakeEngaged = true;
        trainWorldZ = 0.0F;
        trackOriginX = 0;
        routeInitialized = false;
        routeOriginZ = 0;
        snowfallEnabled = true;
    }

    public static boolean hasSnapshot() { return received; }
    public static boolean hasTrain() { return hasTrain; }
    public static boolean isVsActive() { return vsActive; }
    public static float getCurrentSpeed() { return currentSpeed; }
    public static int getCoalTicks() { return coalTicks; }
    public static int getMaxCoalTicks() { return maxCoalTicks; }
    public static int getThrottleLevel() { return throttleLevel; }
    public static boolean isBrakeEngaged() { return brakeEngaged; }
    public static float getTrainWorldZ() { return trainWorldZ; }
    public static int getTrackOriginX() { return trackOriginX; }
    public static boolean isRouteInitialized() { return routeInitialized; }
    public static int getRouteOriginZ() { return routeOriginZ; }
    public static boolean isSnowfallEnabled() { return snowfallEnabled; }

    public static float getInterpolatedSpeedFraction(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, prevSpeedFraction, displaySpeedFraction), 0.0F, 1.0F);
    }

    public static float getInterpolatedCoalFraction(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, prevCoalFraction, displayCoalFraction), 0.0F, 1.0F);
    }
}
