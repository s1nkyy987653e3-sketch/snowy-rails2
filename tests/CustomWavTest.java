package com.snowyrails.client.audio;
import java.nio.*;
import java.nio.file.*;
import javax.sound.sampled.*;
import java.io.*;
public final class CustomWavTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        Path dir=Files.createTempDirectory("snowy-wav");Path wav=dir.resolve("stereo.wav");
        try {
            byte[] pcm={0,16,0,48,0,-16,0,-48};
            var format=new AudioFormat(44100,16,2,true,false);
            try(var input=new AudioInputStream(new ByteArrayInputStream(pcm),format,2)){
                AudioSystem.write(input,AudioFileFormat.Type.WAVE,wav.toFile());
            }
            try(var stream=CustomRadioAudioStream.open(wav,false)){
                var out=stream.read(4).order(ByteOrder.LITTLE_ENDIAN);
                check(out.remaining()==4&&out.getShort()==8192&&out.getShort()==-8192,"stereo WAV downmix changed");
                check(!stream.read(4).hasRemaining(),"nonlooping WAV repeated after EOF");
            }
            var loop=CustomRadioAudioStream.open(wav,true);
            check(loop.read(12).remaining()==12,"looping WAV stopped at EOF");loop.close();loop.close();
            check(!loop.read(4).hasRemaining(),"closed WAV reopened");
            boolean refused=false;try{loop.read(Integer.MAX_VALUE);}catch(IOException expected){refused=true;}
            check(refused,"oversized audio allocation accepted");
            Files.write(wav,new byte[]{1,2,3});refused=false;
            try{CustomRadioAudioStream.open(wav,false);}catch(IOException expected){refused=true;}
            check(refused,"corrupt WAV accepted");
            System.out.println("Real WAV: stereo downmix, EOF, loop, repeated close, oversized demand and corrupt file rejection; no audio device/Ogg decoding");
        }finally {Files.deleteIfExists(wav);Files.deleteIfExists(dir);}
    }
}
