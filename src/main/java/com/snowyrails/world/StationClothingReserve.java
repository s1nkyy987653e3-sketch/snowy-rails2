package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.progression.ProgressionManager;
import com.snowyrails.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Small once-per-team top-up; never opens, rolls, edits or refills the clicked storage. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class StationClothingReserve {
    private StationClothingReserve(){}
    public enum Result { GIVEN, ALREADY, FULL, UNAVAILABLE }
    public static ItemStack[] contents(int station) {
        return switch(station) {
            case 1 -> new ItemStack[]{new ItemStack(ModItems.WOLF_PELT.get(),5),new ItemStack(ModItems.THICK_FABRIC.get(),5)};
            case 2 -> new ItemStack[]{new ItemStack(ModItems.THERMAL_LINING.get(),5),new ItemStack(ModItems.REINFORCED_CLOTH.get(),5),new ItemStack(ModItems.COPPER_WIRING.get(),3)};
            case 3 -> new ItemStack[]{new ItemStack(ModItems.POLAR_MEMBRANE.get(),5),new ItemStack(ModItems.HEATING_COIL.get(),3),new ItemStack(ModItems.CRYO_ALLOY.get(),5)};
            default -> new ItemStack[0];
        };
    }
    /** Deliberately require empty main-inventory slots: all-or-nothing, no drops or merging. */
    public static Result give(RouteSavedData route,int station,Inventory inventory) {
        if(station<1||station>3||!route.isInitialized()||!route.isStationBuilt(station))return Result.UNAVAILABLE;
        boolean clothingPending=!route.isClothingReserveClaimed(station);
        boolean crowbarPending=station==1&&!route.isStarterCrowbarClaimed();
        if(!clothingPending&&!crowbarPending)return Result.ALREADY;
        var stacks=new java.util.ArrayList<ItemStack>();
        if(clothingPending)java.util.Collections.addAll(stacks,contents(station));
        if(crowbarPending)stacks.add(new ItemStack(ModItems.CROWBAR.get()));
        var slots=new java.util.ArrayList<Integer>();
        for(int i=0;i<inventory.items.size()&&slots.size()<stacks.size();i++)if(inventory.items.get(i).isEmpty())slots.add(i);
        if(slots.size()<stacks.size())return Result.FULL;
        // All eligibility/capacity checks precede either persisted claim; main server thread.
        if(clothingPending)route.claimClothingReserve(station);
        if(crowbarPending)route.claimStarterCrowbar();
        for(int i=0;i<stacks.size();i++)inventory.setItem(slots.get(i),stacks.get(i));
        inventory.setChanged();return Result.GIVEN;
    }
    public static int stationAt(RouteSavedData route,double x,double y,double z) {
        if(!route.isInitialized()||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return 0;
        for(int station=1;station<=3;station++) {
            int sz=RouteConstants.getStation(station).worldZ(route.getOriginZ());
            if(route.isStationBuilt(station)&&Math.abs(x-route.getOriginX())<=90
                    &&Math.abs(z-sz)<=90&&y>=route.getBedY()&&y<=route.getBedY()+100)return station;
        }
        return 0;
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event) {
        var player=event.getEntity();var pos=event.getPos();
        if(event.isCanceled()||event.getHand()!=InteractionHand.MAIN_HAND||!player.isShiftKeyDown()||!player.isAlive()||player.isRemoved()||player.isSpectator()
                ||com.snowyrails.cold.PlayerActionState.isIncapacitated(player)||!player.mayBuild()||!player.getMainHandItem().isEmpty()||!player.getOffhandItem().isEmpty()
                ||!(event.getLevel() instanceof ServerLevel level)||level.dimension()!=Level.OVERWORLD
                ||!com.snowyrails.train.ShipInteractionReach.within(player.position(),net.minecraft.world.phys.Vec3.atCenterOf(pos),36))return;
        // Query only the clicked, already FULL chunk; never request a chunk or touch loot NBT.
        var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        if(chunk==null||!(chunk.getBlockEntity(pos) instanceof TrainStorageBlockEntity box)||box.isSurvivorLocked())return;
        var route=RouteSavedData.get(level);
        int station=stationAt(route,pos.getX(),pos.getY(),pos.getZ());
        if(station==0||!ProgressionManager.isStationUnlocked(level,station))return;
        Result result=give(route,station,player.getInventory());
        if(result==Result.UNAVAILABLE)return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        player.displayClientMessage(Component.translatable("message.snowyrails.reserve."+result.name().toLowerCase(java.util.Locale.ROOT),station),false);
        player.inventoryMenu.broadcastChanges();player.containerMenu.broadcastChanges();
    }
}
