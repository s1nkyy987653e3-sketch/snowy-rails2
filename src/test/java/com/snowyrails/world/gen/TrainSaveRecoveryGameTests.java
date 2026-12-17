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
public class TrainSaveRecoveryGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static CompoundTag valid(){
        var data=new TrainSavedData();data.setHasTrain(true);data.setShipId(73);
        data.setTrackBounds(120,64,-200,900);
        data.setShipOrigin(96000,124,97000);data.setRailCenter(120.5,66.5,300);
        data.setCoalTicks(1234);data.setThrottleLevel(2);data.setBrakeEngaged(false);data.setCurrentSpeed(1);
        data.setCatUuid(java.util.UUID.fromString("a195c478-559d-4a40-b272-e2f3c6c14c57"));
        return data.save(new CompoundTag());
    }
    private static void identity(TrainSavedData data,CompoundTag original){
        check(data.hasTrain()&&data.getShipId()==73&&data.getShipOriginX()==96000&&data.getShipOriginY()==124&&data.getShipOriginZ()==97000,"repair changed identity/origin");
        check(data.getCatUuid().equals(original.getUUID("CatUuid")),"repair lost cat identity");
        check(data.getTrackMinZ()==-200&&data.getTrackMaxZ()==900,"repair changed track");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void validTrainSaveRoundtripPreservesDriverStateWithoutDirtyRepair(GameTestHelper h){
        var tag=valid();var data=TrainSavedData.load(tag);identity(data,tag);
        check(!data.isDirty()&&data.save(new CompoundTag()).equals(tag),"valid save changed or marked corrupt");
        check(data.getCurrentSpeed()==1&&data.getThrottleLevel()==2&&!data.isBrakeEngaged()&&data.isEngineRunning(),"valid moving save lost controls");
        pass(h,"validTrainSaveRoundtripPreservesDriverStateWithoutDirtyRepair");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void repairedTrainAlignmentParksAndPersistsWithoutLosingIdentity(GameTestHelper h){
        for(String field:new String[]{"RailCenterX","RailCenterY","LastShipWorldZ"})for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            var tag=valid();tag.putDouble(field,bad);var data=TrainSavedData.load(tag);identity(data,tag);
            check(data.isDirty()&&data.getCurrentSpeed()==0&&data.getThrottleLevel()==0&&data.isBrakeEngaged(),"repaired alignment resumed motion or was not dirty");
            check(data.isEngineRunning()&&data.getCoalTicks()==1234,"repair switched engine or spent fuel");
            check(data.getRailCenterX()==(field.equals("RailCenterX")?120.5:tag.getDouble("RailCenterX"))
                    &&data.getRailCenterY()==(field.equals("RailCenterY")?66.5:tag.getDouble("RailCenterY"))
                    &&data.getLastShipWorldZ()==(field.equals("LastShipWorldZ")?-200:tag.getDouble("LastShipWorldZ")),"alignment fallback changed valid axes");
            var saved=data.save(new CompoundTag());var again=TrainSavedData.load(saved);
            check(Double.isFinite(again.getRailCenterX())&&Double.isFinite(again.getRailCenterY())&&Double.isFinite(again.getLastShipWorldZ()),"nonfinite repair did not persist");
            check(!again.isDirty()&&again.getCurrentSpeed()==0&&again.isBrakeEngaged(),"repair repeated or resumed after second load");
        }
        pass(h,"repairedTrainAlignmentParksAndPersistsWithoutLosingIdentity");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void clampedTrainResourcesBecomeDirtyAndStableOnSecondLoad(GameTestHelper h){
        for(String field:new String[]{"CoalTicks","ThrottleLevel","TvRetrofitVersion"}){
            var tag=valid();tag.putInt(field,Integer.MIN_VALUE);var data=TrainSavedData.load(tag);identity(data,tag);
            check(data.isDirty(),"normalization was not scheduled for save: "+field);
            var saved=data.save(new CompoundTag());check(!TrainSavedData.load(saved).isDirty(),"normalization repeats: "+field);
        }
        for(int bad:new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE}){
            var tag=valid();tag.putInt("CoalTicks",bad);var data=TrainSavedData.load(tag);
            check(data.getCoalTicks()==(bad<0?0:TrainConstants.MAX_COAL_TICKS)&&data.isDirty(),"fuel cap failed");
        }
        pass(h,"clampedTrainResourcesBecomeDirtyAndStableOnSecondLoad");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void negativeSavedHeatDeadlineRepairsWithoutGrantingNewWarmth(GameTestHelper h){
        var tag=valid();tag.putBoolean("EngineOn",false);tag.putLong("TrainHeatUntil",Long.MIN_VALUE);
        var data=TrainSavedData.load(tag);identity(data,tag);
        check(data.isDirty()&&!data.isEngineOn()&&data.coolingTicks(500)==0,"negative deadline granted warmth or failed to persist");
        var saved=data.save(new CompoundTag());check(saved.getLong("TrainHeatUntil")==0&&!TrainSavedData.load(saved).isDirty(),"deadline repair unstable");
        pass(h,"negativeSavedHeatDeadlineRepairsWithoutGrantingNewWarmth");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void engineOffSaveKeepsCoolingDeadlineFuelAndDriverSettings(GameTestHelper h){
        var tag=valid();tag.putBoolean("EngineOn",false);tag.putLong("TrainHeatUntil",1700);
        var data=TrainSavedData.load(tag);check(!data.isDirty()&&data.coolingTicks(1000)==700,"normal cooling deadline changed");
        check(data.getCoalTicks()==1234&&data.getThrottleLevel()==2&&!data.isBrakeEngaged(),"load changed valid saved settings");
        check(data.save(new CompoundTag()).equals(tag),"off save changed on roundtrip");
        pass(h,"engineOffSaveKeepsCoolingDeadlineFuelAndDriverSettings");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void runtimeShutdownRevokesDriveWithoutChangingSavedTrain(GameTestHelper h){
        var tag=valid();var data=TrainSavedData.load(tag);var old=TrainSavedData.get(h.getLevel());
        h.getLevel().getDataStorage().set("snowyrails_train",data);
        try(var bridge=new MissingShipBridgeTestAccess();var physics=new PhysicsBridgeTestAccess()){
            String dimension=MissingShipBridgeTestAccess.dimension(h.getLevel());
            ValkyrienSkiesBridge.updatePhysTarget(h.getLevel(),73,true,120.5,66.5,1);
            check(physics.state.target(dimension)!=null,"fixture did not publish");
            TrainManager.onServerStopped(null);
            check(physics.state.target(dimension)==null,"shutdown retained drive command");
            check(TrainSavedData.get(h.getLevel())==data&&data.save(new CompoundTag()).equals(tag),"runtime shutdown changed save");
        }finally{h.getLevel().getDataStorage().set("snowyrails_train",old);}
        pass(h,"runtimeShutdownRevokesDriveWithoutChangingSavedTrain");
    }

}
