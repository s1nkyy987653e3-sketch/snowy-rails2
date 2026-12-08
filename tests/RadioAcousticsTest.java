package com.snowyrails.client.audio;

import net.minecraft.client.sounds.AudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/** Dependency-light tests for distance, occlusion, PCM tone and streaming lifecycle. */
public final class RadioAcousticsTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void testCurves() {
        check(RadioAcousticsMath.distanceGain(0) == 1.0F, "nearby radio is not full volume");
        check(RadioAcousticsMath.distanceGain(9) == 1.0F, "near range changed");
        check(RadioAcousticsMath.distanceGain(29) == 0.0F, "radio is audible beyond its range");
        check(RadioAcousticsMath.distanceGain(15) > RadioAcousticsMath.distanceGain(25), "distance must fade smoothly");
        check(RadioAcousticsMath.obstructionGain(0) == 1.0F, "clear line of sight changed gain");
        check(RadioAcousticsMath.obstructionGain(1) < 0.60F
                && RadioAcousticsMath.obstructionGain(2) < RadioAcousticsMath.obstructionGain(1), "walls do not reduce gain");
        check(RadioAcousticsMath.obstructionGain(100) >= 0.10F, "obstruction muted sound entirely");
        check(RadioAcousticsMath.muffling(0) == 0.0F && RadioAcousticsMath.muffling(2) > RadioAcousticsMath.muffling(1),
                "muffling is not driven by obstacles");
    }

    private static double filteredRms(double frequency, float wet) {
        int rate = 44100;
        RadioPcmFilter filter = new RadioPcmFilter(rate, 1);
        double inputPower = 0.0, outputPower = 0.0;
        for (int n = 0; n < rate; n++) {
            short in = (short) Math.round(16000 * Math.sin(2 * Math.PI * frequency * n / rate));
            short out = filter.process(in, 0, wet);
            if (n > rate / 4) {
                inputPower += (double) in * in;
                outputPower += (double) out * out;
            }
        }
        return Math.sqrt(outputPower / inputPower);
    }

    private static void testFilter() {
        RadioPcmFilter dry = new RadioPcmFilter(44100, 1);
        Random random = new Random(42);
        for (int i = 0; i < 10000; i++) {
            short sample = (short) random.nextInt(65536);
            check(dry.process(sample, 0, 0) == sample, "clear sound was modified");
        }
        double low = filteredRms(180, 1.0F), high = filteredRms(6000, 1.0F);
        check(low > 0.90 && high < 0.08 && high < low / 10, "filter is not a genuine low-pass: " + low + ", " + high);
        RadioPcmFilter stereo = new RadioPcmFilter(44100, 2);
        for (int i = 0; i < 3000; i++) {
            stereo.process((short) 20000, 0, 1.0F);
            check(stereo.process((short) 0, 1, 1.0F) == 0, "stereo channels leaked into one another");
        }
    }

    private static final class FakeStream implements AudioStream {
        final AudioFormat format;
        int requested;
        boolean closed;

        FakeStream(int channels, boolean bigEndian) {
            format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, 22050, 16, channels,
                    2 * channels, 22050, bigEndian);
        }

        @Override public AudioFormat getFormat() { return format; }
        @Override public ByteBuffer read(int capacity) {
            requested = capacity;
            ByteBuffer data = ByteBuffer.allocateDirect(capacity).order(format.isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < capacity / 2; i++) data.putShort((short) (i % 2 == 0 ? 12000 : -12000));
            data.flip();
            return data;
        }
        @Override public void close() { closed = true; }
    }

    private static void testStream() throws IOException {
        for (int channels : new int[]{1, 2}) {
            for (boolean bigEndian : new boolean[]{false, true}) {
                FakeStream raw = new FakeStream(channels, bigEndian);
                float[] wet = {0.0F};
                FilteredRadioAudioStream stream = new FilteredRadioAudioStream(raw, () -> wet[0]);
                ByteBuffer dry = stream.read(22050 * channels * 2);
                int expected = Math.round(22050 * 0.25F) * channels * 2;
                check(raw.requested == expected && dry.remaining() == expected, "stream buffer is not short enough");
                check(stream.getFormat().equals(raw.format), "stream format changed");
                dry.order(bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; dry.remaining() >= 2; i++) {
                    check(dry.getShort() == (short) (i % 2 == 0 ? 12000 : -12000), "dry PCM was modified");
                }
                wet[0] = 1.0F;
                ByteBuffer muffled = stream.read(expected).order(bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
                short last = 0;
                while (muffled.remaining() >= 2) last = muffled.getShort();
                if (channels == 1) check(Math.abs(last) < 1000, "stream did not apply the new low-pass target");
                stream.close();
                check(raw.closed, "underlying audio stream leaked");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        testCurves();
        testFilter();
        testStream();
        System.out.println("Radio attenuation, low-pass, stereo isolation and stream lifecycle invariants passed.");
    }
}
