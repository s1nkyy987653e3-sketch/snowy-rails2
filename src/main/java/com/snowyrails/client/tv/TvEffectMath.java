package com.snowyrails.client.tv;

/**
 * Pure geometry/colour maths of the dining-car TV picture. Kept free of Minecraft,
 * LWJGL and AWT so it can be unit-tested on a plain JVM (see {@code tests/TvEffectTest.java}).
 *
 * <p>The renderer asks this class three things:</p>
 * <ul>
 *   <li>how much the picture is squeezed while the tube warms up / collapses
 *       ({@link #powerScale});</li>
 *   <li>where the horizontal tear sits while the channel knob is being turned
 *       ({@link #tearOffset});</li>
 *   <li>the per-scanline brightness of the analogue picture ({@link #scanlineGain}).</li>
 * </ul>
 */
public final class TvEffectMath {
    /** Whole power-on animation, in ticks. */
    public static final int POWER_ON_TICKS = 10;
    /** Whole power-off animation, in ticks (the dot lingers, then fades). */
    public static final int POWER_OFF_TICKS = 14;
    /** Static snow shown while the channel knob clicks over, in ticks. */
    public static final int CHANNEL_SWITCH_TICKS = 9;
    /** The rare "lost the antenna" glitch lasts between these two values. */
    public static final int GLITCH_MIN_TICKS = 40;
    public static final int GLITCH_MAX_TICKS = 60;

    private TvEffectMath() {
    }

    /**
     * Vertical (and horizontal) scale of the picture while the tube is powered.
     *
     * @param ticksSinceToggle ticks since the last power toggle (0 = just toggled)
     * @param turningOn        true for the warm-up, false for the collapse into a dot
     * @return 0..1 where 1 is a normal, full-size picture
     */
    public static float powerScale(int ticksSinceToggle, boolean turningOn) {
        float t = Math.max(0, ticksSinceToggle) / (float) (turningOn ? POWER_ON_TICKS : POWER_OFF_TICKS);
        t = Math.min(1.0F, t);
        if (turningOn) {
            // Starts as a thin horizontal line: height grows much faster than width,
            // exactly how a CRT's raster opens up.
            float eased = 1.0F - (1.0F - t) * (1.0F - t);
            return 0.04F + 0.96F * eased;
        }
        float eased = (1.0F - t) * (1.0F - t);
        return 0.03F + 0.97F * eased;
    }

    /**
     * How vertical the raster is while it opens: 0 = a 1-pixel line, 1 = full height.
     * Multiplying {@link #powerScale} by this gives the height, the raw scale the width.
     */
    public static float powerHeightFactor(int ticksSinceToggle, boolean turningOn) {
        float s = powerScale(ticksSinceToggle, turningOn);
        return Math.max(0.0F, (s - 0.03F) / 0.97F);
    }

    /** Extra brightness of the collapsing dot / opening line (white flash). */
    public static float powerFlash(int ticksSinceToggle, boolean turningOn) {
        if (turningOn) {
            float t = Math.min(1.0F, Math.max(0, ticksSinceToggle) / (float) POWER_ON_TICKS);
            return (1.0F - t) * 0.85F;
        }
        float t = Math.min(1.0F, Math.max(0, ticksSinceToggle) / (float) POWER_OFF_TICKS);
        return t < 0.35F ? 0.9F : (1.0F - t) * 0.6F;
    }

    /** Static snow alpha while switching channels: full snow, then it clears up. */
    public static float channelStatic(int ticksSinceSwitch) {
        if (ticksSinceSwitch < 0 || ticksSinceSwitch > CHANNEL_SWITCH_TICKS) {
            return 0.0F;
        }
        float t = ticksSinceSwitch / (float) CHANNEL_SWITCH_TICKS;
        // Full snow on the click, then it clears up smoothly to a clean picture.
        return (float) Math.pow(1.0F - t, 1.3);
    }

    /**
     * Horizontal tear of the "bad antenna" glitch, in normalised screen widths.
     * Deterministic in the tick number so the picture wobbles without random jitter.
     */
    public static float tearOffset(int tick, int seed) {
        float a = (float) Math.sin(tick * 0.9F + seed * 1.7F);
        float b = (float) Math.sin(tick * 2.3F + seed * 0.6F);
        return 0.06F * a + 0.025F * b;
    }

    /** Portion of the screen that is torn apart by the glitch (0 = no tear). */
    public static float tearStrength(int ticksIntoGlitch, int glitchLength) {
        if (glitchLength <= 0 || ticksIntoGlitch < 0 || ticksIntoGlitch > glitchLength) {
            return 0.0F;
        }
        float t = ticksIntoGlitch / (float) glitchLength;
        // quick onset, slow recovery
        return t < 0.25F ? t / 0.25F : 1.0F - (t - 0.25F) / 0.75F;
    }

    /**
     * Brightness multiplier of one scanline; every other line is slightly darker,
     * which is what makes an old CRT read as a CRT at Minecraft's resolution.
     */
    public static float scanlineGain(int line) {
        return (line & 1) == 0 ? 1.0F : 0.72F;
    }

    /** Slow 50 Hz mains shimmer of the whole raster, 0.97..1.03. */
    public static float mainsShimmer(int gameTick) {
        return 1.0F + 0.03F * (float) Math.sin(gameTick * 0.55F);
    }

    /**
     * Crops {@code src} (ARGB, row-major) to the TV aspect ratio and scales it to
     * {@code dstW x dstH} with box sampling. Used for every channel kind, so a square
     * photo and a 16:9 cartoon both fill the tube without distortion.
     */
    public static int[] fitToScreen(int[] src, int srcW, int srcH, int dstW, int dstH) {
        if (src == null || srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) {
            return new int[dstW * dstH];
        }
        double targetAspect = dstW / (double) dstH;
        double srcAspect = srcW / (double) srcH;
        int cropW = srcW, cropH = srcH, offX = 0, offY = 0;
        if (srcAspect > targetAspect) {
            cropW = Math.max(1, (int) Math.round(srcH * targetAspect));
            offX = (srcW - cropW) / 2;
        } else if (srcAspect < targetAspect) {
            cropH = Math.max(1, (int) Math.round(srcW / targetAspect));
            offY = (srcH - cropH) / 2;
        }
        int[] out = new int[dstW * dstH];
        for (int y = 0; y < dstH; y++) {
            int sy0 = offY + (int) ((long) y * cropH / dstH);
            int sy1 = offY + (int) ((long) (y + 1) * cropH / dstH);
            if (sy1 <= sy0) {
                sy1 = sy0 + 1;
            }
            for (int x = 0; x < dstW; x++) {
                int sx0 = offX + (int) ((long) x * cropW / dstW);
                int sx1 = offX + (int) ((long) (x + 1) * cropW / dstW);
                if (sx1 <= sx0) {
                    sx1 = sx0 + 1;
                }
                long r = 0, g = 0, b = 0, a = 0;
                int n = 0;
                for (int yy = sy0; yy < sy1 && yy < srcH; yy++) {
                    int row = yy * srcW;
                    for (int xx = sx0; xx < sx1 && xx < srcW; xx++) {
                        int p = src[row + xx];
                        a += (p >>> 24) & 0xFF;
                        r += (p >>> 16) & 0xFF;
                        g += (p >>> 8) & 0xFF;
                        b += p & 0xFF;
                        n++;
                    }
                }
                if (n == 0) {
                    continue;
                }
                int aa = (int) (a / n);
                // Anything that was transparent in a GIF shows the dark glass instead of
                // the void, so the tube never has holes in it.
                if (aa < 24) {
                    out[y * dstW + x] = 0xFF101210;
                } else {
                    out[y * dstW + x] = (0xFF << 24)
                            | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
                }
            }
        }
        return out;
    }

    /**
     * A frame of pure analogue snow, generated on the fly: the "no channel" picture
     * and the base of the channel-switch effect. Deterministic for a given tick so
     * the snow does not flicker faster than the game can draw it.
     */
    public static int[] snow(int w, int h, int tick) {
        int[] out = new int[w * h];
        int seed = tick * 0x9E3779B1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int band = ((y * 7 + tick) % 23) - 11;
            for (int x = 0; x < w; x++) {
                int v = seed ^ (x * 0x85EBCA6B) ^ (y * 0xC2B2AE35);
                v ^= v >>> 13;
                v *= 0x27D4EB2F;
                v ^= v >>> 15;
                int lum = (v & 0xFF) + band * 3;
                lum = Math.max(0, Math.min(255, lum + 40));
                out[row + x] = 0xFF000000 | (lum << 16) | (lum << 8) | lum;
            }
        }
        return out;
    }

    /** Screen texture resolution used for every channel (16:9-ish, 5:4 tube). */
    public static final int SCREEN_W = 128;
    public static final int SCREEN_H = 96;

    /**
     * Renders one frame of the "bad antenna" glitch on top of a clean frame:
     * horizontal bands are shifted sideways and desaturated, with a bright tear.
     */
    public static void applyTear(int[] frame, int w, int h, float strength, float offset, int tick) {
        if (frame == null || strength <= 0.0F) {
            return;
        }
        int bands = 6;
        for (int b = 0; b < bands; b++) {
            int y0 = b * h / bands;
            int y1 = (b + 1) * h / bands;
            float shift = offset * w * (0.35F + 0.65F * ((b * 37 + tick * 11) % 7) / 6.0F) * strength;
            int dx = Math.round(shift);
            if (dx == 0) {
                continue;
            }
            int[] rowCopy = new int[w];
            for (int y = y0; y < y1; y++) {
                System.arraycopy(frame, y * w, rowCopy, 0, w);
                for (int x = 0; x < w; x++) {
                    int srcX = Math.floorMod(x - dx, w);
                    int p = rowCopy[srcX];
                    int r = (p >>> 16) & 0xFF, g = (p >>> 8) & 0xFF, bl = p & 0xFF;
                    int grey = (r + g + bl) / 3;
                    float mix = 0.35F * strength;
                    r = (int) (r + (grey - r) * mix);
                    g = (int) (g + (grey - g) * mix);
                    bl = (int) (bl + (grey - bl) * mix);
                    frame[y * w + x] = 0xFF000000 | (r << 16) | (g << 8) | bl;
                }
            }
        }
    }

    /** Blends a snow frame over a clean frame; {@code amount} 0..1. */
    public static void blendSnow(int[] frame, int[] snow, float amount) {
        if (frame == null || snow == null || amount <= 0.0F) {
            return;
        }
        float a = Math.min(1.0F, amount);
        for (int i = 0; i < frame.length && i < snow.length; i++) {
            int p = frame[i];
            int s = snow[i];
            int r = (int) (((p >>> 16) & 0xFF) * (1 - a) + ((s >>> 16) & 0xFF) * a);
            int g = (int) (((p >>> 8) & 0xFF) * (1 - a) + ((s >>> 8) & 0xFF) * a);
            int b = (int) ((p & 0xFF) * (1 - a) + (s & 0xFF) * a);
            frame[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
        }
    }
}
