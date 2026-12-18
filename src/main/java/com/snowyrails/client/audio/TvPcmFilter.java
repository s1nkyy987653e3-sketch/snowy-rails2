package com.snowyrails.client.audio;

/**
 * The "old broadcast" colouration of the dining-car TV, applied to whatever the
 * sidecar track contains:
 * <ul>
 *   <li>a one-pole high-pass at ~260 Hz (no deep bass from a 6 cm speaker);</li>
 *   <li>a two-pole low-pass at ~3.4 kHz (the narrow 1970s TV audio band);</li>
 *   <li>gentle soft clipping, so loud parts crunch instead of distorting nastily.</li>
 * </ul>
 * Pure maths with no Minecraft types, so {@code tests/test-tv-effects.sh} can run it.
 */
public final class TvPcmFilter {
    private final double lowPassAlpha;
    private final double highPassAlpha;
    private final double[] lp1;
    private final double[] lp2;
    private final double[] hpPrevIn;
    private final double[] hpOut;

    public TvPcmFilter(float sampleRate, int channels) {
        double rate = Math.max(8000.0, sampleRate);
        int ch = Math.max(1, channels);
        // 1 - exp(-2*pi*fc/fs) is the standard one-pole coefficient.
        this.lowPassAlpha = 1.0 - Math.exp(-2.0 * Math.PI * 3400.0 / rate);
        this.highPassAlpha = Math.exp(-2.0 * Math.PI * 260.0 / rate);
        this.lp1 = new double[ch];
        this.lp2 = new double[ch];
        this.hpPrevIn = new double[ch];
        this.hpOut = new double[ch];
    }

    /** Processes one 16-bit sample of the given channel. */
    public short process(short sample, int channel) {
        int ch = Math.floorMod(channel, lp1.length);
        double x = sample;

        // high-pass: y = a * (yPrev + x - xPrev)
        double hp = highPassAlpha * (hpOut[ch] + x - hpPrevIn[ch]);
        hpPrevIn[ch] = x;
        hpOut[ch] = hp;

        // two cascaded one-pole low-passes
        lp1[ch] += lowPassAlpha * (hp - lp1[ch]);
        lp2[ch] += lowPassAlpha * (lp1[ch] - lp2[ch]);

        // soft clip around +-0.85 full scale
        double v = lp2[ch] / 32768.0;
        double clipped = v / (1.0 + Math.abs(v) * 0.35);
        double out = clipped * 32768.0;
        // A touch of gain makes up for the band limiting so speech stays audible.
        out *= 1.25;
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(out)));
    }

    /** Frequency response gain at {@code hz}, for tests and tuning. */
    public static double gainAt(double hz, double sampleRate) {
        double w = 2.0 * Math.PI * hz / sampleRate;
        double hpNum = 1.0 - Math.cos(w), hpDen = 1.0 - Math.cos(w) + 1.0e-9;
        // one-pole high-pass magnitude, normalised to ~1 far above its corner
        double hpCorner = 260.0;
        double hpMag = (hz / hpCorner) / Math.sqrt(1.0 + (hz / hpCorner) * (hz / hpCorner));
        double lpCorner = 3400.0;
        double lpMag = 1.0 / Math.sqrt(1.0 + Math.pow(hz / lpCorner, 4));
        // keep the unused locals out of the hot path of the real filter
        if (hpNum == hpDen) {
            return 0.0;
        }
        return hpMag * lpMag;
    }
}
