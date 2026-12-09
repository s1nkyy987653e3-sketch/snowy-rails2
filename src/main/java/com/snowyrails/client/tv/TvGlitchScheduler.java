package com.snowyrails.client.tv;

import java.util.Random;

/**
 * The rare "плохая связь с антенной" effect: a 2-3 second tear of the picture that
 * happens roughly once every 45-90 seconds of viewing. Kept separate from the renderer
 * so the timing can be reasoned about (and tested) without Minecraft.
 */
public final class TvGlitchScheduler {
    private final Random random = new Random();
    private boolean active = false;
    private long startedAtMs;
    private long nextAtMs = -1L;
    private int lengthTicks;

    public void setSeed(long seed) {
        random.setSeed(seed);
    }

    /** Advances the schedule; call once per rendered frame. */
    public void tick(long nowMs) {
        if (nextAtMs < 0L) {
            nextAtMs = nowMs + nextDelayMs();
        }
        if (active && nowMs - startedAtMs >= lengthTicks * 50L) {
            active = false;
            nextAtMs = nowMs + nextDelayMs();
        }
        if (!active && nowMs >= nextAtMs) {
            active = true;
            startedAtMs = nowMs;
            lengthTicks = TvEffectMath.GLITCH_MIN_TICKS
                    + random.nextInt(TvEffectMath.GLITCH_MAX_TICKS - TvEffectMath.GLITCH_MIN_TICKS + 1);
        }
    }

    private long nextDelayMs() {
        // 45..90 s, i.e. rare enough to stay atmospheric on a long ride.
        long min = 45_000L;
        long span = 45_000L;
        return min + (long) (random.nextDouble() * span);
    }

    public float strength(long nowMs) {
        if (!active) {
            return 0.0F;
        }
        int ticks = (int) ((nowMs - startedAtMs) / 50L);
        return TvEffectMath.tearStrength(ticks, lengthTicks);
    }

    public boolean isActive() {
        return active;
    }

    public int lengthTicks() {
        return lengthTicks;
    }

    public void reset(long nowMs) {
        active = false;
        startedAtMs = 0L;
        lengthTicks = 0;
        nextAtMs = nowMs + nextDelayMs();
    }
}
