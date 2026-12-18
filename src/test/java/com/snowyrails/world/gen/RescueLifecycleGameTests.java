package com.snowyrails.world.gen;

import com.snowyrails.cold.*;
import com.snowyrails.entity.YetiFreeze;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class RescueLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class ProtectedPlayer extends net.minecraftforge.common.util.FakePlayer {
        int hits,deaths;boolean acknowledge;float damage;
        ProtectedPlayer(ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_rescue"));}
        @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount){hits++;damage=amount;return acknowledge;}
        @Override public void die(net.minecraft.world.damagesource.DamageSource source){deaths++;}
    }
    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;final java.util.List<ProtectedPlayer> players=new java.util.ArrayList<>();
        final java.util.Map<java.util.UUID,net.minecraft.server.level.ServerPlayer> uuidPlayers;
        final java.util.Map<java.util.UUID,net.minecraft.server.level.ServerPlayer> replaced=new java.util.HashMap<>();
        @SuppressWarnings("unchecked") Fixture(GameTestHelper h){
            level=h.getLevel();
            try{
                var field=net.minecraft.server.players.PlayerList.class.getDeclaredField("playersByUUID");field.setAccessible(true);
                uuidPlayers=(java.util.Map<java.util.UUID,net.minecraft.server.level.ServerPlayer>)field.get(level.getServer().getPlayerList());
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        ProtectedPlayer player(){
            var p=new ProtectedPlayer(level);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var pos=new net.minecraft.core.BlockPos(100,150,100);p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
            level.addNewPlayer(p);players.add(p);replaced.put(p.getUUID(),uuidPlayers.put(p.getUUID(),p));
            var data=data(p);data.setInitialized(true);data.setReceivedStarterGear(true);data.setNeedsWarmthRecheck(true);return p;
        }
        public void close(){for(var p:players){
            YetiFreeze.clear(p);level.removePlayerImmediately(p,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            var old=replaced.get(p.getUUID());if(old==null)uuidPlayers.remove(p.getUUID(),p);else uuidPlayers.put(p.getUUID(),old);
        }}
    }
    private static PlayerColdData data(ProtectedPlayer p){return p.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing capability"));}
    private static void down(ProtectedPlayer p){var d=data(p);d.setKnockedDown(true);d.setKnockdownTicksLeft(100);d.setColdTimerTicks(0);d.setDownPosition(p.getX(),p.getZ());}
    private static void own(ProtectedPlayer target,ProtectedPlayer helper,int progress){
        var d=data(target);d.setActiveRescuer(helper.getUUID());d.setLastReviveInputTick(target.serverLevel().getGameTime());d.setReviveProgressTicks(progress);
    }
    private static void empty(ProtectedPlayer target){var d=data(target);check(d.getActiveRescuer()==null&&d.getReviveProgressTicks()==0&&d.getLastReviveInputTick()==0,"session not fully retired");}
    private static void tick(ProtectedPlayer p){ColdTickTestAccess.tick(p,data(p));}
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueHeartbeatSpamCannotAdvanceServerProgress(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);
            for(int i=0;i<100;i++)ColdEventHandler.handleReviveInput(helper,target.getId(),true);
            check(data(target).getReviveProgressTicks()==0,"packet spam advanced rescue");
            tick(target);check(data(target).getReviveProgressTicks()==1&&data(target).getKnockdownTicksLeft()==99,"server tick did not own progress/deadline");
        }pass(h,"rescueHeartbeatSpamCannotAdvanceServerProgress");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueCompletesOnlyAfterFullServerHoldAndDoesNotRepeat(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);target.setHealth(2);
            for(int i=0;i<ColdConstants.REVIVE_HOLD_TICKS;i++){
                ColdEventHandler.handleReviveInput(helper,target.getId(),true);tick(target);
                if(i<ColdConstants.REVIVE_HOLD_TICKS-1)check(data(target).isKnockedDown(),"rescue completed early");
            }
            check(!data(target).isKnockedDown()&&target.getHealth()==6&&data(target).getColdTimerTicks()>0,"completed rescue did not recover health/warmth");empty(target);
            int warmth=data(target).getColdTimerTicks();ColdEventHandler.handleReviveInput(helper,target.getId(),true);
            check(data(target).getColdTimerTicks()==warmth&&data(target).getReviveProgressTicks()==0,"late packet repeated rescue");
        }pass(h,"rescueCompletesOnlyAfterFullServerHoldAndDoesNotRepeat");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void validRescuerCannotBeStolenAndTargetSwitchRetiresOldProgress(GameTestHelper h){
        try(var f=new Fixture(h)){
            var first=f.player();var second=f.player();var a=f.player();var b=f.player();down(a);down(b);own(a,first,10);
            ColdEventHandler.handleReviveInput(second,a.getId(),true);
            check(first.getUUID().equals(data(a).getActiveRescuer())&&data(a).getReviveProgressTicks()==10,"valid helper stolen");
            ColdEventHandler.handleReviveInput(first,b.getId(),true);empty(a);
            check(first.getUUID().equals(data(b).getActiveRescuer())&&data(b).getReviveProgressTicks()==0,"target switch inherited progress");
        }pass(h,"validRescuerCannotBeStolenAndTargetSwitchRetiresOldProgress");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueReleasePacketCannotCancelAnotherHelpersSession(GameTestHelper h){
        try(var f=new Fixture(h)){
            var first=f.player();var second=f.player();var target=f.player();down(target);own(target,first,10);
            ColdEventHandler.handleReviveInput(second,target.getId(),false);check(data(target).getReviveProgressTicks()==10,"other helper canceled owner");
            ColdEventHandler.handleReviveInput(first,target.getId(),false);empty(target);
        }pass(h,"rescueReleasePacketCannotCancelAnotherHelpersSession");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueRangeAndStaleHeartbeatAreRecheckedByActualColdTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,10);
            helper.setPos(target.getX()+ColdConstants.REVIVE_REACH_BLOCKS+.01,target.getY(),target.getZ());tick(target);empty(target);
            check(data(target).isKnockedDown()&&data(target).getKnockdownTicksLeft()==99,"range break revived or reset deadline");
            helper.setPos(target.getX(),target.getY(),target.getZ());own(target,helper,10);
            data(target).setLastReviveInputTick(-1);tick(target);empty(target);
            check(data(target).getKnockdownTicksLeft()==98,"stale heartbeat stopped downed countdown");
        }pass(h,"rescueRangeAndStaleHeartbeatAreRecheckedByActualColdTick");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescuerLogoutClearsOnlyOwnedSessionsImmediately(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var other=f.player();var a=f.player();var b=f.player();down(a);down(b);own(a,helper,10);own(b,other,12);
            ColdEventHandler.onPlayerLoggedOut(new PlayerEvent.PlayerLoggedOutEvent(helper));empty(a);
            check(other.getUUID().equals(data(b).getActiveRescuer())&&data(b).getReviveProgressTicks()==12,"logout erased unrelated rescue");
            ColdEventHandler.onPlayerLoggedOut(new PlayerEvent.PlayerLoggedOutEvent(helper));empty(a);
        }pass(h,"rescuerLogoutClearsOnlyOwnedSessionsImmediately");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescuerTravelAndRespawnCannotCarryPreviousHold(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,10);
            ColdEventHandler.onPlayerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(helper,net.minecraft.world.level.Level.NETHER,net.minecraft.world.level.Level.OVERWORLD));empty(target);
            own(target,helper,10);ColdEventHandler.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(helper,true));empty(target);
            own(target,helper,10);ColdEventHandler.onPlayerLoggedIn(new PlayerEvent.PlayerLoggedInEvent(helper));empty(target);
        }pass(h,"rescuerTravelAndRespawnCannotCarryPreviousHold");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeAndKnockdownImmediatelyRetireOutgoingRescue(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,10);
            YetiFreeze.freeze(helper,60);empty(target);check(data(target).getKnockdownTicksLeft()==100,"helper freeze changed target deadline");
            YetiFreeze.clear(helper);own(target,helper,10);ColdEventHandler.startKnockdown(helper,data(helper));empty(target);
        }pass(h,"freezeAndKnockdownImmediatelyRetireOutgoingRescue");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void invalidRescueInputsCannotAcquireSession(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();
            ColdEventHandler.handleReviveInput(null,target.getId(),true);ColdEventHandler.handleReviveInput(helper,helper.getId(),true);
            ColdEventHandler.handleReviveInput(helper,-1,true);ColdEventHandler.handleReviveInput(helper,target.getId(),true);empty(target);
            down(target);helper.setPos(target.getX()+5,target.getY(),target.getZ());ColdEventHandler.handleReviveInput(helper,target.getId(),true);empty(target);
        }pass(h,"invalidRescueInputsCannotAcquireSession");
    }
    private static void protectedExpiry(GameTestHelper h,boolean acknowledge){
        try(var f=new Fixture(h)){
            var target=f.player();target.acknowledge=acknowledge;target.setHealth(7);down(target);data(target).setKnockdownTicksLeft(1);
            tick(target);
            check(target.hits==1&&target.damage==Float.MAX_VALUE,"expiry did not make exactly one lethal damage attempt");
            check(target.deaths==0&&target.getHealth()==7,"expiry forced death after damage pipeline left survivor");
            check(!data(target).isKnockedDown(),"expired attempt retained finished downed state");
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deniedFreezingDamageDoesNotForceSecondDeath(GameTestHelper h){protectedExpiry(h,false);pass(h,"deniedFreezingDamageDoesNotForceSecondDeath");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void acknowledgedFreezingHitSurvivorDoesNotForceSecondDeath(GameTestHelper h){protectedExpiry(h,true);pass(h,"acknowledgedFreezingHitSurvivorDoesNotForceSecondDeath");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescuerDeathSpectatorAndOfflineLookupStopHoldWithoutPausingDeadline(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,10);
            helper.setHealth(0);tick(target);empty(target);check(data(target).getKnockdownTicksLeft()==99,"dead helper paused deadline");
            helper.setHealth(20);helper.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);own(target,helper,10);
            tick(target);empty(target);check(data(target).getKnockdownTicksLeft()==98,"spectator helper paused deadline");
            helper.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);own(target,helper,10);f.uuidPlayers.remove(helper.getUUID(),helper);
            tick(target);empty(target);check(data(target).getKnockdownTicksLeft()==97,"offline helper paused deadline");
        }pass(h,"rescuerDeathSpectatorAndOfflineLookupStopHoldWithoutPausingDeadline");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void futureRescueHeartbeatCannotRetainOrTransferProgress(GameTestHelper h){
        try(var f=new Fixture(h)){
            var first=f.player();var next=f.player();var target=f.player();down(target);own(target,first,10);
            data(target).setLastReviveInputTick(f.level.getGameTime()+1);
            ColdEventHandler.handleReviveInput(next,target.getId(),true);
            check(next.getUUID().equals(data(target).getActiveRescuer())&&data(target).getReviveProgressTicks()==0,"takeover inherited future heartbeat progress");
            tick(target);check(data(target).getReviveProgressTicks()==1,"fresh takeover failed server tick");
        }pass(h,"futureRescueHeartbeatCannotRetainOrTransferProgress");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueFinalTickRechecksRangeBeforeGrantingRecovery(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);target.setHealth(2);own(target,helper,29);
            helper.setPos(target.getX()+4.001,target.getY(),target.getZ());tick(target);empty(target);
            check(data(target).isKnockedDown()&&target.getHealth()==2&&data(target).getKnockdownTicksLeft()==99,"last-tick range loss still granted recovery");
            helper.setPos(target.getX()+4,target.getY(),target.getZ());ColdEventHandler.handleReviveInput(helper,target.getId(),true);tick(target);
            check(data(target).isKnockedDown()&&data(target).getReviveProgressTicks()==1,"exact reach boundary failed or inherited rejected progress");
        }pass(h,"rescueFinalTickRechecksRangeBeforeGrantingRecovery");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueReleaseImmediatelyBeforeCompletionRequiresFullRestart(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,29);
            ColdEventHandler.handleReviveInput(helper,target.getId(),false);empty(target);tick(target);
            check(data(target).isKnockedDown()&&data(target).getKnockdownTicksLeft()==99,"released rescue completed or paused death deadline");
            ColdEventHandler.handleReviveInput(helper,target.getId(),true);tick(target);
            check(data(target).getReviveProgressTicks()==1&&data(target).isKnockedDown(),"restarted hold inherited previous29ticks");
        }pass(h,"rescueReleaseImmediatelyBeforeCompletionRequiresFullRestart");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void staleRescuerTakeoverAndOldReleaseCannotEraseSuccessor(GameTestHelper h){
        try(var f=new Fixture(h)){
            var first=f.player();var next=f.player();var target=f.player();down(target);own(target,first,29);
            data(target).setLastReviveInputTick(-1);ColdEventHandler.handleReviveInput(next,target.getId(),true);
            check(next.getUUID().equals(data(target).getActiveRescuer())&&data(target).getReviveProgressTicks()==0,"stale helper handoff inherited progress");
            tick(target);ColdEventHandler.handleReviveInput(first,target.getId(),false);
            check(next.getUUID().equals(data(target).getActiveRescuer())&&data(target).getReviveProgressTicks()==1,"old helper release cleared successor");
            tick(target);check(data(target).getReviveProgressTicks()==2&&data(target).isKnockedDown(),"successor hold stopped or completed early");
        }pass(h,"staleRescuerTakeoverAndOldReleaseCannotEraseSuccessor");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void switchingRescueAtFinalTickResetsOnlyOwnedPreviousTarget(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var other=f.player();var a=f.player();var b=f.player();var c=f.player();down(a);down(b);down(c);own(a,helper,29);own(c,other,12);
            ColdEventHandler.handleReviveInput(helper,b.getId(),true);empty(a);tick(a);tick(b);
            check(data(a).isKnockedDown()&&data(a).getKnockdownTicksLeft()==99&&data(b).getReviveProgressTicks()==1,"target switch completed old target or inherited progress");
            check(other.getUUID().equals(data(c).getActiveRescuer())&&data(c).getReviveProgressTicks()==12,"target switch erased unrelated owner's session");
            ColdEventHandler.handleReviveInput(helper,a.getId(),false);
            check(helper.getUUID().equals(data(b).getActiveRescuer())&&data(b).getReviveProgressTicks()==1,"late release for former target canceled current hold");
        }pass(h,"switchingRescueAtFinalTickResetsOnlyOwnedPreviousTarget");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeEffectOnlyAtFinalRescueTickRejectsRecovery(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);own(target,helper,29);target.setHealth(2);
            helper.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));tick(target);empty(target);
            check(data(target).isKnockedDown()&&target.getHealth()==2&&data(target).getKnockdownTicksLeft()==99,"effect-only frozen rescuer completed recovery");
            helper.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());ColdEventHandler.handleReviveInput(helper,target.getId(),true);tick(target);
            check(data(target).getReviveProgressTicks()==1&&data(target).isKnockedDown(),"thawed helper retained rejected progress");
        }pass(h,"freezeEffectOnlyAtFinalRescueTickRejectsRecovery");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void invalidRescueTargetDoesNotCancelValidCurrentHold(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();var healthy=f.player();down(target);own(target,helper,12);
            for(int id:new int[]{-1,helper.getId(),healthy.getId(),Integer.MAX_VALUE})ColdEventHandler.handleReviveInput(helper,id,true);
            check(helper.getUUID().equals(data(target).getActiveRescuer())&&data(target).getReviveProgressTicks()==12,"invalid target stole or canceled active valid hold");
            tick(target);check(data(target).getReviveProgressTicks()==13&&data(target).getKnockdownTicksLeft()==99,"valid hold did not continue after invalid target inputs");
        }pass(h,"invalidRescueTargetDoesNotCancelValidCurrentHold");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void fullRescueOnFinalDeadlineTickWinsWithoutLethalAttempt(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);target.setHealth(2);own(target,helper,29);data(target).setKnockdownTicksLeft(1);tick(target);
            check(!data(target).isKnockedDown()&&target.getHealth()==6&&target.hits==0&&target.deaths==0,"existing full-hold-before-expiry priority changed");empty(target);
            ColdEventHandler.handleReviveInput(helper,target.getId(),true);ColdEventHandler.handleReviveInput(helper,target.getId(),false);
            check(!data(target).isKnockedDown()&&target.getHealth()==6&&target.hits==0,"late input retriggered completed rescue/death");
        }pass(h,"fullRescueOnFinalDeadlineTickWinsWithoutLethalAttempt");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void incompleteRescueCannotExtendLastKnockdownTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            var helper=f.player();var target=f.player();down(target);target.setHealth(2);own(target,helper,28);data(target).setKnockdownTicksLeft(1);tick(target);
            check(!data(target).isKnockedDown()&&target.hits==1&&target.damage==Float.MAX_VALUE&&target.deaths==0&&target.getHealth()==2,"incomplete rescue postponed deadline or granted partial health");empty(target);
            ColdEventHandler.handleReviveInput(helper,target.getId(),true);check(target.hits==1&&target.getHealth()==2,"late packet repeated expired damage or partial recovery");
        }pass(h,"incompleteRescueCannotExtendLastKnockdownTick");
    }

}
