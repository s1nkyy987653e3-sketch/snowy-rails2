package com.snowyrails.client;

/** Pure shape math for the two ends of a sky ribbon. */
public final class AuroraMath {
    private AuroraMath() { }

    /** Smoothly fade the first and last 22% to zero, with no hard end cap. */
    public static float endFade(float position) {
        float t = Math.max(0.0F, Math.min(1.0F, Math.min(position, 1.0F - position) / 0.22F));
        return t * t * (3.0F - 2.0F * t);
    }
}
