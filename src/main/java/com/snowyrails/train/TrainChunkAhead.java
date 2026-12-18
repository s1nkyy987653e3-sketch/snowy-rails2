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
        int direction=speed<0?-1:1;
        // Four overlapping 5x5 windows cover the train and 160 blocks of likely travel.
        for(int offset:new int[]{-32,32,80,128}){
            var chunk=new ChunkPos(net.minecraft.util.Mth.floor(x)>>4,net.minecraft.util.Mth.floor(z+offset*direction)>>4);
            level.getChunkSource().addRegionTicket(TICKET,chunk,2,chunk);
        }
    }
}
