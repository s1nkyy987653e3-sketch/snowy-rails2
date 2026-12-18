package com.snowyrails.world.gen;

import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.YetiEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class YetiTrackRecoveryGameTests {
    private static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static RouteSavedData route(GameTestHelper helper,int ox,int wz){
        var route=new RouteSavedData();route.reset(ox,180,wz-YetiEncounter.DRIFT_OFFSET,helper.getLevel().getSeed(),false);return route;
    }
    private static void loadCleanupFootprint(GameTestHelper helper,int ox,int wz){
        for(int cx=Math.floorDiv(ox-7,16);cx<=Math.floorDiv(ox+7,16);cx++)
            for(int cz=Math.floorDiv(wz-3,16);cz<=Math.floorDiv(wz+YetiEncounter.DRIFT_DEPTH+2,16);cz++)
                helper.getLevel().getChunk(cx,cz);
    }
    private static void bed(GameTestHelper helper,int ox,int wz){
        loadCleanupFootprint(helper,ox,wz);
        for(int dx=-7;dx<=7;dx++)for(int dz=-3;dz<=6;dz++){
            var pos=new BlockPos(ox+dx,180,wz+dz);
            helper.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),FLAGS);
            helper.getLevel().setBlock(pos,(dz&1)==0?Blocks.DARK_OAK_PLANKS.defaultBlockState():Blocks.GRAVEL.defaultBlockState(),FLAGS);
        }
    }
    private static AABB trainEnvelope(int ox,int wz){return new AABB(ox-3.4,181.5,wz-.1,ox+3.4,186.5,wz+4.1);}

    @GameTest(template="empty",timeoutTicks=200)
    public static void freshAvalanchePreservesRailsAndClearsTrainCollisionEnvelope(GameTestHelper helper){
        var level=helper.getLevel();int ox=84008,wz=84008;var route=route(helper,ox,wz);bed(helper,ox,wz);
        for(int side:new int[]{-2,2})for(int dz=-2;dz<=5;dz++)
            level.setBlock(new BlockPos(ox+side,181,wz+dz),Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.NORTH_SOUTH),FLAGS);
        var rails=new HashMap<BlockPos,BlockState>();
        for(int side:new int[]{-2,2})for(int dz=0;dz<4;dz++){
            var p=new BlockPos(ox+side,181,wz+dz);rails.put(p,level.getBlockState(p));
        }
        YetiEncounter.buildDrift(level,route,false);
        rails.forEach((p,s)->check(level.getBlockState(p).equals(s),"avalanche erased existing rail "+p));
        check(!YetiEncounter.isDriftMissing(level,route),"wall above preserved rails not recognized");
        check(YetiEncounter.isTrackBlocked(level,route,wz-14),"preserving rails bypassed logical boss roadblock");
        check(level.getBlockCollisions(null,trainEnvelope(ox,wz)).iterator().hasNext(),"wall no longer physically obstructs train-sized envelope");
        route.markYetiDefeated();YetiEncounter.ensureEncounter(level,route);
        rails.forEach((p,s)->check(level.getBlockState(p).equals(s),"victory erased preserved rail "+p));
        check(!level.getBlockCollisions(null,trainEnvelope(ox,wz)).iterator().hasNext(),"own avalanche collision still crosses train envelope");
        check(!YetiEncounter.isTrackBlocked(level,route,wz-14),"victory remains logically blocked");
        System.out.println("SNOWYRAILS_TEST_FIXTURE yetiTrack freshRails=8_preserved collisionBefore=blocked collisionAfter=clear noVS2Drive=true");
        pass(helper,"freshAvalanchePreservesRailsAndClearsTrainCollisionEnvelope");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void avalancheKeepsNonstandardRailState(GameTestHelper helper){
        var level=helper.getLevel();int ox=85000,wz=85000;var route=route(helper,ox,wz);bed(helper,ox,wz);
        var p=new BlockPos(ox-2,181,wz+1);
        level.setBlock(p,Blocks.DETECTOR_RAIL.defaultBlockState(),FLAGS);
        var before=level.getBlockState(p);
        YetiEncounter.buildDrift(level,route,false);
        check(level.getBlockState(p).equals(before),"avalanche changed a nonstandard BaseRailBlock");
        route.markYetiDefeated();YetiEncounter.removeLeftoverDrifts(level,route);
        check(level.getBlockState(p).equals(before),"cleanup replaced player's nonstandard rail with ordinary track");
        pass(helper,"avalancheKeepsNonstandardRailState");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void legacyBuriedRailsRestoreAfterSavedVictory(GameTestHelper helper){
        var level=helper.getLevel();int ox=86008,wz=86008;var route=route(helper,ox,wz);bed(helper,ox,wz);
        for(int side:new int[]{-2,2})for(int dz=0;dz<4;dz++)
            level.setBlock(new BlockPos(ox+side,181,wz+dz),ModBlocks.YETI_SNOW_DRIFT.get().defaultBlockState(),FLAGS);
        route.markYetiDefeated();route=RouteSavedData.load(route.save(new CompoundTag()));
        YetiEncounter.ensureEncounter(level,route);
        for(int side:new int[]{-2,2})for(int dz=0;dz<4;dz++){
            var p=new BlockPos(ox+side,181,wz+dz);var state=level.getBlockState(p);
            check(state.is(Blocks.RAIL)&&state.getValue(RailBlock.SHAPE)==RailShape.NORTH_SOUTH,"legacy buried canonical rail not restored "+p+": "+state);
        }
        check(route.isYetiDefeated()&&!YetiEncounter.isTrackBlocked(level,route,wz-10),"saved victory lost while restoring rails");
        YetiEncounter.ensureEncounter(level,route); // Idempotent; no rail destruction or respawn.
        check(level.getBlockState(new BlockPos(ox-2,181,wz)).is(Blocks.RAIL),"repeat cleanup changed repaired rail");
        pass(helper,"legacyBuriedRailsRestoreAfterSavedVictory");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void avalancheCleanupPreservesCargoEditsAndUnsupportedBeds(GameTestHelper helper){
        var level=helper.getLevel();int ox=87000,wz=87000;var route=route(helper,ox,wz);bed(helper,ox,wz);
        var cargo=new BlockPos(ox+2,181,wz+1);level.setBlock(cargo,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),FLAGS);
        var box=(TrainStorageBlockEntity)level.getBlockEntity(cargo);var item=new ItemStack(Items.DIAMOND,7);box.setItem(0,item.copy());
        var edit=new BlockPos(ox,183,wz+2);level.setBlock(edit,Blocks.GOLD_BLOCK.defaultBlockState(),FLAGS);
        var unsupported=new BlockPos(ox-2,181,wz);level.setBlock(unsupported.below(),Blocks.AIR.defaultBlockState(),FLAGS);
        var customBed=new BlockPos(ox-2,181,wz+1);level.setBlock(customBed.below(),Blocks.DIAMOND_BLOCK.defaultBlockState(),FLAGS);
        var playerAir=new BlockPos(ox-2,181,wz+2); // Do not fill arbitrary player air on every cleanup.
        var outside=new BlockPos(ox+8,181,wz);level.setBlock(outside,ModBlocks.YETI_SNOW_DRIFT.get().defaultBlockState(),FLAGS);
        YetiEncounter.buildDrift(level,route,false);
        level.setBlock(playerAir,Blocks.AIR.defaultBlockState(),FLAGS);
        route.markYetiDefeated();YetiEncounter.removeLeftoverDrifts(level,route);
        check(level.getBlockEntity(cargo)==box&&ItemStack.matches(box.getItem(0),item),"cleanup altered player storage/cargo");
        check(level.getBlockState(edit).is(Blocks.GOLD_BLOCK)&&level.getBlockState(outside).is(ModBlocks.YETI_SNOW_DRIFT.get()),"cleanup erased custom edit or out-of-footprint drift");
        check(level.getBlockState(unsupported).isAir()&&level.getBlockState(unsupported.below()).isAir(),"cleanup created floating rail or rebuilt support");
        check(level.getBlockState(customBed).isAir()&&level.getBlockState(customBed.below()).is(Blocks.DIAMOND_BLOCK),"custom bed treated as authored track");
        check(level.getBlockState(playerAir).isAir(),"cleanup became permanent arbitrary air repair");
        pass(helper,"avalancheCleanupPreservesCargoEditsAndUnsupportedBeds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void avalancheCleanupDefersAtUnloadedRailNeighborThenRecovers(GameTestHelper helper){
        var level=helper.getLevel();int ox=1400009,wz=1400008;var route=route(helper,ox,wz);
        int cx=Math.floorDiv(ox,16),cz=Math.floorDiv(wz,16);level.getChunk(cx,cz);
        var p=new BlockPos(ox+2,181,wz);level.setBlock(p.below().below(),Blocks.STONE.defaultBlockState(),FLAGS);
        level.setBlock(p.below(),Blocks.DARK_OAK_PLANKS.defaultBlockState(),FLAGS);
        level.setBlock(p,ModBlocks.YETI_SNOW_DRIFT.get().defaultBlockState(),FLAGS);
        check(level.getChunkSource().getChunkNow(cx+1,cz)==null,"fixture neighbor already FULL");
        route.markYetiDefeated();YetiEncounter.ensureEncounter(level,route);
        check(level.getChunkSource().getChunkNow(cx+1,cz)==null&&level.getBlockState(p).is(ModBlocks.YETI_SNOW_DRIFT.get()),"cleanup loaded neighbor or partially opened avalanche");
        loadCleanupFootprint(helper,ox,wz);YetiEncounter.ensureEncounter(level,route);
        check(level.getBlockState(p).is(Blocks.RAIL)&&route.isYetiDefeated(),"deferred loaded cleanup did not restore legacy rail");
        pass(helper,"avalancheCleanupDefersAtUnloadedRailNeighborThenRecovers");
    }
}
