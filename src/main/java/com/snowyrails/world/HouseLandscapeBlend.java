package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** One-time natural-only snow apron. The copied house itself is never changed. */
public final class HouseLandscapeBlend {
    public static final int MARGIN=16;
    private HouseLandscapeBlend(){}
    public static double weight(int x,int z) {
        int dx=Math.max(StartingMansion.MIN_X-x,Math.max(0,x-StartingMansion.MAX_X));
        int dz=Math.max(StartingMansion.MIN_Z-z,Math.max(0,z-StartingMansion.MAX_Z));
        double distance=Math.sqrt(dx*dx+dz*dz);
        if(distance==0||distance>=MARGIN)return 0;
        // Small broad undulations vary the apron edge; zero influence at its outer boundary.
        double t=Math.min(1,distance/(MARGIN-1.5+1.5*Math.sin(x*.21+z*.17)));
        return 1-t*t*(3-2*t);
    }
    private static boolean terrain(net.minecraft.world.level.block.state.BlockState s) {
        return s.isAir()||s.is(BlockTags.DIRT)||s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)
                ||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.STONE)||s.is(Blocks.ANDESITE)
                ||s.is(Blocks.COBBLESTONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY);
    }
    public static void column(ServerLevel level,int ox,int by,int oz,int x,int z) {
        double weight=weight(x,z);if(weight<=0)return;
        int wx=ox+x,wz=oz+z;
        int top=level.getHeight(Heightmap.Types.WORLD_SURFACE,wx,wz)-1;
        var p=new BlockPos(wx,top,wz);var surface=level.getBlockState(p);
        if(!terrain(surface)||surface.isAir())return;
        int oldUnits=surface.is(Blocks.SNOW)?top*8+surface.getValue(SnowLayerBlock.LAYERS):(top+1)*8;
        int edgeUnits=(by+1)*8;
        if(Math.abs(oldUnits-edgeUnits)>12*8)return; // do not bridge ravines or unrelated structures
        // A shallow irregular bank, fading to both the house and untouched outer landscape.
        double bank=Math.max(0,Math.sin(x*.31+z*.19))*4*weight*(1-weight);
        int units=(int)Math.round(oldUnits+(edgeUnits-oldUnits)*weight+bank);
        int fullY=Math.floorDiv(units,8)-1,layers=Math.floorMod(units,8);
        int low=Math.min(top,fullY)-2,high=Math.max(top,fullY+1);
        // Protect ALL occupied/non-natural blocks, including trees, furniture and buried chests.
        for(int y=low;y<=high;y++) {
            var q=new BlockPos(wx,y,wz);
            if(level.getBlockEntity(q)!=null||!terrain(level.getBlockState(q)))return;
        }
        for(int y=low;y<=high;y++) {
            var state=y<=fullY?Blocks.SNOW_BLOCK.defaultBlockState():
                    y==fullY+1&&layers>0?Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,layers):Blocks.AIR.defaultBlockState();
            level.setBlock(new BlockPos(wx,y,wz),state,2|16);
        }
    }
}
