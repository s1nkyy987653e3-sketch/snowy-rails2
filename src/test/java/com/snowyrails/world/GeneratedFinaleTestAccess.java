package com.snowyrails.world;

import com.snowyrails.cold.*;
import com.snowyrails.entity.YetiBossEntity;
import com.snowyrails.network.SyncJourneyS2CPacket;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayer;
import java.util.List;

/** Test-only continuation of the already-generated depot fixture, no duplicate station build. */
public final class GeneratedFinaleTestAccess {
    private GeneratedFinaleTestAccess() {}
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    public static void verify(GameTestHelper helper,int ox,int by,int sz,List<RouteConstants.ShelterBox> warmShelters){
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);var oldProgress=ProgressionSavedData.get(level);
        var route=new RouteSavedData();route.reset(ox,by,sz-20000,level.getSeed(),false);route.markStationBuilt(4);
        for(var box:warmShelters)route.addWarmShelter(box);
        var progress=new ProgressionSavedData();progress.forceSetStage(3);
        var player=new FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_depot_end"));
        YetiBossEntity boss=null;
        level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        try{
            // Entrance is just inside the existing cleared track portal, not the unprepared outside terrain.
            var start=new BlockPos(ox,by+1,sz-48);var finish=new BlockPos(ox,by+1,sz);
            var reachable=new BlockWalkProbe(level,new BlockPos(ox-3,by+1,sz-48),new BlockPos(ox+3,by+2,sz)).reachable(start);
            check(reachable.containsKey(finish),"generated depot portal does not reach advertised arrival area");
            player.setGameMode(GameType.SURVIVAL);player.setPos(ox+.5,by+1,sz-53);
            player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(ModItems.INSULATED_HAT.get()));
            player.setItemSlot(EquipmentSlot.CHEST,new ItemStack(ModItems.INSULATED_COAT.get()));
            player.setItemSlot(EquipmentSlot.LEGS,new ItemStack(ModItems.INSULATED_PANTS.get()));
            player.setItemSlot(EquipmentSlot.FEET,new ItemStack(ModItems.INSULATED_BOOTS.get()));
            level.addNewPlayer(player);
            check(!CampaignCompletion.tryCompleteLoadedArrival(level),"generated depot ignored undefeated boss");
            // Real accepted lethal damage path, but a one-HP stationary fixture, NOT a played fight.
            boss=ModEntities.YETI.get().create(level);check(boss!=null,"generated finale boss missing");
            boss.moveTo(ox+.5,by+1,sz-48.5,0,0);boss.setNoAi(true);boss.setRouteGuardian(true);
            check(level.addFreshEntity(boss),"generated finale boss add failed");
            boss.setHealth(1);boss.hurt(level.damageSources().genericKill(),10000);
            check(boss.hasAcceptedDeath()&&route.isYetiDefeated(),"real accepted death did not reach generated finale");
            check(!CampaignCompletion.tryCompleteLoadedArrival(level),"victory outside depot automatically completed campaign");
            // Assign destination from the collision witness; no actual walking/client claim.
            player.setPos(finish.getX()+.5,finish.getY(),finish.getZ()+.5);
            check(WarmthDetector.detectCozyReason(player)!=CozyReason.NONE,"generated arrival area is not actually warm");
            var cold=new PlayerColdData();cold.setMaxColdTicks(ColdEventHandler.calculateMaxColdTicks(player));cold.setColdTimerTicks(100);cold.setInitialized(true);
            for(int i=0;i<30;i++){cold.setNeedsWarmthRecheck(true);ColdTickTestAccess.tick(player,cold);}
            check(cold.getColdTimerTicks()==130&&!cold.isKnockedDown(),"generated depot warmth failed real cold ticks");
            check(CampaignCompletion.tryCompleteLoadedArrival(level),"actual generated depot arrival did not complete campaign");
            var snapshot=SyncJourneyS2CPacket.from(route);
            route=RouteSavedData.load(route.save(new CompoundTag()));progress=ProgressionSavedData.load(progress.save(new CompoundTag()));
            level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
            check(snapshot.equals(SyncJourneyS2CPacket.from(route))&&snapshot.completed(),"generated finale NBT reload lost completed snapshot");
            check(!CampaignCompletion.tryCompleteLoadedArrival(level),"generated finale replayed after reload");
            System.out.println("SNOWYRAILS_TEST_FIXTURE generatedFinale portalPath=reachable warmth=realColdTicks lethalHit=accepted arrival=actualLevelPlayer reload=preserved noDriveOrFight=true");
            System.out.println("SNOWYRAILS_GAME_TEST_PASS generatedDepotWalkHeatAcceptedDeathAndArrival");
        }finally{
            level.removePlayerImmediately(player,Entity.RemovalReason.DISCARDED);
            if(boss!=null&&!boss.isRemoved())boss.discard();
            level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);
        }
    }
}
