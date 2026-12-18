package com.snowyrails.client.audio;

import net.minecraft.client.sounds.AudioStream;
import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;

/** EOF is distinct from explicit disposal or OpenAL losing a source during a frame stall. */
final class CompletionAudioStream implements AudioStream {
    private final AudioStream source;
    private final Runnable eof;
    private boolean ended;
    CompletionAudioStream(AudioStream source,Runnable eof){this.source=source;this.eof=eof;}
    @Override public AudioFormat getFormat(){return source.getFormat();}
    @Override public ByteBuffer read(int capacity)throws IOException{
        var buffer=source.read(capacity);
        if((buffer==null||!buffer.hasRemaining())&&!ended){ended=true;eof.run();}
        return buffer;
    }
    @Override public void close()throws IOException{source.close();}
}
