package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.InteractionTransformTestAccess;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class MovingStorageGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final net.minecraft.world.level.block.state.BlockState old;
        final net.minecraftforge.common.util.FakePlayer player;
        final TrainStorageBlockEntity box;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();pos=helper.absolutePos(new BlockPos(1,3,1));old=level.getBlockState(pos);
            level.setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),18);box=(TrainStorageBlockEntity)level.getBlockEntity(pos);
            check(box!=null,"missing fixture container");
            var cargo=new ItemStack(Items.DIAMOND,7);cargo.setHoverName(net.minecraft.network.chat.Component.literal("saved moving cargo"));box.setItem(0,cargo);
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_moving_cargo"));
        }
        void eye(double x,double y,double z){player.setPos(x,y-player.getEyeHeight(),z);}
        @Override public void close(){player.discard();box.clearContent();level.setBlock(pos,old,18);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void movingStorageMenuRevokesOldReachWithoutLosingCargo(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            access.ship.transform.matrix.translation(1000,0,0);f.eye(f.pos.getX()+1000.5,f.pos.getY()+.5,f.pos.getZ()+.5);
            var menu=f.box.createMenu(1,f.player.getInventory(),f.player);check(menu!=null&&menu.stillValid(f.player),"near transformed storage cannot open");
            var before=f.box.saveWithoutMetadata();
            access.ship.transform.matrix.translation(1100,0,0);check(!menu.stillValid(f.player)&&!f.box.canOpen(f.player),"old ship position retained container access");
            check(before.equals(f.box.saveWithoutMetadata()),"reach revocation modified cargo");
            f.eye(f.pos.getX()+1100.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(menu.stillValid(f.player),"current ship position cannot access cargo");
            access.ship=null;check(!menu.stillValid(f.player),"absent transform kept remote menu valid");
            check(before.equals(f.box.saveWithoutMetadata()),"missing transform modified cargo");
        }pass(helper,"movingStorageMenuRevokesOldReachWithoutLosingCargo");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void storageHandlerSetterOwnsCopyOfIncomingStack(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var handler=f.box.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(()->new IllegalStateException("missing storage handler"));
            var incoming=new ItemStack(Items.EMERALD,9);incoming.setHoverName(net.minecraft.network.chat.Component.literal("owned setter cargo"));
            var expected=incoming.copy();((net.minecraftforge.items.IItemHandlerModifiable)handler).setStackInSlot(1,incoming);
            incoming.setCount(1);incoming.setHoverName(net.minecraft.network.chat.Component.literal("caller changed stack"));
            check(ItemStack.matches(f.box.getItem(1),expected),"external stack reference changed stored setter cargo");
            var restored=new TrainStorageBlockEntity(f.pos,f.level.getBlockState(f.pos));restored.load(f.box.saveWithoutMetadata());
            check(ItemStack.matches(restored.getItem(1),expected),"owned setter cargo changed on NBT roundtrip");
        }pass(helper,"storageHandlerSetterOwnsCopyOfIncomingStack");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void replacedStorageRevokesOldMenuAndRetainedHandler(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.eye(f.pos.getX()+.5,f.pos.getY()+.5,f.pos.getZ()+.5);
            var menu=f.box.createMenu(1,f.player.getInventory(),f.player);check(menu!=null&&menu.stillValid(f.player),"fixture menu failed");
            var handler=f.box.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(()->new IllegalStateException("missing handler"));
            f.box.clearContent();f.level.removeBlockEntity(f.pos);
            var replacement=new TrainStorageBlockEntity(f.pos,f.level.getBlockState(f.pos));f.level.setBlockEntity(replacement);
            replacement.setItem(0,new ItemStack(Items.GOLD_INGOT,11));
            check(!menu.stillValid(f.player)&&!f.box.canOpen(f.player),"stale same-position container menu remained valid");
            check(handler.extractItem(0,1,false).isEmpty(),"old retained handler extracted from replaced box");
            ((net.minecraftforge.items.IItemHandlerModifiable)handler).setStackInSlot(0,new ItemStack(Items.COAL,3));
            check(replacement.getItem(0).is(Items.GOLD_INGOT)&&replacement.getItem(0).getCount()==11,"stale setter touched replacement cargo");
            replacement.clearContent();
        }pass(helper,"replacedStorageRevokesOldMenuAndRetainedHandler");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void storageMenuRechecksFreezeSpectatorAndDeathWithoutCargoLoss(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.eye(f.pos.getX()+.5,f.pos.getY()+.5,f.pos.getZ()+.5);var before=f.box.saveWithoutMetadata();
            var menu=f.box.createMenu(1,f.player.getInventory(),f.player);check(menu!=null&&menu.stillValid(f.player),"fixture menu failed");
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            check(!menu.stillValid(f.player),"freeze retained open cargo access");f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
            check(menu.stillValid(f.player),"unfreeze did not restore cargo access");
            f.player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);check(!menu.stillValid(f.player),"spectator retained cargo access");
            f.player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);f.player.setHealth(0);check(!menu.stillValid(f.player),"dead player retained cargo access");
            check(before.equals(f.box.saveWithoutMetadata()),"player access transitions changed cargo");
        }pass(helper,"storageMenuRechecksFreezeSpectatorAndDeathWithoutCargoLoss");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void manualStorageAndWorkbenchRemainAccessibleWithEngineOff(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var old=TrainSavedData.get(f.level);var data=new TrainSavedData();data.setHasTrain(true);data.setShipOrigin(f.pos.getX(),f.pos.getY()-2,f.pos.getZ());data.initializeEngineOff();
            f.level.getDataStorage().set("snowyrails_train",data);
            try{
                f.eye(f.pos.getX()+.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(f.box.canOpen(f.player),"engine-off incorrectly locked manual cargo");
                var work=f.pos.offset(2,0,0);var previous=f.level.getBlockState(work);f.level.setBlock(work,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),18);
                try{
                    var menu=new com.snowyrails.menu.TrainWorkbenchMenu(2,f.player.getInventory(),0,f.level,work);
                    check(menu.stillValid(f.player),"engine-off incorrectly locked manual workbench");
                }finally{f.level.setBlock(work,previous,18);}
                check(!data.isEngineRunning(),"access silently started engine");
            }finally{f.level.getDataStorage().set("snowyrails_train",old);}
        }pass(helper,"manualStorageAndWorkbenchRemainAccessibleWithEngineOff");
    }
}
