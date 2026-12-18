package com.snowyrails.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
/** Intention only. Held stack, cooldown, ammo, damage, range and ray are server-owned. */
public record FireWeaponC2SPacket() {
    public static void encode(FireWeaponC2SPacket p,FriendlyByteBuf b){}
    public static FireWeaponC2SPacket decode(FriendlyByteBuf b){return new FireWeaponC2SPacket();}
    public static void handle(FireWeaponC2SPacket p,Supplier<NetworkEvent.Context> context){
        var player=context.get().getSender();
        if(player==null||!player.isAlive()||player.isSpectator()||player.containerMenu!=player.inventoryMenu||com.snowyrails.cold.PlayerActionState.isIncapacitated(player))return;
        if(player.getMainHandItem().getItem() instanceof com.snowyrails.item.GunItem gun)
            gun.fire(player.serverLevel(),player,InteractionHand.MAIN_HAND);
    }
}
