package com.snowyrails.world.gen;

import com.snowyrails.world.*;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Isolated completed-site fixture, not construction or real-client/Forge event ordering acceptance. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class MansionSwitchAccessGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class TestPlayer extends net.minecraftforge.common.util.FakePlayer {
        Vec3 reportedPosition;
        TestPlayer(ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_static_access"));}
        @Override public Vec3 position(){return reportedPosition==null?super.position():reportedPosition;}
    }
    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;final RouteSavedData previous,route=new RouteSavedData();
        final TestPlayer player;
        final BlockPos pos=new BlockPos(310000,202,310000),cargo=pos.east(2);
        final net.minecraft.world.level.block.state.BlockState oldLight,oldCargo;
        final net.minecraft.world.level.saveddata.SavedData progress;final CompoundTag sites,oldSite;
        final String key="310120,310000";final boolean hadSite;
        Fixture(GameTestHelper h)throws ReflectiveOperationException{
            level=h.getLevel();previous=RouteSavedData.get(level);route.reset(310120,200,310000,level.getSeed(),false);
            level.getDataStorage().set("snowyrails_route",route);
            // Load only the test plot deliberately; the production physical action must not do this.
            for(int x=Math.floorDiv(310120+StartingMansion.MIN_X,16);x<=Math.floorDiv(310120+StartingMansion.MAX_X,16);x++)
                for(int z=Math.floorDiv(310000+StartingMansion.MIN_Z,16);z<=Math.floorDiv(310000+StartingMansion.MAX_Z,16);z++)level.getChunk(x,z);
            var method=StartingMansion.class.getDeclaredMethod("progress",ServerLevel.class);method.setAccessible(true);
            progress=(net.minecraft.world.level.saveddata.SavedData)method.invoke(null,level);
            var field=progress.getClass().getDeclaredField("sites");field.setAccessible(true);sites=(CompoundTag)field.get(progress);
            hadSite=sites.contains(key);oldSite=sites.getCompound(key).copy();var complete=new CompoundTag();complete.putBoolean("Complete",true);sites.put(key,complete);
            oldLight=level.getBlockState(pos);oldCargo=level.getBlockState(cargo);
            level.setBlock(pos,ModBlocks.MANSION_LIGHTS.get("panel").get().defaultBlockState().setValue(BlockStateProperties.LIT,true),18);
            level.setBlock(cargo,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),18);
            ((com.snowyrails.blockentity.TrainStorageBlockEntity)level.getBlockEntity(cargo)).setItem(0,new ItemStack(Items.DIAMOND,7));
            player=new TestPlayer(level);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(true);near();
        }
        void near(){player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);}
        boolean toggle(){return StartingMansion.toggleLightsFromFixture(level,pos,player);}
        PlayerInteractEvent.RightClickBlock event(){return new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,pos,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));}
        void unchanged(CompoundTag before){
            check(before.equals(sites.getCompound(key)),"rejected switch changed saved light/heat state");
            check(level.getBlockState(pos).getValue(BlockStateProperties.LIT)&&StartingMansion.storageLocked(level,cargo),"rejected switch changed light/storage access");
            check(((com.snowyrails.blockentity.TrainStorageBlockEntity)level.getBlockEntity(cargo)).getItem(0).getCount()==7,"rejected switch changed cargo");
        }
        @Override public void close(){
            player.discard();var box=(com.snowyrails.blockentity.TrainStorageBlockEntity)level.getBlockEntity(cargo);if(box!=null)box.clearContent();
            level.setBlock(pos,oldLight,18);level.setBlock(cargo,oldCargo,18);
            if(hadSite)sites.put(key,oldSite);else sites.remove(key);progress.setDirty();level.getDataStorage().set("snowyrails_route",previous);
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenMansionSwitchCannotChangeLightsHeatOrStorage(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            check(!f.toggle(),"frozen player toggled lights through direct production entry");f.unchanged(before);
            var event=f.event();MansionStorageEvents.switchLights(event);check(!event.isCanceled(),"frozen switch callback accepted action");f.unchanged(before);
            f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());check(f.toggle()&&StartingMansion.lightsOff(f.level),"recovered player cannot toggle lights");
        }pass(h,"frozenMansionSwitchCannotChangeLightsHeatOrStorage");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void downedMansionSwitchCannotBypassActionState(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var cold=f.player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing player cold data"));
            var before=f.sites.getCompound(f.key).copy();cold.setKnockedDown(true);
            check(!f.toggle(),"downed player toggled lights");f.unchanged(before);cold.setKnockedDown(false);
            check(f.toggle(),"revived player could not switch lights");
        }pass(h,"downedMansionSwitchCannotBypassActionState");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deadAndRemovedPlayersCannotUseMansionSwitch(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();f.player.setHealth(0);check(!f.toggle(),"dead player switched lights");f.unchanged(before);
            f.player.setHealth(20);f.player.discard();check(!f.toggle(),"removed player switched lights");f.unchanged(before);
        }pass(h,"deadAndRemovedPlayersCannotUseMansionSwitch");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionSwitchRejectsWrongDimensionAndInvalidInput(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();var other=f.level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);check(other!=null,"missing second server dimension");
            check(!StartingMansion.toggleLightsFromFixture(other,f.pos,f.player),"cross-dimension player authorized switch");
            check(!StartingMansion.toggleLightsFromFixture(f.level,null,f.player)&&!StartingMansion.toggleLightsFromFixture(f.level,f.pos,null)&&!StartingMansion.toggleLightsFromFixture(null,f.pos,f.player),"null switch input authorized");f.unchanged(before);
        }pass(h,"mansionSwitchRejectsWrongDimensionAndInvalidInput");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionSwitchKeepsSixBlockFootDistanceBoundary(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();f.player.setPos(f.pos.getX()+6.50001,f.pos.getY()+.5,f.pos.getZ()+.5);
            check(!f.toggle(),"out-of-range switch accepted");f.unchanged(before);
            f.player.setPos(f.pos.getX()+6.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(f.toggle(),"exact existing six-block boundary rejected");
            check(StartingMansion.lightsOff(f.level)&&!StartingMansion.storageLocked(f.level,f.cargo)&&StartingMansion.coolingTicks(f.level,f.pos)==600,"valid switch broke light/storage/heat lifecycle");
            check(f.toggle()&&!StartingMansion.lightsOff(f.level)&&StartingMansion.storageLocked(f.level,f.cargo)&&!f.sites.getCompound(f.key).contains("HeatUntil"),"switch-on failed to relock/clear cooling");
        }pass(h,"mansionSwitchKeepsSixBlockFootDistanceBoundary");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionSwitchCallbackRespectsCanceledEventAndOccupiedHands(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();var canceled=f.event();canceled.setCanceled(true);MansionStorageEvents.switchLights(canceled);f.unchanged(before);
            for(var hand:InteractionHand.values()){
                f.player.setItemInHand(hand,new ItemStack(Items.STICK));var event=f.event();MansionStorageEvents.switchLights(event);check(!event.isCanceled(),"occupied hand accepted switch");f.unchanged(before);f.player.setItemInHand(hand,ItemStack.EMPTY);
            }
            f.player.setShiftKeyDown(true);var valid=f.event();MansionStorageEvents.switchLights(valid);
            check(valid.isCanceled()&&StartingMansion.lightsOff(f.level),"deliberate valid callback failed");
        }pass(h,"mansionSwitchCallbackRespectsCanceledEventAndOccupiedHands");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void nonfiniteMansionPositionCannotToggleLightOrUnlockCargo(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();
            // Synthetic position getter exercises finite validation without moving an entity/chunk to NaN.
            for(var point:new Vec3[]{new Vec3(Double.NaN,0,0),new Vec3(0,Double.NaN,0),new Vec3(0,0,Double.NaN),
                    new Vec3(Double.POSITIVE_INFINITY,0,0),new Vec3(0,Double.NEGATIVE_INFINITY,0),new Vec3(0,0,Double.POSITIVE_INFINITY),new Vec3(Double.MAX_VALUE,0,0)}){
                f.player.reportedPosition=point;
                check(!f.toggle(),"nonfinite mansion position accepted");f.unchanged(before);
            }
            f.player.reportedPosition=null;check(f.toggle(),"valid position did not recover switch");
        }pass(h,"nonfiniteMansionPositionCannotToggleLightOrUnlockCargo");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenMansionSwitchPostedOnForgeBusHasNoSideEffects(GameTestHelper h)throws ReflectiveOperationException{
        try(var f=new Fixture(h)){
            var before=f.sites.getCompound(f.key).copy();f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            var frozen=f.event();net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(frozen);
            check(frozen.isCanceled(),"real Forge bus failed to cancel frozen block interaction");f.unchanged(before);
            f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());var valid=f.event();net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(valid);
            check(valid.isCanceled()&&StartingMansion.lightsOff(f.level)&&!StartingMansion.storageLocked(f.level,f.cargo),"real bus did not restore valid switch interaction");
        }pass(h,"frozenMansionSwitchPostedOnForgeBusHasNoSideEffects");
    }

}
