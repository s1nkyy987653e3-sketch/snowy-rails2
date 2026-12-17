package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainDriveLifecycleGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class ServerShip extends NativeDriveGameTests.Ship {
        public boolean held,fail;public int attempts;
        public void setStatic(boolean value){attempts++;if(fail)throw new IllegalStateException("expected synthetic static failure");held=value;}
    }
    private static TickEvent.LevelTickEvent tick(net.minecraft.server.level.ServerLevel level){
        return new TickEvent.LevelTickEvent(LogicalSide.SERVER,TickEvent.Phase.END,level,()->true);
    }

    public static class AlternatePhysLevel {
        public Object ship;public int lookups;
        public Object getShipById(long id){lookups++;return ship;}
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void physicsBindingRecoversWhenShipRuntimeClassChanges(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new NativeDriveGameTests.PhysLevel();
            level.ship=new NativeDriveGameTests.NoForceShip();access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(!access.active(7),"missing force API incorrectly drove");
            var full=new NativeDriveGameTests.Ship();level.ship=full;access.tick(level);
            check(full.forces==1&&full.torques==1&&access.active(7),"first incomplete runtime class poisoned later valid ship");
            var alternate=new NativeDriveGameTests.TwoArgumentForceShip();level.ship=alternate;access.tick(level);
            check(alternate.forces==1&&access.active(7),"alternate force arity reused previous class binding");
            level.ship=full;access.tick(level);
            check(full.forces==2&&full.torques==2&&access.active(7),"return to cached full API reused alternate binding");
        }
        pass(helper,"physicsBindingRecoversWhenShipRuntimeClassChanges");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void physicsBindingTracksLevelRuntimeClassWithoutReusingForeignMethod(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var first=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)first.ship;
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(first);
            var second=new AlternatePhysLevel();second.ship=ship;access.tick(second);
            check(second.lookups==1&&ship.forces==2&&access.active(7),"new physics-level implementation used incompatible cached method");
            access.tick(first);check(ship.forces==3,"return to original physics-level class failed");
        }
        pass(helper,"physicsBindingTracksLevelRuntimeClassWithoutReusingForeignMethod");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void physicsRuntimeResetDropsCommandHealthAndCachedApiClasses(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)level.ship;
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);check(access.active(7),"fixture drive did not start");
            ValkyrienSkiesBridge.resetRuntimeState();
            check(access.state.target(access.dimension)==null&&!access.active(7),"server reset retained command/health");
            for(String name:new String[]{"PHYS_SHIP_BINDINGS","PHYS_LEVEL_BINDINGS"}){
                var field=ValkyrienSkiesBridge.class.getDeclaredField(name);field.setAccessible(true);
                check(((java.util.Map<?,?>)field.get(null)).isEmpty(),"server reset retained "+name);
            }
            access.tick(level);check(ship.forces==1,"reset allowed old callback to drive without a new command");
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(ship.forces==2&&access.active(7),"server restart could not rebind new command");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(helper,"physicsRuntimeResetDropsCommandHealthAndCachedApiClasses");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeCommandLeaseExpiresDespiteRecentPhysicsSuccess(GameTestHelper helper){
        var state=new NativeDriveState();long start=1_000_000;
        var command=state.publish("ow",7,true,1,2,3,start);
        state.applied("ow",command,start+NativeDriveState.COMMAND_NANOS-1);
        check(state.active("ow",7,start+NativeDriveState.COMMAND_NANOS-1),"live command prematurely expired");
        check(!state.active("ow",7,start+NativeDriveState.COMMAND_NANOS),"recent force renewed server-owned lease");
        check(!state.isCurrent("ow",command,start-1)&&!state.isCurrent("ow",command,start+NativeDriveState.COMMAND_NANOS),"future/stale command still current");
        state.applied("ow",command,start+NativeDriveState.COMMAND_NANOS+1);
        check(!state.active("ow",7,start+NativeDriveState.COMMAND_NANOS+2),"late force revived expired command");
        long resumed=start+2*NativeDriveState.COMMAND_NANOS;
        var replacement=state.publish("ow",7,true,1,2,3,resumed);
        check(!state.active("ow",7,resumed),"resumed command inherited expired success");
        state.applied("ow",replacement,resumed);check(state.active("ow",7,resumed),"fresh callback could not resume");
        state.publish("ow",7,true,1,2,4,resumed+1);
        check(state.active("ow",7,resumed+1),"normal server updates needlessly disabled live native drive");
        long wrap=Long.MAX_VALUE-10;
        var wrapped=state.publish("wrap",7,true,1,2,3,wrap);state.applied("wrap",wrapped,wrap+20);
        check(state.active("wrap",7,wrap+30),"monotonic counter wrap broke small valid elapsed interval");
        pass(helper,"nativeCommandLeaseExpiresDespiteRecentPhysicsSuccess");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realCallbackRejectsExpiredLeaseAndStopDuringForce(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)level.ship;
            access.state.publish(access.dimension,7,true,10,20,7,System.nanoTime()-NativeDriveState.COMMAND_NANOS);
            access.tick(level);check(ship.forces==0&&ship.torques==0&&!access.active(7),"expired command still applies force");
            access.state.publish(access.dimension,7,true,10,20,7);
            ship.duringForce=()->access.state.clear(access.dimension);
            access.tick(level);check(ship.forces==1&&ship.torques==0&&!access.active(7),"stop during force allowed later torque/health acknowledgement");
            ship.duringForce=null;access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(ship.forces==2&&ship.torques==1&&access.active(7),"fresh command failed to resume after stop");
        }
        pass(helper,"realCallbackRejectsExpiredLeaseAndStopDuringForce");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualListenerProxyRejectsReplacedRegistryAndUnloadedCallbacks(GameTestHelper helper){
        try(var physics=new PhysicsBridgeTestAccess();var access=new ListenerBridgeTestAccess()){
            var level=helper.getLevel();var phys=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)phys.ship;
            var first=access.install(level);check(first.getDimension().equals(access.dimension),"proxy dimension mismatch");
            check(first.equals(first)&&!first.equals(new Object())&&first.hashCode()==System.identityHashCode(first),"proxy identity contract broken");
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);first.physTick(phys);
            check(ship.forces==1&&ValkyrienSkiesBridge.isNativePhysTickActive(level,7),"registered proxy did not drive");
            check(access.install(level)==first&&access.state.target(access.dimension)!=null,"unchanged registration erased command");
            access.registry.listeners.put(access.dimension,new java.util.concurrent.ConcurrentHashMap<>());
            var second=access.install(level);
            check(second!=first&&access.state.target(access.dimension)==null&&!ValkyrienSkiesBridge.isNativePhysTickActive(level,7),"new registry inherited old command/health");
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);
            first.physTick(phys);check(ship.forces==1,"detached listener drove replacement registry");
            second.physTick(phys);check(ship.forces==2,"replacement listener did not drive");
            access.unload(level);second.physTick(phys);
            check(ship.forces==2&&access.state.target(access.dimension)==null&&access.registry.listeners.get(access.dimension).isEmpty(),"unloaded listener continued driving");
            var third=access.install(level);ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);third.physTick(phys);
            check(ship.forces==3,"level re-registration failed");
        }
        pass(helper,"actualListenerProxyRejectsReplacedRegistryAndUnloadedCallbacks");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualListenerCannotRedirectCallbackIntoForeignDimension(GameTestHelper helper){
        try(var physics=new PhysicsBridgeTestAccess();var access=new ListenerBridgeTestAccess()){
            var level=helper.getLevel();var phys=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)phys.ship;
            var listener=access.install(level);String foreign=access.dimension+":foreign";
            access.state.publish(access.dimension,7,true,10,20,7);access.state.publish(foreign,7,true,30,40,14);
            listener.setDimension(foreign);listener.physTick(phys);
            check(ship.forces==0&&!access.state.active(foreign,7,System.nanoTime()),"mutable proxy dimension drove a foreign command");
            listener.setDimension(access.dimension);listener.physTick(phys);
            check(ship.forces==1&&access.state.active(access.dimension,7,System.nanoTime()),"restored dimension could not serve its own command");
        }
        pass(helper,"actualListenerCannotRedirectCallbackIntoForeignDimension");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void stoppedShipHoldIsImmediateAndTracksLoadedObjectIdentity(GameTestHelper helper){
        TrainManager.resetRuntimeState();
        try(var access=new MissingShipBridgeTestAccess()){
            var data=new TrainSavedData();data.setHasTrain(true);data.setShipId(7);var first=new ServerShip();access.ships.ship=first;
            TrainStopTestAccess.hold(helper.getLevel(),data);check(first.held&&first.attempts==1,"stopped ship was not held on first call");
            // tickCounter remains zero here: repeated assertion is allowed on periodic boundary.
            var replacement=new ServerShip();access.ships.ship=replacement;
            TrainStopTestAccess.hold(helper.getLevel(),data);check(replacement.held&&replacement.attempts==1,"same saved id/new loaded object skipped hold");
            access.ships.ship=null;TrainStopTestAccess.hold(helper.getLevel(),data);
            var late=new ServerShip();late.fail=true;access.ships.ship=late;TrainStopTestAccess.hold(helper.getLevel(),data);
            check(late.attempts==1&&!late.held,"synthetic setStatic failure was not exercised");
            late.fail=false;TrainStopTestAccess.hold(helper.getLevel(),data);
            check(late.attempts==2&&late.held,"failed hold was incorrectly remembered as success");
        }finally{TrainManager.resetRuntimeState();}
        pass(helper,"stoppedShipHoldIsImmediateAndTracksLoadedObjectIdentity");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void unattendedTickReholdsReloadedShipWithoutWaitingFortyTicks(GameTestHelper helper){
        var level=helper.getLevel();check(level.players().isEmpty(),"fixture requires no registered players");
        var old=TrainSavedData.get(level);var data=new TrainSavedData();data.setHasTrain(true);data.setShipId(7);
        data.setCoalTicks(5000);data.setThrottleLevel(4);data.setBrakeEngaged(false);TrainManager.resetRuntimeState();
        level.getDataStorage().set("snowyrails_train",data);
        try(var access=new MissingShipBridgeTestAccess()){
            var first=new ServerShip();access.ships.ship=first;TrainManager.onLevelTick(tick(level));
            check(first.held&&first.attempts==1,"empty-world first tick did not hold ship");
            TrainManager.onLevelTick(tick(level));check(first.attempts==1,"unchanged successful ship hold repeated every tick");
            var replacement=new ServerShip();access.ships.ship=replacement;TrainManager.onLevelTick(tick(level));
            check(replacement.held&&replacement.attempts==1,"new ship object waited until periodic hold");
            access.ships.ship=null;TrainManager.onLevelTick(tick(level));
            var late=new ServerShip();late.fail=true;access.ships.ship=late;TrainManager.onLevelTick(tick(level));
            late.fail=false;TrainManager.onLevelTick(tick(level));check(late.attempts==2&&late.held,"late-loaded hold failure did not retry next tick");
            check(data.getCoalTicks()==5000&&data.getThrottleLevel()==4&&!data.isBrakeEngaged(),"parking mutated fuel/driver controls");
        }finally{level.getDataStorage().set("snowyrails_train",old);TrainManager.resetRuntimeState();}
        pass(helper,"unattendedTickReholdsReloadedShipWithoutWaitingFortyTicks");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void removedTrainTickClearsOldPhysicsCommandBeforeEarlyReturn(GameTestHelper helper){
        var level=helper.getLevel();var old=TrainSavedData.get(level);var data=new TrainSavedData();
        level.getDataStorage().set("snowyrails_train",data);
        try(var access=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);
            // Synthetic server lookup dimension differs from the raw callback test dimension.
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);
            var state=(NativeDriveState)field.get(null);String dimension=MissingShipBridgeTestAccess.dimension(level);
            check(state.target(dimension)!=null,"fixture did not publish previous train command");
            TrainManager.onLevelTick(tick(level));check(state.target(dimension)==null,"no-train early return retained old thrust command");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{level.getDataStorage().set("snowyrails_train",old);TrainManager.resetRuntimeState();}
        pass(helper,"removedTrainTickClearsOldPhysicsCommandBeforeEarlyReturn");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void unavailableBridgeCleanupRevokesOwnedPhysicsCommand(GameTestHelper helper){
        try(var physics=new PhysicsBridgeTestAccess();var access=new ListenerBridgeTestAccess()){
            var level=helper.getLevel();var phys=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)phys.ship;
            var listener=access.install(level);String foreign=access.dimension+":foreign";
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);listener.physTick(phys);
            check(ship.forces==1,"fixture did not apply first command");
            access.state.publish(foreign,8,true,30,40,14);
            access.availability(false);ValkyrienSkiesBridge.clearPhysTarget(level);
            check(access.state.target(access.dimension)==null,"unavailable bridge retained owned physics command");
            check(access.state.target(foreign)!=null,"owned stop erased foreign dimension target");
            listener.physTick(phys);check(ship.forces==1,"callback applied force after unavailable-bridge cleanup");
            access.availability(true);ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);listener.physTick(phys);
            check(ship.forces==2,"fresh command failed after bridge recovery");
        }
        pass(helper,"unavailableBridgeCleanupRevokesOwnedPhysicsCommand");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void unavailableBridgeUnloadDetachesListenerAndRequiresFreshCommand(GameTestHelper helper){
        try(var physics=new PhysicsBridgeTestAccess();var access=new ListenerBridgeTestAccess()){
            var level=helper.getLevel();var phys=new NativeDriveGameTests.PhysLevel();var ship=(NativeDriveGameTests.Ship)phys.ship;
            var listener=access.install(level);
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);listener.physTick(phys);
            access.availability(false);access.unload(level);
            check(access.registry.listeners.get(access.dimension).isEmpty()&&access.state.target(access.dimension)==null,"unavailable unload retained registry entry or command");
            listener.physTick(phys);check(ship.forces==1,"unloaded listener still drove");
            access.availability(true);var replacement=access.install(level);
            check(replacement!=listener,"unloaded proxy reused on recovery");
            replacement.physTick(phys);check(ship.forces==1,"recovered listener inherited stale command");
            ValkyrienSkiesBridge.updatePhysTarget(level,7,true,10,20,7);replacement.physTick(phys);
            check(ship.forces==2,"fresh command did not resume after recovered registration");
        }
        pass(helper,"unavailableBridgeUnloadDetachesListenerAndRequiresFreshCommand");
    }

}
