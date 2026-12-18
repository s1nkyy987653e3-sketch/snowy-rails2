package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Server-issued connection token: starts the local loading UI, never mutates world state. */
public record StartupPreparationPacket(int token) {
    public static void encode(StartupPreparationPacket msg,FriendlyByteBuf buf){buf.writeInt(msg.token);}
    public static StartupPreparationPacket decode(FriendlyByteBuf buf){return new StartupPreparationPacket(buf.readInt());}
    public static void client(StartupPreparationPacket msg,Supplier<NetworkEvent.Context> ctx){
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                ()->()->com.snowyrails.client.StartupLoading.begin(msg.token));
    }
}
