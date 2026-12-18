package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainSaveSafetyGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingVsBridgeCannotTreatShipyardBoundsAsStaticWorld(GameTestHelper helper){
        var level=helper.getLevel();var old=TrainSavedData.get(level);var data=staticTrain(helper.absolutePos(new BlockPos(1,3,1)));data.setShipId(42);
        level.getDataStorage().set("snowyrails_train",data);
        try{
            var field=com.snowyrails.train.vs.ValkyrienSkiesBridge.class.getDeclaredField("available");field.setAccessible(true);boolean previous=field.getBoolean(null);
            try{
                field.setBoolean(null,false);var before=data.save(new CompoundTag());boolean refused=false;
                try{TrainBuilder.removeExistingTrain(level);}catch(IllegalStateException expected){refused=true;}
                check(refused&&before.equals(data.save(new CompoundTag())),"missing VS bridge erased ship metadata or fell back to static removal");
            }finally{field.setBoolean(null,previous);}
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{level.getDataStorage().set("snowyrails_train",old);}
        pass(helper,"missingVsBridgeCannotTreatShipyardBoundsAsStaticWorld");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void impossibleSavedSpeedParksControlsWithoutResettingTrainOrRoute(GameTestHelper helper){
        var train=new TrainSavedData();train.setHasTrain(true);train.setShipId(42);train.setCoalTicks(12345);train.setThrottleLevel(4);train.setBrakeEngaged(false);
        train.setShipOrigin(1000,180,1000);train.setRailCenter(10,20,123);train.setCatUuid(new java.util.UUID(1,2));train.setEngineOn(false,100);
        var route=com.snowyrails.world.RouteSavedData.get(helper.getLevel());var routeBefore=route.save(new CompoundTag());
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.MAX_VALUE,-Double.MAX_VALUE,14.001,-4.001}){
            var tag=train.save(new CompoundTag());tag.putDouble("CurrentSpeed",invalid);var safe=TrainSavedData.load(tag);
            check(safe.getCurrentSpeed()==0&&safe.getThrottleLevel()==0&&safe.isBrakeEngaged(),"invalid saved speed retained moving controls");
            check(safe.hasTrain()&&safe.getShipId()==42&&safe.getCoalTicks()==12345&&safe.getLastShipWorldZ()==123&&safe.getCatUuid().equals(new java.util.UUID(1,2)),"speed repair lost unrelated train data");
            check(!safe.isEngineOn()&&safe.coolingTicks(600)==700,"speed repair altered engine/cooling");
            var again=TrainSavedData.load(safe.save(new CompoundTag()));check(again.getCurrentSpeed()==0&&again.getThrottleLevel()==0&&again.isBrakeEngaged(),"repair did not persist");
        }
        check(routeBefore.equals(route.save(new CompoundTag())),"train repair changed route milestones");
        pass(helper,"impossibleSavedSpeedParksControlsWithoutResettingTrainOrRoute");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void legalSpeedRoundtripAndMotionRemainWithinProductionLimits(GameTestHelper helper){
        for(double speed:new double[]{-4,-3.25,0,.08,7,14}){
            var data=new TrainSavedData();data.setCurrentSpeed(speed);data.setThrottleLevel(2);data.setBrakeEngaged(false);
            var loaded=TrainSavedData.load(data.save(new CompoundTag()));
            check(loaded.getCurrentSpeed()==speed&&loaded.getThrottleLevel()==2&&!loaded.isBrakeEngaged(),"valid speed/control roundtrip changed");
        }
        var data=new TrainSavedData();data.setCurrentSpeed(Double.MAX_VALUE);check(data.getCurrentSpeed()==0,"live setter stored impossible speed");
        check(TrainMotion.step(Double.MAX_VALUE,14,false,true)==0&&TrainMotion.step(14,Double.MAX_VALUE,false,true)==0,"controller integrated impossible finite speed");
        double velocity=0;for(int i=0;i<1000;i++){velocity=TrainMotion.step(velocity,i<500?14:-4,false,true);check(TrainMotion.validSpeed(velocity),"normal reversal escaped legal speed range");}
        pass(helper,"legalSpeedRoundtripAndMotionRemainWithinProductionLimits");
    }
    private static TrainSavedData staticTrain(BlockPos origin){
        var data=new TrainSavedData();data.setHasTrain(true);data.setShipOrigin(origin.getX(),origin.getY(),origin.getZ());
        data.setTrackBounds(origin.getX(),origin.getY()-1,origin.getZ()-50,origin.getZ()+50);
        data.setShipBounds(origin.getX()-3,origin.getY(),origin.getZ()-27,origin.getX()+3,origin.getY()+7,origin.getZ()+30);return data;
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void corruptStaticRemovalRefusesBeforeBlockOrSaveMutation(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(1,3,1));var old=TrainSavedData.get(level);var state=level.getBlockState(pos);
        var data=staticTrain(pos);data.setShipBounds(Integer.MIN_VALUE,pos.getY(),pos.getZ(),Integer.MAX_VALUE,pos.getY(),pos.getZ());
        level.getDataStorage().set("snowyrails_train",data);level.setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),18);
        var box=(com.snowyrails.blockentity.TrainStorageBlockEntity)level.getBlockEntity(pos);box.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,9));
        var saved=data.save(new CompoundTag());var cargo=box.saveWithoutMetadata();
        try{
            boolean refused=false;try{TrainBuilder.removeExistingTrain(level);}catch(IllegalStateException expected){refused=true;}
            check(refused,"corrupt removal bounds were accepted");check(saved.equals(data.save(new CompoundTag())),"refused removal changed saved train");
            check(level.getBlockEntity(pos)==box&&cargo.equals(box.saveWithoutMetadata()),"refused removal modified loaded cargo");
            refused=false;try{TrainBuilder.spawnTrain(level,pos.getX(),pos.getY()-1,pos.getZ());}catch(IllegalStateException expected){refused=true;}
            check(refused&&saved.equals(data.save(new CompoundTag()))&&level.getBlockEntity(pos)==box,"spawn bypassed unsafe removal preflight");
        }finally{box.clearContent();level.setBlock(pos,state,18);level.getDataStorage().set("snowyrails_train",old);}
        pass(helper,"corruptStaticRemovalRefusesBeforeBlockOrSaveMutation");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void staticRemovalPreflightRejectsInvertedRemoteAndOutOfWorldBounds(GameTestHelper helper){
        var level=helper.getLevel();var origin=helper.absolutePos(new BlockPos(1,3,1));
        TrainBuilder.validateRemoval(level,staticTrain(origin));
        int[][] invalid={{5,0,0,4,1,1},{0,0,0,100,1,1},{0,0,0,1,100,1},{0,0,0,1,1,1000},{10000,0,0,10001,1,1}};
        for(var b:invalid){
            var data=staticTrain(origin);data.setShipBounds(origin.getX()+b[0],origin.getY()+b[1],origin.getZ()+b[2],origin.getX()+b[3],origin.getY()+b[4],origin.getZ()+b[5]);
            boolean refused=false;try{TrainBuilder.validateRemoval(level,data);}catch(IllegalStateException expected){refused=true;}check(refused,"bad geometry accepted");
        }
        var out=staticTrain(new BlockPos(30000000,180,0));boolean refused=false;
        try{TrainBuilder.validateRemoval(level,out);}catch(IllegalStateException expected){refused=true;}check(refused,"outside world removal accepted");
        var absent=new TrainSavedData();absent.setShipBounds(Integer.MIN_VALUE,0,0,Integer.MAX_VALUE,1,1);TrainBuilder.validateRemoval(level,absent);
        pass(helper,"staticRemovalPreflightRejectsInvertedRemoteAndOutOfWorldBounds");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void validSmallStaticTrainRemovalStillCompletes(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(1,3,1));var old=TrainSavedData.get(level);var block=level.getBlockState(pos);
        var data=staticTrain(pos);data.setShipBounds(pos.getX(),pos.getY(),pos.getZ(),pos.getX(),pos.getY(),pos.getZ());data.setTrackBounds(pos.getX(),pos.getY()-1,pos.getZ(),pos.getZ());
        level.getDataStorage().set("snowyrails_train",data);level.setBlock(pos,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(),18);
        try{TrainBuilder.removeExistingTrain(level);check(!data.hasTrain()&&level.getBlockState(pos).isAir(),"valid bounded static removal regressed");}
        finally{level.setBlock(pos,block,18);level.getDataStorage().set("snowyrails_train",old);}
        pass(helper,"validSmallStaticTrainRemovalStillCompletes");
    }
}
