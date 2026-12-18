package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainMotionGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void near(double actual,double expected){check(Math.abs(actual-expected)<1e-8,"expected "+expected+", got "+actual);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualServerTickDoesNotBurnOrTravelWithMissingOrInvalidShip(GameTestHelper helper){
        var level=helper.getLevel();var old=TrainSavedData.get(level);var oldRoute=com.snowyrails.world.RouteSavedData.get(level);
        var data=new TrainSavedData();data.setHasTrain(true);data.setShipId(7);
        data.setShipOrigin(24_000_000,180,24_000_000);data.setCoalTicks(5000);
        data.setCurrentSpeed(14);data.setThrottleLevel(4);data.setBrakeEngaged(false);data.setLastShipWorldZ(123);
        var route=new com.snowyrails.world.RouteSavedData();
        var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_missing_ship"));
        level.getDataStorage().set("snowyrails_train",data);level.getDataStorage().set("snowyrails_route",route);
        level.addNewPlayer(player);
        try(var bridge=new com.snowyrails.train.vs.MissingShipBridgeTestAccess()){
            var tick=new net.minecraftforge.event.TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER,
                    net.minecraftforge.event.TickEvent.Phase.END,level,()->true);
            for(int variant=0;variant<2;variant++){
                if(variant==1){var ship=new NativeDriveGameTests.Ship();ship.transform.position.z=Double.NaN;bridge.ships.ship=ship;}
                data.setCurrentSpeed(14);
                for(int i=0;i<100;i++)TrainManager.onLevelTick(tick);
                near(data.getCurrentSpeed(),0);near(data.getLastShipWorldZ(),123);
                check(data.getCoalTicks()==5000&&data.getThrottleLevel()==4&&!data.isBrakeEngaged(),"unavailable ship consumed fuel or reset controls");
                check(!route.isInitialized(),"unavailable ship initialized/advanced route");
                var packet=com.snowyrails.network.SyncTrainDataS2CPacket.from(level,data);
                near(packet.currentSpeed(),0);check(packet.coalTicks()==5000,"parked telemetry lost fuel");
            }
        }finally{
            level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.getDataStorage().set("snowyrails_train",old);level.getDataStorage().set("snowyrails_route",oldRoute);
            TrainManager.resetRuntimeState();
        }
        pass(helper,"actualServerTickDoesNotBurnOrTravelWithMissingOrInvalidShip");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void productionMotionAcceleratesCoastsBrakesAndReverses(GameTestHelper helper){
        for(double target:new double[]{-4,3.5,7,10.5,14}){
            double speed=0;
            for(int tick=0;tick<400;tick++){
                double previous=speed;speed=TrainMotion.step(speed,target,false,true);
                check(Math.abs(speed-previous)<=TrainConstants.ACCEL_PER_TICK+1e-8,"acceleration overshoot");
                check(Math.abs(speed)<=Math.abs(target)+1e-8,"target overshoot");
            }
            near(speed,target);near(TrainMotion.step(speed,0,false,true),speed-Math.signum(speed)*.04);
            int ticks=0;while(speed!=0&&ticks++<100)speed=TrainMotion.step(speed,0,true,true);
            near(speed,0);check(ticks<=64,"brake stopping time regressed");
        }
        double speed=14;
        for(int i=0;i<200;i++)speed=TrainMotion.step(speed,-4,false,true);
        near(speed,-4);near(TrainMotion.step(Double.NaN,14,false,true),0);
        near(TrainMotion.step(14,Double.POSITIVE_INFINITY,false,true),0);
        near(TrainMotion.step(14,14,false,false),0);
        pass(helper,"productionMotionAcceleratesCoastsBrakesAndReverses");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void productionFuelScheduleAndMotionCoverAllTickPhases(GameTestHelper helper){
        // Calls production schedule + production speed integration. No VS2 drag, track, or live drive.
        for(int throttle=1;throttle<=4;throttle++)for(int phase=0;phase<20;phase++){
            int fuel=TrainConstants.STARTER_COAL_TICKS,ticks=0;double speed=0,distance=0;
            while(distance<5000&&ticks<40000){
                fuel-=TrainConstants.coalBurnForTick(throttle,ticks+phase);
                speed=TrainMotion.step(speed,TrainConstants.THROTTLE_SPEEDS[throttle+1],false,true);
                distance+=speed/20;ticks++;
            }
            check(distance>=5000&&fuel>0,"production 5000m arithmetic exhausted starter fuel: "+throttle+"/"+phase);
        }
        pass(helper,"productionFuelScheduleAndMotionCoverAllTickPhases");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void productionEngineStopCoolingReloadAndRefuelKeepSafeControls(GameTestHelper helper){
        var level=helper.getLevel();var data=new TrainSavedData();data.setHasTrain(true);
        data.setShipOrigin(25_000_000,180,25_000_000);data.setCoalTicks(1);
        data.setThrottleLevel(4);data.setBrakeEngaged(false);data.setCurrentSpeed(14);
        check(data.isEngineRunning(),"initial fueled engine not running");
        data.setCoalTicks(0);TrainPower.setEngine(level,data,false);
        check(!data.isEngineOn()&&!data.isEngineRunning()&&data.isBrakeEngaged()&&data.getThrottleLevel()==0,"production shutdown did not reset controls");
        check(data.coolingTicks(level.getGameTime())==1200,"shutdown did not start cooling");
        double speed=data.getCurrentSpeed();for(int i=0;i<64;i++)speed=TrainMotion.step(speed,0,data.isBrakeEngaged(),true);
        data.setCurrentSpeed(speed);near(speed,0);
        var restored=TrainSavedData.load(data.save(new CompoundTag()));
        check(restored.coolingTicks(level.getGameTime()+600)==600,"NBT reload lost cooling deadline");
        TrainPower.setEngine(level,restored,true);check(!restored.isEngineRunning(),"empty engine ignited");
        var coal=new ItemStack(Items.COAL,2);var loaded=TrainFuelLoading.load(restored,coal,TrainConstants.COAL_ITEM_TICKS,false,false);
        check(loaded.items()==1&&loaded.ticks()==1200&&coal.getCount()==1,"real refuel transaction mismatch");
        check(!restored.isEngineRunning()&&restored.isBrakeEngaged(),"refuel silently restarted moving engine");
        TrainPower.setEngine(level,restored,true);
        check(restored.isEngineRunning()&&restored.isBrakeEngaged()&&restored.getThrottleLevel()==0&&restored.coolingTicks(level.getGameTime())==0,"restart unsafe or cooling retained");
        restored.setBrakeEngaged(false);restored.setThrottleLevel(2);
        near(TrainMotion.step(restored.getCurrentSpeed(),7,restored.isBrakeEngaged(),true),.08);
        pass(helper,"productionEngineStopCoolingReloadAndRefuelKeepSafeControls");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void unattendedServerTickParksWithoutBurnOrRouteStreaming(GameTestHelper helper){
        var level=helper.getLevel();check(level.players().isEmpty(),"fixture requires no registered players");
        var old=TrainSavedData.get(level);var data=new TrainSavedData();data.setHasTrain(true);
        data.setCoalTicks(5000);data.setCurrentSpeed(14);data.setThrottleLevel(4);data.setBrakeEngaged(false);
        data.setLastShipWorldZ(123);data.setAutoExtendTrack(true);data.setTrackBounds(0,180,-50,200);
        level.getDataStorage().set("snowyrails_train",data);
        try{
            var tick=new net.minecraftforge.event.TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER,
                    net.minecraftforge.event.TickEvent.Phase.END,level,()->true);
            for(int i=0;i<100;i++)TrainManager.onLevelTick(tick);
            near(data.getCurrentSpeed(),0);near(data.getLastShipWorldZ(),123);
            check(data.getCoalTicks()==5000&&data.isEngineRunning(),"unattended parking consumed fuel/turned off engine");
            check(data.getThrottleLevel()==4&&!data.isBrakeEngaged(),"parking changed driver settings");
            check(data.getTrackMaxZ()==200&&data.getTrackMinZ()==-50,"empty server streamed track");
            var restored=TrainSavedData.load(data.save(new CompoundTag()));
            near(restored.getCurrentSpeed(),0);check(restored.getCoalTicks()==5000,"parked snapshot lost fuel");
        }finally{level.getDataStorage().set("snowyrails_train",old);TrainManager.resetRuntimeState();}
        pass(helper,"unattendedServerTickParksWithoutBurnOrRouteStreaming");
    }
}
