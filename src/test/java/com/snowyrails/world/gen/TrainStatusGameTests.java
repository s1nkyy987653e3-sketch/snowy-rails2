package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainStatusGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static TrainSavedData train(){var d=new TrainSavedData();d.setHasTrain(true);d.setShipId(7);d.setCoalTicks(500);d.setCurrentSpeed(4);return d;}
    public static class Ship {
        public org.joml.Vector3d velocity=new org.joml.Vector3d();public boolean fail;public int reads;
        public org.joml.Vector3dc getVelocity(){reads++;if(fail)throw new IllegalStateException("expected velocity failure");return velocity;}
        public void setStatic(boolean value){throw new IllegalStateException("status must never change static state");}
    }
    private static String key(net.minecraft.network.chat.Component component){return ((net.minecraft.network.chat.contents.TranslatableContents)component.getContents()).getKey();}
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainStatusSeparatesCommandedAndVsReportedRailSpeed(GameTestHelper h){
        try(var bridge=new MissingShipBridgeTestAccess()){
            var d=train();var ship=new Ship();bridge.ships.ship=ship;ship.velocity.set(2,3,-1.5);
            var before=d.save(new CompoundTag());var status=TrainStatus.capture(h.getLevel(),d);
            check(status.alongTrackKmh()!=null&&Math.abs(status.alongTrackKmh()+5.4)<1e-6&&d.getCurrentSpeed()==4,"status substituted command speed or full velocity magnitude");
            check(ship.reads==1&&before.equals(d.save(new CompoundTag())),"status repeated velocity lookup or changed save");
            ship.velocity.zero();check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==0,"valid stopped speed replaced with unavailable");
        }pass(h,"trainStatusSeparatesCommandedAndVsReportedRailSpeed");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainStatusDoesNotMislabelSavedShipAsStaticWithoutVs(GameTestHelper h){
        try(var bridge=new MissingShipBridgeTestAccess()){
            var d=train();var field=ValkyrienSkiesBridge.class.getDeclaredField("available");field.setAccessible(true);field.setBoolean(null,false);
            var status=TrainStatus.capture(h.getLevel(),d);
            check(status.assembled()&&!status.bridgeAvailable()&&status.alongTrackKmh()==null&&!status.nativeAcknowledged(),"missing bridge fabricated telemetry");
            check(key(status.physics()).equals("command.snowyrails.train.physics_missing"),"saved ship mislabeled static");
            d.setShipId(-1);check(key(TrainStatus.capture(h.getLevel(),d).physics()).equals("command.snowyrails.train.physics_static"),"real static train mislabeled missing VS");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(h,"trainStatusDoesNotMislabelSavedShipAsStaticWithoutVs");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainStatusUnavailableVelocityNeverBecomesFakeZero(GameTestHelper h){
        try(var bridge=new MissingShipBridgeTestAccess()){
            var d=train();check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==null,"missing ship got zero speed");
            bridge.ships.ship=new Object();check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==null,"unsupported API got zero speed");
            var ship=new Ship();bridge.ships.ship=ship;ship.fail=true;check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==null,"throwing API got zero speed");
            ship.fail=false;
            for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})for(int axis=0;axis<3;axis++){
                ship.velocity.zero().setComponent(axis,bad);check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==null,"nonfinite velocity accepted");
            }
            ship.velocity.set(0,0,Double.MAX_VALUE);check(TrainStatus.capture(h.getLevel(),d).alongTrackKmh()==null,"overflowed km/h accepted");
        }pass(h,"trainStatusUnavailableVelocityNeverBecomesFakeZero");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainStatusDistinguishesKeyFromRunningWithoutMutatingCooling(GameTestHelper h){
        var d=train();d.setShipId(-1);d.setCoalTicks(0);var before=d.save(new CompoundTag());
        var status=TrainStatus.capture(h.getLevel(),d);check(status.keyOn()&&!status.running()&&before.equals(d.save(new CompoundTag())),"status confused key with fueled engine");
        d.initializeEngineOff();d.setCoalTicks(500);d.setEngineOn(true,10);d.setEngineOn(false,20);before=d.save(new CompoundTag());
        check(!TrainStatus.capture(h.getLevel(),d).keyOn()&&before.equals(d.save(new CompoundTag())),"status repaired/advanced cooling timer");
        d.clearTrain();status=TrainStatus.capture(h.getLevel(),d);check(!status.keyOn()&&!status.running(),"removed train reported running");
        pass(h,"trainStatusDistinguishesKeyFromRunningWithoutMutatingCooling");
    }
}
