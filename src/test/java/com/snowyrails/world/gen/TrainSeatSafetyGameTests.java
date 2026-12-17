package com.snowyrails.world.gen;

import com.snowyrails.entity.TrainSeatEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainSeatSafetyGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class SeatProbe extends TrainSeatEntity {
        SeatProbe(net.minecraft.server.level.ServerLevel l){super(ModEntities.TRAIN_SEAT.get(),l);}
        void anchor(BlockPos pos,long ship,boolean yard,Direction facing,double y,double nudge){
            var tag=new CompoundTag();tag.putInt("AnchorX",pos.getX());tag.putInt("AnchorY",pos.getY());tag.putInt("AnchorZ",pos.getZ());
            tag.putLong("ShipId",ship);tag.putBoolean("ShipyardSeat",yard);tag.putString("Facing",facing.getName());tag.putDouble("YOffset",y);tag.putDouble("ForwardNudge",nudge);readAdditionalSaveData(tag);
        }
        CompoundTag saved(){var tag=new CompoundTag();addAdditionalSaveData(tag);return tag;}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final TrainSavedData old;final net.minecraft.world.level.block.state.BlockState before;
        final net.minecraftforge.common.util.FakePlayer player;
        final java.lang.reflect.Field available;final boolean oldAvailable;
        Fixture(GameTestHelper h){
            level=h.getLevel();pos=h.absolutePos(new BlockPos(3,3,3));old=TrainSavedData.get(level);before=level.getBlockState(pos);
            level.getDataStorage().set("snowyrails_train",new TrainSavedData());
            try{available=ValkyrienSkiesBridge.class.getDeclaredField("available");available.setAccessible(true);oldAvailable=available.getBoolean(null);available.setBoolean(null,false);}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            level.setBlock(pos,ModBlocks.TRAIN_CHAIR.get().defaultBlockState(),18);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_seat_safety"));
            player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);level.addNewPlayer(player);
        }
        void sit(){TrainSeatEntity.trySit(level,pos,Direction.NORTH,player,.24,.04);}
        public void close(){
            var vehicle=player.getVehicle();player.stopRiding();if(vehicle instanceof TrainSeatEntity)vehicle.discard();
            level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.setBlock(pos,before,18);level.getDataStorage().set("snowyrails_train",old);
            try{available.setBoolean(null,oldAvailable);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void seatAdmissionRejectsRemoteDeadAndStaleBlock(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.player.setPos(f.pos.getX()+100,f.pos.getY(),f.pos.getZ());f.sit();check(!f.player.isPassenger(),"remote chair mounted player");
            f.player.setPos(f.pos.getX()+.5,f.pos.getY(),f.pos.getZ()+.5);
            f.level.setBlock(f.pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),18);f.sit();check(!f.player.isPassenger(),"stale chair mounted player");
            f.level.setBlock(f.pos,ModBlocks.TRAIN_CHAIR.get().defaultBlockState(),18);f.player.setHealth(0);f.sit();check(!f.player.isPassenger(),"dead player mounted chair");
        }pass(helper,"seatAdmissionRejectsRemoteDeadAndStaleBlock");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void seatAdmissionPreservesExistingMountAndUsesLiveFacing(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.level.setBlock(f.pos,ModBlocks.TRAIN_CHAIR.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,Direction.EAST),18);
            f.sit();check(f.player.getVehicle() instanceof TrainSeatEntity,"nearby live chair could not mount");
            var owned=(TrainSeatEntity)f.player.getVehicle();check(f.player.getYRot()==Direction.EAST.toYRot(),"stale caller facing overrode live block");
            TrainSeatEntity.trySit(f.level,f.pos.offset(1,0,0),Direction.NORTH,f.player,.24,.04);
            check(f.player.getVehicle()==owned&&!owned.isRemoved(),"second chair request stole existing mount");
        }pass(helper,"seatAdmissionPreservesExistingMountAndUsesLiveFacing");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void corruptSeatOffsetsCannotMountAndReloadRepairsThem(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,Double.MAX_VALUE}){
                TrainSeatEntity.trySit(f.level,f.pos,Direction.NORTH,f.player,invalid,.04);check(!f.player.isPassenger(),"invalid seat height mounted player");
                TrainSeatEntity.trySit(f.level,f.pos,Direction.NORTH,f.player,.24,invalid);check(!f.player.isPassenger(),"invalid seat nudge mounted player");
                var seat=new SeatProbe(f.level);
                try{seat.anchor(f.pos,-1,false,Direction.NORTH,invalid,invalid);var tag=seat.saved();check(tag.getDouble("YOffset")==.24&&tag.getDouble("ForwardNudge")==.04,"corrupt offsets survived NBT load");}
                finally{seat.discard();}
            }
        }pass(helper,"corruptSeatOffsetsCannotMountAndReloadRepairsThem");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void shipSeatDismountDoesNotReturnRawAnchorOnTransformFailure(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;
            var seat=new SeatProbe(f.level);seat.anchor(f.pos,7,false,Direction.NORTH,.24,.04);seat.setPos(1000,180,1000);
            try{
                ship.fail=true;check(seat.getDismountLocationForPassenger(f.player).equals(f.player.position()),"failed transform returned raw seat anchor");
                ship.fail=false;ship.transform.matrix.set(Double.NaN,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1);
                check(seat.getDismountLocationForPassenger(f.player).equals(f.player.position()),"nonfinite transform produced invalid dismount");
            }finally{seat.discard();}
        }pass(helper,"shipSeatDismountDoesNotReturnRawAnchorOnTransformFailure");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void seatDismountSearchDoesNotLoadAdjacentChunk(GameTestHelper helper){
        var level=helper.getLevel();var pos=new BlockPos(23000015,180,23000008);level.getChunk(pos.getX()>>4,pos.getZ()>>4);
        var adjacent=pos.east();check(!level.isLoaded(adjacent),"fixture adjacent chunk unexpectedly loaded");
        var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_seat_edge"));
        var seat=new SeatProbe(level);seat.anchor(pos,-1,false,Direction.EAST,.24,.04);seat.setPos(pos.getX()+.5,pos.getY()+.24,pos.getZ()+.5);
        try{seat.getDismountLocationForPassenger(player);check(!level.isLoaded(adjacent),"dismount search loaded adjacent chunk");}
        finally{seat.discard();player.discard();}
        pass(helper,"seatDismountSearchDoesNotLoadAdjacentChunk");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenOrSpectatingPlayerCannotMountSeat(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            f.sit();check(!f.player.isPassenger(),"frozen player mounted chair");f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
            f.player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);f.sit();check(!f.player.isPassenger(),"spectator mounted chair");
            f.player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);f.sit();check(f.player.isPassenger(),"cleared incapacitation did not restore seating");
        }pass(helper,"frozenOrSpectatingPlayerCannotMountSeat");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void failedShipTransformCannotCreateSeatOrMountPlayer(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var train=TrainSavedData.get(f.level);train.setHasTrain(true);train.setShipId(7);
            train.setShipBounds(f.pos.getX(),f.pos.getY(),f.pos.getZ(),f.pos.getX(),f.pos.getY(),f.pos.getZ());
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;
            var area=net.minecraft.world.phys.AABB.ofSize(net.minecraft.world.phys.Vec3.atCenterOf(f.pos),3,3,3);
            int before=f.level.getEntitiesOfClass(TrainSeatEntity.class,area).size();
            ship.fail=true;f.sit();check(!f.player.isPassenger()&&f.level.getEntitiesOfClass(TrainSeatEntity.class,area).size()==before,"failed transform created seat or mounted player");
            ship.fail=false;ship.transform.matrix.identity();f.sit();check(f.player.isPassenger(),"recovered finite transform did not restore seating");
        }pass(helper,"failedShipTransformCannotCreateSeatOrMountPlayer");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void legacySeatTickPreservesLastPositionUntilTransformRecovers(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;
            var seat=new SeatProbe(f.level);seat.anchor(f.pos,7,false,Direction.NORTH,.24,.04);seat.setPos(1000,180,1000);
            try{
                check(f.player.startRiding(seat,true),"fixture failed to mount legacy seat");var before=seat.position();
                ship.fail=true;seat.tick();check(!seat.isRemoved()&&seat.position().equals(before)&&f.player.getVehicle()==seat,"failed transform moved/discarded legacy seat");
                ship.fail=false;ship.transform.matrix.identity().translate(1000,0,1000);seat.tick();
                check(Math.abs(seat.getX()-(f.pos.getX()+1000.5))<1e-8&&Math.abs(seat.getZ()-(f.pos.getZ()+1000.46))<1e-8,"legacy seat did not follow recovered finite transform");
            }finally{f.player.stopRiding();seat.discard();}
        }pass(helper,"legacySeatTickPreservesLastPositionUntilTransformRecovers");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void missingBridgeCannotMountSavedShipChairAsStatic(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var train=TrainSavedData.get(f.level);train.setHasTrain(true);train.setShipId(7);train.setCoalTicks(4321);
            train.setShipBounds(f.pos.getX(),f.pos.getY(),f.pos.getZ(),f.pos.getX(),f.pos.getY(),f.pos.getZ());
            var before=train.save(new CompoundTag());f.sit();
            check(!f.player.isPassenger()&&before.equals(train.save(new CompoundTag())),"missing bridge mounted saved ship as static or changed save");
        }pass(helper,"missingBridgeCannotMountSavedShipChairAsStatic");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cancelledSeatJoinOrMountLeavesNoEmptyEntityOrRotation(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var area=net.minecraft.world.phys.AABB.ofSize(net.minecraft.world.phys.Vec3.atCenterOf(f.pos),3,3,3);
            int before=f.level.getEntitiesOfClass(TrainSeatEntity.class,area).size();f.player.setYRot(37);
            java.util.function.Consumer<net.minecraftforge.event.entity.EntityJoinLevelEvent> denyJoin=event->{if(event.getEntity() instanceof TrainSeatEntity&&event.getLevel()==f.level)event.setCanceled(true);};
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,denyJoin);
            try{f.sit();check(!f.player.isPassenger()&&f.player.getYRot()==37,"cancelled seat spawn mounted/rotated player");}
            finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(denyJoin);}
            java.util.function.Consumer<net.minecraftforge.event.entity.EntityMountEvent> denyMount=event->{if(event.isMounting()&&event.getEntityMounting()==f.player)event.setCanceled(true);};
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,denyMount);
            try{f.sit();check(!f.player.isPassenger()&&f.player.getYRot()==37,"cancelled mount rotated/mounted player");}
            finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(denyMount);}
            check(f.level.getEntitiesOfClass(TrainSeatEntity.class,area).size()==before,"cancelled seating left leaked empty seat");
            f.sit();check(f.player.isPassenger(),"seating failed after veto listener removed");
        }pass(helper,"cancelledSeatJoinOrMountLeavesNoEmptyEntityOrRotation");
    }

}
