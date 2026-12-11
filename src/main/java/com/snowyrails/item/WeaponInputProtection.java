package com.snowyrails.item;
import com.snowyrails.SnowyRailsMod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/** Attack button is reserved for gunfire, not mining or melee while holding a firearm. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class WeaponInputProtection {
    @SubscribeEvent public static void block(PlayerInteractEvent.LeftClickBlock e){
        if(e.getEntity().getMainHandItem().getItem() instanceof GunItem)e.setCanceled(true);
    }
    @SubscribeEvent public static void melee(AttackEntityEvent e){
        if(e.getEntity().getMainHandItem().getItem() instanceof GunItem)e.setCanceled(true);
    }
}
