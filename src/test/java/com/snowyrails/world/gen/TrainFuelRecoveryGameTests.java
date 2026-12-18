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
    private static final class WarningPlayer extends net.minecraftforge.common.util.FakePlayer {
        final java.util.List<String> warnings=new java.util.ArrayList<>();
        WarningPlayer(net.minecraft.server.level.ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_fuel_recovery"));}
        @Override public void displayClientMessage(net.minecraft.network.chat.Component message,boolean actionBar){
            if(message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents content)warnings.add(content.getKey());
        }
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;
        final TrainSavedData old,train=new TrainSavedData();
        final com.snowyrails.world.RouteSavedData oldRoute,route=new com.snowyrails.world.RouteSavedData();
        final WarningPlayer player;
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
            player=new WarningPlayer(level);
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
    @GameTest(template="empty",timeoutTicks=100)
    public static void fuelWarningsFollowCrossingsNotPreviousTrainRuntime(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setShipId(-1);f.train.setAutoExtendTrack(false);f.train.setThrottleLevel(0);f.train.setBrakeEngaged(true);
            var cab=TrainManager.localToWorld(f.level,f.train,TrainConstants.CAB_TP_X,TrainConstants.CAB_TP_Y,TrainConstants.CAB_TP_Z);
            f.player.setPos(cab.x,cab.y,cab.z);
            int[] thresholds={TrainConstants.LOW_FUEL_WARN_15_TICKS,TrainConstants.LOW_FUEL_WARN_5_TICKS};
            String[] keys={"message.snowyrails.train.low_fuel_15","message.snowyrails.train.low_fuel_5"};
            for(int i=0;i<thresholds.length;i++){
                int threshold=thresholds[i];String key=keys[i];
                f.train.setCoalTicks(threshold+1);f.phase(3);f.tick();
                check(java.util.Collections.frequency(f.player.warnings,key)==1,"first threshold crossing did not warn");
                f.phase(3);f.tick();check(java.util.Collections.frequency(f.player.warnings,key)==1,"remaining below threshold repeated warning");
                // New/recovered saved data must not inherit another train's transient warning latch.
                var replacement=TrainSavedData.load(f.train.save(new CompoundTag()));replacement.setCoalTicks(threshold+1);
                f.level.getDataStorage().set("snowyrails_train",replacement);f.phase(3);f.tick();
                check(java.util.Collections.frequency(f.player.warnings,key)==2,"previous train suppressed replacement threshold warning");
                f.level.getDataStorage().set("snowyrails_train",f.train);
            }
        }
        pass(helper,"fuelWarningsFollowCrossingsNotPreviousTrainRuntime");
    }

    private static void loadedBurnout(GameTestHelper helper,boolean missingBridge){
        try(var f=new Fixture(helper)){
            f.train.setShipId(missingBridge?7:-1);f.train.setShipOrigin(48016,180,48120);f.train.setAutoExtendTrack(false);
            f.train.setThrottleLevel(0);f.train.setBrakeEngaged(true);f.train.setCoalTicks(missingBridge?0:1);
            var lamp=f.train.localToShipBlock(0,4,20);var head=f.train.localToShipBlock(0,3,29);
            var gauge=f.train.localToShipBlock(1,3,22);var fire=f.train.localToShipBlock(2,2,23);
            var outside=f.train.localToShipBlock(5,3,20);var key=f.train.localToShipBlock(TrainPower.KEY_X,TrainPower.KEY_Y,TrainPower.KEY_Z);
            var before=new java.util.HashMap<net.minecraft.core.BlockPos,net.minecraft.world.level.block.state.BlockState>();
            for(var p:new net.minecraft.core.BlockPos[]{lamp,head,gauge,fire,outside,key,key.south(),f.train.localToShipBlock(1,3,23)}){
                f.level.getChunk(p.getX()>>4,p.getZ()>>4);before.put(p,f.level.getBlockState(p));
            }
            var blocks=com.snowyrails.registry.ModBlocks.TRAIN_HEADLIGHT.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true);
            try{
                f.level.setBlock(lamp,com.snowyrails.registry.ModBlocks.TRAIN_LAMP.get().defaultBlockState()
                        .setValue(com.snowyrails.block.FlickeringLampBlock.POWERED,true).setValue(com.snowyrails.block.FlickeringLampBlock.LIT,true),18);
                f.level.setBlock(head,blocks,18);f.level.setBlock(outside,blocks,18);
                f.level.setBlock(gauge,com.snowyrails.registry.ModBlocks.COAL_GAUGE.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),18);
                f.level.setBlock(fire,com.snowyrails.registry.ModBlocks.TRAIN_FIREBOX.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),18);
                f.phase(3);f.tick();
                for(var p:new net.minecraft.core.BlockPos[]{lamp,head,gauge,fire,key})check(!f.level.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"burnout left loaded device lit: "+p);
                check(!f.level.getBlockState(lamp).getValue(com.snowyrails.block.FlickeringLampBlock.POWERED),"burnout left lamp powered");
                check(f.level.getBlockState(outside).equals(blocks),"burnout changed outside headlight");
                f.train.setCoalTicks(1200);TrainPower.setEngine(f.level,f.train,true);
                for(var p:new net.minecraft.core.BlockPos[]{lamp,head,gauge,fire,key})check(f.level.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"explicit restart did not power loaded device: "+p);
                check(f.train.isBrakeEngaged()&&f.train.getThrottleLevel()==0,"restart left traction engaged");
            }finally{for(var entry:before.entrySet())f.level.setBlock(entry.getKey(),entry.getValue(),18);}
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void lastCoalTickPowersOffLoadedDevicesAndRestartRestoresThem(GameTestHelper helper){
        loadedBurnout(helper,false);pass(helper,"lastCoalTickPowersOffLoadedDevicesAndRestartRestoresThem");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingBridgeEmptyEngineStillPowersOffLoadedDevices(GameTestHelper helper){
        loadedBurnout(helper,true);pass(helper,"missingBridgeEmptyEngineStillPowersOffLoadedDevices");
    }

}
