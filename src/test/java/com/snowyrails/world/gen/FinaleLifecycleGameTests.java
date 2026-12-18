package com.snowyrails.world.gen;

import com.snowyrails.entity.YetiBossEntity;
import com.snowyrails.network.SyncJourneyS2CPacket;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.world.CampaignCompletion;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.YetiEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.function.Consumer;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class FinaleLifecycleGameTests {
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;final RouteSavedData oldRoute;final ProgressionSavedData oldProgress;
        RouteSavedData route;ProgressionSavedData progress;final int ox,wz;
        final ArrayList<YetiBossEntity> bosses=new ArrayList<>();final ArrayList<FakePlayer> players=new ArrayList<>();
        Fixture(GameTestHelper helper,int x){
            level=helper.getLevel();ox=wz=x;oldRoute=RouteSavedData.get(level);oldProgress=ProgressionSavedData.get(level);
            route=new RouteSavedData();route.reset(x,180,x-YetiEncounter.DRIFT_OFFSET,level.getSeed(),false);
            progress=new ProgressionSavedData();progress.forceSetStage(3);
            level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        }
        void wall(){
            for(int x=ox-8;x<=ox+8;x++)for(int z=wz-4;z<=wz+8;z++){
                level.setBlock(new BlockPos(x,179,z),Blocks.STONE.defaultBlockState(),18);
                level.setBlock(new BlockPos(x,180,z),Blocks.DARK_OAK_PLANKS.defaultBlockState(),18);
            }
            YetiEncounter.buildDrift(level,route,false);
        }
        YetiBossEntity boss(boolean guardian){
            var boss=ModEntities.YETI.get().create(level);check(boss!=null,"boss not created");
            boss.moveTo(ox+10.5,181,wz-10.5,0,0);boss.setNoAi(true);boss.setRouteGuardian(guardian);
            level.setBlock(boss.blockPosition().below(),Blocks.STONE.defaultBlockState(),18);
            check(level.addFreshEntity(boss),"boss not added to actual level");bosses.add(boss);return boss;
        }
        FakePlayer player(double dx,double dy,double dz){
            var p=new FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_finale"));
            p.setGameMode(GameType.SURVIVAL);p.setPos(ox+dx,180+dy,route.getOriginZ()+20000+dz);
            level.addNewPlayer(p);players.add(p);return p;
        }
        void reload(){
            route=RouteSavedData.load(route.save(new CompoundTag()));progress=ProgressionSavedData.load(progress.save(new CompoundTag()));
            level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        }
        @Override public void close(){
            for(var p:players)level.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
            for(var boss:bosses)if(!boss.isRemoved())boss.discard();
            level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);
        }
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void cancelledLateGuardianDeathKeepsWallAndBossBar(GameTestHelper helper){
        try(var f=new Fixture(helper,90008)){
            f.wall();var boss=f.boss(true);
            var viewer=new FakePlayer(f.level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_viewer"));
            boss.getBossEvent().addPlayer(viewer);
            Consumer<LivingDeathEvent> cancel=event->{if(event.getEntity()==boss){boss.setHealth(5);event.setCanceled(true);}};
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,cancel);
            try{boss.setHealth(1);boss.hurt(f.level.damageSources().genericKill(),10000);}
            finally{MinecraftForge.EVENT_BUS.unregister(cancel);}
            check(boss.isAlive()&&!boss.hasAcceptedDeath()&&!f.route.isYetiDefeated(),"cancelled late death granted victory");
            check(boss.getBossEvent().getPlayers().contains(viewer),"cancelled death dismissed active boss bar");
            check(f.level.getBlockState(new BlockPos(f.ox-2,182,f.wz)).is(ModBlocks.YETI_SNOW_DRIFT.get()),"cancelled death cleared physical wall");
            check(!boss.getPersistentData().getBoolean("EncounterDeathHandled"),"cancelled death persisted handled flag");
        }
        pass(helper,"cancelledLateGuardianDeathKeepsWallAndBossBar");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cancelledZeroHealthIsNotAcceptedGuardianDeath(GameTestHelper helper){
        try(var f=new Fixture(helper,91008)){
            var boss=f.boss(true);
            Consumer<LivingDeathEvent> cancel=event->{if(event.getEntity()==boss)event.setCanceled(true);};
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,cancel);
            try{boss.setHealth(1);boss.hurt(f.level.damageSources().genericKill(),10000);}
            finally{MinecraftForge.EVENT_BUS.unregister(cancel);}
            check(boss.isDeadOrDying()&&!boss.hasAcceptedDeath(),"fixture did not distinguish zero-health cancellation from accepted death");
            YetiEncounter.handleDeath(f.level,boss);
            check(!f.route.isYetiDefeated(),"zero health or fallback bypassed Forge death cancellation");
        }
        pass(helper,"cancelledZeroHealthIsNotAcceptedGuardianDeath");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void acceptedLethalHitClearsLegacyWallAndPersistsVictory(GameTestHelper helper){
        try(var f=new Fixture(helper,92008)){
            f.wall();var boss=f.boss(true);boss.setHealth(1);
            check(boss.hurt(f.level.damageSources().genericKill(),10000),"lethal server damage rejected");
            check(boss.hasAcceptedDeath()&&f.route.isYetiDefeated()&&boss.getPersistentData().getBoolean("EncounterDeathHandled"),"accepted damage death did not persist victory");
            check(f.level.getBlockState(new BlockPos(f.ox-2,181,f.wz)).is(Blocks.RAIL),"accepted death did not recover legacy buried rail");
            check(!f.level.getBlockState(new BlockPos(f.ox-2,182,f.wz)).is(ModBlocks.YETI_SNOW_DRIFT.get()),"accepted death retained overhead wall");
            f.reload();YetiEncounter.ensureEncounter(f.level,f.route);
            check(f.route.isYetiDefeated()&&!YetiEncounter.isTrackBlocked(f.level,f.route,f.wz-14),"reload required another boss victory");
            f.route.setDirty(false);YetiEncounter.handleDeath(f.level,boss);
            check(!f.route.isDirty(),"duplicate death redirtied route");
        }
        pass(helper,"acceptedLethalHitClearsLegacyWallAndPersistsVictory");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void ordinaryYetiDeathAndLivingGuardianCannotUnlockFinale(GameTestHelper helper){
        try(var f=new Fixture(helper,93008)){
            var living=f.boss(true);YetiEncounter.handleDeath(f.level,living);
            check(!f.route.isYetiDefeated(),"living guardian hook granted victory");
            var ordinary=f.boss(false);ordinary.setHealth(1);ordinary.hurt(f.level.damageSources().genericKill(),10000);
            check(ordinary.hasAcceptedDeath()&&!f.route.isYetiDefeated(),"ordinary yeti death opened campaign line");
        }
        pass(helper,"ordinaryYetiDeathAndLivingGuardianCannotUnlockFinale");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void alreadyWonRouteDoesNotCelebrateSecondGuardianDeath(GameTestHelper helper){
        try(var f=new Fixture(helper,94008)){
            f.route.markYetiDefeated();f.route.setDirty(false);var extra=f.boss(true);
            extra.setHealth(1);extra.hurt(f.level.damageSources().genericKill(),10000);
            check(extra.hasAcceptedDeath()&&!extra.getPersistentData().getBoolean("EncounterDeathHandled")&&!f.route.isDirty(),"second guardian replayed route victory handler");
        }
        pass(helper,"alreadyWonRouteDoesNotCelebrateSecondGuardianDeath");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realLevelArrivalRequiresEveryCampaignPrerequisite(GameTestHelper helper){
        try(var f=new Fixture(helper,95008)){
            var player=f.player(0,1,0);
            check(f.level.players().contains(player),"arrival fixture player not registered with level");
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"unbuilt depot completed on player coordinates alone");
            f.route.markStationBuilt(4);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"unbeaten guardian allowed actual level arrival");
            f.route.markYetiDefeated();f.progress.forceSetStage(2);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"locked finale allowed level arrival");
            f.progress.forceSetStage(3);player.setGameMode(GameType.SPECTATOR);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"spectator arrival completed campaign");
            player.setGameMode(GameType.SURVIVAL);player.setHealth(0);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"dead player arrival completed campaign");
            player.setHealth(20);player.setPos(f.ox,181,f.route.getOriginZ()+20000-53);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"outside front counted as depot");
            player.setPos(f.ox,208,f.route.getOriginZ()+20000);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"roof/above depot counted as arrival");
            player.setPos(f.ox,181,f.route.getOriginZ()+20000);
            check(CampaignCompletion.tryCompleteLoadedArrival(f.level)&&f.route.isCampaignCompleted(),"legitimate actual level player did not complete campaign");
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"same player repeated finale");
        }
        pass(helper,"realLevelArrivalRequiresEveryCampaignPrerequisite");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void teamArrivalReloadKeepsCompletedSnapshotWithoutSecondReward(GameTestHelper helper){
        try(var f=new Fixture(helper,96008)){
            f.route.markStationBuilt(4);f.route.markYetiDefeated();
            var first=f.player(100,1,0);var second=f.player(0,1,0);
            check(CampaignCompletion.tryCompleteLoadedArrival(f.level),"one teammate inside with another outside failed shared arrival");
            var before=SyncJourneyS2CPacket.from(f.route);check(before.completed()&&before.yetiDefeated()&&before.built(4),"completed server snapshot incoherent");
            f.reload();check(before.equals(SyncJourneyS2CPacket.from(f.route)),"reload lost completed team snapshot");
            second.setPos(f.ox+100,181,f.route.getOriginZ()+20000);first.setPos(f.ox,181,f.route.getOriginZ()+20000);
            f.route.setDirty(false);
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level)&&!f.route.isDirty(),"second teammate/reload repeated completion");
            check(f.progress.getStageLevel()==3&&f.route.isYetiDefeated(),"completion consumed stage or boss victory");
        }
        pass(helper,"teamArrivalReloadKeepsCompletedSnapshotWithoutSecondReward");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void finaleWithoutPlayersDoesNotLoadDistantDepot(GameTestHelper helper){
        try(var f=new Fixture(helper,1600008)){
            f.route.markStationBuilt(4);f.route.markYetiDefeated();
            int cx=Math.floorDiv(f.ox,16),cz=Math.floorDiv(f.route.getOriginZ()+20000,16);
            check(f.level.getChunkSource().getChunkNow(cx,cz)==null,"distant depot unexpectedly FULL");
            check(!CampaignCompletion.tryCompleteLoadedArrival(f.level),"no-player world completed campaign");
            check(f.level.getChunkSource().getChunkNow(cx,cz)==null&&!f.route.isCampaignCompleted(),"finale forced distant chunk or completion");
        }
        pass(helper,"finaleWithoutPlayersDoesNotLoadDistantDepot");
    }
}
