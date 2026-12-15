package com.snowyrails.client;

import com.snowyrails.network.SyncJourneyS2CPacket;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.StartingMansion;

/** Immutable server snapshot and UI revision, no world/inventory/progression mutation. */
public final class ClientJourneyState {
    private static SyncJourneyS2CPacket snapshot=SyncJourneyS2CPacket.EMPTY;
    private static long revision;
    private ClientJourneyState(){}
    public static SyncJourneyS2CPacket get(){return snapshot;}
    public static long revision(){return revision;}
    public static void update(SyncJourneyS2CPacket next){if(!snapshot.equals(next)){snapshot=next;revision++;}}
    public static void clear(){update(SyncJourneyS2CPacket.EMPTY);}
    public static int stationAt(int x,int y,int z){
        if(!snapshot.initialized()||(long)y-snapshot.bedY()<0||(long)y-snapshot.bedY()>100)return 0;
        for(int station=1;station<=3;station++)if(snapshot.built(station)
                &&Math.abs((long)x-snapshot.originX())<=90
                &&Math.abs((long)z-snapshot.originZ()-RouteConstants.getStation(station).zOffset())<=90)return station;
        return 0;
    }
    public static int reserveSlots(int station){
        if(!snapshot.built(station)||station<1||station>3)return 0;
        return (!snapshot.claimed(station)?(station==1?2:3):0)
                +(station==1&&!snapshot.crowbarClaimed()?1:0);
    }
    public static boolean mansionAt(int x,int y,int z){
        long dy=(long)y-snapshot.bedY();
        return snapshot.initialized()&&dy>=-2&&dy<=StartingMansion.MAX_Y
                &&MansionHintBounds.contains(snapshot.originX(),snapshot.originZ(),x,z);
    }
    public static String goalKey(int stage){
        if(snapshot.initialized()&&snapshot.completed())return "guide.snowyrails.goal.completed";
        if(stage>=3&&snapshot.initialized())return snapshot.yetiDefeated()?"guide.snowyrails.goal.depot":"guide.snowyrails.goal.guardian";
        return com.snowyrails.progression.ProgressionStage.byLevel(stage).getGoalKey();
    }
}
