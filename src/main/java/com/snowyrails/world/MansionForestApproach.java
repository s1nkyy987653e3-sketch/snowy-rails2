package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Loaded-chunk, natural-only one-time landscape and winding forest approach. */
public final class MansionForestApproach {
    public static final int X0=-162,X1=-12,Z0=-52,Z1=52;
    public static final int COLUMNS=(X1-X0+1)*(Z1-Z0+1);
    private static final int[][] WAYPOINTS={{-105,-1},{-88,3},{-73,17},{-55,22},{-39,14},{-25,-1},{-12,-1}};
    public static double pathDistance(double x,double z){
        double best=Double.MAX_VALUE;
        for(int i=1;i<WAYPOINTS.length;i++){
            double ax=WAYPOINTS[i-1][0],az=WAYPOINTS[i-1][1],dx=WAYPOINTS[i][0]-ax,dz=WAYPOINTS[i][1]-az;
            double t=Math.max(0,Math.min(1,((x-ax)*dx+(z-az)*dz)/(dx*dx+dz*dz)));
            best=Math.min(best,Math.hypot(x-ax-t*dx,z-az-t*dz));
        }
        return best;
    }
    private static double houseDistance(int x,int z){return Math.hypot(Math.max(0,Math.max(-139-x,x+105)),Math.max(0,Math.abs(z)-18));}
    private static boolean natural(BlockState s){return s.isAir()||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)
            ||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY)||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE);}
    public static boolean column(ServerLevel l,RouteSavedData r,int index){
        int x=X0+index/(Z1-Z0+1),z=Z0+index%(Z1-Z0+1);
        if(x>=-139&&x<=-105&&Math.abs(z)<=18)return true;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z,by=r.getBedY();
        if(!l.hasChunkAt(new BlockPos(wx,by,wz)))return false;
        double pd=pathDistance(x,z),hd=houseDistance(x,z),d=Math.min(Math.max(0,pd-7),Math.max(0,hd-5));
        if(d>=24)return true;
        int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
        if(top<by-12||top>by+48)return true;
        double t=d/24,w=1-t*t*(3-2*t);int target=(int)Math.round(top+(by-top)*w);
        int low=Math.min(top,target)-2,high=Math.max(top,target+1);
        for(int y=low;y<=high;y++){
            var p=new BlockPos(wx,y,wz);if(l.getBlockEntity(p)!=null||!natural(l.getBlockState(p)))return true;
        }
        for(int y=low;y<=high;y++){
            var s=y<target?Blocks.DIRT.defaultBlockState():y==target?(pd<=1.7?Blocks.DIRT_PATH:Blocks.SNOW_BLOCK).defaultBlockState():Blocks.AIR.defaultBlockState();
            l.setBlock(new BlockPos(wx,y,wz),s,2|16);
        }
        return true;
    }
    /** Trees are added only after grading, so later columns cannot cut our own trees. */
    public static boolean tree(ServerLevel l,RouteSavedData r,int index){
        int x=X0+4+(index/14)*7,z=-46+(index%14)*7;
        if(x>X1-4)return true;
        // Dense staggered screen across the straight line to train; path bends around its north end.
        boolean screen=x>=-62&&x<=-48&&z>=-18&&z<=11;
        boolean ring=houseDistance(x,z)>6&&houseDistance(x,z)<23;
        if(!(screen||ring)||pathDistance(x,z)<7)return true;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)if(!l.hasChunkAt(new BlockPos(wx+dx,r.getBedY(),wz+dz)))return false;
        int ground=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
        if(!natural(l.getBlockState(new BlockPos(wx,ground,wz)))||Math.abs(ground-r.getBedY())>10)return true;
        int height=8+Math.floorMod(x*31+z*17,4);
        for(int dy=1;dy<=height;dy++)for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
            var p=new BlockPos(wx+dx,ground+dy,wz+dz);var s=l.getBlockState(p);
            if(l.getBlockEntity(p)!=null||!s.isAir()&&!s.is(Blocks.SNOW)&&!s.is(BlockTags.LEAVES))return true;
        }
        for(int dy=2;dy<=height;dy++){
            int radius=dy>=height-1?1:dy%2==0?3:2;
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)if(Math.abs(dx)+Math.abs(dz)<=radius+1)
                l.setBlock(new BlockPos(wx+dx,ground+dy,wz+dz),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2|16);
        }
        for(int dy=1;dy<height;dy++)l.setBlock(new BlockPos(wx,ground+dy,wz),Blocks.SPRUCE_LOG.defaultBlockState(),2|16);
        return true;
    }
    public static final int TREES=((X1-X0)/7+1)*14;
}
