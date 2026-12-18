package com.snowyrails.world;

import com.snowyrails.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/** One station clock, 25 overlapping physical sound origins, not a sound following a player. */
public final class DepotPublicAddress {
    public static final int PERIOD=3600,HEIGHT=10;
    public static final float RANGE=48, VOLUME=0.13F;
    public record Speaker(int x,int z){}
    public static final List<Speaker> SPEAKERS=createSpeakers();
    private static final Map<ServerLevel,Map<String,Long>> LAST=new WeakHashMap<>();
    private DepotPublicAddress(){}
    private static List<Speaker> createSpeakers() {
        var result=new ArrayList<Speaker>();
        for(int x=-32;x<=32;x+=16)for(int z=-48;z<=48;z+=24)result.add(new Speaker(x,z));
        return List.copyOf(result);
    }
    public static boolean inside(double x,double y,double z) {
        return Math.abs(x)<=60&&z>=-76&&z<=82&&y>=-4&&y<=38;
    }
    /** Returns true on the one broadcast tick, independent of how many listeners enter. */
    public static boolean tick(ServerLevel level,int ox,int by,int sz) {
        if(level.players().stream().noneMatch(p->inside(p.getX()-ox,p.getY()-by,p.getZ()-sz)))return false;
        var clocks=LAST.computeIfAbsent(level,l->new java.util.HashMap<>());
        String key=ox+","+by+","+sz;long now=level.getGameTime();Long last=clocks.get(key);
        if(last!=null&&now>=last&&now-last<PERIOD)return false;
        clocks.put(key,now);
        // All sources are emitted in this same server tick. The clip is preloaded,
        // so clients reuse one decoded buffer, not 25 streaming Ogg decoders.
        for(var speaker:SPEAKERS)
            level.playSound(null,ox+speaker.x()+0.5,by+HEIGHT,sz+speaker.z()+0.5,
                    ModSounds.DEPOT_PUBLIC_ADDRESS.get(),SoundSource.VOICE,VOLUME,1.0F);
        for(var player:level.players())if(inside(player.getX()-ox,player.getY()-by,player.getZ()-sz))
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Станция Северная. Добро пожаловать домой!"),false);
        return true;
    }
}
