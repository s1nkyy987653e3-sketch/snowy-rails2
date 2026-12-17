package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.*;
import com.snowyrails.world.RouteSavedData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Quaterniondc;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class FallbackDriveGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void near(double actual,double expected){check(Math.abs(actual-expected)<1e-7,"expected "+expected+", got "+actual);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public record Data(Vector3d position,Vector3d velocity,String dimension){}
    public static class Ship extends NativeDriveGameTests.Ship {
        public boolean held=true,failStatic;public int staticCalls;public Vector3d velocity=new Vector3d();
        @Override public Vector3dc getVelocity(){return velocity;}
        public void setStatic(boolean held){staticCalls++;if(failStatic)throw new IllegalStateException("expected synthetic setStatic failure");this.held=held;}
    }
    public static class Transport {
        public int moves,factories;public boolean fail,failAfter;
        public void teleportShip(MissingShipBridgeTestAccess.World world,Ship ship,Data data){
            moves++;if(fail)throw new IllegalStateException("expected synthetic teleport failure");
            ship.transform.position.set(data.position());ship.velocity.set(data.velocity());
            if(failAfter)throw new IllegalStateException("expected exception after external mutation");
        }
        protected Data make(Vector3dc pos,Vector3dc velocity,String dimension){factories++;return new Data(new Vector3d(pos),new Vector3d(velocity),dimension);}
    }
    public static class Core6 extends Transport {
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension,Double scale){return make(pos,velocity,dimension);}
    }
    public static class Core5 extends Transport {
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension){return make(pos,velocity,dimension);}
    }
    public static class InvalidSix extends Core5 {
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension,double scale){throw new IllegalStateException("null must not bind primitive scale");}
    }
    public static class ThrowingSix extends Core5 {
        public int sixAttempts;
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension,Double scale){sixAttempts++;throw new IllegalStateException("expected unsupported six-argument factory");}
    }
    public static class Overloads extends Core6 {
        public Data newShipTeleportData(String pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension,Double scale){throw new IllegalStateException("wrong type factory selected");}
        public void teleportShip(Object world,Object ship,Object data){throw new IllegalStateException("broad overload selected instead of exact API");}
        public void teleportShip(String world,Ship ship,Data data){throw new IllegalStateException("wrong type teleport selected");}
    }
    public static class DecliningCore {
        public int moves;
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension){return new Data(new Vector3d(pos),new Vector3d(velocity),dimension);}
        public boolean teleportShip(Object world,Object ship,Data data){moves++;return false;}
    }
    public static class NoTeleport {
        public Data newShipTeleportData(Vector3dc pos,Quaterniondc rot,Vector3dc velocity,Vector3dc omega,String dimension){return new Data(new Vector3d(pos),new Vector3d(velocity),dimension);}
    }
    private static TrainSavedData train(){
        var data=new TrainSavedData();data.setHasTrain(true);data.setShipId(7);data.setRailCenter(10,20,100);
        data.setShipOrigin(25_000_000,180,25_000_000);data.setTrackBounds(10,18,-10000,10000);data.setAutoExtendTrack(false);
        data.setCoalTicks(5000);data.setThrottleLevel(2);data.setBrakeEngaged(false);data.setCurrentSpeed(2);return data;
    }
    private static Ship ship(){var ship=new Ship();ship.transform.position.set(10,20,100);return ship;}
    private static boolean move(GameTestHelper helper){return ValkyrienSkiesBridge.teleportShip(helper.getLevel(),7,10,20,100.35,0,0,7);}

    private static final class TickFixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;
        final TrainSavedData oldTrain,data=train();final RouteSavedData oldRoute;
        final com.snowyrails.progression.ProgressionSavedData oldProgress,progress=new com.snowyrails.progression.ProgressionSavedData();
        final net.minecraftforge.common.util.FakePlayer player;
        TickFixture(GameTestHelper helper,int routeZ){
            level=helper.getLevel();oldTrain=TrainSavedData.get(level);oldRoute=RouteSavedData.get(level);
            oldProgress=com.snowyrails.progression.ProgressionSavedData.get(level);
            var route=new RouteSavedData();route.reset(1000000,180,routeZ,level.getSeed(),false);
            level.getDataStorage().set("snowyrails_train",data);level.getDataStorage().set("snowyrails_route",route);
            level.getDataStorage().set("snowyrails_progression",progress);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_drive_stop"));
            level.addNewPlayer(player);TrainManager.resetRuntimeState();
        }
        void position(Ship ship,double z){ship.held=false;ship.transform.position.set(10,20,z);data.setRailCenter(10,20,z);}
        void tick(){TrainManager.onLevelTick(new net.minecraftforge.event.TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER,net.minecraftforge.event.TickEvent.Phase.END,level,()->true));}
        @Override public void close(){
            level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.getDataStorage().set("snowyrails_train",oldTrain);level.getDataStorage().set("snowyrails_route",oldRoute);
            level.getDataStorage().set("snowyrails_progression",oldProgress);TrainManager.resetRuntimeState();
        }
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualFallbackTickStopsAtSweptGateAndResumesAfterUnlock(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,-5050);var access=new MissingShipBridgeTestAccess()){
            var ship=ship();fixture.position(ship,92.9);access.ships.ship=ship;var core=new Core6();access.core(core);
            fixture.tick();
            near(fixture.data.getCurrentSpeed(),0);near(fixture.data.getLastShipWorldZ(),92.9);near(ship.transform.position.z,92.9);
            check(core.moves==1&&ship.held&&fixture.data.isBrakeEngaged()&&fixture.data.getThrottleLevel()==0,"swept closed gate did not perform stopped teleport/hold/safe controls");
            near(ship.velocity.z,0);
            fixture.progress.forceSetStage(1);fixture.data.setBrakeEngaged(false);fixture.data.setThrottleLevel(2);fixture.tick();
            near(fixture.data.getCurrentSpeed(),.08);near(fixture.data.getLastShipWorldZ(),92.904);
            check(!ship.held&&core.moves==2,"unlocked gate did not release fallback movement");
        }
        pass(helper,"actualFallbackTickStopsAtSweptGateAndResumesAfterUnlock");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualFallbackTickStopsBeforeForwardAndReverseRailEnds(GameTestHelper helper){
        for(boolean reverse:new boolean[]{false,true})try(var fixture=new TickFixture(helper,1000000);var access=new MissingShipBridgeTestAccess()){
            var ship=ship();double z=reverse?33.05:965.95;fixture.position(ship,z);access.ships.ship=ship;
            fixture.data.setTrackBounds(10,18,reverse?0:-10000,reverse?10000:1000);
            fixture.data.setThrottleLevel(reverse?-1:2);fixture.data.setCurrentSpeed(reverse?-2:2);
            var core=new Core6();access.core(core);fixture.tick();
            near(fixture.data.getCurrentSpeed(),0);near(fixture.data.getLastShipWorldZ(),z);near(ship.transform.position.z,z);
            check(ship.held&&fixture.data.isBrakeEngaged()&&fixture.data.getThrottleLevel()==0&&core.moves==1,"rail end allowed forward/reverse fallback overshoot");
            near(ship.velocity.z,0);
        }
        pass(helper,"actualFallbackTickStopsBeforeForwardAndReverseRailEnds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualFallbackTickCanRetreatFromClosedGate(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,-5050);var access=new MissingShipBridgeTestAccess()){
            var ship=ship();fixture.position(ship,93.1);access.ships.ship=ship;var core=new Core6();access.core(core);
            fixture.data.setThrottleLevel(-1);fixture.data.setCurrentSpeed(-2);fixture.tick();
            near(fixture.data.getCurrentSpeed(),-2.08);near(fixture.data.getLastShipWorldZ(),92.996);
            check(!ship.held&&!fixture.data.isBrakeEngaged()&&fixture.data.getThrottleLevel()==-1&&core.moves==1,"closed forward gate prevented backward retreat");
        }
        pass(helper,"actualFallbackTickCanRetreatFromClosedGate");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualGateStopStillHoldsWhenStopTeleportThrows(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,-5050);var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var ship=ship();fixture.position(ship,93.1);access.ships.ship=ship;var core=new Core6();core.fail=true;access.core(core);
            ValkyrienSkiesBridge.updatePhysTarget(fixture.level,7,true,10,20,7);fixture.tick();
            near(fixture.data.getCurrentSpeed(),0);near(fixture.data.getLastShipWorldZ(),93.1);
            check(ship.held&&fixture.data.isBrakeEngaged()&&fixture.data.getThrottleLevel()==0&&core.moves==1,"failed stop teleport bypassed static hold");
            var level=new NativeDriveGameTests.PhysLevel();level.ship=ship;physics.tick(MissingShipBridgeTestAccess.dimension(fixture.level),level);
            check(ship.forces==0&&!ValkyrienSkiesBridge.isNativePhysTickActive(fixture.level,7),"old native command survived gate stop");
        }
        pass(helper,"actualGateStopStillHoldsWhenStopTeleportThrows");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualTickReconcilesObservedPositionAfterTeleportSideEffectException(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,1000000);var access=new MissingShipBridgeTestAccess()){
            var ship=ship();access.ships.ship=ship;var core=new Core6();core.failAfter=true;access.core(core);
            fixture.tick();near(fixture.data.getCurrentSpeed(),0);near(fixture.data.getLastShipWorldZ(),100);near(ship.transform.position.z,100.104);
            check(ship.held&&core.moves==1,"exception after side effect was retried or left ship unheld");
            core.failAfter=false;fixture.tick();
            near(fixture.data.getCurrentSpeed(),.08);near(fixture.data.getLastShipWorldZ(),100.108);near(ship.transform.position.z,100.108);
            check(core.moves==2&&!ship.held,"next tick failed to reconcile real position and recover");
        }
        pass(helper,"actualTickReconcilesObservedPositionAfterTeleportSideEffectException");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reflectiveTeleportSupportsTypedFiveAndSixArgumentFactories(GameTestHelper helper){
        try(var access=new MissingShipBridgeTestAccess()){
            for(Transport core:new Transport[]{new Core6(),new Core5(),new InvalidSix(),new ThrowingSix(),new Overloads()}){
                var ship=ship();access.ships.ship=ship;access.core(core);check(move(helper),"supported compatible factory failed: "+core.getClass());
                near(ship.transform.position.z,100.35);near(ship.velocity.z,7);check(core.moves==1&&core.factories==1,"duplicate/missing actual teleport");
                if(core instanceof ThrowingSix six)check(six.sixAttempts==1,"throwing six-argument factory was not exercised");
            }
        }
        pass(helper,"reflectiveTeleportSupportsTypedFiveAndSixArgumentFactories");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reflectiveTeleportReportsMissingApiDeclineAndInvocationFailure(GameTestHelper helper){
        try(var access=new MissingShipBridgeTestAccess()){
            var ship=ship();access.ships.ship=ship;
            access.core(null);check(!move(helper),"missing VS core reports success");
            access.core(new Object());check(!move(helper),"missing factories report success");
            access.core(new NoTeleport());check(!move(helper),"missing teleport method reports success");
            var decline=new DecliningCore();access.core(decline);check(!move(helper)&&decline.moves==1,"explicit false result not propagated");
            var throwing=new Core6();throwing.fail=true;access.core(throwing);
            check(!move(helper)&&throwing.moves==1,"throwing teleport reported success or was retried");near(ship.transform.position.z,100);
            throwing.fail=false;check(move(helper)&&throwing.moves==2,"valid runtime did not recover");
            access.ships.ship=null;check(!move(helper)&&throwing.moves==2,"missing ship invoked teleport");
        }
        pass(helper,"reflectiveTeleportReportsMissingApiDeclineAndInvocationFailure");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reflectiveTeleportRejectsNonfiniteArgumentsBeforeFactory(GameTestHelper helper){
        try(var access=new MissingShipBridgeTestAccess()){
            var core=new Core6();access.core(core);access.ships.ship=ship();
            for(int index=0;index<6;index++)for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY}){
                double[] values={10,20,100,0,0,7};values[index]=invalid;
                check(!ValkyrienSkiesBridge.teleportShip(helper.getLevel(),7,values[0],values[1],values[2],values[3],values[4],values[5]),"non-finite teleport accepted");
            }
            check(core.factories==0&&core.moves==0,"non-finite input reached factory/ship mutation");
        }
        pass(helper,"reflectiveTeleportRejectsNonfiniteArgumentsBeforeFactory");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void fallbackProgressRequiresSuccessfulTeleportAndSurvivesNbt(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess()){
            var data=train();var ship=ship();access.ships.ship=ship;var core=new Core6();core.fail=true;access.core(core);
            check(!TrainStopTestAccess.drive(helper.getLevel(),data,7),"failed fallback reported drive success");near(data.getLastShipWorldZ(),100);
            near(TrainSavedData.load(data.save(new CompoundTag())).getLastShipWorldZ(),100);
            core.fail=false;check(TrainStopTestAccess.drive(helper.getLevel(),data,7),"fallback did not recover");
            near(data.getLastShipWorldZ(),100.35);near(ship.transform.position.z,100.35);
            near(TrainSavedData.load(data.save(new CompoundTag())).getLastShipWorldZ(),100.35);
            check(TrainStopTestAccess.drive(helper.getLevel(),data,-4),"reverse fallback failed");near(data.getLastShipWorldZ(),100.15);
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"fallbackProgressRequiresSuccessfulTeleportAndSurvivesNbt");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void fallbackCannotAdvanceWhenShipCannotLeaveStaticState(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess()){
            var data=train();var ship=ship();ship.failStatic=true;access.ships.ship=ship;var core=new Core6();access.core(core);
            check(!TrainStopTestAccess.drive(helper.getLevel(),data,7)&&core.moves==0,"failed dynamic release still moved ship");near(data.getLastShipWorldZ(),100);
            ship.failStatic=false;check(TrainStopTestAccess.drive(helper.getLevel(),data,7)&&!ship.held&&core.moves==1,"dynamic release could not recover");
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"fallbackCannotAdvanceWhenShipCannotLeaveStaticState");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeFallbackHandoffUsesActualCallbackWithoutDoubleProgress(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var data=train();var ship=ship();access.ships.ship=ship;var core=new Core6();access.core(core);
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7)&&core.moves==1,"initial fallback failed");
            var level=new NativeDriveGameTests.PhysLevel();level.ship=ship;
            physics.tick(MissingShipBridgeTestAccess.dimension(helper.getLevel()),level);
            check(ship.forces==1&&ValkyrienSkiesBridge.isNativePhysTickActive(helper.getLevel(),7),"actual native callback did not earn health");
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7)&&core.moves==1,"healthy native drive also teleported forward");near(data.getLastShipWorldZ(),100.35);
            ship.fail=true;physics.tick(MissingShipBridgeTestAccess.dimension(helper.getLevel()),level);ship.fail=false;
            check(!ValkyrienSkiesBridge.isNativePhysTickActive(helper.getLevel(),7),"force failure did not release fallback");
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7)&&core.moves==2,"failed native drive did not hand back to fallback");near(data.getLastShipWorldZ(),100.7);
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"nativeFallbackHandoffUsesActualCallbackWithoutDoubleProgress");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeDriftCorrectionRequiresSuccessfulTeleport(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var data=train();var ship=ship();access.ships.ship=ship;var core=new Core6();access.core(core);
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7),"fixture fallback failed");
            var level=new NativeDriveGameTests.PhysLevel();level.ship=ship;physics.tick(MissingShipBridgeTestAccess.dimension(helper.getLevel()),level);
            ship.transform.position.x=20;core.fail=true;
            check(!TrainStopTestAccess.drive(helper.getLevel(),data,7),"failed drift correction reported successful drive");near(data.getLastShipWorldZ(),100.35);
            core.fail=false;check(TrainStopTestAccess.drive(helper.getLevel(),data,7),"drift correction did not recover");
            near(ship.transform.position.x,10);near(ship.transform.position.z,100.35);
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"nativeDriftCorrectionRequiresSuccessfulTeleport");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void teleportExceptionAfterExternalMutationIsNotRetriedOrAcknowledged(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess()){
            var data=train();var ship=ship();access.ships.ship=ship;var core=new Core6();core.failAfter=true;access.core(core);
            check(!TrainStopTestAccess.drive(helper.getLevel(),data,7),"exception after mutation reported success");
            check(core.moves==1,"adapter retried a possibly already-applied teleport");near(data.getLastShipWorldZ(),100);near(ship.transform.position.z,100.35);
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"teleportExceptionAfterExternalMutationIsNotRetriedOrAcknowledged");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualTickParksFailedFallbackAndClearsPublishedTarget(GameTestHelper helper){
        var level=helper.getLevel();var old=TrainSavedData.get(level);var oldRoute=RouteSavedData.get(level);var data=train();
        var route=new RouteSavedData();route.reset(1000000,180,1000000,level.getSeed(),false);
        var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_fallback"));
        level.getDataStorage().set("snowyrails_train",data);level.getDataStorage().set("snowyrails_route",route);level.addNewPlayer(player);TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess()){
            var ship=ship();access.ships.ship=ship;var core=new Core6();core.fail=true;access.core(core);
            TrainManager.onLevelTick(new net.minecraftforge.event.TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER,net.minecraftforge.event.TickEvent.Phase.END,level,()->true));
            near(data.getCurrentSpeed(),0);near(data.getLastShipWorldZ(),100);check(ship.held,"actual tick left failed fallback dynamic");
            check(data.getThrottleLevel()==2&&!data.isBrakeEngaged(),"failure changed driver controls");
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);
            check(((NativeDriveState)field.get(null)).target(MissingShipBridgeTestAccess.dimension(level))==null,"actual tick retained failed drive command");
            near(com.snowyrails.network.SyncTrainDataS2CPacket.from(level,data).currentSpeed(),0);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{
            level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.getDataStorage().set("snowyrails_train",old);level.getDataStorage().set("snowyrails_route",oldRoute);TrainManager.resetRuntimeState();
        }
        pass(helper,"actualTickParksFailedFallbackAndClearsPublishedTarget");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void actualTickResumesOnlyAfterBridgeAndShipBothRecover(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,1000000);var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var ship=ship();var core=new Core6();access.ships.ship=ship;access.core(core);
            var available=ValkyrienSkiesBridge.class.getDeclaredField("available");available.setAccessible(true);
            String dimension=MissingShipBridgeTestAccess.dimension(fixture.level);
            ValkyrienSkiesBridge.updatePhysTarget(fixture.level,7,true,10,20,7);
            available.setBoolean(null,false);fixture.tick();
            check(fixture.data.getCurrentSpeed()==0&&fixture.data.getCoalTicks()==5000&&core.moves==0,"missing bridge tick moved or burned");
            check(physics.state.target(dimension)==null,"missing bridge tick did not revoke previous target");
            available.setBoolean(null,true);access.ships.ship=null;fixture.tick();
            check(fixture.data.getCurrentSpeed()==0&&fixture.data.getCoalTicks()==5000&&core.moves==0,"bridge alone resumed without resolved ship");
            fixture.tick(); // Keep missing through phase 3; recovery phase 4 consumes one throttle-2 tick.
            access.ships.ship=ship;fixture.tick();
            check(core.moves==1&&fixture.data.getCurrentSpeed()>0&&fixture.data.getCurrentSpeed()<=TrainConstants.ACCEL_PER_TICK+1e-8,"recovered ship inherited old speed instead of accelerating from rest");
            near(fixture.data.getLastShipWorldZ(),ship.transform.position.z);
            check(fixture.data.getLastShipWorldZ()>100&&fixture.data.getCoalTicks()==4999,"recovery failed to resume acknowledged progress and normal fuel burn");
            check(fixture.data.getThrottleLevel()==2&&!fixture.data.isBrakeEngaged()&&fixture.data.getShipId()==7,"recovery lost saved identity/driver settings");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(helper,"actualTickResumesOnlyAfterBridgeAndShipBothRecover");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeStartWindowIsBoundedAndStopRearmsIt(GameTestHelper helper){
        var window=new NativeStartWindow();long now=1000;
        check(window.waiting("a",7,now),"first attempt denied");
        check(window.waiting("a",7,now+NativeStartWindow.WAIT_NANOS-1),"early expiry");
        check(!window.waiting("a",7,now+NativeStartWindow.WAIT_NANOS),"deadline extended");
        check(!window.waiting("a",7,now+NativeStartWindow.WAIT_NANOS*2),"retry rearmed expired attempt");
        check(window.waiting("b",7,now),"dimension isolation failed");
        window.clear("a");check(window.waiting("a",7,now+NativeStartWindow.WAIT_NANOS*3),"stop did not rearm");
        pass(helper,"nativeStartWindowIsBoundedAndStopRearmsIt");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeRestartSurvivesFailedTeleportUntilAsyncCallback(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var data=train();var ship=ship();access.ships.ship=ship;var core=new Core6();core.fail=true;access.core(core);
            var field=ValkyrienSkiesBridge.class.getDeclaredField("LISTENER_BINDINGS");field.setAccessible(true);
            var bindings=(ListenerBindings)field.get(null);
            String dimension=MissingShipBridgeTestAccess.dimension(helper.getLevel());
            bindings.ensure(dimension,new java.util.concurrent.ConcurrentHashMap<>(),-123,Object::new);
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7),"start erased command before asynchronous callback");
            check(core.moves==0&&!ship.held,"start teleported or remained static");near(data.getLastShipWorldZ(),100);
            check(!ValkyrienSkiesBridge.isNativePhysTickActive(helper.getLevel(),7),"waiting falsely granted native health");
            var level=new NativeDriveGameTests.PhysLevel();level.ship=ship;
            physics.tick(dimension,level);
            check(ship.forces==1&&ValkyrienSkiesBridge.isNativePhysTickActive(helper.getLevel(),7),"callback could not consume retained command");
            ValkyrienSkiesBridge.updatePhysTarget(helper.getLevel(),7,false,10,20,0);
            check(TrainStopTestAccess.drive(helper.getLevel(),data,7),"second start failed");
            physics.tick(dimension,level);check(ship.forces==2,"second restart lost command");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{TrainManager.resetRuntimeState();}
        pass(helper,"nativeRestartSurvivesFailedTeleportUntilAsyncCallback");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void expiredNativeStartupStillParksFailedFallbackInLiveTick(GameTestHelper helper){
        try(var fixture=new TickFixture(helper,1000000);var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            var ship=ship();access.ships.ship=ship;var core=new Core6();core.fail=true;access.core(core);
            String dimension=MissingShipBridgeTestAccess.dimension(fixture.level);
            var field=ValkyrienSkiesBridge.class.getDeclaredField("LISTENER_BINDINGS");field.setAccessible(true);
            ((ListenerBindings)field.get(null)).ensure(dimension,new java.util.concurrent.ConcurrentHashMap<>(),-123,Object::new);
            field=ValkyrienSkiesBridge.class.getDeclaredField("START_WINDOW");field.setAccessible(true);
            var window=(NativeStartWindow)field.get(null);
            window.waiting(dimension,7,System.nanoTime()-NativeStartWindow.WAIT_NANOS-1);
            fixture.tick();
            check(core.moves==1&&ship.held,"expired start bypassed failed fallback parking");
            near(fixture.data.getCurrentSpeed(),0);near(fixture.data.getLastShipWorldZ(),100);
            check(physics.state.target(dimension)==null,"expired failed start retained traction");
            fixture.tick();
            check(core.moves==2&&ship.held,"failed drive automatically renewed startup grace");
            near(fixture.data.getCurrentSpeed(),0);
            check(fixture.data.getThrottleLevel()==2&&!fixture.data.isBrakeEngaged(),"failure overwrote controls");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{TrainManager.resetRuntimeState();}
        pass(helper,"expiredNativeStartupStillParksFailedFallbackInLiveTick");
    }

}
