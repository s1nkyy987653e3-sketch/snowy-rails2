package com.snowyrails.client;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.*;
import com.snowyrails.network.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientWeaponInput {
    private static long nextShot;
    private static boolean ready(Minecraft m){return m.player!=null&&m.level!=null&&m.screen==null&&!m.isPaused()&&!m.player.isSpectator()&&!ClientColdState.isKnockedDown(m.player.getId())&&!com.snowyrails.cold.PlayerActionState.isIncapacitated(m.player)&&m.player.isAlive()&&m.player.getMainHandItem().getItem() instanceof GunItem;}
    private static void shoot(Minecraft m){
        if(m.player.getCooldowns().isOnCooldown(m.player.getMainHandItem().getItem()))return;
        ModNetwork.sendToServer(new FireWeaponC2SPacket());nextShot=m.level.getGameTime()+2;
    }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e){
        if(e.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel)nextShot=0;
    }
    @SubscribeEvent public static void input(InputEvent.InteractionKeyMappingTriggered e){
        var m=Minecraft.getInstance();if(!ready(m))return;
        if(e.isAttack()){e.setCanceled(true);e.setSwingHand(false);shoot(m);}
        if(e.isUseItem()){e.setCanceled(true);e.setSwingHand(false);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var m=Minecraft.getInstance();
        if(!ready(m)){nextShot=0;return;}
        if(m.player.getMainHandItem().getItem() instanceof AutomaticRifleItem&&m.options.keyAttack.isDown()&&m.level.getGameTime()>=nextShot)shoot(m);
    }
}
