package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.*;

/** Whole-component legacy repair and all-or-nothing, fully loaded spruce placement. */
public final class MansionWoodland {
    private static boolean treePart(BlockState s){return s.is(Blocks.SPRUCE_LOG)||s.is(Blocks.SPRUCE_LEAVES)||s.is(Blocks.SPRUCE_FENCE);}
    private static boolean protectedHouse(RouteSavedData r,BlockPos p){
        int x=p.getX()-r.getOriginX(),z=p.getZ()-r.getOriginZ();
        return x>=-143&&x<=-101&&Math.abs(z)<=22;
    }
    private static boolean naturalNeighbor(BlockState s){
        return s.isAir()||treePart(s)||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)
                ||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.GRASS)
                ||s.is(Blocks.FERN)||s.is(Blocks.WATER)||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.GRAVEL);
    }
    /** Remove entire connected spruce fragments, never crop a crown along a rectangle. */
    public static void repairComponent(ServerLevel l,RouteSavedData r,BlockPos start,Set<BlockPos> seen){
        if(!treePart(l.getBlockState(start))||!seen.add(start))return;
        var queue=new ArrayDeque<BlockPos>();var component=new ArrayList<BlockPos>();queue.add(start);
        var discovered=new HashSet<BlockPos>();discovered.add(start);
        boolean safe=true;
        while(!queue.isEmpty()){
            var p=queue.removeFirst();component.add(p);
            int x=p.getX()-r.getOriginX(),z=p.getZ()-r.getOriginZ();
            if(protectedHouse(r,p)||component.size()>24000||x<MansionFieldMath.X0-24||x>MansionFieldMath.X1+24
                    ||z<MansionFieldMath.Z0-24||z>MansionFieldMath.Z1+24){safe=false;continue;}
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
                if(dx==0&&dy==0&&dz==0)continue;
                var q=p.offset(dx,dy,dz);
                if(!l.hasChunkAt(q)){safe=false;continue;}
                var s=l.getBlockState(q);
                if(l.getBlockEntity(q)!=null||!naturalNeighbor(s))safe=false;
                if(treePart(s)){
                    if(seen.add(q)){discovered.add(q);queue.addLast(q);}
                    else if(!discovered.contains(q))safe=false; // previously protected/oversized connected tree
                }
            }
        }
        if(!safe)return;
        for(var p:component){
            var above=p.above();if(l.getBlockState(above).is(Blocks.SNOW))l.removeBlock(above,false);
            l.removeBlock(p,false);
        }
    }
    public static boolean plant(ServerLevel l,RouteSavedData r,int x,int z,int seed){
        if(!MansionWoodlandLayout.allowed(x,z))return false;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)if(!l.hasChunkAt(new BlockPos(wx+dx,r.getBedY(),wz+dz)))return false;
        int ground=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
        while(l.getBlockState(new BlockPos(wx,ground,wz)).is(Blocks.SNOW))ground--;
        var base=new BlockPos(wx,ground,wz);var support=l.getBlockState(base);
        if(!(support.is(BlockTags.DIRT)||support.is(Blocks.SNOW_BLOCK))||!support.isFaceSturdy(l,base,Direction.UP))return false;
        int height=10+Math.floorMod(seed,7);
        if(ground+height+2>=l.getMaxBuildHeight())return false;
        var plan=treePlan(base,height);
        // Validate the complete trunk, crown and snow before the first write.
        for(var p:plan.keySet()){
            if(!l.hasChunkAt(p)||protectedHouse(r,p)||l.getBlockEntity(p)!=null)return false;
            var old=l.getBlockState(p);if(!old.isAir()&&!old.is(Blocks.SNOW))return false;
        }
        for(var e:plan.entrySet())l.setBlock(e.getKey(),e.getValue(),2|16);
        return true;
    }
    private static LinkedHashMap<BlockPos,BlockState> treePlan(BlockPos base,int height){
        var plan=new LinkedHashMap<BlockPos,BlockState>();
        for(int dy=1;dy<height;dy++)plan.put(base.above(dy),Blocks.SPRUCE_LOG.defaultBlockState());
        for(int dy=3;dy<=height;dy++){
            int fromTop=height-dy;
            int radius=fromTop==0?0:Math.min(3,1+fromTop/4);
            if(dy%2==1&&radius>1)radius--;
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                if(radius>1&&Math.abs(dx)+Math.abs(dz)>radius+1)continue;
                plan.putIfAbsent(base.offset(dx,dy,dz),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
            }
        }
        var crowns=new ArrayList<>(plan.entrySet());
        for(var e:crowns)if(e.getValue().is(Blocks.SPRUCE_LEAVES)&&!plan.containsKey(e.getKey().above())
                &&Math.floorMod(e.getKey().getX()*31+e.getKey().getZ()*17,3)==0)
            plan.put(e.getKey().above(),Blocks.SNOW.defaultBlockState());
        return plan;
    }
    /** Relocate only intact exact-shape trees from0.37.0. No broad legacy repair or terrain edits. */
    public static void randomizeExisting(ServerLevel l,RouteSavedData r){
        preload(l,r);
        for(int i=0;i<26*34;i++)removeLegacyTree(l,r,i);
        for(int i=0;i<MansionWoodlandLayout.COUNT;i++)plant(l,r,MansionWoodlandLayout.x(i),MansionWoodlandLayout.z(i),i*37);
    }
    public static boolean removeLegacyTree(ServerLevel l,RouteSavedData r,int i){
        int x=MansionFieldMath.X0+10+(i/34)*12+Math.floorMod(i*73+19,3)-1;
        int z=MansionFieldMath.Z0+10+(i%34)*12+Math.floorMod(i*37+11,3)-1;
        if(!MansionWoodlandLayout.allowed(x,z))return false;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
        int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,wx,wz)-1;
        for(int y=Math.max(l.getMinBuildHeight()+1,r.getBedY()-4);y<=top;y++){
            var base=new BlockPos(wx,y-1,wz);
            if(!l.getBlockState(base.above()).is(Blocks.SPRUCE_LOG))continue;
            var support=l.getBlockState(base);
            if(!support.is(BlockTags.DIRT)&&!support.is(Blocks.SNOW_BLOCK))continue;
            var plan=treePlan(base,10+Math.floorMod(i*37,7));
            var snow=new HashSet<BlockPos>();
            for(var e:plan.entrySet()){
                var pos=e.getKey();var expected=e.getValue();
                if(!l.hasChunkAt(pos)||protectedHouse(r,pos)||l.getBlockEntity(pos)!=null)return false;
                var actual=l.getBlockState(pos);
                // Leaf distance and snow thickness can change naturally since0.37.0.
                if(expected.is(Blocks.SPRUCE_LEAVES)){
                    if(!actual.is(Blocks.SPRUCE_LEAVES)||!actual.getValue(LeavesBlock.PERSISTENT)||!actual.getFluidState().isEmpty())return false;
                    if(!l.hasChunkAt(pos.above()))return false;
                    if(!plan.containsKey(pos.above())&&l.getBlockState(pos.above()).is(Blocks.SNOW))snow.add(pos.above());
                }else if(expected.is(Blocks.SNOW)){
                    if(!actual.isAir()&&!actual.is(Blocks.SNOW))return false;
                }else if(!actual.equals(expected))return false;
            }
            for(var p:snow)l.removeBlock(p,false);
            for(var p:plan.keySet())l.removeBlock(p,false);
            return true;
        }
        return false;
    }
    private static void preload(ServerLevel l,RouteSavedData r){
        for(int cx=Math.floorDiv(r.getOriginX()+MansionFieldMath.X0-27,16);cx<=Math.floorDiv(r.getOriginX()+MansionFieldMath.X1+27,16);cx++)
            for(int cz=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z0-27,16);cz<=Math.floorDiv(r.getOriginZ()+MansionFieldMath.Z1+27,16);cz++)l.getChunk(cx,cz);
    }
    public static void prepareComplete(ServerLevel l,RouteSavedData r){
        preload(l,r);
        var seen=new HashSet<BlockPos>();
        for(int x=MansionFieldMath.X0-8;x<=MansionFieldMath.X1+8;x++)for(int z=MansionFieldMath.Z0-8;z<=MansionFieldMath.Z1+8;z++){
            int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
            int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,wx,wz)-1;
            for(int y=Math.max(l.getMinBuildHeight()+1,r.getBedY()-4);y<=top;y++){
                var p=new BlockPos(wx,y,wz);
                if(treePart(l.getBlockState(p)))repairComponent(l,r,p,seen);
            }
        }
        for(int i=0;i<MansionWoodlandLayout.COUNT;i++)plant(l,r,MansionWoodlandLayout.x(i),MansionWoodlandLayout.z(i),i*37);
    }
}
