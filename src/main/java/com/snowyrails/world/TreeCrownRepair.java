package com.snowyrails.world;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
/** Narrow loaded-chunk migration of the old leaf/snow/leaf floating tip pattern. */
public final class TreeCrownRepair {
    private TreeCrownRepair(){}
    public static void tick(ServerLevel level) {
        if(level.getGameTime()%40!=0)return;
        int cell=(int)(level.getGameTime()/40%25);
        for(var player:level.players()) {
            int cx=(player.blockPosition().getX()>>4)+cell%5-2,cz=(player.blockPosition().getZ()>>4)+cell/5-2;
            if(!level.getChunkSource().hasChunk(cx,cz))continue;
            for(int x=cx*16;x<cx*16+16;x++)for(int z=cz*16;z<cz*16+16;z++) {
                int y=level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1;
                var p=new BlockPos(x,y,z);if(level.getBlockState(p).is(Blocks.SNOW))p=p.below();
                var state=level.getBlockState(p);
                if(!state.is(Blocks.SPRUCE_LEAVES)||state.getValue(LeavesBlock.PERSISTENT)
                        ||!level.getBlockState(p.below()).is(Blocks.SNOW)||!level.getBlockState(p.below(2)).is(Blocks.SPRUCE_LEAVES))continue;
                boolean isolated=true;for(Direction d:Direction.Plane.HORIZONTAL)if(!level.getBlockState(p.relative(d)).isAir())isolated=false;
                if(isolated) {
                    if(level.getBlockState(p.above()).is(Blocks.SNOW))level.setBlock(p.above(),Blocks.AIR.defaultBlockState(),2);
                    level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
                }
            }
        }
    }
}
