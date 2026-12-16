package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sparse loaded-only changes to authored gate arms/signals; never rebuild a saved gantry. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class SemaphoreGateState {
    private SemaphoreGateState() {}

    public static boolean fullyLoaded(ServerLevel level,int ox,int gz) {
        // Include immediate vanilla neighbor notifications from UPDATE_ALL writes at chunk edges.
        for(int cx=Math.floorDiv(ox-7,16);cx<=Math.floorDiv(ox+7,16);cx++)
            for(int cz=Math.floorDiv(gz-2,16);cz<=Math.floorDiv(gz+1,16);cz++)
                if(level.getChunkSource().getChunkNow(cx,cz)==null)return false;
        return true;
    }

    public static boolean applyLoaded(ServerLevel level,int ox,int by,int gz,boolean open) {
        if(!fullyLoaded(level,ox,gz))return false;
        for(int x=-4;x<=4;x++) {
            for(int y:new int[]{3,6}) {
                Block beam=Math.floorMod(x,2)==0?(y==3?Blocks.RED_CONCRETE:Blocks.WHITE_CONCRETE)
                        :(y==3?Blocks.WHITE_CONCRETE:Blocks.RED_CONCRETE);
                arm(level,new BlockPos(ox+x,by+y,gz),beam,open);
            }
            if(Math.floorMod(x,2)==0)for(int y=4;y<=5;y++)
                arm(level,new BlockPos(ox+x,by+y,gz),Blocks.IRON_BARS,open);
        }
        for(int side:new int[]{-6,6})for(int y=4;y<=9;y++) {
            Block beam=(y%2==0)==(side<0)?Blocks.RED_CONCRETE:Blocks.WHITE_CONCRETE;
            arm(level,new BlockPos(ox+side,by+y,gz),beam,!open);
        }
        for(int side:new int[]{-5,5})signal(level,new BlockPos(ox+side,by+9,gz-1),
                open?Blocks.EMERALD_BLOCK:Blocks.REDSTONE_BLOCK,Blocks.EMERALD_BLOCK,Blocks.REDSTONE_BLOCK);
        signal(level,new BlockPos(ox,by+10,gz-1),open?Blocks.LIME_STAINED_GLASS:Blocks.RED_STAINED_GLASS,
                Blocks.LIME_STAINED_GLASS,Blocks.RED_STAINED_GLASS);
        return true;
    }

    private static void arm(ServerLevel level,BlockPos pos,Block authored,boolean remove) {
        BlockState state=level.getBlockState(pos);
        if(level.getBlockEntity(pos)!=null)return;
        if(remove){if(state.is(authored))level.removeBlock(pos,false);}
        else if(state.isAir())level.setBlock(pos,authored.defaultBlockState(),3);
    }
    private static void signal(ServerLevel level,BlockPos pos,Block desired,Block first,Block second) {
        var state=level.getBlockState(pos);
        if(!state.is(desired)&&(state.is(first)||state.is(second))&&level.getBlockEntity(pos)==null)
            level.setBlock(pos,desired.defaultBlockState(),3);
    }

    /** Also repairs a flag/physical mismatch after reload, without a new crafting event or train. */
    public static void reconcileLoaded(ServerLevel level) {
        var route=RouteSavedData.get(level);if(!route.isInitialized())return;
        int stage=com.snowyrails.progression.ProgressionSavedData.get(level).getStageLevel();
        for(var gate:RouteConstants.GATES)if(route.isGateBuilt(gate.number())) {
            boolean open=stage>=gate.requiredStage();
            if(applyLoaded(level,route.getOriginX(),route.getBedY(),gate.worldZ(route.getOriginZ()),open))
                route.setGateOpen(gate.number(),open);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)
                ||level.dimension()!=Level.OVERWORLD||level.getGameTime()%20!=0||level.players().isEmpty())return;
        reconcileLoaded(level);
    }
}
