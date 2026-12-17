package com.snowyrails.world.gen;

import com.snowyrails.cold.*;
import com.snowyrails.entity.YetiFreeze;
import com.snowyrails.registry.ModEffects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class PlayerRecoveryLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class Fixture implements AutoCloseable {
        final net.minecraftforge.common.util.FakePlayer player;
        final PlayerColdData cold;
        Fixture(GameTestHelper h){this(h,java.util.UUID.randomUUID());}
        Fixture(GameTestHelper h,java.util.UUID id){
            player=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(id,"sr_recovery"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(30.5,150,40.5);
            cold=player.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));
            cold.setInitialized(true);cold.setReceivedStarterGear(true);
        }
        void down(){
            cold.setKnockedDown(true);cold.setKnockdownTicksLeft(300);cold.setColdTimerTicks(0);
            cold.setDownPosition(-1000,-2000);cold.setActiveRescuer(java.util.UUID.randomUUID());
            cold.setReviveProgressTicks(10);cold.setLastReviveInputTick(20);cold.setCozyReason(CozyReason.TRAIN_COOLING);
        }
        public void close(){YetiFreeze.clear(player);player.discard();}
    }
    private static void freezeTick(Fixture f){
        YetiFreeze.Handler.onPlayerTick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,f.player));
    }
    private static void anchored(Fixture f){
        check(f.cold.isKnockedDown()&&f.cold.getKnockdownTicksLeft()==300,"travel reset downed state/deadline");
        check(f.cold.getDownX()==f.player.getX()&&f.cold.getDownZ()==f.player.getZ(),"travel retained old anchor");
        check(f.cold.getActiveRescuer()==null&&f.cold.getReviveProgressTicks()==0&&f.cold.getLastReviveInputTick()==0,"travel retained rescue heartbeat");
        check(f.player.getForcedPose()==Pose.SWIMMING&&f.cold.needsWarmthRecheck()&&f.cold.getCozyReason()==CozyReason.NONE,"travel pose/warmth inconsistent");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeRefreshKeepsTrackerAndEffectBoundedAndAligned(GameTestHelper h){
        try(var f=new Fixture(h)){
            YetiFreeze.freeze(f.player,100);freezeTick(f);YetiFreeze.freeze(f.player,1);
            check(YetiFreeze.getRemainingTicks(f.player)==99&&f.player.getEffect(ModEffects.YETI_FREEZE.get()).getDuration()==99,"refresh shortened tracker or retained mismatched effect");
            YetiFreeze.freeze(f.player,Integer.MAX_VALUE);
            check(YetiFreeze.getRemainingTicks(f.player)==200&&f.player.getEffect(ModEffects.YETI_FREEZE.get()).getDuration()==200,"freeze exceeded cap");
            YetiFreeze.clear(f.player);YetiFreeze.freeze(f.player,Integer.MIN_VALUE);
            check(YetiFreeze.getRemainingTicks(f.player)==1,"minimum freeze not bounded");
        }pass(h,"freezeRefreshKeepsTrackerAndEffectBoundedAndAligned");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeExpiryReleasesOwnEffectAndHorizontalHold(GameTestHelper h){
        try(var f=new Fixture(h)){
            YetiFreeze.freeze(f.player,2);f.player.setDeltaMovement(1,.2,1);freezeTick(f);
            check(YetiFreeze.getRemainingTicks(f.player)==1&&f.player.getDeltaMovement().lengthSqr()==0,"freeze failed to hold motion/count down");
            freezeTick(f);check(!YetiFreeze.isFrozen(f.player)&&!f.player.hasEffect(ModEffects.YETI_FREEZE.get())&&!PlayerActionState.isIncapacitated(f.player),"expiry retained action lock");
        }pass(h,"freezeExpiryReleasesOwnEffectAndHorizontalHold");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void reconnectDropsOrphanedInfiniteFreezeWithoutClearingOtherEffects(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.YETI_FREEZE.get(),-1));
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST,200));
            check(PlayerActionState.isIncapacitated(f.player),"orphan fixture not locked");
            YetiFreeze.Handler.onLogin(new PlayerEvent.PlayerLoggedInEvent(f.player));
            check(!PlayerActionState.isIncapacitated(f.player)&&f.player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST),"login retained freeze or erased unrelated effect");
        }pass(h,"reconnectDropsOrphanedInfiniteFreezeWithoutClearingOtherEffects");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeRefreshReplacesOrphanedInfiniteMirror(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.YETI_FREEZE.get(),-1));
            YetiFreeze.freeze(f.player,3);
            check(f.player.getEffect(ModEffects.YETI_FREEZE.get()).getDuration()==3,"vanilla merging retained infinite mirror");
            for(int i=0;i<3;i++)freezeTick(f);
            check(!PlayerActionState.isIncapacitated(f.player),"bounded freeze left permanent action lock");
        }pass(h,"freezeRefreshReplacesOrphanedInfiniteMirror");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeLogoutClearsTrackerAndEffectIdempotently(GameTestHelper h){
        try(var f=new Fixture(h)){
            YetiFreeze.freeze(f.player,60);var event=new PlayerEvent.PlayerLoggedOutEvent(f.player);
            YetiFreeze.Handler.onLogout(event);YetiFreeze.Handler.onLogout(event);
            check(YetiFreeze.getRemainingTicks(f.player)==0&&!f.player.hasEffect(ModEffects.YETI_FREEZE.get())&&f.player.getTicksFrozen()==0,"logout retained freeze");
        }pass(h,"freezeLogoutClearsTrackerAndEffectIdempotently");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void nondeathCloneTransfersFreezeWithMatchingEffect(GameTestHelper h){
        try(var old=new Fixture(h);var current=new Fixture(h,old.player.getUUID())){
            YetiFreeze.freeze(old.player,60);freezeTick(old);
            YetiFreeze.Handler.onClone(new PlayerEvent.Clone(current.player,old.player,false));
            check(!YetiFreeze.isFrozen(old.player)&&!old.player.hasEffect(ModEffects.YETI_FREEZE.get()),"clone retained old owner");
            check(YetiFreeze.getRemainingTicks(current.player)==59&&current.player.getEffect(ModEffects.YETI_FREEZE.get()).getDuration()==59,"nondeath clone lost matching freeze");
        }pass(h,"nondeathCloneTransfersFreezeWithMatchingEffect");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deathCloneCannotInheritTrackedOrOrphanedFreeze(GameTestHelper h){
        try(var old=new Fixture(h);var current=new Fixture(h,old.player.getUUID())){
            YetiFreeze.freeze(old.player,60);current.player.addEffect(YetiFreezeMobEffect.instance(200));
            YetiFreeze.Handler.onClone(new PlayerEvent.Clone(current.player,old.player,true));
            check(!PlayerActionState.isIncapacitated(old.player)&&!PlayerActionState.isIncapacitated(current.player),"death clone inherited freeze");
        }pass(h,"deathCloneCannotInheritTrackedOrOrphanedFreeze");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void freezeCleanupPreservesUnownedPowderSnowTicks(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setTicksFrozen(80);YetiFreeze.clear(f.player);
            check(f.player.getTicksFrozen()==80,"cleanup erased unrelated vanilla freezing");
        }pass(h,"freezeCleanupPreservesUnownedPowderSnowTicks");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void downedDimensionTravelReanchorsWithoutReviveOrTimerReset(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.down();ColdEventHandler.onPlayerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(f.player,net.minecraft.world.level.Level.NETHER,net.minecraft.world.level.Level.OVERWORLD));anchored(f);
        }pass(h,"downedDimensionTravelReanchorsWithoutReviveOrTimerReset");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void downedLoginReanchorsAndDropsPreviousRescuerHeartbeat(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.down();ColdEventHandler.onPlayerLoggedIn(new PlayerEvent.PlayerLoggedInEvent(f.player));anchored(f);
        }pass(h,"downedLoginReanchorsAndDropsPreviousRescuerHeartbeat");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void endReturnPreservesKnockdownAtNewRespawnAnchor(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.down();ColdEventHandler.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player,true));anchored(f);
        }pass(h,"endReturnPreservesKnockdownAtNewRespawnAnchor");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deathRespawnClearsKnockdownAndStaleRescue(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.down();ColdEventHandler.onPlayerRespawn(new PlayerEvent.PlayerRespawnEvent(f.player,false));
            check(!f.cold.isKnockedDown()&&f.player.getForcedPose()==null&&f.cold.getActiveRescuer()==null&&f.cold.getColdTimerTicks()==f.cold.getMaxColdTicks(),"death respawn retained cold lock");
        }pass(h,"deathRespawnClearsKnockdownAndStaleRescue");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yetiGripNeverOverwritesUnrelatedSlowness(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,100,1));
            YetiFreeze.freeze(f.player,1);freezeTick(f);
            var effect=f.player.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            check(effect!=null&&effect.getAmplifier()==1&&effect.getDuration()==100,"grip overwrote unrelated slowness");
        }pass(h,"yetiGripNeverOverwritesUnrelatedSlowness");
    }

}
