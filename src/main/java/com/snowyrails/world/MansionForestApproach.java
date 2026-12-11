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
    public static double pathDistance(double x,double z){return MansionApproachMath.pathDistance(x,z);}
    private static double houseDistance(int x,int z){return Math.hypot(Math.max(0,Math.max(-139-x,x+105)),Math.max(0,Math.abs(z)-18));}
    private static boolean natural(BlockState s){return s.isAir()||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)
            ||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY)||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE);}
    public static boolean column(ServerLevel l,RouteSavedData r,int index){
        int x=X0+index/(Z1-Z0+1),z=Z0+index%(Z1-Z0+1);
        if(x>=-139&&x<=-105&&Math.abs(z)<=18)return true;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z,by=r.getBedY();
        if(!l.hasChunkAt(new BlockPos(wx,by,wz))){l.getChunk(wx>>4,wz>>4);return false;}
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
            var s=y<target?Blocks.DIRT.defaultBlockState():y==target?surface(x,z,pd):Blocks.AIR.defaultBlockState();
            l.setBlock(new BlockPos(wx,y,wz),s,2|16);
        }
        return true;
    }
    private static BlockState surface(int x,int z,double distance){
        return Blocks.SNOW_BLOCK.defaultBlockState();
    }
    /** Resurface only our old/new corridor at the known grade, preserving builds and excavations. */
    public static boolean refreshPath(ServerLevel l,RouteSavedData r,int index){
        int x=-104+index/40,z=-8+index%40;
        double pd=pathDistance(x,z),old=MansionApproachMath.oldPathDistance(x,z);
        if(Math.min(pd,old)>3)return true;
        var p=new BlockPos(r.getOriginX()+x,r.getBedY(),r.getOriginZ()+z);
        if(!l.hasChunkAt(p))return false;
        var state=l.getBlockState(p);
        if(l.getBlockEntity(p)!=null||!(state.is(Blocks.DIRT_PATH)||state.is(Blocks.SNOW_BLOCK)||state.is(Blocks.COARSE_DIRT)))return true;
        var above=l.getBlockState(p.above());
        if(!above.isAir()&&!above.is(Blocks.SNOW))return true;
        l.setBlock(p,surface(x,z,pd),2|16);
        if(above.is(Blocks.SNOW)&&pd<MansionApproachMath.pathWidth(x))l.removeBlock(p.above(),false);
        return true;
    }
    public static final int PATH_COLUMNS=93*40;
    /** Trees are added only after grading, so later columns cannot cut our own trees. */
    public static boolean tree(ServerLevel l,RouteSavedData r,int index){
        int row=index/20,col=index%20;
        int x=X0+4+row*5+Math.floorMod(row*17+col*11,3)-1,z=-48+col*5+Math.floorMod(row*7+col*13,3)-1;
        if(x>X1-4)return true;
        // Dense staggered screen across the straight line to train; path bends around its north end.
        boolean screen=x>=-62&&x<=-48&&z>=-18&&z<=11;
        boolean ring=houseDistance(x,z)>5&&houseDistance(x,z)<40;
        if(!(screen||ring)||pathDistance(x,z)<5)return true;
        int wx=r.getOriginX()+x,wz=r.getOriginZ()+z;
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)if(!l.hasChunkAt(new BlockPos(wx+dx,r.getBedY(),wz+dz))){l.getChunk((wx+dx)>>4,(wz+dz)>>4);return false;}
        int ground=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
        if(!natural(l.getBlockState(new BlockPos(wx,ground,wz)))||Math.abs(ground-r.getBedY())>10)return true;
        int height=9+Math.floorMod(x*31+z*17,5);
        for(int dy=1;dy<=height;dy++)for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
            var p=new BlockPos(wx+dx,ground+dy,wz+dz);var s=l.getBlockState(p);
            if(l.getBlockEntity(p)!=null||!s.isAir()&&!s.is(Blocks.SNOW)&&!s.is(BlockTags.LEAVES))return true;
        }
        for(int dy=2;dy<=height;dy++){
            int radius=dy>=height-1?1:dy%2==0?3:2;
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)if(Math.abs(dx)+Math.abs(dz)<=radius+1&&pathDistance(x+dx,z+dz)>2.2)
                l.setBlock(new BlockPos(wx+dx,ground+dy,wz+dz),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2|16);
        }
        for(int dy=1;dy<height;dy++)l.setBlock(new BlockPos(wx,ground+dy,wz),Blocks.SPRUCE_LOG.defaultBlockState(),2|16);
        return true;
    }
    public static final int TREES=((X1-X0)/5+1)*20;
    /** All chunks and all edits complete before the player receives this prepared area. */
    public static void prepareComplete(ServerLevel l,RouteSavedData r,int oldColumns){
        for(int cx=Math.floorDiv(r.getOriginX()+X0-3,16);cx<=Math.floorDiv(r.getOriginX()+X1+3,16);cx++)
            for(int cz=Math.floorDiv(r.getOriginZ()+Z0-3,16);cz<=Math.floorDiv(r.getOriginZ()+Z1+3,16);cz++)l.getChunk(cx,cz);
        // Completed legacy columns are already graded; avoid re-sculpting them around trees/edits.
        for(int i=Math.max(0,Math.min(oldColumns,COLUMNS));i<COLUMNS;i++)
            if(!column(l,r,i))throw new IllegalStateException("Forest grade chunk not ready");
        for(int i=0;i<PATH_COLUMNS;i++)if(!refreshPath(l,r,i))throw new IllegalStateException("Snow corridor chunk not ready");
        for(int i=0;i<TREES;i++)if(!tree(l,r,i))throw new IllegalStateException("Dense forest chunk not ready");
    }
}
