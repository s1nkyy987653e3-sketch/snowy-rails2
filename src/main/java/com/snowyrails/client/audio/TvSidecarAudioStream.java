package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.Locale;

/**
 * The sound of a TV channel: the sidecar {@code .ogg}/{@code .wav} track that sits
 * next to the video, coloured by {@link TvPcmFilter} so it sounds like a small
 * 1970s speaker rather than a hi-fi. Without a sidecar the TV plays its own
 * {@code tv_static} sound instead (handled by {@link TvSoundInstance}).
 *
 * <p>The (trivial) pause is honoured so a player who pauses the picture also
 * silences the track; the filter runs on the audio thread only.</p>
 */
public final class TvSidecarAudioStream implements AudioStream {
    private final CustomRadioAudioStream source;
    private final AudioFormat format;
    private final TvPcmFilter filter;
    private final int channels;
    private int channelIndex;
    private volatile boolean closed;

    private TvSidecarAudioStream(CustomRadioAudioStream source) {
        this.source = source;
        this.format = source.getFormat();
        this.channels = Math.max(1, format.getChannels());
        this.filter = new TvPcmFilter(format.getSampleRate() > 0 ? format.getSampleRate() : 44100.0F, channels);
    }

    /** Opens a sidecar track; {@code .ogg}, {@code .oga} and {@code .wav} are supported. */
    public static TvSidecarAudioStream open(Path file) throws IOException {
        String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".ogg") && !lower.endsWith(".oga") && !lower.endsWith(".wav")) {
            throw new IOException("Unsupported TV sidecar audio: " + file.getFileName());
        }
        CustomRadioAudioStream stream = CustomRadioAudioStream.openLooping(file);
        return new TvSidecarAudioStream(stream);
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public ByteBuffer read(int capacity) throws IOException {
        if (closed) {
            return BufferUtils.createByteBuffer(0);
        }
        ByteBuffer in = source.read(capacity);
        if (in == null || !in.hasRemaining()) {
            return in;
        }
        ByteOrder order = format.isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN;
        in.order(order);
        ByteBuffer out = BufferUtils.createByteBuffer(in.remaining()).order(order);
        while (in.remaining() >= 2) {
            out.putShort(filter.process(in.getShort(), channelIndex));
            channelIndex = (channelIndex + 1) % channels;
        }
        if (in.hasRemaining()) {
            out.put(in.get());
        }
        out.flip();
        return out;
    }

    @Override
    public void close() throws IOException {
        closed = true;
        try {
            source.close();
        } catch (IOException ex) {
            SnowyRailsMod.LOGGER.debug("TV sidecar stream close failed: {}", ex.getMessage());
        }
    }

    /** Frames per second of the track (0 when unknown); used by tests and logging. */
    public int channelCount() {
        return channels;
    }
}
