package com.snowyrails.world.gen;

import com.snowyrails.train.vs.NativeDriveState;
import com.snowyrails.train.vs.PhysicsBridgeTestAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class NativeDriveGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class Transform {
        public final Vector3d position=new Vector3d(10,20,0);
        public Vector3dc getPositionInWorld(){return position;}
        public Quaterniondc getShipToWorldRotation(){return new Quaterniond();}
    }
    public static class Ship {
        public double mass=1000;public boolean fail,failTorque;public int forces,torques;public Runnable duringForce;
        public final Transform transform=new Transform();public Vector3d force;
        public double getMass(){return mass;}
        public Matrix3dc getMomentOfInertia(){return new Matrix3d();}
        public Vector3dc getVelocity(){return new Vector3d();}
        public Vector3dc getAngularVelocity(){return new Vector3d();}
        public Transform getTransform(){return transform;}
        public void setDoFluidDrag(boolean ignored){}
        public void applyWorldForce(Vector3dc value){if(fail)throw new IllegalStateException("expected synthetic force failure");forces++;force=new Vector3d(value);if(duringForce!=null)duringForce.run();}
        public void applyWorldTorque(Vector3dc value){if(failTorque)throw new IllegalStateException("expected synthetic torque failure");torques++;}
    }
    public static class PhysLevel {
        public Object ship=new Ship();
        public Object getShipById(long id){return id==7?ship:null;}
    }
    public static class NoForceShip {
        public double getMass(){return 1000;}
        public Vector3dc getVelocity(){return new Vector3d();}
        public Transform getTransform(){return new Transform();}
    }

    public static class TwoArgumentForceShip {
        public int forces;
        public double get_inertia(){return 1000;}
        public Vector3dc getVelocity(){return new Vector3d();}
        public Transform getTransform(){return new Transform();}
        public void applyWorldForce(Vector3dc force,Object position){
            check(position==null,"two-argument force unexpectedly received body position");forces++;
        }
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realBridgeSupportsAlternateMassAndTwoArgumentForceApi(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new PhysLevel();var ship=new TwoArgumentForceShip();level.ship=ship;
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(ship.forces==1&&access.active(7),"alternate mass/two-argument force API did not drive");
        }
        pass(helper,"realBridgeSupportsAlternateMassAndTwoArgumentForceApi");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeDriveHealthIsScopedFreshAndRequiresAppliedForce(GameTestHelper helper){
        var state=new NativeDriveState();var target=state.publish("overworld",7,true,10,20,7,0);
        check(!state.active("overworld",7,100),"publishing target already claims native drive");
        state.applied("overworld",target,100);
        check(state.active("overworld",7,100)&&state.active("overworld",7,100+NativeDriveState.FRESH_NANOS-1),"successful force is not fresh");
        check(!state.active("overworld",7,99)&&!state.active("overworld",7,100+NativeDriveState.FRESH_NANOS),"future/expired success suppresses fallback");
        check(!state.active("nether",7,101)&&!state.active("overworld",8,101),"other dimension/ship suppresses fallback");
        state.failed("overworld",target);check(!state.active("overworld",7,101),"failure left previous success active");
        pass(helper,"nativeDriveHealthIsScopedFreshAndRequiresAppliedForce");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeDriveRejectsStaleCallbacksInvalidTargetsAndStopResume(GameTestHelper helper){
        var state=new NativeDriveState();var old=state.publish("ow",7,true,1,2,3,0);
        var current=state.publish("ow",8,true,4,5,6,0);state.applied("ow",old,100);
        check(!state.active("ow",8,101),"stale callback certified new ship");
        state.applied("ow",current,100);state.failed("ow",old);
        check(state.active("ow",8,101),"stale failure erased current drive success");
        state.publish("ow",8,false,4,5,0,0);check(!state.active("ow",8,101),"stopped target is still active");
        state.publish("ow",8,true,4,5,6,0);check(!state.active("ow",8,101),"resume reused pre-stop success");
        check(state.publish("ow",8,true,Double.NaN,5,6)==null&&state.target("ow")==null,"non-finite target accepted");
        state.applied("ow",current,102);check(!state.active("ow",8,103),"cleared target revived by in-flight callback");
        state.publish("ow",7,true,1,2,3,0);state.clear();check(state.target("ow")==null,"server reset retained native target");
        pass(helper,"nativeDriveRejectsStaleCallbacksInvalidTargetsAndStopResume");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void nativeTargetsAreAtomicAcrossPublishingThreads(GameTestHelper helper){
        var state=new NativeDriveState();var failed=new java.util.concurrent.atomic.AtomicBoolean();
        var writer=new Thread(()->{for(int i=0;i<10000;i++){state.publish("ow",7,true,7,70,700);state.publish("ow",8,true,8,80,800);}},"native-target-test");
        writer.start();
        for(int i=0;i<20000;i++){
            var t=state.target("ow");if(t!=null&&(t.railX()!=t.shipId()||t.railY()!=t.shipId()*10||t.targetVelZ()!=t.shipId()*100))failed.set(true);
        }
        try{writer.join(3000);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
        check(!writer.isAlive()&&!failed.get(),"mixed cross-thread target fields or stuck writer");
        pass(helper,"nativeTargetsAreAtomicAcrossPublishingThreads");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realBridgeCallbackMarksOnlySuccessfulForceApplication(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new PhysLevel();var ship=(Ship)level.ship;
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(access.active(7)&&ship.forces==1&&ship.torques==1,"real callback did not apply/acknowledge force and torque");
            check(ship.force.distance(new Vector3d(0,10000,70000))<.001,"real PD force differs from configured controller");
            ship.fail=true;access.tick(level);check(!access.active(7),"real force exception suppressed fallback");
            ship.fail=false;access.tick(level);check(access.active(7),"native drive did not recover after transient failure");
            ship.failTorque=true;access.tick(level);check(!access.active(7),"torque exception suppressed fallback");
            ship.failTorque=false;access.tick(level);check(access.active(7),"torque recovery failed");
            level.ship=null;access.tick(level);check(!access.active(7),"missing physics ship suppressed fallback");
        }
        pass(helper,"realBridgeCallbackMarksOnlySuccessfulForceApplication");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realBridgeRejectsMissingHandlesAndNonfinitePhysics(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new PhysLevel();level.ship=new NoForceShip();
            access.state.publish(access.dimension,7,true,10,20,7);access.tick(level);
            check(!access.active(7),"callback lacking force method suppresses fallback");
        }
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new PhysLevel();var ship=(Ship)level.ship;
            access.state.publish(access.dimension,7,true,10,20,7);ship.mass=Double.NaN;access.tick(level);
            check(ship.forces==0&&!access.active(7),"invalid mass reached force application");
            ship.mass=1000;ship.transform.position.x=Double.NaN;access.tick(level);
            check(ship.forces==0&&!access.active(7),"non-finite force sent into physics");
            ship.transform.position.x=Double.POSITIVE_INFINITY;access.tick(level);
            check(ship.forces==0&&!access.active(7),"infinite position clamped into apparently healthy drive");
            ship.transform.position.x=10;access.tick(level);check(access.active(7),"valid physics could not recover");
        }
        pass(helper,"realBridgeRejectsMissingHandlesAndNonfinitePhysics");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realBridgeCannotAcknowledgeReplacedInFlightTarget(GameTestHelper helper){
        try(var access=new PhysicsBridgeTestAccess()){
            var level=new PhysLevel();var ship=(Ship)level.ship;
            access.state.publish(access.dimension,7,true,10,20,7);
            ship.duringForce=()->access.state.publish(access.dimension,8,true,30,40,0);
            access.tick(level);
            check(ship.forces==1&&!access.active(7)&&!access.active(8),"old in-flight force certified replacement target");
            check(access.state.target(access.dimension).shipId()==8,"callback rewrote new target");
        }
        pass(helper,"realBridgeCannotAcknowledgeReplacedInFlightTarget");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void acknowledgedNativeCommandRearmsOnlyAfterRealServerGap(GameTestHelper helper){
        var state=new NativeDriveState();var target=state.publish("ow",7,true,10,20,7,0);
        check(!state.resumesAfterServerGap("ow",7,NativeDriveState.COMMAND_NANOS),"unacknowledged/broken native gained recurring grace");
        state.applied("ow",target,1);
        check(!state.resumesAfterServerGap("ow",7,NativeDriveState.FRESH_NANOS-1),"ordinary jitter rearmed startup");
        check(state.resumesAfterServerGap("ow",7,NativeDriveState.FRESH_NANOS),"server pause did not rearm healthy prior native");
        check(!state.resumesAfterServerGap("other",7,NativeDriveState.COMMAND_NANOS)&&!state.resumesAfterServerGap("ow",8,NativeDriveState.COMMAND_NANOS),"foreign ship/dimension rearmed");
        state.publish("ow",7,true,10,20,7,NativeDriveState.COMMAND_NANOS+1);
        check(!state.resumesAfterServerGap("ow",7,NativeDriveState.COMMAND_NANOS+2)&&!state.active("ow",7,NativeDriveState.COMMAND_NANOS+2),"fresh command granted fake acknowledgement or repeating startup");
        pass(helper,"acknowledgedNativeCommandRearmsOnlyAfterRealServerGap");
    }

    public static class ModeAwareShip {
        public boolean held=true;
        public int changes;
        public boolean isStatic(){return held;}
        public void setStatic(boolean value){held=value;changes++;}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void unchangedShipModeDoesNotResetRigidBodyEveryDriveTick(GameTestHelper helper){
        try(var bridge=new com.snowyrails.train.vs.MissingShipBridgeTestAccess()){
            var ship=new ModeAwareShip();bridge.ships.ship=ship;
            for(int i=0;i<40;i++)check(com.snowyrails.train.vs.ValkyrienSkiesBridge.setShipStatic(helper.getLevel(),7,false),"dynamic mode failed");
            check(ship.changes==1&&!ship.held,"unchanged dynamic body reconfigured every tick");
            check(com.snowyrails.train.vs.ValkyrienSkiesBridge.setShipStatic(helper.getLevel(),7,true)&&ship.held&&ship.changes==2,"brake/park no longer changes mode");
            var replacement=new ModeAwareShip();bridge.ships.ship=replacement;
            check(com.snowyrails.train.vs.ValkyrienSkiesBridge.setShipStatic(helper.getLevel(),7,false)&&replacement.changes==1,"reloaded ship reused old object's state");
        }
        pass(helper,"unchangedShipModeDoesNotResetRigidBodyEveryDriveTick");
    }

}
