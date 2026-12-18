package com.snowyrails.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public record WorkbenchVisitedS2CPacket(boolean visited){
    public static void encode(WorkbenchVisitedS2CPacket p,FriendlyByteBuf b){b.writeBoolean(p.visited);}
    public static WorkbenchVisitedS2CPacket decode(FriendlyByteBuf b){return new WorkbenchVisitedS2CPacket(b.readBoolean());}
    public static void handle(WorkbenchVisitedS2CPacket p,Supplier<NetworkEvent.Context> ctx){
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                ()->()->com.snowyrails.client.StartupObjective.setWorkbenchVisited(p.visited));
    }
}
