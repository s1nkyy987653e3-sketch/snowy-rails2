package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.block.*;
import com.snowyrails.network.LeverScrollC2SPacket;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainControlAccessGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData old,data=new TrainSavedData();
        final net.minecraftforge.common.util.FakePlayer player;final BlockPos throttle,brake,key,fire;
        final java.util.Map<BlockPos,net.minecraft.world.level.block.state.BlockState> blocks=new java.util.HashMap<>();
        Fixture(GameTestHelper helper){
            level=helper.getLevel();old=TrainSavedData.get(level);var origin=helper.absolutePos(new BlockPos(1,3,1));
            data.setHasTrain(true);data.setShipOrigin(origin.getX(),origin.getY()-2,origin.getZ()-24);data.setCoalTicks(5000);data.initializeEngineOff();
            level.getDataStorage().set("snowyrails_train",data);
            throttle=data.localToShipBlock(1,2,24);brake=data.localToShipBlock(-1,2,24);key=data.localToShipBlock(2,3,24);fire=data.localToShipBlock(0,2,24);
            put(throttle,ModBlocks.THROTTLE_LEVER.get().defaultBlockState());put(brake,ModBlocks.BRAKE_LEVER.get().defaultBlockState());
            put(key.south(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());put(key,ModBlocks.TRAIN_IGNITION.get().defaultBlockState());
            put(fire,ModBlocks.TRAIN_FIREBOX.get().defaultBlockState());
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_controls"));
            player.setGameMode(GameType.SURVIVAL);near(throttle);
        }
        void put(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){blocks.putIfAbsent(pos,level.getBlockState(pos));level.setBlock(pos,state,18);}
        void near(BlockPos pos){player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);}
        void scroll(BlockPos pos,int delta){LeverScrollC2SPacket.apply(player,new LeverScrollC2SPacket(pos,(byte)delta));}
        @Override public void close(){player.discard();for(var entry:blocks.entrySet())level.setBlock(entry.getKey(),entry.getValue(),18);level.getDataStorage().set("snowyrails_train",old);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenPlayerCannotUseAnyCabControlOrConsumeFuel(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),200));
            f.scroll(f.throttle,1);f.near(f.brake);f.scroll(f.brake,1);f.near(f.key);TrainPower.turnKey(f.level,f.key,f.player);
            check(f.data.getThrottleLevel()==0&&f.data.isBrakeEngaged()&&!f.data.isEngineOn(),"incapacitated player changed controls");
            f.near(f.fire);var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,2);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
            var state=f.level.getBlockState(f.fire);
            state.use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(f.fire),Direction.NORTH,f.fire,false));
            check(stack.getCount()==2&&f.data.getCoalTicks()==5000,"incapacitated player consumed/loaded coal");
            f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());f.near(f.throttle);f.scroll(f.throttle,1);
            check(f.data.getThrottleLevel()==1,"cleared incapacitation did not restore controls");
        }pass(helper,"frozenPlayerCannotUseAnyCabControlOrConsumeFuel");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fireboxUseRechecksReachBeforeConsumingStack(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,2);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
            var state=f.level.getBlockState(f.fire);
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(f.fire),Direction.NORTH,f.fire,false);
            f.player.setPos(f.fire.getX()+100,f.fire.getY(),f.fire.getZ());state.use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            check(stack.getCount()==2&&f.data.getCoalTicks()==5000,"remote firebox consumed coal");
            f.near(f.fire);state.use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            check(stack.getCount()==1&&f.data.getCoalTicks()==6200&&!f.data.isEngineOn(),"nearby refuel failed or auto-ignited engine");
        }pass(helper,"fireboxUseRechecksReachBeforeConsumingStack");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void onlySavedCabLeversCanChangeTrainControls(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.scroll(f.throttle,1);check(f.data.getThrottleLevel()==1,"saved cab throttle rejected");
            var other=f.throttle.offset(0,0,3);f.put(other,ModBlocks.THROTTLE_LEVER.get().defaultBlockState());f.near(other);f.scroll(other,1);
            check(f.data.getThrottleLevel()==1,"foreign throttle changed global train");
            f.put(other,ModBlocks.BRAKE_LEVER.get().defaultBlockState());f.scroll(other,1);check(f.data.isBrakeEngaged(),"foreign brake released train");
            f.near(f.brake);f.scroll(f.brake,1);check(!f.data.isBrakeEngaged(),"saved brake did not release");
            f.scroll(f.brake,-1);check(f.data.isBrakeEngaged(),"saved brake did not engage");
            f.data.clearTrain();f.scroll(f.brake,1);check(f.data.isBrakeEngaged(),"removed train accepted control");
        }pass(helper,"onlySavedCabLeversCanChangeTrainControls");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void directControlCallsRevalidatePlayerReachAndCurrentBlock(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var stale=f.level.getBlockState(f.throttle);
            f.player.setPos(f.throttle.getX()+100,f.throttle.getY(),f.throttle.getZ());
            ThrottleLeverBlock.applyScroll(f.level,f.throttle,stale,f.player,1);check(f.data.getThrottleLevel()==0,"direct call bypassed reach");
            f.near(f.throttle);f.player.setGameMode(GameType.SPECTATOR);f.scroll(f.throttle,1);check(f.data.getThrottleLevel()==0,"spectator changed throttle");
            f.player.setGameMode(GameType.SURVIVAL);f.player.setHealth(0);f.scroll(f.throttle,1);check(f.data.getThrottleLevel()==0,"dead player changed throttle");
            f.player.setHealth(20);f.put(f.throttle,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            ThrottleLeverBlock.applyScroll(f.level,f.throttle,stale,f.player,1);
            check(f.data.getThrottleLevel()==0&&f.level.getBlockState(f.throttle).is(net.minecraft.world.level.block.Blocks.STONE),"stale control state overwrote replacement");
        }pass(helper,"directControlCallsRevalidatePlayerReachAndCurrentBlock");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void controlScrollNormalizesDeltaAndPreservesLiveFacing(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var stale=f.level.getBlockState(f.throttle);f.put(f.throttle,stale.setValue(ThrottleLeverBlock.FACING,Direction.EAST));
            ThrottleLeverBlock.applyScroll(f.level,f.throttle,stale,f.player,Integer.MAX_VALUE);
            check(f.data.getThrottleLevel()==1,"raw delta skipped throttle steps");
            check(f.level.getBlockState(f.throttle).getValue(ThrottleLeverBlock.FACING)==Direction.EAST,"stale caller restored old facing");
            ThrottleLeverBlock.applyScroll(f.level,f.throttle,stale,f.player,0);check(f.data.getThrottleLevel()==1,"zero direction changed throttle");
            f.scroll(f.throttle,-128);check(f.data.getThrottleLevel()==0,"negative packet direction did not normalize");
        }pass(helper,"controlScrollNormalizesDeltaAndPreservesLiveFacing");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void ignitionRequiresLiveNearbyPlayerAndExactCurrentKey(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.player.setPos(f.key.getX()+100,f.key.getY(),f.key.getZ());TrainPower.turnKey(f.level,f.key,f.player);check(!f.data.isEngineOn(),"remote key started engine");
            f.near(f.key);f.player.setGameMode(GameType.SPECTATOR);TrainPower.turnKey(f.level,f.key,f.player);check(!f.data.isEngineOn(),"spectator key started engine");
            f.player.setGameMode(GameType.SURVIVAL);f.player.setHealth(0);TrainPower.turnKey(f.level,f.key,f.player);check(!f.data.isEngineOn(),"dead key started engine");
            f.player.setHealth(20);var state=f.level.getBlockState(f.key);f.put(f.key,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            TrainPower.turnKey(f.level,f.key,f.player);check(!f.data.isEngineOn(),"missing key started engine");
            f.put(f.key,state);TrainPower.turnKey(f.level,f.key,f.player);check(f.data.isEngineRunning()&&f.data.isBrakeEngaged()&&f.data.getThrottleLevel()==0,"valid key did not safely start engine");
            TrainPower.turnKey(f.level,f.key,f.player);check(!f.data.isEngineOn(),"valid key did not stop engine");
        }pass(helper,"ignitionRequiresLiveNearbyPlayerAndExactCurrentKey");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void movedSavedAnchorRevokesOldLeverAndNbtKeepsNewAuthority(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var state=f.level.getBlockState(f.throttle);var newPos=f.throttle.offset(0,0,2);f.put(newPos,state);
            f.data.setShipOrigin(f.data.getShipOriginX(),f.data.getShipOriginY(),f.data.getShipOriginZ()+2);
            f.scroll(f.throttle,1);check(f.data.getThrottleLevel()==0,"old saved anchor retained authority");
            var restored=TrainSavedData.load(f.data.save(new net.minecraft.nbt.CompoundTag()));f.level.getDataStorage().set("snowyrails_train",restored);
            f.near(newPos);f.scroll(newPos,1);check(restored.getThrottleLevel()==1,"restored new anchor lost authority");
        }pass(helper,"movedSavedAnchorRevokesOldLeverAndNbtKeepsNewAuthority");
    }
    private static void fuelUse(Fixture f,net.minecraft.world.item.ItemStack stack,boolean batch,boolean creative){
        f.near(f.fire);f.player.setShiftKeyDown(batch);f.player.getAbilities().instabuild=creative;
        f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
        f.level.getBlockState(f.fire).use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(f.fire),Direction.NORTH,f.fire,false));
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullFireboxDoesNotConsumeFuelOrChangeDriverState(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.data.setCoalTicks(TrainConstants.MAX_COAL_TICKS);f.data.setThrottleLevel(2);f.data.setBrakeEngaged(false);
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,8);var before=f.data.save(new net.minecraft.nbt.CompoundTag());
            fuelUse(f,stack,true,false);
            check(stack.getCount()==8&&before.equals(f.data.save(new net.minecraft.nbt.CompoundTag())),"full firebox spent fuel or changed saved state");
        }pass(h,"fullFireboxDoesNotConsumeFuelOrChangeDriverState");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fireboxUseSupportsEveryRegisteredFuelWithoutAutoIgnition(GameTestHelper h){
        try(var f=new Fixture(h)){
            var items=new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.COAL,net.minecraft.world.item.Items.CHARCOAL,net.minecraft.world.item.Items.COAL_BLOCK,
                    com.snowyrails.registry.ModItems.TRAIN_COAL.get(),com.snowyrails.registry.ModItems.COAL_BRIQUETTE.get(),com.snowyrails.registry.ModItems.YETI_COAL.get()};
            int[] values={TrainConstants.COAL_ITEM_TICKS,TrainConstants.COAL_ITEM_TICKS,TrainConstants.COAL_BLOCK_TICKS,TrainConstants.TRAIN_COAL_TICKS,TrainConstants.COAL_BRIQUETTE_TICKS,6000};
            for(int n=0;n<items.length;n++){
                f.data.setCoalTicks(0);var stack=new net.minecraft.world.item.ItemStack(items[n],3);fuelUse(f,stack,false,false);
                check(stack.getCount()==2&&f.data.getCoalTicks()==values[n]&&!f.data.isEngineOn(),"fuel value/cost or auto-ignition changed");
                check(!f.level.getBlockState(f.fire).getValue(TrainFireboxBlock.LIT),"engine-off refuel lit firebox");
            }
        }pass(h,"fireboxUseSupportsEveryRegisteredFuelWithoutAutoIgnition");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fireboxBatchCutoffPreservesExistingHalfItemPolicy(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.data.setCoalTicks(TrainConstants.MAX_COAL_TICKS-1700);var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,4);
            fuelUse(f,stack,true,false);check(stack.getCount()==3&&f.data.getCoalTicks()==TrainConstants.MAX_COAL_TICKS-500,"batch wasted last sub-half item");
            f.data.setCoalTicks(TrainConstants.MAX_COAL_TICKS-1800);stack.setCount(4);fuelUse(f,stack,true,false);
            check(stack.getCount()==2&&f.data.getCoalTicks()==TrainConstants.MAX_COAL_TICKS,"exact half-item cutoff changed");
        }pass(h,"fireboxBatchCutoffPreservesExistingHalfItemPolicy");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fireboxSinglePartialAndCreativeBatchKeepExistingCosts(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.data.setCoalTicks(TrainConstants.MAX_COAL_TICKS-1);var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,4);
            fuelUse(f,stack,false,false);check(stack.getCount()==3&&f.data.getCoalTicks()==TrainConstants.MAX_COAL_TICKS,"first partial item policy changed");
            f.data.setCoalTicks(0);stack.setCount(64);fuelUse(f,stack,true,true);
            check(stack.getCount()==64&&f.data.getCoalTicks()==TrainConstants.MAX_COAL_TICKS&&!f.data.isEngineOn(),"creative batch spent items or auto-started engine");
        }pass(h,"fireboxSinglePartialAndCreativeBatchKeepExistingCosts");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void staleFireboxUseCannotRefuelReplacedBlock(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.near(f.fire);var stale=f.level.getBlockState(f.fire);f.put(f.fire,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,4);f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
            stale.use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(f.fire),Direction.NORTH,f.fire,false));
            check(stack.getCount()==4&&f.data.getCoalTicks()==5000&&f.level.getBlockState(f.fire).is(net.minecraft.world.level.block.Blocks.STONE),"stale firebox consumed fuel or replaced block");
        }pass(h,"staleFireboxUseCannotRefuelReplacedBlock");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void foreignFireboxInsideTrainBoundsCannotConsumeFuel(GameTestHelper h){
        try(var f=new Fixture(h)){
            var foreign=f.fire.offset(0,0,-2);f.put(foreign,com.snowyrails.registry.ModBlocks.TRAIN_FIREBOX.get().defaultBlockState());f.near(foreign);
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,4);f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
            f.level.getBlockState(foreign).use(f.level,f.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(foreign),Direction.NORTH,foreign,false));
            check(stack.getCount()==4&&f.data.getCoalTicks()==5000,"foreign firebox used global train fuel");
        }pass(h,"foreignFireboxInsideTrainBoundsCannotConsumeFuel");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void leverScrollWirePreservesAllSignedDirectionValues(GameTestHelper h){
        for(int n=Byte.MIN_VALUE;n<=Byte.MAX_VALUE;n++){
            var packet=new LeverScrollC2SPacket(new BlockPos(-30000000,300,30000000),(byte)n);
            var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try{LeverScrollC2SPacket.encode(packet,buf);check(packet.equals(LeverScrollC2SPacket.decode(buf))&&!buf.isReadable(),"lever packet wire changed signed byte/position");}
            finally{buf.release();}
        }pass(h,"leverScrollWirePreservesAllSignedDirectionValues");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void everyLeverDirectionChangesThrottleByAtMostOneStep(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(int n=Byte.MIN_VALUE;n<=Byte.MAX_VALUE;n++){
                f.data.setThrottleLevel(2);f.near(f.throttle);f.scroll(f.throttle,n);
                check(f.data.getThrottleLevel()==2+Integer.signum(n),"raw byte skipped throttle step: "+n);
                check(f.data.getCoalTicks()==5000&&!f.data.isEngineOn(),"scroll spent coal or started engine");
            }
        }pass(h,"everyLeverDirectionChangesThrottleByAtMostOneStep");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void zeroAndRepeatedBrakeScrollPreserveSavedState(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.near(f.brake);var before=f.data.save(new net.minecraft.nbt.CompoundTag());
            f.scroll(f.brake,0);f.scroll(f.brake,-128);f.scroll(f.brake,-1);
            check(before.equals(f.data.save(new net.minecraft.nbt.CompoundTag())),"zero/repeated brake-on changed saved train");
            f.scroll(f.brake,127);check(!f.data.isBrakeEngaged(),"positive extreme did not release brake");before=f.data.save(new net.minecraft.nbt.CompoundTag());
            f.scroll(f.brake,1);f.scroll(f.brake,0);f.scroll(f.brake,127);
            check(before.equals(f.data.save(new net.minecraft.nbt.CompoundTag())),"repeated brake-off changed saved train");
        }pass(h,"zeroAndRepeatedBrakeScrollPreserveSavedState");
    }

}
