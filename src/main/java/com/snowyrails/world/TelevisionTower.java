package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Ostankino-inspired landmark. Coordinates are relative to route bed, not sea level. */
public final class TelevisionTower {
    public static final int X=-53, Z=20000, HEIGHT=170, RADIUS=13, FLOOR=124, CEILING=132;
    private static final int SIZE=RADIUS*2+1, COLUMNS=SIZE*SIZE;
    private TelevisionTower() { }
    private static final class Progress extends SavedData {
        final java.util.BitSet done=new java.util.BitSet(COLUMNS);
        boolean warm;
        static Progress load(CompoundTag tag) {
            Progress p=new Progress();p.done.or(java.util.BitSet.valueOf(tag.getLongArray("Columns")));
            p.warm=tag.getBoolean("Warm");return p;
        }
        @Override public CompoundTag save(CompoundTag tag) {
            tag.putLongArray("Columns",done.toLongArray());tag.putBoolean("Warm",warm);return tag;
        }
    }
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(!route.isStationBuilt(4) || level.getGameTime()%2!=0)return;
        int ox=route.getOriginX()+X, oz=route.getOriginZ()+Z;
        boolean near=level.players().stream().anyMatch(p->Math.abs(p.getX()-ox)<260&&Math.abs(p.getZ()-oz)<260);
        if(!near)return;
        int by=route.isFlatWorld()?63:route.getBedY();
        if(by+HEIGHT>=level.getMaxBuildHeight())return;
        Progress p=level.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_tv_tower_v1");
        int budget=4;
        for(int i=p.done.nextClearBit(0);i<COLUMNS&&budget>0;i=p.done.nextClearBit(i+1)) {
            int x=i%SIZE-RADIUS,z=i/SIZE-RADIUS;
            if(x*x+z*z>RADIUS*RADIUS){p.done.set(i);continue;}
            if(!level.hasChunk(Math.floorDiv(ox+x,16),Math.floorDiv(oz+z,16)))continue;
            // Preserve containers and unknown player blocks; never forcibly load chunks.
            boolean safe=true;
            for(int y=0;y<HEIGHT;y++) {
                BlockPos pos=new BlockPos(ox+x,by+y,oz+z);
                BlockState old=level.getBlockState(pos), expected=blockAt(x,y,z);
                if(level.getBlockEntity(pos)!=null || !(old.isAir()||old.canBeReplaced()
                        ||old.is(BlockTags.DIRT)||old.is(BlockTags.LOGS)||old.is(BlockTags.LEAVES)
                        ||old.is(Blocks.SNOW_BLOCK)||old.is(Blocks.STONE)||old.is(Blocks.ANDESITE)
                        ||old.equals(expected))) {safe=false;break;}
            }
            if(safe)buildColumn(level,ox,by,oz,x,z);
            p.done.set(i);p.setDirty();budget--;
        }
        if(p.done.cardinality()==COLUMNS&&!p.warm) {
            route.addWarmShelter(new RouteConstants.ShelterBox(ox-12,by+FLOOR,oz-12,ox+12,by+CEILING,oz+12));
            p.warm=true;p.setDirty();
        }
    }
    /** Exposed for headless geometry tests; never generates outside the cylinder. */
    public static void buildColumn(ServerLevel level,int ox,int by,int oz,int x,int z) {
        if(x*x+z*z>RADIUS*RADIUS)return;
        for(int y=0;y<HEIGHT;y++) {
            BlockPos pos=new BlockPos(ox+x,by+y,oz+z);
            BlockState state=blockAt(x,y,z);
            if(!level.getBlockState(pos).equals(state)&&level.getBlockEntity(pos)==null)level.setBlock(pos,state,2);
        }
    }
    private static BlockState face(Block block,Direction direction) {
        BlockState s=block.defaultBlockState();
        return s.hasProperty(HorizontalDirectionalBlock.FACING)?s.setValue(HorizontalDirectionalBlock.FACING,direction):s;
    }
    public static BlockState blockAt(int x,int y,int z) {
        int r=x*x+z*z;
        if(y<0||y>=HEIGHT||r>RADIUS*RADIUS)return Blocks.AIR.defaultBlockState();
        // Concrete plinth, tapered legs and narrow service shaft.
        BlockState s=Blocks.AIR.defaultBlockState();
        if(y==0)s=(r<=81?Blocks.STONE_BRICKS:Blocks.SNOW_BLOCK).defaultBlockState();
        int leg=Math.max(3,9-y/4);
        if(y>0&&y<28&&Math.abs((int)Math.round(Math.sqrt(r))-leg)<=1
                &&(Math.abs(x)<=2||Math.abs(z)<=2))s=Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        if(y>=1&&y<FLOOR&&r<=10)s=Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        if(y>=112&&y<FLOOR&&r<=Math.min(144,16+(y-112)*11))s=Blocks.SMOOTH_STONE.defaultBlockState();
        // Large enclosed lounge. Structural ring below glazing, stepped cap above it.
        if(y==FLOOR&&r<=169)s=Blocks.SPRUCE_PLANKS.defaultBlockState();
        if(y==FLOOR-1&&r<=169)s=Blocks.SMOOTH_STONE.defaultBlockState();
        if(y>FLOOR&&y<CEILING&&r>144)s=y==FLOOR+1?Blocks.QUARTZ_BLOCK.defaultBlockState():Blocks.GLASS.defaultBlockState();
        if(y==CEILING&&r<=169)s=Blocks.SMOOTH_QUARTZ.defaultBlockState();
        if(y==CEILING+1&&r<=144)s=Blocks.SMOOTH_STONE.defaultBlockState();
        if(y==CEILING+2&&r<=100)s=Blocks.SMOOTH_STONE.defaultBlockState();
        if(y>CEILING+2&&y<150&&r<=9)s=Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        if(y>=150&&r<= (y<158?4:1))s=(y/4)%2==0?Blocks.RED_CONCRETE.defaultBlockState():Blocks.WHITE_CONCRETE.defaultBlockState();
        if(y==HEIGHT-1&&x==0&&z==0)s=Blocks.SEA_LANTERN.defaultBlockState();
        // A continuous, supported ladder and two-block-high entrance on the south side.
        if(y>=1&&y<=FLOOR+3&&x==0&&z==1)s=Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.SOUTH);
        if(y>=1&&y<=FLOOR+3&&y!=FLOOR&&Math.abs(x)<=1&&z>=2&&z<=3)s=Blocks.AIR.defaultBlockState();
        if(y>=1&&y<=FLOOR+4&&x==0&&z==0)s=Blocks.SMOOTH_QUARTZ.defaultBlockState();
        if(y>=FLOOR+1&&y<CEILING) {
            // Central exhibition core, leaving the outer promenade entirely unobstructed.
            if(Math.abs(x)<=2&&Math.abs(z)<=2&&!(x==0&&z>=1))s=Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
            if(y==FLOOR+3) {
                Block[] art={ModBlocks.TOWER_POSTER_GAGARIN.get(),ModBlocks.TOWER_POSTER_SPUTNIK.get(),
                        ModBlocks.TOWER_POSTER_MOON.get(),ModBlocks.TOWER_POSTER_COSMOS.get()};
                if(z==-3&&Math.abs(x)<=1)s=face(art[x+1],Direction.NORTH);
                if(x==3&&Math.abs(z)<=1)s=face(art[z+1],Direction.EAST);
                if(x==-3&&Math.abs(z)<=1)s=face(art[z+2],Direction.WEST);
            }
            if(y==FLOOR+1) {
                if((Math.abs(x)>=6&&Math.abs(x)<=8&&Math.abs(z)==7))
                    s=face(ModBlocks.DISTRICT_SOFA_GREEN.get(),z<0?Direction.SOUTH:Direction.NORTH);
                if((Math.abs(z)>=6&&Math.abs(z)<=8&&Math.abs(x)==7))
                    s=face(ModBlocks.DISTRICT_SOFA.get(),x<0?Direction.EAST:Direction.WEST);
                if(Math.abs(x)==6&&Math.abs(z)==5)s=Blocks.SPRUCE_SLAB.defaultBlockState();
                if((Math.abs(x)==9&&z==0)||(Math.abs(z)==9&&x==0))s=Blocks.FLOWER_POT.defaultBlockState();
                if(r>=20&&r<=32)s=Blocks.RED_CARPET.defaultBlockState();
            }
            if(y==CEILING-1&&r>=90&&r<=110&&(x%3==0||z%3==0))
                s=face(ModBlocks.DEPOT_GARLAND.get(),Direction.NORTH);
            if(y==CEILING-1&&Math.abs(x)==5&&Math.abs(z)==5)s=Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING,true);
        }
        if(y>0&&y<FLOOR&&y%12==5&&x==1&&z==0)s=Blocks.SEA_LANTERN.defaultBlockState();
        // Flush warm ceiling lights and no glass struts across the 360-degree horizon.
        if(y==CEILING&&((Math.abs(x)==8&&z==0)||(Math.abs(z)==8&&x==0)))s=Blocks.SEA_LANTERN.defaultBlockState();
        return s;
    }
}
