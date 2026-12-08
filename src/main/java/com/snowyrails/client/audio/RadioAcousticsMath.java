package com.snowyrails.client.audio;

/** Small, deterministic acoustic curves shared by the radio and its tests. */
public final class RadioAcousticsMath {
    public static final double FULL_VOLUME_DISTANCE = 9.0;
    public static final double MAX_HEARING_DISTANCE = 29.0;
    public static final float MAX_OBSTRUCTION = 5.0F;

    private RadioAcousticsMath() {
    }

    public static float distanceGain(double distance) {
        if (distance <= FULL_VOLUME_DISTANCE) return 1.0F;
        if (distance >= MAX_HEARING_DISTANCE) return 0.0F;
        double t = (distance - FULL_VOLUME_DISTANCE) / (MAX_HEARING_DISTANCE - FULL_VOLUME_DISTANCE);
        return (float) (0.5 * (1.0 + Math.cos(Math.PI * t)));
    }

    /** Each full wall cuts volume; the floor prevents a single ray completely muting music. */
    public static float obstructionGain(float obstruction) {
        float walls = Math.max(0.0F, Math.min(MAX_OBSTRUCTION, obstruction));
        return Math.max(0.10F, (float) Math.pow(0.58, walls));
    }

    /** Blend toward a genuine low-pass filter, not a change in playback pitch. */
    public static float muffling(float obstruction) {
        float walls = Math.max(0.0F, Math.min(MAX_OBSTRUCTION, obstruction));
        return (float) (1.0 - Math.exp(-1.4 * walls));
    }
}
