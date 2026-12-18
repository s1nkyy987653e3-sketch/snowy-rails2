package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import com.snowyrails.train.vs.InteractionTransformTestAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class MenuMediaLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final net.minecraft.world.level.block.state.BlockState old;
        final net.minecraftforge.common.util.FakePlayer player;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();pos=helper.absolutePos(new BlockPos(1,3,1));old=level.getBlockState(pos);
            level.setBlock(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),18);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_late_craft"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
            player.getInventory().setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),16));player.getInventory().setItem(1,new ItemStack(Items.GUNPOWDER,8));
            player.containerMenu=new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),0,level,pos);
        }
        CompoundTag inventory(){var tag=new CompoundTag();tag.put("Items",player.getInventory().save(new net.minecraft.nbt.ListTag()));return tag;}
        void craft(){com.snowyrails.network.CraftRecipeC2SPacket.execute(player,new com.snowyrails.network.CraftRecipeC2SPacket(player.containerMenu.containerId,"ammo_bullet",true));}
        @Override public void close(){player.containerMenu=player.inventoryMenu;player.discard();level.setBlock(pos,old,18);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void engineShutdownRejectsDelayedRadioAndTvRestart(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var oldTrain=TrainSavedData.get(f.level);var train=new TrainSavedData();train.setHasTrain(true);
            train.setShipOrigin(f.pos.getX(),f.pos.getY()-2,f.pos.getZ());train.setCoalTicks(5000);
            f.level.getDataStorage().set("snowyrails_train",train);var tv=f.pos.offset(1,0,0);var oldTv=f.level.getBlockState(tv);
            java.util.Map<BlockPos,Object> radios=null,tvs=null;java.util.Map<BlockPos,Object> oldRadios=null,oldTvs=null;
            try{
                radios=entries(ServerRadioManager.class,f.level);tvs=entries(ServerTvManager.class,f.level);
                oldRadios=new java.util.HashMap<>(radios);oldTvs=new java.util.HashMap<>(tvs);
                f.level.setBlock(f.pos,ModBlocks.TRAIN_RADIO.get().defaultBlockState(),18);f.level.setBlock(tv,ModBlocks.TRAIN_TV.get().defaultBlockState(),18);
                var radioAction=new com.snowyrails.network.RadioActionC2SPacket(f.pos,true,(byte)0,"");
                var tvAction=new com.snowyrails.network.TvActionC2SPacket(tv,true,false,"fixture.mp4");
                ServerRadioManager.handleAction(f.player,radioAction);ServerTvManager.handleAction(f.player,tvAction);
                check(radios.containsKey(f.pos)&&tvs.containsKey(tv),"powered media fixture failed to start");
                TrainPower.setEngine(f.level,train,false);
                check(!radios.containsKey(f.pos)&&!tvs.containsKey(tv),"engine shutdown retained media runtime");
                ServerRadioManager.handleAction(f.player,radioAction);ServerTvManager.handleAction(f.player,tvAction);
                check(!radios.containsKey(f.pos)&&!tvs.containsKey(tv),"delayed media action restarted powered-off train");
                check(!f.level.getBlockState(f.pos).getValue(com.snowyrails.block.TrainRadioBlock.LIT)&&!f.level.getBlockState(tv).getValue(com.snowyrails.block.TrainTvBlock.LIT),"delayed action lit engine-off media");
                TrainPower.setEngine(f.level,train,true);check(!radios.containsKey(f.pos)&&!tvs.containsKey(tv),"engine start replayed media without player request");
                ServerRadioManager.handleAction(f.player,radioAction);ServerTvManager.handleAction(f.player,tvAction);
                check(radios.containsKey(f.pos)&&tvs.containsKey(tv),"fresh powered request did not restart media");
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            finally{
                f.level.setBlock(tv,oldTv,18);f.level.getDataStorage().set("snowyrails_train",oldTrain);
                if(radios!=null){radios.clear();radios.putAll(oldRadios);}if(tvs!=null){tvs.clear();tvs.putAll(oldTvs);}
            }
        }pass(helper,"engineShutdownRejectsDelayedRadioAndTvRestart");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void delayedCraftAfterShipMovementDoesNotConsumeOrAward(GameTestHelper helper){
        try(var f=new Fixture(helper);var transform=new InteractionTransformTestAccess(f.pos)){
            transform.ship.transform.matrix.translation(1000,0,0);f.player.setPos(f.pos.getX()+1000.5,f.pos.getY(),f.pos.getZ()+.5);
            check(f.player.containerMenu.stillValid(f.player),"fixture transformed menu rejected");var before=f.inventory();
            var progress=com.snowyrails.progression.ProgressionSavedData.get(f.level.getServer().overworld());var saved=progress.save(new CompoundTag());
            transform.ship.transform.matrix.translation(1100,0,0);f.craft();
            check(before.equals(f.inventory())&&saved.equals(progress.save(new CompoundTag())),"late out-of-reach craft spent/awarded inventory or progress");
            f.player.setPos(f.pos.getX()+1100.5,f.pos.getY(),f.pos.getZ()+.5);f.craft();
            check(f.player.getInventory().getItem(0).getCount()==8&&f.player.getInventory().getItem(1).getCount()==4,"valid returned player failed four-craft batch");
        }pass(helper,"delayedCraftAfterShipMovementDoesNotConsumeOrAward");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void delayedCraftAfterFreezeAndMenuClosureLeavesInventoryUntouched(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var before=f.inventory();f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));f.craft();
            check(before.equals(f.inventory()),"frozen craft mutated inventory");f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
            var menu=f.player.containerMenu;menu.removed(f.player);f.player.containerMenu=f.player.inventoryMenu;f.craft();check(before.equals(f.inventory()),"closed menu accepted delayed craft");
            f.player.containerMenu=menu;f.craft();check(before.equals(f.inventory()),"retained closed menu became valid again");
            f.player.containerMenu=new com.snowyrails.menu.TrainWorkbenchMenu(2,f.player.getInventory(),0,f.level,f.pos);
            f.craft();check(!before.equals(f.inventory()),"fresh eligible menu could not craft");
        }pass(helper,"delayedCraftAfterFreezeAndMenuClosureLeavesInventoryUntouched");
    }
    @SuppressWarnings("unchecked")
    private static java.util.Map<BlockPos,Object> entries(Class<?> type,net.minecraft.server.level.ServerLevel level)throws ReflectiveOperationException{
        var field=type.getDeclaredField("ACTIVE");field.setAccessible(true);
        var all=(java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>,java.util.Map<BlockPos,Object>>)field.get(null);
        return all.computeIfAbsent(level.dimension(),key->new java.util.concurrent.ConcurrentHashMap<>());
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainMediaCleanupPreservesOutsideSourcesAndClearsUnloadedOwnedEntries(GameTestHelper helper){
        var level=helper.getLevel();var radio=helper.absolutePos(new BlockPos(1,3,1));var tv=radio.offset(1,0,0);var outside=radio.offset(10,0,0);
        var train=new TrainSavedData();train.setHasTrain(true);train.setShipOrigin(radio.getX(),radio.getY()-2,radio.getZ());
        var states=new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        java.util.Map<BlockPos,Object> radios=null,tvs=null;java.util.Map<BlockPos,Object> oldRadios=null,oldTvs=null;
        var distant=new BlockPos(25000000,180,25000000);
        try{
            radios=entries(ServerRadioManager.class,level);tvs=entries(ServerTvManager.class,level);oldRadios=new java.util.HashMap<>(radios);oldTvs=new java.util.HashMap<>(tvs);
            for(var pos:new BlockPos[]{radio,tv,outside})states.put(pos,level.getBlockState(pos));
            level.setBlock(radio,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(com.snowyrails.block.TrainRadioBlock.LIT,true),18);
            level.setBlock(tv,ModBlocks.TRAIN_TV.get().defaultBlockState().setValue(com.snowyrails.block.TrainTvBlock.LIT,true),18);
            level.setBlock(outside,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(com.snowyrails.block.TrainRadioBlock.LIT,true),18);
            radios.put(radio,new ServerRadioManager.RadioEntry((byte)0,""));radios.put(outside,new ServerRadioManager.RadioEntry((byte)1,""));
            tvs.put(tv,new ServerTvManager.TvEntry("fixture.mp4"));tvs.put(outside,new ServerTvManager.TvEntry("outside.mp4"));
            ServerRadioManager.stopTrain(level,train);ServerTvManager.stopTrain(level,train);
            check(!radios.containsKey(radio)&&!tvs.containsKey(tv)&&radios.containsKey(outside)&&tvs.containsKey(outside),"train cleanup erased outside media or retained owned runtime source");
            check(!level.getBlockState(radio).getValue(com.snowyrails.block.TrainRadioBlock.LIT)&&!level.getBlockState(tv).getValue(com.snowyrails.block.TrainTvBlock.LIT),"owned media stayed lit");
            check(level.getBlockState(outside).getValue(com.snowyrails.block.TrainRadioBlock.LIT),"outside radio switched off");
            check(!level.isLoaded(distant),"fixture distant source loaded");train.setShipOrigin(distant.getX(),distant.getY()-2,distant.getZ());
            radios.put(distant,new ServerRadioManager.RadioEntry((byte)0,""));tvs.put(distant,new ServerTvManager.TvEntry("fixture.mp4"));
            var oldTrain=TrainSavedData.get(level);train.setShipId(7);level.getDataStorage().set("snowyrails_train",train);
            try(var bridge=new com.snowyrails.train.vs.MissingShipBridgeTestAccess()){
                bridge.ships.ship=new Object(); // Explicit synthetic deletion acknowledgement, not a missing lookup.
                TrainBuilder.removeExistingTrain(level);
                check(bridge.ships.deleteCalls==1,"real removal did not invoke synthetic delete API");
                check(!train.hasTrain(),"real train removal did not clear saved train");
            }finally{level.getDataStorage().set("snowyrails_train",oldTrain);}
            check(!radios.containsKey(distant)&&!tvs.containsKey(distant)&&!level.isLoaded(distant),"unloaded owned entry retained or chunk loaded");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{
            for(var entry:states.entrySet())level.setBlock(entry.getKey(),entry.getValue(),18);
            if(radios!=null){radios.clear();radios.putAll(oldRadios);}if(tvs!=null){tvs.clear();tvs.putAll(oldTvs);}
        }pass(helper,"trainMediaCleanupPreservesOutsideSourcesAndClearsUnloadedOwnedEntries");
    }
    @GameTest(template="empty",timeoutTicks=100)
    @SuppressWarnings("unchecked")
    public static void serverShutdownDropsMediaAcrossDimensionsWithoutTouchingBlocks(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(1,3,1));var old=level.getBlockState(pos);
        // Keep maps in a list: mutable maps must not be used as hash keys during clear/restore.
        var maps=new java.util.ArrayList<java.util.Map<Object,Object>>();var saved=new java.util.ArrayList<java.util.Map<Object,Object>>();
        try{
            level.setBlock(pos,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(com.snowyrails.block.TrainRadioBlock.LIT,true),18);
            for(Class<?> type:new Class<?>[]{ServerRadioManager.class,ServerTvManager.class}){
                var field=type.getDeclaredField("ACTIVE");field.setAccessible(true);var map=(java.util.Map<Object,Object>)field.get(null);
                maps.add(map);saved.add(new java.util.HashMap<>(map));map.clear();
                for(var dimension:new Object[]{net.minecraft.world.level.Level.OVERWORLD,net.minecraft.world.level.Level.NETHER}){
                    var entries=new java.util.concurrent.ConcurrentHashMap<BlockPos,Object>();
                    entries.put(pos,type==ServerRadioManager.class?new ServerRadioManager.RadioEntry((byte)0,""):new ServerTvManager.TvEntry("fixture.mp4"));map.put(dimension,entries);
                }
            }
            ServerRadioManager.onServerStopped(null);ServerTvManager.onServerStopped(null);
            check(maps.get(0).isEmpty()&&maps.get(1).isEmpty(),"old world playback survived final shutdown");
            check(level.getBlockState(pos).getValue(com.snowyrails.block.TrainRadioBlock.LIT),"shutdown mutated saved blocks");
            ServerRadioManager.onServerStopped(null);ServerTvManager.onServerStopped(null);
            check(maps.get(0).isEmpty()&&maps.get(1).isEmpty(),"shutdown was not idempotent");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{for(int n=0;n<maps.size();n++){maps.get(n).clear();maps.get(n).putAll(saved.get(n));}level.setBlock(pos,old,18);}
        pass(helper,"serverShutdownDropsMediaAcrossDimensionsWithoutTouchingBlocks");
    }

    @SuppressWarnings("unchecked")
    private static void mediaChunkUnload(GameTestHelper helper,boolean detached){
        var level=helper.getLevel();
        var chunk=detached?new net.minecraft.world.level.chunk.LevelChunk(level,new net.minecraft.world.level.ChunkPos(-600001,-600001))
                :level.getChunkAt(helper.absolutePos(new BlockPos(1,3,1)));var cp=chunk.getPos();
        var pos=new BlockPos(cp.getMinBlockX()+1,level.getMinBuildHeight()+10,cp.getMinBlockZ()+1);
        var neighbor=pos.offset(16,0,0);var old=detached?null:level.getBlockState(pos);
        if(detached)check(!level.isLoaded(pos)&&!level.isLoaded(neighbor),"detached fixture unexpectedly loaded");
        var maps=new java.util.ArrayList<java.util.Map<Object,Object>>();var saved=new java.util.ArrayList<java.util.Map<Object,Object>>();
        try{
            if(!detached)level.setBlock(pos,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(com.snowyrails.block.TrainRadioBlock.LIT,true),18);
            for(Class<?> type:new Class<?>[]{ServerRadioManager.class,ServerTvManager.class}){
                var field=type.getDeclaredField("ACTIVE");field.setAccessible(true);var map=(java.util.Map<Object,Object>)field.get(null);
                maps.add(map);saved.add(new java.util.HashMap<>(map));map.clear();
                var local=new java.util.concurrent.ConcurrentHashMap<BlockPos,Object>();
                Object value=type==ServerRadioManager.class?new ServerRadioManager.RadioEntry((byte)0,""):new ServerTvManager.TvEntry("fixture.mp4");
                local.put(pos,value);local.put(neighbor,value);map.put(level.dimension(),local);
                var foreign=new java.util.concurrent.ConcurrentHashMap<BlockPos,Object>();foreign.put(pos,value);
                map.put(net.minecraft.world.level.Level.NETHER,foreign);
            }
            var event=new net.minecraftforge.event.level.ChunkEvent.Unload(chunk);
            ServerRadioManager.onChunkUnload(event);ServerTvManager.onChunkUnload(event);
            for(var map:maps){
                var local=(java.util.Map<BlockPos,Object>)map.get(level.dimension());
                check(!local.containsKey(pos)&&local.containsKey(neighbor),"unload removed neighbor or retained unloaded source");
                check(((java.util.Map<?,?>)map.get(net.minecraft.world.level.Level.NETHER)).containsKey(pos),"unload crossed dimension");
            }
            if(!detached)check(level.getBlockState(pos).getValue(com.snowyrails.block.TrainRadioBlock.LIT),"unload handler mutated chunk blocks");
            else check(!level.isLoaded(pos)&&!level.isLoaded(neighbor),"unload handler loaded source or neighbor");
            ServerRadioManager.onChunkUnload(event);ServerTvManager.onChunkUnload(event);
            check(((java.util.Map<?,?>)maps.get(0).get(level.dimension())).size()==1,"repeated unload changed other entries");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{for(int n=0;n<maps.size();n++){maps.get(n).clear();maps.get(n).putAll(saved.get(n));}if(!detached)level.setBlock(pos,old,18);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void chunkUnloadRetiresOnlyMatchingMediaAndNeverMutatesBlocks(GameTestHelper helper){
        mediaChunkUnload(helper,false);pass(helper,"chunkUnloadRetiresOnlyMatchingMediaAndNeverMutatesBlocks");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void negativeChunkUnloadRetiresMediaWithoutLoadingSourceOrNeighbor(GameTestHelper helper){
        mediaChunkUnload(helper,true);pass(helper,"negativeChunkUnloadRetiresMediaWithoutLoadingSourceOrNeighbor");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realMediaReplacementCannotReplayOldRuntimeEntry(GameTestHelper helper){
        var level=helper.getLevel();var radio=helper.absolutePos(new BlockPos(1,3,1));var tv=radio.offset(1,0,0);
        var oldRadio=level.getBlockState(radio);var oldTv=level.getBlockState(tv);
        java.util.Map<BlockPos,Object> radios=null,tvs=null,oldRadios=null,oldTvs=null;
        try{
            radios=entries(ServerRadioManager.class,level);tvs=entries(ServerTvManager.class,level);
            oldRadios=new java.util.HashMap<>(radios);oldTvs=new java.util.HashMap<>(tvs);
            level.setBlock(radio,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(com.snowyrails.block.TrainRadioBlock.LIT,true),18);
            level.setBlock(tv,ModBlocks.TRAIN_TV.get().defaultBlockState().setValue(com.snowyrails.block.TrainTvBlock.LIT,true),18);
            radios.put(radio,new ServerRadioManager.RadioEntry((byte)1,"old.wav"));tvs.put(tv,new ServerTvManager.TvEntry("old.mp4"));
            level.setBlock(radio,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),18);
            check(!radios.containsKey(radio)&&tvs.containsKey(tv),"radio replacement retained old playback or removed TV");
            level.setBlock(tv,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),18);
            check(!tvs.containsKey(tv),"TV replacement retained old playback");
            level.setBlock(radio,ModBlocks.TRAIN_RADIO.get().defaultBlockState(),18);
            level.setBlock(tv,ModBlocks.TRAIN_TV.get().defaultBlockState(),18);
            check(!ServerRadioManager.canReplay(level,radio)&&!ServerTvManager.canReplay(level,tv),"replacement granted replay without new action");
            check(!radios.containsKey(radio)&&!tvs.containsKey(tv),"replacement resurrected old files");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        finally{
            level.setBlock(radio,oldRadio,18);level.setBlock(tv,oldTv,18);
            if(radios!=null){radios.clear();radios.putAll(oldRadios);}if(tvs!=null){tvs.clear();tvs.putAll(oldTvs);}
        }
        pass(helper,"realMediaReplacementCannotReplayOldRuntimeEntry");
    }

}
