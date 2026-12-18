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
public class TrainPositionCommandGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Seat extends com.snowyrails.entity.TrainSeatEntity {
        Seat(net.minecraft.server.level.ServerLevel l){super(com.snowyrails.registry.ModEntities.TRAIN_SEAT.get(),l);var tag=new CompoundTag();tag.putLong("ShipId",7);readAdditionalSaveData(tag);}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData old,train=new TrainSavedData();
        final net.minecraftforge.common.util.FakePlayer player;Seat seat;
        Fixture(GameTestHelper h){
            level=h.getLevel();old=TrainSavedData.get(level);var pos=h.absolutePos(new BlockPos(2,3,2));train.setHasTrain(true);train.setShipId(7);train.setShipOrigin(pos.getX(),pos.getY(),pos.getZ());train.setCoalTicks(4321);
            level.getDataStorage().set("snowyrails_train",train);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_position_cmd"));player.setPos(pos.getX(),pos.getY(),pos.getZ());level.addNewPlayer(player);
        }
        void sit(){seat=new Seat(level);seat.setPos(player.getX(),player.getY(),player.getZ());check(level.addFreshEntity(seat)&&player.startRiding(seat,true),"fixture mount failed");}
        int command(String name){
            try{return level.getServer().getCommands().getDispatcher().execute("snowyrails train "+name,player.createCommandSourceStack().withPermission(2));}
            catch(com.mojang.brigadier.exceptions.CommandSyntaxException e){throw new IllegalStateException(e);}
        }
        public void close(){player.stopRiding();if(seat!=null)seat.discard();level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);level.getDataStorage().set("snowyrails_train",old);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainTeleportCommandRefusesMissingFailedAndNonfiniteTransform(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var before=f.player.position();var save=f.train.save(new CompoundTag());
            check(f.command("tp")==0&&f.player.position().equals(before),"missing ship command teleported player");
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;ship.fail=true;
            check(f.command("tp")==0&&f.player.position().equals(before),"failed transform command teleported player");
            ship.fail=false;ship.transform.matrix.identity().translate(Double.NaN,0,0);
            check(f.command("tp")==0&&f.player.position().equals(before)&&save.equals(f.train.save(new CompoundTag())),"nonfinite transform command teleported or mutated train");
            ship.transform.matrix.identity();check(f.command("tp")==1,"recovered transform still refused teleport");
        }pass(helper,"trainTeleportCommandRefusesMissingFailedAndNonfiniteTransform");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainSyncFailurePreservesShipSeatBeforeAnyDismount(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            f.sit();var before=f.player.position();
            check(f.command("sync")==0&&f.player.getVehicle()==f.seat&&!f.seat.isRemoved()&&f.player.position().equals(before),"unresolved sync dismounted/deleted/teleported player");
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;ship.fail=true;
            check(f.command("sync")==0&&f.player.getVehicle()==f.seat&&!f.seat.isRemoved(),"failed-transform sync mutated seat");
            ship.fail=false;ship.transform.matrix.identity();check(f.command("sync")==1&&!f.player.isPassenger()&&f.seat.isRemoved(),"recovered sync did not complete dismount");
        }pass(helper,"trainSyncFailurePreservesShipSeatBeforeAnyDismount");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void staticTrainTeleportStillWorksWithoutVsBridge(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            f.train.setShipId(-1);var field=ValkyrienSkiesBridge.class.getDeclaredField("available");field.setAccessible(true);field.setBoolean(null,false);
            check(f.command("tp")==1,"static cab teleport refused without optional bridge");
            var expected=TrainManager.localToWorldIfResolved(f.level,f.train,TrainConstants.CAB_TP_X,TrainConstants.CAB_TP_Y,TrainConstants.CAB_TP_Z);
            check(expected!=null&&Double.isFinite(expected.x),"static cab position unavailable");
            f.train.clearTrain();check(f.command("tp")==0,"absent train teleported player");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(helper,"staticTrainTeleportStillWorksWithoutVsBridge");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainSyncRespectsForgeDismountVetoWithoutDiscardingSeat(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            bridge.ships.ship=new InteractionTransformTestAccess.Ship();f.sit();var before=f.player.position();
            java.util.function.Consumer<net.minecraftforge.event.entity.EntityMountEvent> veto=event->{if(!event.isMounting()&&event.getEntityMounting()==f.player)event.setCanceled(true);};
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,veto);
            try{check(f.command("sync")==0&&f.player.getVehicle()==f.seat&&!f.seat.isRemoved()&&f.player.position().equals(before),"sync ignored dismount veto or discarded occupied seat");}
            finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(veto);}
            check(f.command("sync")==1&&!f.player.isPassenger()&&f.seat.isRemoved(),"sync did not recover after dismount veto removed");
        }pass(helper,"trainSyncRespectsForgeDismountVetoWithoutDiscardingSeat");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainStatusCommandPreservesSavedStateAndPublishedDriveTarget(GameTestHelper h){
        try(var f=new Fixture(h);var bridge=new MissingShipBridgeTestAccess()){
            var ship=new TrainStatusGameTests.Ship();ship.velocity.set(0,0,1);bridge.ships.ship=ship;
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);
            var drive=(NativeDriveState)field.get(null);String dimension=MissingShipBridgeTestAccess.dimension(f.level);
            var target=drive.publish(dimension,7,true,10,20,1);var before=f.train.save(new CompoundTag());var position=f.player.position();
            check(f.command("status")==1,"status command failed");
            check(before.equals(f.train.save(new CompoundTag()))&&drive.target(dimension)==target&&f.player.position().equals(position),"status mutated save, command lease or player");
            check(ship.reads==1,"status repeated velocity API lookup");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        pass(h,"trainStatusCommandPreservesSavedStateAndPublishedDriveTarget");
    }

}
