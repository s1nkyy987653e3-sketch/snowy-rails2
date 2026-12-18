package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.*;
import com.snowyrails.cold.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainWarmthLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static boolean directCoordinates;
    public static boolean isShipyard(net.minecraft.world.level.Level ignored,double x,double y,double z){return directCoordinates;}
    public static class Transform {
        final org.joml.Matrix4d matrix=new org.joml.Matrix4d();int inverseCalls;boolean fail;
        public org.joml.Matrix4dc getShipToWorld(){return matrix;}
        public org.joml.Matrix4dc getWorldToShip(){inverseCalls++;if(fail)throw new IllegalStateException("expected warmth transform failure");return new org.joml.Matrix4d(matrix).invert();}
    }
    public static class Ship {public final Transform transform=new Transform();public Transform getTransform(){return transform;}}
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData old,train=new TrainSavedData();
        final net.minecraftforge.common.util.FakePlayer player;final MissingShipBridgeTestAccess bridge=new MissingShipBridgeTestAccess();final Ship ship=new Ship();
        final java.lang.reflect.Field classifier,available;final Object oldClassifier;
        Fixture(GameTestHelper h){
            level=h.getLevel();old=TrainSavedData.get(level);train.setHasTrain(true);train.setShipId(7);train.setShipOrigin(96016,300,96120);train.setCoalTicks(5000);
            level.getDataStorage().set("snowyrails_train",train);bridge.ships.ship=ship;
            try{
                classifier=ValkyrienSkiesBridge.class.getDeclaredField("isBlockInShipyardDoubleMethod");classifier.setAccessible(true);oldClassifier=classifier.get(null);
                classifier.set(null,TrainWarmthLifecycleGameTests.class.getMethod("isShipyard",net.minecraft.world.level.Level.class,double.class,double.class,double.class));
                available=ValkyrienSkiesBridge.class.getDeclaredField("available");available.setAccessible(true);
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            directCoordinates=false;
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_train_warmth"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);inside();
        }
        void inside(){player.setPos(train.getShipOriginX()+.5,train.getShipOriginY()+2.1,train.getShipOriginZ()+20);}
        void available(boolean value){try{available.setBoolean(null,value);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        public void close(){
            player.discard();level.getDataStorage().set("snowyrails_train",old);
            try{classifier.set(null,oldClassifier);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            directCoordinates=false;bridge.close();
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void wagonInteriorRejectsEveryNonfiniteAxis(GameTestHelper helper){
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            check(!TrainConstants.isLocalPosInsideWagons(bad,3,20)&&!TrainConstants.isLocalPosInsideWagons(.5,bad,20)&&!TrainConstants.isLocalPosInsideWagons(.5,3,bad),"nonfinite coordinate granted wagon warmth");
        }
        check(TrainConstants.isLocalPosInsideWagons(.5,1.5,25.15)&&TrainConstants.isLocalPosInsideWagons(.5,5.25,-24.85),"legal inclusive interior boundary changed");
        check(!TrainConstants.isLocalPosInsideWagons(.5,1.499,20)&&!TrainConstants.isLocalPosInsideWagons(.5,3,25.151),"outside interior boundary accepted");
        pass(helper,"wagonInteriorRejectsEveryNonfiniteAxis");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingBridgeOrShipCannotGrantRawCoordinateTrainWarmth(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.available(false);check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"missing bridge treated ship origin as static warm wagon");
            f.available(true);f.bridge.ships.ship=null;check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"missing ship granted warmth");
            directCoordinates=true;check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"shipyard classifier bypassed missing saved ship");
            f.bridge.ships.ship=f.ship;check(TrainManager.isPlayerInsideTrain(f.player,f.level),"resolved native shipyard player lost interior membership");
        }pass(helper,"missingBridgeOrShipCannotGrantRawCoordinateTrainWarmth");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void invalidInverseTransformCannotGrantWarmthAndFiniteRecoveryWorks(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.ship.transform.fail=true;check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"throwing inverse granted warmth");
            f.ship.transform.fail=false;f.ship.transform.matrix.identity().scale(0);check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"singular inverse granted warmth");
            f.ship.transform.matrix.identity().translate(Double.NaN,0,0);check(!TrainManager.isPlayerInsideTrain(f.player,f.level),"NaN inverse granted warmth");
            f.ship.transform.matrix.identity().translate(100,180,200).rotateY(Math.PI/2).translate(-f.train.getShipOriginX(),-f.train.getShipOriginY(),-f.train.getShipOriginZ());
            var world=f.ship.transform.matrix.transformPosition(new org.joml.Vector3d(f.train.getShipOriginX()+.5,f.train.getShipOriginY()+2.1,f.train.getShipOriginZ()+20));
            f.player.setPos(world.x,world.y,world.z);check(TrainManager.isPlayerInsideTrain(f.player,f.level),"finite rotated ship inverse lost inside player");
        }pass(helper,"invalidInverseTransformCannotGrantWarmthAndFiniteRecoveryWorks");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void runningTrainWarmthResolvesMutableMembershipOnlyOnce(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            check(WarmthDetector.detectCozyReason(f.player)==CozyReason.TRAIN_AURA,"running resolved train failed to grant aura");
            check(f.ship.transform.inverseCalls==1,"warmth detector repeated mutable train inverse lookup");
            check(!TrainManager.isPlayerInsideTrain(null,f.level),"null player classified as inside");
            check(TrainManager.worldToLocal(f.level,f.train,0,Double.NaN,0)==null,"invalid world input reached transform");
            f.train.clearTrain();check(TrainManager.worldToLocal(f.level,f.train,0,0,0)==null,"absent train retained local membership");
        }pass(helper,"runningTrainWarmthResolvesMutableMembershipOnlyOnce");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void staticTrainHeatAndCoolingRemainIndependentOfOptionalVs(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setShipId(-1);f.available(false);
            check(WarmthDetector.detectCozyReason(f.player)==CozyReason.TRAIN_AURA,"static powered train lost warmth without VS");
            f.train.setEngineOn(false,f.level.getGameTime());
            check(WarmthDetector.detectCozyReason(f.player)==CozyReason.TRAIN_COOLING,"off train lost residual heat");
            var loaded=TrainSavedData.load(f.train.save(new CompoundTag()));f.level.getDataStorage().set("snowyrails_train",loaded);
            check(WarmthDetector.detectCozyReason(f.player)==CozyReason.TRAIN_COOLING&&loaded.coolingTicks(f.level.getGameTime()+1200)==0,"NBT changed cooling deadline");
        }pass(helper,"staticTrainHeatAndCoolingRemainIndependentOfOptionalVs");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingRuntimeStopsActualColdRecoveryUntilResolvedAgain(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var pos=f.player.blockPosition();f.level.getChunk(pos); // Fixture only: an open high-air column, no train blocks or shelter.
            var data=new PlayerColdData();data.setInitialized(true);data.setMaxColdTicks(ColdEventHandler.calculateMaxColdTicks(f.player));data.setColdTimerTicks(100);data.setActiveInCold(true);data.setCozyReason(CozyReason.TRAIN_AURA);
            f.available(false);data.setNeedsWarmthRecheck(true);ColdTickTestAccess.tick(f.player,data);
            check(data.getCozyReason()!=CozyReason.TRAIN_AURA&&data.getColdTimerTicks()==99,"missing runtime retained artificial train recovery");
            f.available(true);data.setNeedsWarmthRecheck(true);ColdTickTestAccess.tick(f.player,data);
            check(data.getCozyReason()==CozyReason.TRAIN_AURA&&data.getColdTimerTicks()>99,"resolved runtime failed to restore actual cold recovery");
            check(f.train.getCoalTicks()==5000,"warmth membership consumed fuel");
        }pass(helper,"missingRuntimeStopsActualColdRecoveryUntilResolvedAgain");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void corruptFutureCoolingDeadlineIsRepairedOnceAndExpires(GameTestHelper helper){
        var data=new TrainSavedData();data.setHasTrain(true);data.setCoalTicks(4321);data.setEngineOn(false,100);
        var tag=data.save(new CompoundTag());tag.putLong("TrainHeatUntil",Long.MAX_VALUE);var loaded=TrainSavedData.load(tag);
        check(loaded.coolingTicks(100)==1200&&loaded.coolingTicks(101)==1199,"corrupt deadline refreshed a full grace period on every read");
        check(loaded.save(new CompoundTag()).getLong("TrainHeatUntil")==1300&&loaded.isDirty(),"deadline repair not persisted/marked dirty");
        var restored=TrainSavedData.load(loaded.save(new CompoundTag()));
        check(restored.coolingTicks(1299)==1&&restored.coolingTicks(1300)==0&&restored.getCoalTicks()==4321&&!restored.isEngineOn(),"repaired cooling survived expiry or damaged engine/fuel");
        pass(helper,"corruptFutureCoolingDeadlineIsRepairedOnceAndExpires");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void coolingClockRollbackAndExtremeTimesRemainBounded(GameTestHelper helper){
        var data=new TrainSavedData();data.setHasTrain(true);data.setEngineOn(false,5000);
        check(data.coolingTicks(0)==1200&&data.coolingTicks(1200)==0,"clock rollback granted original far-future deadline");
        data.setEngineOn(true,0);data.setEngineOn(false,Long.MAX_VALUE-2000);
        check(data.coolingTicks(Long.MAX_VALUE-2000)==1200&&data.coolingTicks(Long.MAX_VALUE)==0,"extreme valid cooling interval overflowed");
        pass(helper,"coolingClockRollbackAndExtremeTimesRemainBounded");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void coolingSnapshotUsesNamedHeatSourceNotCurrentLocationFallback(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setEngineOn(false,f.level.getGameTime());var data=new PlayerColdData();
            data.setCozyReason(CozyReason.TRAIN_COOLING);
            check(com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data).mansionHeatTicks()==1200,"train cooling snapshot lost owned timer");
            f.available(false);
            check(com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data).mansionHeatTicks()==0,"unresolved train snapshot borrowed another timer");
            f.available(true);data.setCozyReason(CozyReason.MANSION_COOLING);
            int mansion=com.snowyrails.world.StartingMansion.coolingTicks(f.level,f.player.blockPosition());
            check(com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data).mansionHeatTicks()==mansion,"mansion reason borrowed current train timer");
            for(var reason:new CozyReason[]{CozyReason.NONE,CozyReason.TRAIN_AURA,CozyReason.HEAT_SOURCE,CozyReason.INDOORS}){
                data.setCozyReason(reason);check(com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data).mansionHeatTicks()==0,"noncooling reason leaked residual timer");
            }
        }pass(helper,"coolingSnapshotUsesNamedHeatSourceNotCurrentLocationFallback");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void noncoolingSnapshotDoesNotResolveTrainOrMutateCoolingDeadline(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setEngineOn(false,100);var tag=f.train.save(new CompoundTag());tag.putLong("TrainHeatUntil",Long.MAX_VALUE);
            var loaded=TrainSavedData.load(tag);f.level.getDataStorage().set("snowyrails_train",loaded);
            var data=new PlayerColdData();data.setCozyReason(CozyReason.NONE);
            var packet=com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data);
            check(packet.mansionHeatTicks()==0&&f.ship.transform.inverseCalls==0,"noncooling snapshot queried mutable train transform");
            check(loaded.save(new CompoundTag()).getLong("TrainHeatUntil")==Long.MAX_VALUE,"unrelated cold snapshot mutated train cooling deadline");
            data.setCozyReason(CozyReason.TRAIN_COOLING);
            check(com.snowyrails.network.SyncColdDataS2CPacket.from(f.player,data).mansionHeatTicks()==1200,"owned cooling snapshot did not bound corrupt deadline");
            check(loaded.save(new CompoundTag()).getLong("TrainHeatUntil")==f.level.getGameTime()+1200,"owned deadline repair not persisted");
        }pass(helper,"noncoolingSnapshotDoesNotResolveTrainOrMutateCoolingDeadline");
    }

}
