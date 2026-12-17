package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainRemovalLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class Ship {
        public boolean held;public int holds;
        public void setStatic(boolean value){held=value;holds++;}
    }
    public static class Assembler {
        public int calls;public boolean fail,decline;
        public boolean deleteShip(net.minecraft.server.level.ServerLevel level,Ship ship,boolean deleteBlocks,boolean extra){
            calls++;check(deleteBlocks&&!extra,"assembly delete flags changed");
            if(fail)throw new IllegalStateException("expected synthetic assembler failure");
            return !decline;
        }
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData old,train=new TrainSavedData();
        final com.snowyrails.world.RouteSavedData route;final CompoundTag routeBefore;
        final com.snowyrails.entity.TrainCatEntity cat;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();old=TrainSavedData.get(level);route=com.snowyrails.world.RouteSavedData.get(level);routeBefore=route.save(new CompoundTag());
            var pos=helper.absolutePos(new BlockPos(1,3,1));train.setHasTrain(true);train.setShipId(7);train.setShipOrigin(25000000,180,25000000);
            train.setCoalTicks(4321);train.setCurrentSpeed(7);train.setThrottleLevel(2);train.setBrakeEngaged(false);
            cat=com.snowyrails.registry.ModEntities.TRAIN_CAT.get().create(level);check(cat!=null,"fixture cat creation failed");cat.setNoAi(true);cat.setBoundToTrain(true);cat.moveTo(pos.getX(),pos.getY(),pos.getZ(),0,0);check(level.addFreshEntity(cat),"fixture cat not added");train.setCatUuid(cat.getUUID());
            level.getDataStorage().set("snowyrails_train",train);
        }
        void retained(){
            check(train.hasTrain()&&train.getShipId()==7&&train.getCoalTicks()==4321&&cat.getUUID().equals(train.getCatUuid())&&!cat.isRemoved(),"failed deletion lost saved identity/fuel/cat");
            check(routeBefore.equals(route.save(new CompoundTag())),"removal changed route progress");
        }
        @Override public void close(){if(!cat.isRemoved())cat.discard();level.getDataStorage().set("snowyrails_train",old);}
    }
    public static class SeatProbe extends com.snowyrails.entity.TrainSeatEntity {
        public SeatProbe(net.minecraft.server.level.ServerLevel level){super(com.snowyrails.registry.ModEntities.TRAIN_SEAT.get(),level);}
        public void anchor(BlockPos pos,long ship){
            var tag=new CompoundTag();tag.putInt("AnchorX",pos.getX());tag.putInt("AnchorY",pos.getY());tag.putInt("AnchorZ",pos.getZ());tag.putLong("ShipId",ship);tag.putBoolean("ShipyardSeat",ship>=0);readAdditionalSaveData(tag);
        }
        public CompoundTag savedAnchor(){var tag=new CompoundTag();addAdditionalSaveData(tag);return tag;}
        public void restore(CompoundTag tag){readAdditionalSaveData(tag);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void seatRemovalOwnershipUsesShipIdentityAndPersistedStaticAnchor(GameTestHelper helper){
        var train=new TrainSavedData();train.setHasTrain(true);train.setShipId(7);train.setShipBounds(10,20,30,12,22,32);
        var seat=new SeatProbe(helper.getLevel());var loaded=new SeatProbe(helper.getLevel());
        try{
            seat.anchor(new BlockPos(1000,1000,1000),7);check(seat.belongsToTrain(train),"matching VS ship lost ownership due to world-space location");
            seat.anchor(new BlockPos(11,21,31),8);check(!seat.belongsToTrain(train),"other VS ship claimed by bounding coordinates");
            train.setShipId(-1);check(!seat.belongsToTrain(train),"VS seat claimed by static train bounds");
            seat.anchor(new BlockPos(11,21,31),-1);loaded.restore(seat.savedAnchor());check(loaded.belongsToTrain(train),"static anchor ownership lost on NBT reload");
            loaded.setPos(10000,10000,10000);check(loaded.belongsToTrain(train),"entity runtime position overrode saved seat anchor");
            loaded.anchor(new BlockPos(13,21,31),-1);check(!loaded.belongsToTrain(train),"outside saved seat anchor claimed");
            train.clearTrain();check(!seat.belongsToTrain(train),"absent train claimed seat");
        }finally{seat.discard();loaded.discard();}
        pass(helper,"seatRemovalOwnershipUsesShipIdentityAndPersistedStaticAnchor");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void staticRemovalDismountsOnlyOwnedSeatAndPreservesOutsideSitter(GameTestHelper helper){
        var level=helper.getLevel();var origin=helper.absolutePos(new BlockPos(3,3,3));var outside=origin.offset(8,0,0);
        var old=TrainSavedData.get(level);var insideState=level.getBlockState(origin);var outsideState=level.getBlockState(outside);
        var train=new TrainSavedData();train.setHasTrain(true);train.setShipOrigin(origin.getX(),origin.getY(),origin.getZ());
        train.setShipBounds(origin.getX(),origin.getY(),origin.getZ(),origin.getX(),origin.getY(),origin.getZ());train.setTrackBounds(origin.getX(),origin.getY()-1,origin.getZ(),origin.getZ());
        var first=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_owned_seat"));
        var second=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_outside_seat"));
        com.snowyrails.entity.TrainSeatEntity insideSeat=null,outsideSeat=null;
        level.getDataStorage().set("snowyrails_train",train);
        try{
            level.setBlock(origin,com.snowyrails.registry.ModBlocks.TRAIN_CHAIR.get().defaultBlockState(),18);
            level.setBlock(outside,com.snowyrails.registry.ModBlocks.TRAIN_CHAIR.get().defaultBlockState(),18);
            first.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);second.setPos(outside.getX()+.5,outside.getY(),outside.getZ()+.5);
            level.addNewPlayer(first);level.addNewPlayer(second);
            com.snowyrails.entity.TrainSeatEntity.trySit(level,origin,net.minecraft.core.Direction.NORTH,first,.24,.04);
            com.snowyrails.entity.TrainSeatEntity.trySit(level,outside,net.minecraft.core.Direction.NORTH,second,.24,.04);
            check(first.getVehicle() instanceof com.snowyrails.entity.TrainSeatEntity&&second.getVehicle() instanceof com.snowyrails.entity.TrainSeatEntity,"fixture sit failed");
            insideSeat=(com.snowyrails.entity.TrainSeatEntity)first.getVehicle();outsideSeat=(com.snowyrails.entity.TrainSeatEntity)second.getVehicle();
            check(insideSeat.belongsToTrain(train)&&!outsideSeat.belongsToTrain(train),"seat ownership incorrect");
            TrainBuilder.removeExistingTrain(level);
            check(!first.isPassenger()&&insideSeat.isRemoved(),"owned train passenger not dismounted");
            check(second.getVehicle()==outsideSeat&&!outsideSeat.isRemoved()&&level.getBlockState(outside).is(com.snowyrails.registry.ModBlocks.TRAIN_CHAIR.get()),"unrelated chair passenger was dismounted/deleted");
        }finally{
            first.stopRiding();second.stopRiding();if(insideSeat!=null)insideSeat.discard();if(outsideSeat!=null)outsideSeat.discard();
            level.removePlayerImmediately(first,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);level.removePlayerImmediately(second,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.setBlock(origin,insideState,18);level.setBlock(outside,outsideState,18);level.getDataStorage().set("snowyrails_train",old);
        }
        pass(helper,"staticRemovalDismountsOnlyOwnedSeatAndPreservesOutsideSitter");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void staticRemovalPreservesExistingRailStateAndDoesNotRebuildSurroundings(GameTestHelper helper){
        var level=helper.getLevel();var origin=helper.absolutePos(new BlockPos(3,3,3));var old=TrainSavedData.get(level);
        var train=new TrainSavedData();train.setHasTrain(true);train.setShipOrigin(origin.getX(),origin.getY(),origin.getZ());
        train.setShipBounds(origin.getX()-2,origin.getY(),origin.getZ(),origin.getX()+2,origin.getY(),origin.getZ());
        train.setTrackBounds(origin.getX(),origin.getY()-1,origin.getZ()-10,origin.getZ()+10);
        var before=new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        for(int x=-6;x<=6;x++)for(int y=-2;y<=1;y++)before.put(origin.offset(x,y,0),level.getBlockState(origin.offset(x,y,0)));
        var custom=origin.offset(-2,0,0);var gap=origin.offset(2,0,0);var outside=origin.offset(4,-1,0);
        var rail=net.minecraft.world.level.block.Blocks.POWERED_RAIL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.PoweredRailBlock.SHAPE,net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH)
                .setValue(net.minecraft.world.level.block.PoweredRailBlock.POWERED,true);
        try{
            level.setBlock(custom.below(),net.minecraft.world.level.block.Blocks.COPPER_BLOCK.defaultBlockState(),18);level.setBlock(custom,rail,18);
            level.setBlock(gap.below(),net.minecraft.world.level.block.Blocks.GRAVEL.defaultBlockState(),18);level.setBlock(gap,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(),18);
            level.setBlock(origin,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(),18);
            level.setBlock(outside,net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState(),18);
            // PoweredRailBlock.onPlace may reconcile POWERED before the operation under test.
            var installedRail=level.getBlockState(custom);
            check(installedRail.is(net.minecraft.world.level.block.Blocks.POWERED_RAIL)
                    &&installedRail.getValue(net.minecraft.world.level.block.PoweredRailBlock.SHAPE)==net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH,"fixture custom rail not installed");
            level.getDataStorage().set("snowyrails_train",train);TrainBuilder.removeExistingTrain(level);
            check(!train.hasTrain()&&level.getBlockState(origin).isAir(),"fixture train removal failed");
            check(level.getBlockState(custom).equals(installedRail)&&level.getBlockState(custom.below()).is(net.minecraft.world.level.block.Blocks.COPPER_BLOCK),"removal replaced custom rail/state/bed");
            check(level.getBlockState(gap).is(net.minecraft.world.level.block.Blocks.RAIL),"removed blueprint did not heal authored-bed rail gap");
            check(level.getBlockState(outside).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK),"removal rebuilt track shoulders outside blueprint");
        }finally{for(var entry:before.entrySet())level.setBlock(entry.getKey(),entry.getValue(),18);level.getDataStorage().set("snowyrails_train",old);}
        pass(helper,"staticRemovalPreservesExistingRailStateAndDoesNotRebuildSurroundings");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void vsDeleteFailureRetainsTrainAndCatWhileParkingControls(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var ship=new Ship();bridge.ships.ship=ship;bridge.ships.failDelete=true;
            boolean refused=false;try{TrainBuilder.removeExistingTrain(f.level);}catch(IllegalStateException expected){refused=true;}
            check(refused&&bridge.ships.deleteCalls==1,"failed delete not surfaced or retried");f.retained();
            check(ship.held&&f.train.getCurrentSpeed()==0&&f.train.getThrottleLevel()==0&&f.train.isBrakeEngaged(),"failed delete left commanded motion");
            bridge.ships.failDelete=false;TrainBuilder.removeExistingTrain(f.level);
            check(bridge.ships.deleteCalls==2&&!f.train.hasTrain()&&f.cat.isRemoved(),"acknowledged retry did not finish cleanup");
        }pass(helper,"vsDeleteFailureRetainsTrainAndCatWhileParkingControls");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void missingVsLookupRefusesBeforeSavedStateOrCatChanges(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var before=f.train.save(new CompoundTag());boolean refused=false;
            try{TrainBuilder.removeExistingTrain(f.level);}catch(IllegalStateException expected){refused=true;}
            check(refused&&bridge.ships.deleteCalls==0&&before.equals(f.train.save(new CompoundTag())),"missing lookup erased/parked save before deletion preflight");f.retained();
        }pass(helper,"missingVsLookupRefusesBeforeSavedStateOrCatChanges");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void vsDeleteDeclineCannotPermitTrainRespawn(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            bridge.ships.ship=new Ship();bridge.ships.declineDelete=true;
            boolean refused=false;var pos=helper.absolutePos(new BlockPos(1,3,1));
            try{TrainBuilder.spawnTrain(f.level,pos.getX(),pos.getY()-1,pos.getZ());}catch(IllegalStateException expected){refused=true;}
            check(refused&&bridge.ships.deleteCalls==1,"respawn proceeded after delete decline");f.retained();
        }pass(helper,"vsDeleteDeclineCannotPermitTrainRespawn");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deleteExceptionAfterExternalMutationDoesNotForgetOrRetry(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            bridge.ships.ship=new Ship();bridge.ships.failAfterDelete=true;boolean refused=false;
            try{TrainBuilder.removeExistingTrain(f.level);}catch(IllegalStateException expected){refused=true;}
            check(refused&&bridge.ships.deleteCalls==1&&bridge.ships.ship==null,"side-effect exception retried deletion or fixture failed");f.retained();
            refused=false;try{TrainBuilder.removeExistingTrain(f.level);}catch(IllegalStateException expected){refused=true;}
            check(refused&&bridge.ships.deleteCalls==1,"missing ship after uncertain delete was treated as successful retry");
        }pass(helper,"deleteExceptionAfterExternalMutationDoesNotForgetOrRetry");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void assemblerDeleteReportsDeclineFailureAndAcknowledgement(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            bridge.ships.ship=new Ship();var assembler=new Assembler();
            bridge.assembler(assembler,Assembler.class.getMethod("deleteShip",net.minecraft.server.level.ServerLevel.class,Ship.class,boolean.class,boolean.class));
            assembler.decline=true;check(!ValkyrienSkiesBridge.deleteShip(f.level,7),"assembler decline reported success");
            assembler.decline=false;assembler.fail=true;check(!ValkyrienSkiesBridge.deleteShip(f.level,7),"assembler failure reported success");
            assembler.fail=false;check(ValkyrienSkiesBridge.deleteShip(f.level,7),"assembler acknowledgement rejected");
            check(assembler.calls==3&&bridge.ships.deleteCalls==0,"assembler dispatch retried another delete path");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(helper,"assemblerDeleteReportsDeclineFailureAndAcknowledgement");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void invalidNewPlacementCannotRemoveExistingTrainOrResetRoute(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            bridge.ships.ship=new Ship();var before=f.train.save(new CompoundTag());
            for(int[] target:new int[][]{{Integer.MAX_VALUE,100,0},{0,Integer.MAX_VALUE,0},{0,100,Integer.MIN_VALUE},{0,f.level.getMaxBuildHeight()-1,0},{0,f.level.getMinBuildHeight()-1,0}}){
                boolean refused=false;try{TrainBuilder.spawnTrain(f.level,target[0],target[1],target[2]);}catch(IllegalStateException expected){refused=true;}
                check(refused&&bridge.ships.deleteCalls==0&&before.equals(f.train.save(new CompoundTag())),"invalid target removed/modified previous train");f.retained();
            }
        }pass(helper,"invalidNewPlacementCannotRemoveExistingTrainOrResetRoute");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void unloadedStaticRemovalRefusesWithoutLoadingOrClearingSavedTrain(GameTestHelper helper){
        var level=helper.getLevel();var old=TrainSavedData.get(level);var train=new TrainSavedData();int x=25000000,z=25000000;
        train.setHasTrain(true);train.setShipOrigin(x,180,z);train.setShipBounds(x,180,z,x,180,z);train.setTrackBounds(x,179,z,z);level.getDataStorage().set("snowyrails_train",train);
        var before=train.save(new CompoundTag());var pos=new BlockPos(x,180,z);
        try{
            check(!level.isLoaded(pos),"fixture unexpectedly loaded");boolean refused=false;
            try{TrainBuilder.removeExistingTrain(level);}catch(IllegalStateException expected){refused=true;}
            check(refused&&!level.isLoaded(pos)&&before.equals(train.save(new CompoundTag())),"unloaded static removal loaded chunk or forgot skipped blocks");
        }finally{level.getDataStorage().set("snowyrails_train",old);}
        pass(helper,"unloadedStaticRemovalRefusesWithoutLoadingOrClearingSavedTrain");
    }
}
