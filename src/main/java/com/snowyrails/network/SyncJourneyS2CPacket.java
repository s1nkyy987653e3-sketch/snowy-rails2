package com.snowyrails.network;

import com.snowyrails.world.RouteSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Read-only overworld team snapshot; never accepts client claims or changes saved data. */
public record SyncJourneyS2CPacket(boolean initialized,int originX,int bedY,int originZ,
        int stationsBuilt,int reservesClaimed,boolean crowbarClaimed,boolean yetiDefeated,boolean completed) {
    public static final SyncJourneyS2CPacket EMPTY=new SyncJourneyS2CPacket(false,0,0,0,0,0,false,false,false);
    public SyncJourneyS2CPacket {
        stationsBuilt&=30;reservesClaimed&=14;
        if(!initialized){originX=bedY=originZ=stationsBuilt=reservesClaimed=0;crowbarClaimed=yetiDefeated=completed=false;}
    }
    public static SyncJourneyS2CPacket from(RouteSavedData route) {
        int built=0,claimed=0;
        for(int station=1;station<=4;station++)if(route.isStationBuilt(station))built|=1<<station;
        for(int station=1;station<=3;station++)if(route.isClothingReserveClaimed(station))claimed|=1<<station;
        return new SyncJourneyS2CPacket(route.isInitialized(),route.getOriginX(),route.getBedY(),route.getOriginZ(),
                built,claimed,route.isStarterCrowbarClaimed(),route.isYetiDefeated(),route.isCampaignCompleted());
    }
    public boolean claimed(int station){return station>=1&&station<=3&&(reservesClaimed&(1<<station))!=0;}
    public boolean built(int station){return station>=1&&station<=4&&(stationsBuilt&(1<<station))!=0;}
    public static void encode(SyncJourneyS2CPacket p,FriendlyByteBuf b){
        b.writeBoolean(p.initialized);b.writeInt(p.originX);b.writeInt(p.bedY);b.writeInt(p.originZ);
        b.writeByte(p.stationsBuilt);b.writeByte(p.reservesClaimed);b.writeBoolean(p.crowbarClaimed);b.writeBoolean(p.yetiDefeated);b.writeBoolean(p.completed);
    }
    public static SyncJourneyS2CPacket decode(FriendlyByteBuf b){
        return new SyncJourneyS2CPacket(b.readBoolean(),b.readInt(),b.readInt(),b.readInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readBoolean(),b.readBoolean(),b.readBoolean());
    }
    public static void handle(SyncJourneyS2CPacket p,Supplier<NetworkEvent.Context> context){
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.snowyrails.client.ClientJourneyState.update(p));
    }
}
