package com.snowyrails.client.audio;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
public final class RadioCompletionTest {
    public static void main(String[] args)throws Exception{
        int[] ended={0},closed={0};
        AudioStream source=new AudioStream(){
            int reads;
            public AudioFormat getFormat(){return new AudioFormat(44100,16,1,true,false);}
            public ByteBuffer read(int capacity){return ByteBuffer.allocate(reads++==0?4:0);}
            public void close(){closed[0]++;}
        };
        var stream=new CompletionAudioStream(source,()->ended[0]++);
        if(stream.read(20).remaining()!=4||ended[0]!=0)throw new AssertionError("nonempty chunk ended track");
        stream.read(20);stream.read(20);
        if(ended[0]!=1)throw new AssertionError("EOF must advance exactly once");
        stream.close();if(ended[0]!=1||closed[0]!=1)throw new AssertionError("disposal confused with EOF");
        int[] disposed={0};
        var stop=new CompletionAudioStream(source,()->disposed[0]++);stop.close();
        if(disposed[0]!=0)throw new AssertionError("explicit stop advanced playlist");
        System.out.println("Radio completion: one EOF callback, no advance on close, actual streaming wrapper");
    }
}
