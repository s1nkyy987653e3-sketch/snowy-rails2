package com.snowyrails.client.audio;

import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.DoubleSupplier;

/**
 * Applies the same occlusion low-pass to vanilla resource-pack Ogg streams and custom
 * Ogg/WAV streams. Minecraft queues four buffers: requesting roughly 1/4 second per
 * buffer keeps a door opening or closing responsive without touching OpenAL internals.
 */
final class FilteredRadioAudioStream implements AudioStream {
    private final AudioStream source;
    private final DoubleSupplier muffling;
    private final AudioFormat format;
    private final RadioPcmFilter filter;
    private final int channels;
    private final int bufferBytes;
    private int channel;

    FilteredRadioAudioStream(AudioStream source, DoubleSupplier muffling) {
        this.source = source;
        this.muffling = muffling;
        this.format = source.getFormat();
        this.channels = Math.max(1, format.getChannels());
        int frameSize = Math.max(1, format.getFrameSize());
        float rate = format.getSampleRate() > 0 ? format.getSampleRate() : 44100.0F;
        this.bufferBytes = Math.max(frameSize, Math.round(rate * 0.25F) * frameSize);
        this.filter = AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())
                && format.getSampleSizeInBits() == 16 && (channels == 1 || channels == 2)
                ? new RadioPcmFilter(rate, channels) : null;
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public ByteBuffer read(int capacity) throws IOException {
        ByteBuffer in = source.read(Math.min(Math.max(1, capacity), bufferBytes));
        if (in == null || !in.hasRemaining() || filter == null) return in;
        ByteOrder order = format.isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN;
        in.order(order);
        ByteBuffer out = BufferUtils.createByteBuffer(in.remaining()).order(order);
        float target = (float) muffling.getAsDouble();
        while (in.remaining() >= 2) {
            out.putShort(filter.process(in.getShort(), channel, target));
            channel = (channel + 1) % channels;
        }
        if (in.hasRemaining()) out.put(in.get());
        out.flip();
        return out;
    }

    @Override
    public void close() throws IOException {
        source.close();
    }
}
