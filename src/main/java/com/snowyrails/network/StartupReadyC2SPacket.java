package com.snowyrails.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public record StartupReadyC2SPacket(int token) {
    public static void encode(StartupReadyC2SPacket msg,FriendlyByteBuf buf){buf.writeInt(msg.token);}
    public static StartupReadyC2SPacket decode(FriendlyByteBuf buf){return new StartupReadyC2SPacket(buf.readInt());}
    public static void handle(StartupReadyC2SPacket msg,Supplier<NetworkEvent.Context> ctx){
        var player=ctx.get().getSender();if(player!=null)com.snowyrails.world.StartupPreparation.ready(player,msg.token);
    }
}
