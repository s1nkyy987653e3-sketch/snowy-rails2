package com.snowyrails.train;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import java.util.Comparator;

/** Rolling, expiring tickets: never force-load the full route or persist a chunk list in a save. */
public final class TrainChunkAhead {
    private static final TicketType<ChunkPos> TICKET=TicketType.create("snowyrails_train_ahead",
            Comparator.comparingLong(ChunkPos::toLong),80);
    private TrainChunkAhead() {}
    public static void tick(ServerLevel level,double x,double z,double speed){
        if(level.getGameTime()%20!=0||!Double.isFinite(x)||!Double.isFinite(z))return;
        for(var chunk:windows(x,z,speed))level.getChunkSource().addRegionTicket(TICKET,chunk,2,chunk);
    }
    public static java.util.List<ChunkPos> windows(double x,double z,double speed){
        if(!Double.isFinite(x)||!Double.isFinite(z)||!Double.isFinite(speed))return java.util.List.of();
        int direction=speed<0?-1:1;
        var windows=new java.util.ArrayList<ChunkPos>(4);
        for(int offset:new int[]{-32,32,80,128})
            windows.add(new ChunkPos(net.minecraft.util.Mth.floor(x)>>4,net.minecraft.util.Mth.floor(z+offset*direction)>>4));
        return java.util.List.copyOf(windows);
    }
}
