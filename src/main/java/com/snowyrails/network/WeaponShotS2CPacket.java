package com.snowyrails.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public record WeaponShotS2CPacket(int entityId) {
    public static void encode(WeaponShotS2CPacket p,FriendlyByteBuf b){b.writeVarInt(p.entityId());}
    public static WeaponShotS2CPacket decode(FriendlyByteBuf b){return new WeaponShotS2CPacket(b.readVarInt());}
    public static void handle(WeaponShotS2CPacket p,Supplier<NetworkEvent.Context> c){
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.snowyrails.client.ClientMuzzleFlash.shot(p.entityId()));
    }
}
