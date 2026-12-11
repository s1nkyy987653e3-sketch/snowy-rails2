package com.snowyrails.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Rebuild emission over two actual ticks, without invoking gameplay power commands. */
@Mod.EventBusSubscriber(modid=com.snowyrails.SnowyRailsMod.MOD_ID)
public final class MansionEntryRelight {
    private record Pending(long due,RouteSavedData route,Map<BlockPos,BlockState> states){}
    private static final Map<ServerLevel,Pending> PENDING=new WeakHashMap<>();
    private static final Map<ServerLevel,Set<UUID>> INSIDE=new WeakHashMap<>();
    public static void visit(ServerLevel level,RouteSavedData route){
        var now=new HashSet<UUID>();
        for(var p:level.players())if(StartingMansion.contains(route,p.blockPosition()))now.add(p.getUUID());
        var previous=INSIDE.put(level,now);
        if(now.isEmpty()||previous!=null&&previous.containsAll(now)||PENDING.containsKey(level)||StartingMansion.lightsOff(level))return;
        if(!refresh(level,route))INSIDE.put(level,previous==null?new HashSet<>():previous); // retry as remaining chunks arrive
    }
    public static boolean refresh(ServerLevel level,RouteSavedData route){
        if(PENDING.containsKey(level)||StartingMansion.lightsOff(level))return false;
        for(int x=StartingMansion.MIN_X;x<=StartingMansion.MAX_X;x++)for(int z=-18;z<=18;z++)
            if(!level.hasChunkAt(new BlockPos(route.getOriginX()+x,route.getBedY(),route.getOriginZ()+z)))return false;
        Map<BlockPos,BlockState> saved=new HashMap<>();
        for(int x=StartingMansion.MIN_X;x<=StartingMansion.MAX_X;x++)for(int z=-18;z<=18;z++)for(int y=-2;y<=26;y++){
            var pos=new BlockPos(route.getOriginX()+x,route.getBedY()+y,route.getOriginZ()+z);var state=level.getBlockState(pos);
            if(MansionLighting.controlled(state))saved.put(pos,state.setValue(BlockStateProperties.LIT,true));
        }
        saved.forEach((p,s)->level.setBlock(p,s.setValue(BlockStateProperties.LIT,false),3));
        PENDING.put(level,new Pending(level.getGameTime()+2,route,saved));return true;
    }
    @SubscribeEvent public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        for(var ids:INSIDE.values())ids.remove(e.getEntity().getUUID());
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel l))return;
        var pending=PENDING.get(l);if(pending==null||l.getGameTime()<pending.due())return;
        PENDING.remove(l);
        if(StartingMansion.lightsOff(l))return; // explicit player command wins
        pending.states().forEach((p,s)->{
            l.getChunkAt(p); // complete the bounded refresh even if player logged out/teleported
            if(l.getBlockState(p).equals(s.setValue(BlockStateProperties.LIT,false))){
                l.setBlock(p,s,3);l.getChunkSource().getLightEngine().checkBlock(p);
            }
        });
    }
}
