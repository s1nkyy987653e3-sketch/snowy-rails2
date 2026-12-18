package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.train.vs.InteractionTransformTestAccess;
import com.snowyrails.network.LeverScrollC2SPacket;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class ShipInteractionReachGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final net.minecraftforge.common.util.FakePlayer player;
        Fixture(GameTestHelper helper){
            level=helper.getLevel();pos=helper.absolutePos(new BlockPos(1,3,1));
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_ship_reach"));
        }
        void eye(double x,double y,double z){player.setPos(x,y-player.getEyeHeight(),z);}
        boolean reach(double height,double squared){return ShipInteractionReach.canReach(player,level,pos,height,squared);}
        @Override public void close(){player.discard();}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void transformedWorkbenchMenuRevalidatesMovementOwnerAndBlock(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            var old=f.level.getBlockState(f.pos);
            f.level.setBlock(f.pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),18);
            try{
                var menu=new com.snowyrails.menu.TrainWorkbenchMenu(1,f.player.getInventory(),0,f.level,f.pos);
                access.ship.transform.matrix.translation(1000,0,0);f.eye(f.pos.getX()+1000.5,f.pos.getY()+.5,f.pos.getZ()+.5);
                check(menu.stillValid(f.player),"near transformed workbench menu rejected");
                access.ship.transform.matrix.translation(1100,0,0);check(!menu.stillValid(f.player),"menu remained valid at old ship position");
                f.eye(f.pos.getX()+1100.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(menu.stillValid(f.player),"moving menu did not validate updated ship position");
                var foreign=new net.minecraftforge.common.util.FakePlayer(f.level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_foreign_reach"));
                try{foreign.setPos(f.player.getX(),f.player.getY(),f.player.getZ());check(!menu.stillValid(foreign),"transformed proximity bypassed menu owner");}finally{foreign.discard();}
                f.level.setBlock(f.pos,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),18);
                check(!menu.stillValid(f.player),"transformed proximity bypassed replaced workbench block");
            }finally{f.level.setBlock(f.pos,old,18);}
        }pass(helper,"transformedWorkbenchMenuRevalidatesMovementOwnerAndBlock");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void unloadedInteractionSourceNeverInvokesTransformOrLoadsChunk(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var distant=new BlockPos(25000000,180,25000000);
            check(!f.level.isLoaded(distant),"fixture source unexpectedly loaded");
            try(var access=new InteractionTransformTestAccess(distant)){
                access.ship.transform.matrix.translation(f.pos.getX()-distant.getX(),f.pos.getY()-distant.getY(),f.pos.getZ()-distant.getZ());
                f.eye(f.pos.getX()+.5,f.pos.getY()+.5,f.pos.getZ()+.5);
                check(!ShipInteractionReach.canReach(f.player,f.level,distant,.5,49),"unloaded source used synthetic nearby transform");
                check(access.lookups==0&&!f.level.isLoaded(distant),"reach resolved/loaded distant source");
            }
        }pass(helper,"unloadedInteractionSourceNeverInvokesTransformOrLoadsChunk");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void transformedInteractionUsesRequestedHeightAtExactReachBoundary(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            access.ship.transform.matrix.translation(1000,30,0);
            double x=f.pos.getX()+1000.5,y=f.pos.getY()+30,z=f.pos.getZ()+.5;
            f.eye(x,y+.5+7,z);
            check(f.reach(.5,49),"control-height boundary rejected using another device centre");
            check(!f.reach(.35,49),"radio-height target incorrectly reused control centre");
            f.eye(x,y+.5+7.001,z);check(!f.reach(.5,49),"out-of-range transformed target accepted");
            check(access.lookups>=3,"production reflective transform path was not exercised");
        }pass(helper,"transformedInteractionUsesRequestedHeightAtExactReachBoundary");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void transformedInteractionRevokesOldWorldPositionAfterShipMoves(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            access.ship.transform.matrix.translation(1000,0,0);f.eye(f.pos.getX()+1000.5,f.pos.getY()+.5,f.pos.getZ()+.5);
            check(f.reach(.5,49),"near transformed source rejected");
            access.ship.transform.matrix.translation(1100,0,0);check(!f.reach(.5,49),"stale world position retained reach after movement");
            f.eye(f.pos.getX()+1100.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(f.reach(.5,49),"new transformed source position rejected");
            access.ship=null;check(!f.reach(.5,49),"missing transform retained previous world-space reach");
        }pass(helper,"transformedInteractionRevokesOldWorldPositionAfterShipMoves");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void transformedInteractionRejectsBrokenNonfiniteAndInvalidInputs(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            access.ship.transform.matrix.translation(1000,0,0);f.eye(f.pos.getX()+1000.5,f.pos.getY()+.5,f.pos.getZ()+.5);
            check(f.reach(.5,49),"fixture transformed reach failed");
            access.ship.fail=true;check(!f.reach(.5,49),"throwing transform permitted remote use");access.ship.fail=false;
            access.ship.transform.matrix.translation(Double.NaN,0,0);check(!f.reach(.5,49),"NaN transform permitted reach");
            access.ship.transform.matrix.translation(Double.POSITIVE_INFINITY,0,0);check(!f.reach(.5,49),"infinite transform permitted reach");
            access.ship.transform.matrix.translation(1000,0,0);int before=access.lookups;
            check(!f.reach(Double.NaN,49)&&!f.reach(Double.POSITIVE_INFINITY,49),"invalid local height accepted");
            check(!f.reach(.5,-1)&&!f.reach(.5,Double.NaN)&&!f.reach(.5,Double.POSITIVE_INFINITY),"invalid distance accepted");
            check(access.lookups==before,"invalid inputs reached reflective VS API");
        }pass(helper,"transformedInteractionRejectsBrokenNonfiniteAndInvalidInputs");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void shipyardSeatReachStillWorksWithoutTransformLookup(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            f.eye(f.pos.getX()+.5,f.pos.getY()+.5,f.pos.getZ()+.5);access.ship.fail=true;
            check(f.reach(.5,49)&&access.lookups==0,"direct shipyard-seat reach unnecessarily required transform");
            check(!ShipInteractionReach.canReach(f.player,f.level,null,.5,49),"null position accepted");
            check(!ShipInteractionReach.canReach(null,f.level,f.pos,.5,49),"null actor accepted");
        }pass(helper,"shipyardSeatReachStillWorksWithoutTransformLookup");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void actualControlPacketFollowsLiveShipTransformAndSavedAnchor(GameTestHelper helper){
        try(var f=new Fixture(helper);var access=new InteractionTransformTestAccess(f.pos)){
            var old=TrainSavedData.get(f.level);var block=f.level.getBlockState(f.pos);var data=new TrainSavedData();
            data.setHasTrain(true);data.setShipOrigin(f.pos.getX()-TrainConstants.THROTTLE_X,f.pos.getY()-TrainConstants.THROTTLE_Y,f.pos.getZ()-TrainConstants.THROTTLE_Z);
            f.level.getDataStorage().set("snowyrails_train",data);f.level.setBlock(f.pos,ModBlocks.THROTTLE_LEVER.get().defaultBlockState(),18);
            try{
                access.ship.transform.matrix.translation(1000,0,0);f.eye(f.pos.getX()+1000.5,f.pos.getY()+.5,f.pos.getZ()+.5);
                LeverScrollC2SPacket.apply(f.player,new LeverScrollC2SPacket(f.pos,(byte)1));check(data.getThrottleLevel()==1,"world-space player could not use transformed saved lever");
                access.ship.transform.matrix.translation(1100,0,0);
                LeverScrollC2SPacket.apply(f.player,new LeverScrollC2SPacket(f.pos,(byte)1));check(data.getThrottleLevel()==1,"old ship position changed throttle");
                f.eye(f.pos.getX()+1100.5,f.pos.getY()+.5,f.pos.getZ()+.5);
                LeverScrollC2SPacket.apply(f.player,new LeverScrollC2SPacket(f.pos,(byte)1));check(data.getThrottleLevel()==2,"new ship position lost saved lever authority");
                data.setShipOrigin(data.getShipOriginX()+10,data.getShipOriginY(),data.getShipOriginZ());
                LeverScrollC2SPacket.apply(f.player,new LeverScrollC2SPacket(f.pos,(byte)1));check(data.getThrottleLevel()==2,"transformed reach bypassed stale saved anchor");
            }finally{f.level.setBlock(f.pos,block,18);f.level.getDataStorage().set("snowyrails_train",old);}
        }pass(helper,"actualControlPacketFollowsLiveShipTransformAndSavedAnchor");
    }
}
