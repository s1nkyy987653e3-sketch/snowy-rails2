package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/** Test-only conservative block-geometry probe. No entity AI, combat, cold, speed or client claim. */
public final class BlockWalkProbe {
    private final ServerLevel level;
    private final BlockPos min,max;
    private final Map<BlockPos,Boolean> standing=new HashMap<>();
    public BlockWalkProbe(ServerLevel level,BlockPos min,BlockPos max){this.level=level;this.min=min;this.max=max;}
    private boolean clear(AABB box){return !level.getBlockCollisions(null,box).iterator().hasNext();}
    private double feetY(BlockPos pos){
        var state=level.getBlockState(pos);
        if(state.is(net.minecraft.world.level.block.Blocks.SNOW)) {
            var shape=state.getCollisionShape(level,pos);
            return pos.getY()+(shape.isEmpty()?0:shape.max(Direction.Axis.Y));
        }
        return pos.getY();
    }
    private boolean stand(BlockPos pos){
        return standing.computeIfAbsent(pos,p->{
            if(p.getX()<min.getX()||p.getX()>max.getX()||p.getY()<min.getY()||p.getY()>max.getY()||p.getZ()<min.getZ()||p.getZ()>max.getZ())return false;
            double x=p.getX()+.5,y=feetY(p),z=p.getZ()+.5;
            return clear(new AABB(x-.3,y+.001,z-.3,x+.3,y+1.8,z+.3))
                    &&!clear(new AABB(x-.3,y-.06,z-.3,x+.3,y-.001,z+.3));
        });
    }
    public Map<BlockPos,Integer> reachable(BlockPos start){
        if(!stand(start))throw new IllegalStateException("walk probe start is obstructed or unsupported: "+start);
        var distances=new HashMap<BlockPos,Integer>();var pending=new ArrayDeque<BlockPos>();distances.put(start,0);pending.add(start);
        while(!pending.isEmpty()){
            var from=pending.remove();
            for(var direction:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST})for(int dy=-1;dy<=1;dy++){
                var to=from.relative(direction).above(dy);if(distances.containsKey(to)||!stand(to))continue;
                if(Math.abs(feetY(from)-feetY(to))>1.001)continue;
                double y=Math.max(feetY(from),feetY(to));
                var swept=new AABB(Math.min(from.getX(),to.getX())+.2,y+.001,Math.min(from.getZ(),to.getZ())+.2,
                        Math.max(from.getX(),to.getX())+.8,y+1.8,Math.max(from.getZ(),to.getZ())+.8);
                if(!clear(swept))continue;
                distances.put(to,distances.get(from)+1);pending.add(to);
                if(distances.size()>100000)throw new IllegalStateException("walk probe exceeded bounded search");
            }
        }
        return Map.copyOf(distances);
    }
}
