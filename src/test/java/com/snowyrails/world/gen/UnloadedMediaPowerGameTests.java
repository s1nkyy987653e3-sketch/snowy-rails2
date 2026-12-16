package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class UnloadedMediaPowerGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    @SuppressWarnings("unchecked")
    private static java.util.Map<BlockPos,Object> entries(Class<?> type,net.minecraft.server.level.ServerLevel level)throws ReflectiveOperationException{
        var field=type.getDeclaredField("ACTIVE");field.setAccessible(true);
        var all=(java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>,java.util.Map<BlockPos,Object>>)field.get(null);
        return all.computeIfAbsent(level.dimension(),key->new java.util.concurrent.ConcurrentHashMap<>());
    }
    private static class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData old,train=new TrainSavedData();
        final BlockPos source=new BlockPos(25000000,180,25000000),outside=source.offset(10,0,0);
        final java.util.Map<BlockPos,Object> radios,tvs,oldRadio,oldTv;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();old=TrainSavedData.get(level);
            train.setHasTrain(true);train.setCoalTicks(5000);train.setShipOrigin(source.getX(),source.getY()-2,source.getZ());
            level.getDataStorage().set("snowyrails_train",train);
            try{radios=entries(ServerRadioManager.class,level);tvs=entries(ServerTvManager.class,level);}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            oldRadio=new java.util.HashMap<>(radios);oldTv=new java.util.HashMap<>(tvs);
            check(!level.isLoaded(source)&&!level.isLoaded(outside),"fixture distant chunks already loaded");seed();
        }
        void seed(){
            radios.put(source,new ServerRadioManager.RadioEntry((byte)0,""));tvs.put(source,new ServerTvManager.TvEntry("fixture.mp4"));
            radios.put(outside,new ServerRadioManager.RadioEntry((byte)1,""));tvs.put(outside,new ServerTvManager.TvEntry("outside.mp4"));
        }
        void cleared(){
            check(!radios.containsKey(source)&&!tvs.containsKey(source),"owned unloaded playback retained");
            check(radios.containsKey(outside)&&tvs.containsKey(outside),"outside playback incorrectly removed");
            check(!level.isLoaded(source)&&!level.isLoaded(outside),"power sync loaded distant source chunks");
        }
        @Override public void close(){radios.clear();radios.putAll(oldRadio);tvs.clear();tvs.putAll(oldTv);level.getDataStorage().set("snowyrails_train",old);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void engineShutdownRetiresUnloadedMediaWithoutLoadingOrStoppingOutside(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            TrainPower.setEngine(f.level,f.train,false);f.cleared();
            check(!f.train.isEngineOn()&&f.train.coolingTicks(f.level.getGameTime())==1200,"shutdown engine/cooling transition changed");
            TrainPower.setEngine(f.level,f.train,true);f.cleared();
            check(f.train.isEngineRunning(),"restart did not start fueled engine");
        }pass(helper,"engineShutdownRetiresUnloadedMediaWithoutLoadingOrStoppingOutside");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void engineOffReloadSyncRepairsStalePlaybackAndIsIdempotent(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.initializeEngineOff();var loaded=TrainSavedData.load(f.train.save(new CompoundTag()));
            f.level.getDataStorage().set("snowyrails_train",loaded);
            TrainPower.sync(f.level,loaded);f.cleared();
            var before=loaded.save(new CompoundTag());
            for(int i=0;i<10;i++)TrainPower.sync(f.level,loaded);
            f.cleared();check(before.equals(loaded.save(new CompoundTag())),"repeated sync mutated saved train state");
            f.seed();TrainPower.sync(f.level,loaded);f.cleared();
        }pass(helper,"engineOffReloadSyncRepairsStalePlaybackAndIsIdempotent");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fuelEmptyPowerSyncRetiresPlaybackBeforeEngineFlagNormalization(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setCoalTicks(0);check(f.train.isEngineOn()&&!f.train.isEngineRunning(),"fixture missing legacy empty-fuel/on combination");
            TrainPower.sync(f.level,f.train);f.cleared();
            check(f.train.isEngineOn()&&f.train.getCoalTicks()==0,"power sync unexpectedly rewrote engine/fuel state");
        }pass(helper,"fuelEmptyPowerSyncRetiresPlaybackBeforeEngineFlagNormalization");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void poweredSyncPreservesOwnedPlaybackAndNoTrainCannotClaimOutside(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            TrainPower.sync(f.level,f.train);
            check(f.radios.containsKey(f.source)&&f.tvs.containsKey(f.source),"powered periodic sync interrupted playback");
            var absent=new TrainSavedData();TrainPower.sync(f.level,absent);
            check(f.radios.containsKey(f.source)&&f.tvs.containsKey(f.source)&&f.radios.containsKey(f.outside)&&f.tvs.containsKey(f.outside),"absent train claimed media sources");
            check(!f.level.isLoaded(f.source),"powered sync loaded distant source");
        }pass(helper,"poweredSyncPreservesOwnedPlaybackAndNoTrainCannotClaimOutside");
    }
}
