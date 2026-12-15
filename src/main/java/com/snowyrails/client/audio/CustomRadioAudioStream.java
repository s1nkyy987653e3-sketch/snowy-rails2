package com.snowyrails.client.audio;

import com.mojang.blaze3d.audio.OggAudioStream;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Streaming, seamlessly-looping {@link AudioStream} for user-provided custom radio tracks
 * placed inside {@code config/snowyrails/radio/}.
 * <p>
 * Supports:
 * <ul>
 *   <li><b>.ogg</b> (Ogg Vorbis, mono or stereo) via Minecraft's native {@link OggAudioStream} (STBVorbis)</li>
 *   <li><b>.wav</b> (8/16/24-bit PCM &amp; 32-bit IEEE float, mono or stereo) via {@link AudioSystem}</li>
 * </ul>
 * Automatically downmixes multi-channel audio cleanly to 16-bit signed little-endian mono PCM
 * so OpenAL 3D spatial positioning and distance falloff work smoothly on moving VS2 trains.
 */
public final class CustomRadioAudioStream implements AudioStream {
    interface RawSource {
        AudioFormat rawFormat();

        /**
         * Reads mono 16-bit signed little-endian PCM bytes into {@code dst}.
         * Returns number of bytes written (always even), or -1 on EOF.
         */
        int readMono16Le(byte[] dst, int maxBytes) throws IOException;

        void close() throws IOException;
    }

    private final Path file;
    private final boolean looping;
    private final boolean isOgg;
    private final AudioFormat outputFormat;

    private RawSource currentSource;
    private boolean closed = false;

    private CustomRadioAudioStream(Path file, boolean looping, boolean isOgg, RawSource firstSource) {
        this.file = file;
        this.looping = looping;
        this.isOgg = isOgg;
        this.currentSource = firstSource;
        float rate = firstSource.rawFormat().getSampleRate();
        if (rate <= 0 || rate == AudioSystem.NOT_SPECIFIED) {
            rate = 44100.0F;
        }
        this.outputFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                rate,
                16,
                1,
                2,
                rate,
                false
        );
    }

    public static CustomRadioAudioStream open(Path file, boolean looping) throws IOException {
        return openInternal(file, looping);
    }

    /** Opens a mono 16-bit 44.1k stream that repeats forever (used by the TV sidecar). */
    public static CustomRadioAudioStream openLooping(Path file) throws IOException {
        return openInternal(file, true);
    }

    private static CustomRadioAudioStream openInternal(Path file, boolean looping) throws IOException {
        String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean isOgg = lower.endsWith(".ogg") || lower.endsWith(".oga");
        boolean isWav = lower.endsWith(".wav");
        if (!isOgg && !isWav) {
            throw new IOException("Unsupported audio extension: " + file.getFileName());
        }
        RawSource src = openSource(file, isOgg);
        return new CustomRadioAudioStream(file, looping, isOgg, src);
    }

    private static RawSource openSource(Path file, boolean isOgg) throws IOException {
        if (isOgg) {
            return new OggSource(file);
        }
        return new WavSource(file);
    }

    @Override
    public AudioFormat getFormat() {
        return outputFormat;
    }

    @Override
    public synchronized ByteBuffer read(int capacity) throws IOException {
        // Audio engine requests are small; reject oversized/negative demand before allocating native buffers.
        if(capacity<0||capacity>1024*1024)throw new IOException("Audio read exceeds1MiB limit");
        int target = Math.max(2, capacity & ~1);
        ByteBuffer out = BufferUtils.createByteBuffer(target);
        if (closed) {
            out.flip();
            return out;
        }

        byte[] chunk = new byte[Math.min(target, 16384) & ~1];
        int reopenCount = 0;

        while (out.remaining() >= 2) {
            if (currentSource == null) {
                break;
            }
            int want = Math.min(out.remaining() & ~1, chunk.length);
            int got = currentSource.readMono16Le(chunk, want);
            if (got > 0) {
                out.put(chunk, 0, got);
                reopenCount = 0;
            } else {
                // Reached EOF
                closeCurrentSourceQuietly();
                if (!looping || reopenCount >= 2) {
                    break;
                }
                reopenCount++;
                currentSource = openSource(file, isOgg);
            }
        }

        out.flip();
        return out;
    }

    private void closeCurrentSourceQuietly() {
        if (currentSource != null) {
            try {
                currentSource.close();
            } catch (IOException ignored) {
            }
            currentSource = null;
        }
    }

    @Override
    public synchronized void close() throws IOException {
        closed = true;
        if (currentSource != null) {
            RawSource src = currentSource;
            currentSource = null;
            src.close();
        }
    }

    // ==================== OGG VORBIS SOURCE (STBVorbis via vanilla OggAudioStream) ====================

    private static final class OggSource implements RawSource {
        private final OggAudioStream ogg;
        private final AudioFormat format;
        private final int channels;
        private byte[] pending = new byte[0];
        private int pendingPos = 0;
        private int pendingLen = 0;

        OggSource(Path file) throws IOException {
            InputStream in = new BufferedInputStream(Files.newInputStream(file), 16384);
            try {
                this.ogg = new OggAudioStream(in);
            } catch (IOException | RuntimeException ex) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
                throw ex;
            }
            this.format = this.ogg.getFormat();
            this.channels = Math.max(1, this.format.getChannels());
        }

        @Override
        public AudioFormat rawFormat() {
            return format;
        }

        @Override
        public int readMono16Le(byte[] dst, int maxBytes) throws IOException {
            int outPos = 0;
            while (outPos + 2 <= maxBytes) {
                if (pendingPos < pendingLen) {
                    int avail = (pendingLen - pendingPos) & ~1;
                    int copy = Math.min(avail, (maxBytes - outPos) & ~1);
                    if (copy > 0) {
                        System.arraycopy(pending, pendingPos, dst, outPos, copy);
                        pendingPos += copy;
                        outPos += copy;
                        continue;
                    }
                }

                // Request enough raw bytes from Vorbis to fill the remaining mono buffer
                int askRaw = Math.max(4096, ((maxBytes - outPos) * channels));
                ByteBuffer raw = ogg.read(askRaw);
                if (raw == null || !raw.hasRemaining()) {
                    return outPos > 0 ? outPos : -1;
                }

                int frameBytes = channels * 2;
                int frames = raw.remaining() / frameBytes;
                if (frames <= 0) {
                    return outPos > 0 ? outPos : -1;
                }

                int needed = frames * 2;
                if (pending.length < needed) {
                    pending = new byte[needed];
                }
                pendingPos = 0;
                pendingLen = needed;

                if (channels == 1) {
                    raw.get(pending, 0, needed);
                } else {
                    for (int f = 0; f < frames; f++) {
                        int sum = 0;
                        for (int c = 0; c < channels; c++) {
                            int lo = raw.get() & 0xFF;
                            int hi = raw.get();
                            short s = (short) ((hi << 8) | lo);
                            sum += s;
                        }
                        int avg = Math.max(-32768, Math.min(32767, sum / channels));
                        pending[f * 2] = (byte) (avg & 0xFF);
                        pending[f * 2 + 1] = (byte) ((avg >> 8) & 0xFF);
                    }
                }
            }
            return outPos > 0 ? outPos : -1;
        }

        @Override
        public void close() throws IOException {
            ogg.close();
        }
    }

    // ==================== WAV SOURCE (8/16/24-bit PCM & 32-bit IEEE float) ====================

    private static final class WavSource implements RawSource {
        private final AudioInputStream stream;
        private final AudioFormat format;
        private final int channels;
        private final int bitsPerSample;
        private final int bytesPerSample;
        private final int frameBytes;
        private final boolean bigEndian;
        private final AudioFormat.Encoding encoding;
        private byte[] rawBuf = new byte[16384];

        WavSource(Path file) throws IOException {
            InputStream in = new BufferedInputStream(Files.newInputStream(file), 16384);
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(in);
                AudioFormat fmt = ais.getFormat();
                AudioFormat.Encoding enc = fmt.getEncoding();
                if (enc != AudioFormat.Encoding.PCM_SIGNED
                        && enc != AudioFormat.Encoding.PCM_UNSIGNED
                        && enc != AudioFormat.Encoding.PCM_FLOAT) {
                    AudioFormat decoded = new AudioFormat(
                            AudioFormat.Encoding.PCM_SIGNED,
                            fmt.getSampleRate(),
                            16,
                            fmt.getChannels(),
                            fmt.getChannels() * 2,
                            fmt.getSampleRate(),
                            false
                    );
                    ais = AudioSystem.getAudioInputStream(decoded, ais);
                    fmt = ais.getFormat();
                    enc = fmt.getEncoding();
                }
                if(fmt.getChannels()<1||fmt.getChannels()>8||!Float.isFinite(fmt.getSampleRate())
                        ||fmt.getSampleRate()<8000||fmt.getSampleRate()>192000) {
                    ais.close();throw new IOException("Unsupported WAV channels/sample rate");
                }
                this.stream = ais;
                this.format = fmt;
                this.encoding = enc;
                this.channels = Math.max(1, fmt.getChannels());
                this.bitsPerSample = fmt.getSampleSizeInBits();
                if (bitsPerSample != 8 && bitsPerSample != 16 && bitsPerSample != 24 && bitsPerSample != 32) {
                    ais.close();
                    throw new IOException("Unsupported WAV bit depth: " + bitsPerSample);
                }
                this.bytesPerSample = bitsPerSample / 8;
                this.frameBytes = this.channels * this.bytesPerSample;
                this.bigEndian = fmt.isBigEndian();
            } catch (UnsupportedAudioFileException ex) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
                throw new IOException("Unsupported WAV format: " + ex.getMessage(), ex);
            } catch (IOException | RuntimeException ex) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
                throw ex;
            }
        }

        @Override
        public AudioFormat rawFormat() {
            return format;
        }

        @Override
        public int readMono16Le(byte[] dst, int maxBytes) throws IOException {
            int maxFrames = maxBytes / 2;
            if (maxFrames <= 0) {
                return 0;
            }
            int wantRaw = Math.min(maxFrames, 4096) * frameBytes;
            if (rawBuf.length < wantRaw) {
                rawBuf = new byte[wantRaw];
            }
            int readTotal = 0;
            while (readTotal < frameBytes) {
                int r = stream.read(rawBuf, readTotal, wantRaw - readTotal);
                if (r <= 0) {
                    break;
                }
                readTotal += r;
            }
            int frames = readTotal / frameBytes;
            if (frames <= 0) {
                return -1;
            }

            for (int f = 0; f < frames; f++) {
                int base = f * frameBytes;
                double sum = 0.0;
                for (int c = 0; c < channels; c++) {
                    sum += decodeSample(rawBuf, base + c * bytesPerSample);
                }
                int s16 = (int) Math.round(sum / channels);
                s16 = Math.max(-32768, Math.min(32767, s16));
                dst[f * 2] = (byte) (s16 & 0xFF);
                dst[f * 2 + 1] = (byte) ((s16 >> 8) & 0xFF);
            }
            return frames * 2;
        }

        private double decodeSample(byte[] b, int o) {
            if (bitsPerSample == 8) {
                if (encoding == AudioFormat.Encoding.PCM_UNSIGNED) {
                    return ((b[o] & 0xFF) - 128) * 256.0;
                }
                return b[o] * 256.0;
            }
            if (bitsPerSample == 16) {
                int lo = bigEndian ? (b[o + 1] & 0xFF) : (b[o] & 0xFF);
                int hi = bigEndian ? b[o] : b[o + 1];
                return (short) ((hi << 8) | lo);
            }
            if (bitsPerSample == 24) {
                int v;
                if (bigEndian) {
                    v = (b[o] << 16) | ((b[o + 1] & 0xFF) << 8) | (b[o + 2] & 0xFF);
                } else {
                    v = (b[o + 2] << 16) | ((b[o + 1] & 0xFF) << 8) | (b[o] & 0xFF);
                }
                return v / 256.0;
            }
            // 32-bit
            int bits;
            if (bigEndian) {
                bits = ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF);
            } else {
                bits = ((b[o + 3] & 0xFF) << 24) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 1] & 0xFF) << 8) | (b[o] & 0xFF);
            }
            if (encoding == AudioFormat.Encoding.PCM_FLOAT) {
                float fl = Float.intBitsToFloat(bits);
                return Math.max(-1.0F, Math.min(1.0F, fl)) * 32767.0;
            }
            return bits / 65536.0;
        }

        @Override
        public void close() throws IOException {
            stream.close();
        }
    }
}
