package com.snowyrails.cold;

public final class ColdConstants {
    public static final int TICKS_PER_SECOND = 20;

    /** Base cold survival time when wearing zero winter clothing (seconds). */
    public static final int BASE_COLD_SECONDS = 10;

    /** Knockdown timer before freezing death: exactly 5 seconds (100 ticks). */
    public static final int KNOCKDOWN_DURATION_TICKS = 5 * TICKS_PER_SECOND;

    /** Time a teammate must hold RMB to revive a knocked-down player: 1.5 seconds (30 ticks). */
    public static final int REVIVE_HOLD_TICKS = 30;

    /** Maximum distance (in blocks) for server-side revive validation. */
    public static final double REVIVE_REACH_BLOCKS = 4.0;

    /** Heartbeat timeout (in ticks) before an inactive revive input is dropped. */
    public static final int REVIVE_INPUT_TIMEOUT_TICKS = 8;

    /** Emergency warmth restored when revived outside (at least 10s or 35% of max). */
    public static final int REVIVE_MIN_WARMTH_TICKS = 10 * TICKS_PER_SECOND;
    public static final float REVIVE_WARMTH_RATIO = 0.35F;

    /** Interval between indoor/heat warmth checks per player (ticks). */
    public static final int WARMTH_CHECK_INTERVAL_TICKS = 10;

    /** Warmth ticks recovered per game tick while inside a cozy zone (+1 = +1 second per real second). */
    public static final int COZY_WARMUP_TICKS_PER_TICK = 1;

    private ColdConstants() {
    }

    public static String formatDuration(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int minutes = clamped / 60;
        int seconds = clamped % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    public static String formatTicksAsTimer(int ticks) {
        int seconds = (int) Math.ceil(Math.max(0, ticks) / (double) TICKS_PER_SECOND);
        return formatDuration(seconds);
    }
}
