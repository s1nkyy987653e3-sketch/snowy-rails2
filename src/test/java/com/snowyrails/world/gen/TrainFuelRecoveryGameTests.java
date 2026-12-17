package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainFuelRecoveryGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;
        final TrainSavedData old,train=new TrainSavedData();
        final com.snowyrails.world.RouteSavedData oldRoute,route=new com.snowyrails.world.RouteSavedData();
        final net.minecraftforge.common.util.FakePlayer player;
        final java.lang.reflect.Field available;
        final boolean oldAvailable;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();old=TrainSavedData.get(level);oldRoute=com.snowyrails.world.RouteSavedData.get(level);
            try{available=ValkyrienSkiesBridge.class.getDeclaredField("available");available.setAccessible(true);oldAvailable=available.getBoolean(null);available.setBoolean(null,false);}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            train.setHasTrain(true);train.setShipId(7);train.setShipOrigin(25000000,180,25000000);
            train.setTrackBounds(0,179,-50,200);train.setAutoExtendTrack(true);train.setLastShipWorldZ(123);
            train.setCoalTicks(5000);train.setCurrentSpeed(14);train.setThrottleLevel(4);train.setBrakeEngaged(false);
            level.getDataStorage().set("snowyrails_train",train);level.getDataStorage().set("snowyrails_route",route);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_fuel_recovery"));
            level.addNewPlayer(player);TrainManager.resetRuntimeState();
        }
        void tick(){TrainManager.onLevelTick(new TickEvent.LevelTickEvent(LogicalSide.SERVER,TickEvent.Phase.END,level,()->true));}
        void phase(int before){
            try{var f=TrainManager.class.getDeclaredField("tickCounter");f.setAccessible(true);f.setInt(null,before);}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        public void close(){
            level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.getDataStorage().set("snowyrails_train",old);level.getDataStorage().set("snowyrails_route",oldRoute);
            try{available.setBoolean(null,oldAvailable);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            TrainManager.resetRuntimeState();
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingBridgePausesSavedShipFuelAndRouteAcrossNbt(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            for(int i=0;i<100;i++)f.tick();
            check(f.train.getCoalTicks()==5000&&f.train.getCurrentSpeed()==0,"missing bridge consumed fuel or retained moving speed");
            check(f.train.isEngineRunning()&&f.train.getThrottleLevel()==4&&!f.train.isBrakeEngaged(),"missing bridge reset driver/engine settings");
            check(f.train.getLastShipWorldZ()==123&&f.train.getTrackMaxZ()==200&&!f.route.isInitialized(),"missing bridge streamed static fallback or advanced journey");
            var restored=TrainSavedData.load(f.train.save(new CompoundTag()));
            check(restored.getShipId()==7&&restored.getCoalTicks()==5000&&restored.getCurrentSpeed()==0&&restored.getLastShipWorldZ()==123,"parked NBT lost ship/fuel/progress");
        }
        pass(helper,"missingBridgePausesSavedShipFuelAndRouteAcrossNbt");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void emptyFuelStillShutsDownBeforeMissingBridgePause(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setCoalTicks(0);f.tick();
            check(!f.train.isEngineOn()&&f.train.getThrottleLevel()==0&&f.train.isBrakeEngaged()&&f.train.getCurrentSpeed()==0,"missing bridge bypassed exhausted-engine shutdown");
            check(f.train.coolingTicks(f.level.getGameTime())==1200,"exhausted engine lost cooling deadline");
            check(!f.route.isInitialized(),"shutdown initialized missing ship route");
        }
        pass(helper,"emptyFuelStillShutsDownBeforeMissingBridgePause");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void lastCoalServerTickShutsDownAndRefuelDoesNotRestart(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            // A genuine static train still runs its boiler; only a saved VS ship pauses without VS.
            f.train.setShipId(-1);f.train.setAutoExtendTrack(false);f.train.setThrottleLevel(0);f.train.setBrakeEngaged(true);f.train.setCoalTicks(1);
            f.phase(3);f.tick(); // Actual idle-burn phase 4, not a manually invoked shutdown.
            check(f.train.getCoalTicks()==0&&!f.train.isEngineOn()&&f.train.isOutOfCoalNotified(),"last-coal tick failed to shut down/notify");
            check(f.train.getCurrentSpeed()==0&&f.train.getThrottleLevel()==0&&f.train.isBrakeEngaged(),"burnout left moving controller");
            check(f.train.coolingTicks(f.level.getGameTime())==1200,"burnout cooling deadline incorrect");
            var coal=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,1);
            var loaded=TrainFuelLoading.load(f.train,coal,TrainConstants.COAL_ITEM_TICKS,false,false);
            check(loaded.items()==1&&coal.isEmpty()&&!f.train.isEngineRunning(),"refuel failed or silently reignited engine");
            f.tick();check(f.train.getCoalTicks()==TrainConstants.COAL_ITEM_TICKS&&!f.train.isEngineOn(),"off engine burned newly loaded coal");
            TrainPower.setEngine(f.level,f.train,true);
            check(f.train.isEngineRunning()&&f.train.getThrottleLevel()==0&&f.train.isBrakeEngaged()&&f.train.coolingTicks(f.level.getGameTime())==0,"explicit restart not safely parked");
        }
        pass(helper,"lastCoalServerTickShutsDownAndRefuelDoesNotRestart");
    }
}
