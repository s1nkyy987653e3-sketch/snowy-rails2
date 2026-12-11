package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Brief model override at the real muzzle. Inherits every item/hand/world transform. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientMuzzleFlash {
    private record Shot(net.minecraft.world.item.Item item,int slot,long until){}
    private static final Map<UUID,Shot> SHOTS=new HashMap<>();
    public static void shot(int entityId){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        if(mc.level.getEntity(entityId) instanceof net.minecraft.world.entity.LivingEntity entity){
            SHOTS.put(entity.getUUID(),new Shot(entity.getMainHandItem().getItem(),entity instanceof net.minecraft.world.entity.player.Player p?p.getInventory().selected:-1,System.nanoTime()+120_000_000L));
            if(entity==mc.player)ClientWeaponPresentation.onShot();
        }
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){SHOTS.clear();}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var level=Minecraft.getInstance().level;
        if(level==null){SHOTS.clear();return;}
        SHOTS.values().removeIf(s->s.until()<=System.nanoTime());
    }
    public static boolean visible(ItemStack stack,net.minecraft.world.entity.LivingEntity entity){
        if(entity==null||!stack.is(entity.getMainHandItem().getItem()))return false;
        var shot=SHOTS.get(entity.getUUID());
        int slot=entity instanceof net.minecraft.world.entity.player.Player p?p.getInventory().selected:-1;
        return shot!=null&&stack.is(shot.item())&&shot.slot()==slot&&shot.until()>System.nanoTime();
    }
}
