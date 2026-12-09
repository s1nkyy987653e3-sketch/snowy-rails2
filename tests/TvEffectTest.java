import com.snowyrails.client.tv.TvEffectMath;

/**
 * Plain-JVM checks for the TV picture maths (no Minecraft, no AWT).
 * Run by tests/test-tv-effects.sh, which stubs nothing because the class is pure.
 */
public final class TvEffectTest {
    private static int failures = 0;

    private static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }

    public static void main(String[] args) {
        byte[] neutral = {0};
        int[] bw = com.snowyrails.client.tv.TvYuvConverter.toArgb(2, 2,
                new byte[] {-112, 107, -112, 107}, neutral, neutral, 1, 1, 1, 1);
        check(bw[0] == 0xff000000 && bw[1] == 0xffffffff,
                "signed YUV420 maps limited-range black and white correctly");
        int[] colors = com.snowyrails.client.tv.TvYuvConverter.toArgb(2, 1,
                new byte[] {-47, 17}, new byte[] {-38, -74}, new byte[] {112, -94}, 2, 1, 2, 1);
        check(((colors[0] >> 16) & 255) > 250 && (colors[0] & 255) < 5,
                "YUV444 red is red, not blue");
        check(((colors[1] >> 8) & 255) > 250 && ((colors[1] >> 16) & 255) < 5,
                "YUV444 uses each pixel's chroma");
        // Power on: the raster opens from a line to full height and flashes white.
        check(TvEffectMath.powerScale(0, true) < 0.1F, "cold tube starts tiny");
        check(TvEffectMath.powerScale(TvEffectMath.POWER_ON_TICKS, true) >= 0.999F, "warm tube is full size");
        check(TvEffectMath.powerHeightFactor(0, true) < 0.05F, "cold raster is a thin line");
        check(TvEffectMath.powerFlash(0, true) > 0.8F, "switch-on flashes");
        float prev = -1.0F;
        for (int t = 0; t <= TvEffectMath.POWER_ON_TICKS; t++) {
            float s = TvEffectMath.powerScale(t, true);
            check(s >= prev - 1e-4F, "power-on scale never shrinks (t=" + t + ")");
            prev = s;
        }

        for (int tick : new int[] {10, 14, 20, 200, 12000}) {
            check(TvEffectMath.powerScale(tick, true) > 0.999F,
                    "powered TV stays full width after warmup");
            check(TvEffectMath.powerHeightFactor(tick, true) > 0.999F,
                    "powered TV stays full height after warmup");
        }
        // Power off: collapses into a dot that lingers, so it must be monotonic too.
        prev = 2.0F;
        for (int t = 0; t <= TvEffectMath.POWER_OFF_TICKS; t++) {
            float s = TvEffectMath.powerScale(t, false);
            check(s <= prev + 1e-4F, "power-off scale never grows (t=" + t + ")");
            prev = s;
        }
        check(TvEffectMath.powerScale(TvEffectMath.POWER_OFF_TICKS, false) < 0.06F, "power-off ends in a dot");
        check(TvEffectMath.powerFlash(TvEffectMath.POWER_OFF_TICKS, false) < 0.05F, "dot fades out");

        // Channel switching: static appears immediately and is gone afterwards.
        check(TvEffectMath.channelStatic(0) >= 0.99F, "channel switch starts with full static");
        check(TvEffectMath.channelStatic(TvEffectMath.CHANNEL_SWITCH_TICKS) == 0.0F, "static clears");
        check(TvEffectMath.channelStatic(TvEffectMath.CHANNEL_SWITCH_TICKS + 1) == 0.0F, "static stays clear");
        for (int t = 1; t <= TvEffectMath.CHANNEL_SWITCH_TICKS; t++) {
            check(TvEffectMath.channelStatic(t) <= TvEffectMath.channelStatic(t - 1) + 1e-6F,
                    "static only fades (t=" + t + ")");
        }

        // The rare antenna glitch: rises for a quarter of its length, then recovers.
        check(TvEffectMath.tearStrength(0, 50) == 0.0F, "glitch starts invisible");
        check(TvEffectMath.tearStrength(12, 50) > 0.5F, "glitch peak is strong");
        check(TvEffectMath.tearStrength(50, 50) <= 0.01F, "glitch recovers");
        check(TvEffectMath.tearStrength(-1, 50) == 0.0F, "no glitch before it starts");
        check(TvEffectMath.GLITCH_MIN_TICKS >= 40 && TvEffectMath.GLITCH_MIN_TICKS <= 60
                && TvEffectMath.GLITCH_MAX_TICKS >= 40 && TvEffectMath.GLITCH_MAX_TICKS <= 60,
                "the antenna glitch lasts 2-3 s as promised (40..60 ticks)");

        // Snow must be deterministic per tick and actually vary across pixels.
        int[] a = TvEffectMath.snow(16, 12, 7);
        int[] b = TvEffectMath.snow(16, 12, 7);
        int[] c = TvEffectMath.snow(16, 12, 8);
        boolean same = true, differs = false;
        for (int i = 0; i < a.length; i++) {
            same &= a[i] == b[i];
            differs |= a[i] != c[i];
        }
        check(same, "snow is stable for one tick");
        check(differs, "snow changes between ticks");
        java.util.Set<Integer> lums = new java.util.HashSet<>();
        for (int p : a) {
            lums.add((p >>> 16) & 0xFF);
        }
        check(lums.size() > 8, "snow looks like snow, not a flat colour");

        // Aspect fitting: a 4:3 photo on a 16:9 tube is cropped, never stretched.
        int[] photo = new int[4 * 3];
        for (int i = 0; i < photo.length; i++) {
            photo[i] = 0xFF0000FF;
        }
        int[] fitted = TvEffectMath.fitToScreen(photo, 4, 3, 16, 9);
        check(fitted.length == 16 * 9, "fitted frame has the screen size");
        boolean opaque = true;
        for (int p : fitted) {
            opaque &= ((p >>> 24) & 0xFF) == 0xFF;
        }
        check(opaque, "fitted frame is fully opaque");

        int[] transparent = new int[2 * 2];
        int[] solid = TvEffectMath.fitToScreen(transparent, 2, 2, 4, 4);
        boolean noHoles = true;
        for (int p : solid) {
            noHoles &= ((p >>> 24) & 0xFF) == 0xFF;
        }
        check(noHoles, "transparent GIF pixels become dark glass");

        check(TvEffectMath.fitToScreen(null, 0, 0, 2, 2).length == 4, "degenerate input is safe");

        // Tear and snow blending must stay in range and keep alpha.
        int[] frame = TvEffectMath.snow(TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, 3);
        TvEffectMath.applyTear(frame, TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, 1.0F, 0.06F, 3);
        TvEffectMath.blendSnow(frame, TvEffectMath.snow(TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H, 4), 0.5F);
        boolean inRange = true;
        for (int p : frame) {
            inRange &= ((p >>> 24) & 0xFF) == 0xFF;
            inRange &= ((p >>> 16) & 0xFF) <= 255 && ((p >>> 8) & 0xFF) <= 255 && (p & 0xFF) <= 255;
        }
        check(inRange, "tear + snow keep every pixel opaque and in range");

        check(TvEffectMath.scanlineGain(0) > TvEffectMath.scanlineGain(1), "scanlines alternate");

        // The TV speaker: quiet but audible at 1 kHz, muffled highs, no deep bass boost.
        check(com.snowyrails.client.audio.TvPcmFilter.gainAt(1000.0, 44100.0) > 0.6,
                "speech band passes through the TV filter");
        check(com.snowyrails.client.audio.TvPcmFilter.gainAt(12000.0, 44100.0) < 0.1,
                "TV filter removes the top of the spectrum");
        check(com.snowyrails.client.audio.TvPcmFilter.gainAt(40.0, 44100.0) < 0.25,
                "TV speaker has no deep bass");
        com.snowyrails.client.audio.TvPcmFilter pcm = new com.snowyrails.client.audio.TvPcmFilter(44100.0F, 2);
        short last = 0;
        boolean clipped = true;
        for (int i = 0; i < 2000; i++) {
            short out = pcm.process((short) ((i % 2 == 0) ? 32000 : -32000), i % 2);
            clipped &= Math.abs(out) <= 32767;
            last = out;
        }
        check(clipped, "TV filter never overflows 16-bit PCM");
        check(Math.abs((int) last) < 20000, "band-limited square wave is tamed, not just clipped");
        check(pcm.process((short) 0, 0) >= Short.MIN_VALUE, "TV filter survives silence");
        float shimmer = TvEffectMath.mainsShimmer(17);
        check(shimmer > 0.96F && shimmer < 1.04F, "mains shimmer is subtle");

        if (failures > 0) {
            System.out.println(failures + " TV effect check(s) failed");
            System.exit(1);
        }
        System.out.println("TV effect maths OK: power 10/14 ticks, static 9 ticks, glitch 40..60 ticks, "
                + TvEffectMath.SCREEN_W + "x" + TvEffectMath.SCREEN_H + " screen");
    }
}
