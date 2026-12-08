package com.snowyrails.client.audio;

/**
 * Two-pole low-pass for 16-bit PCM. The dry/wet blend is smoothed per frame, so a
 * door opening cannot click and an unobstructed signal is bit-for-bit unchanged.
 * Instances are confined to the audio stream thread.
 */
public final class RadioPcmFilter {
    private final double alpha;
    private final double mixAlpha;
    private final double[] low1;
    private final double[] low2;
    private double mix;

    public RadioPcmFilter(float sampleRate, int channels) {
        double rate = Math.max(8000.0, sampleRate);
        this.alpha = 1.0 - Math.exp(-2.0 * Math.PI * 900.0 / rate);
        this.mixAlpha = 1.0 - Math.exp(-1.0 / (rate * 0.04));
        this.low1 = new double[Math.max(1, channels)];
        this.low2 = new double[this.low1.length];
    }

    public short process(short sample, int channel, float targetMuffling) {
        int ch = Math.floorMod(channel, low1.length);
        double target = Math.max(0.0, Math.min(1.0, targetMuffling));
        if (ch == 0) mix += (target - mix) * mixAlpha;
        low1[ch] += alpha * (sample - low1[ch]);
        low2[ch] += alpha * (low1[ch] - low2[ch]);
        long filtered = Math.round(sample + (low2[ch] - sample) * mix);
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, filtered));
    }
}
