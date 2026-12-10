package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.ArrayList;

/** A fixed modern home beside the departure train, not a moving train component. */
public final class StartingMansion {
    public static final int MIN_X=25,MAX_X=59,MIN_Z=-17,MAX_Z=17;
    private static final int WIDTH=35,COLUMNS=WIDTH*35;
    private StartingMansion(){}
    private static final class Progress extends SavedData {
        final CompoundTag sites=new CompoundTag();
        static Progress load(CompoundTag tag){var p=new Progress();p.sites.merge(tag);return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.merge(sites);return tag;}
    }
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(!route.isInitialized()||level.getGameTime()%10!=0||level.players().stream().noneMatch(p->
                Math.abs(p.getX()-route.getOriginX())<100&&Math.abs(p.getZ()-route.getOriginZ())<100))return;
        buildStep(level,route,64);
    }
    /** Returns true only when complete. No force-loading or rebuild of completed homes. */
    public static boolean buildStep(ServerLevel level,RouteSavedData route,int budget) {
        var progress=level.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_start_mansion_v1");
        String key=route.getOriginX()+","+route.getOriginZ();var state=progress.sites.getCompound(key);
        if(state.getBoolean("Complete"))return true;
        int ox=route.getOriginX(),by=route.getBedY(),oz=route.getOriginZ();
        for(int cx=Math.floorDiv(ox+MIN_X,16);cx<=Math.floorDiv(ox+MAX_X,16);cx++)
            for(int cz=Math.floorDiv(oz+MIN_Z,16);cz<=Math.floorDiv(oz+MAX_Z,16);cz++)
                if(!level.getChunkSource().hasChunk(cx,cz))return false;
        if(!state.getBoolean("Checked")) {
            for(int x=MIN_X;x<=MAX_X;x++)for(int z=MIN_Z;z<=MAX_Z;z++)for(int y=-3;y<=14;y++) {
                BlockPos p=new BlockPos(ox+x,by+y,oz+z);
                if(!natural(level.getBlockState(p))||level.getBlockEntity(p)!=null)return false;
            }
            state.putBoolean("Checked",true);
        }
        int column=state.getInt("Column");
        for(int n=0;n<Math.max(1,Math.min(budget,128))&&column<COLUMNS;n++,column++) {
            int x=MIN_X+column/WIDTH,z=MIN_Z+column%WIDTH;
            buildColumn(level,ox,by,oz,x,z);
        }
        state.putInt("Column",column);
        if(column==COLUMNS) {
            furnish(level,ox,by,oz);
            route.addWarmShelter(new RouteConstants.ShelterBox(ox+33,by+1,oz-16,ox+58,by+5,oz+16));
            route.addWarmShelter(new RouteConstants.ShelterBox(ox+26,by+1,oz-16,ox+44,by+11,oz+11));
            state.putBoolean("Complete",true);
        }
        progress.sites.put(key,state);progress.setDirty();return state.getBoolean("Complete");
    }
    private static boolean natural(BlockState s) {
        return s.isAir()||s.canBeReplaced()||s.is(BlockTags.DIRT)||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)
                ||s.is(Blocks.STONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)
                ||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.WATER)||s.is(Blocks.DEEPSLATE);
    }
    private static void set(ServerLevel l,int ox,int by,int oz,int x,int y,int z,Block b){l.setBlock(new BlockPos(ox+x,by+y,oz+z),b.defaultBlockState(),2);}
    private static void buildColumn(ServerLevel l,int ox,int by,int oz,int x,int z) {
        for(int y=-3;y<=14;y++)set(l,ox,by,oz,x,y,z,Blocks.AIR);
        for(int y=-3;y<0;y++)set(l,ox,by,oz,x,y,z,Blocks.STONE_BRICKS);
        boolean bathroom=x>=46&&z>=9;
        set(l,ox,by,oz,x,0,z,bathroom?Blocks.SMOOTH_QUARTZ:Blocks.DARK_OAK_PLANKS);
        // South-west cut-out is a real open-air terrace, separated from the lounge.
        if(x<=32&&z>=12) {
            set(l,ox,by,oz,x,0,z,Blocks.SPRUCE_PLANKS);
            boolean divider=x==32||z==12;
            if(divider)for(int y=1;y<=11;y++) {
                if(x==32&&z==14&&y<=2)continue;
                set(l,ox,by,oz,x,y,z,y==1||y==11?Blocks.POLISHED_BLACKSTONE:Blocks.GLASS);
            }
            else if(x==25||z==17)set(l,ox,by,oz,x,1,z,Blocks.SPRUCE_FENCE);
            return;
        }
        boolean edge=x==MIN_X||x==MAX_X||z==MIN_Z||z==MAX_Z;
        int roof=x<45?12:6;
        if(edge)for(int y=1;y<roof;y++) {
            boolean door=x==MIN_X&&z>=-2&&z<=-1&&y<=3;
            boolean glass=(x==MIN_X||z==MIN_Z||z==MAX_Z)&&y>=2&&y<=roof-2
                    &&(x%8!=1&&z%8!=0)&&!bathroom;
            if(!door)set(l,ox,by,oz,x,y,z,glass?Blocks.GLASS:(y==1?Blocks.POLISHED_BLACKSTONE:Blocks.WHITE_CONCRETE));
        }
        // Rear private wing: wide circulation doors from the great room.
        if(x==45)for(int y=1;y<=5;y++) {
            boolean opening=(z>=-10&&z<=-8||z>=1&&z<=3||z>=11&&z<=12)&&y<=3;
            if(!opening)set(l,ox,by,oz,x,y,z,Blocks.WHITE_CONCRETE);
        }
        if(x>=46&&(z==-4||z==8))for(int y=1;y<=5;y++)set(l,ox,by,oz,x,y,z,Blocks.WHITE_CONCRETE);
        set(l,ox,by,oz,x,roof,z,Blocks.SMOOTH_QUARTZ);
        if(edge)set(l,ox,by,oz,x,roof+1,z,Blocks.POLISHED_BLACKSTONE);
        if(!edge&&x<45&&x>=32&&x<=39&&z>=-5&&z<=3)set(l,ox,by,oz,x,roof,z,Blocks.GLASS);
        if(x%5==0&&z%5==0&&!edge)set(l,ox,by,oz,x,roof-1,z,Blocks.SEA_LANTERN);
    }
    private static void deco(StationBuilder.Canvas c,int x,int y,int z,String name,Direction facing) {
        c.deco(x,y,z,ModBlocks.MANSION_FIXTURES.get(name).get(),facing);
    }
    private static void furnish(ServerLevel l,int ox,int by,int oz) {
        var c=new StationBuilder.Canvas(l,ox,by,oz,0x4D414E53494F4EL);
        c.door(25,1,-2,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT,Blocks.DARK_OAK_DOOR,false);
        c.door(25,1,-1,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT,Blocks.DARK_OAK_DOOR,false);
        c.set(25,3,-2,Blocks.GLASS);c.set(25,3,-1,Blocks.GLASS);
        c.door(32,1,14,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT,Blocks.DARK_OAK_DOOR,false);
        c.door(45,1,2,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT,Blocks.BIRCH_DOOR,false);
        for(int z:new int[]{1,3})for(int y=1;y<=3;y++)c.set(45,y,z,Blocks.WHITE_CONCRETE);
        c.door(45,1,11,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT,Blocks.BIRCH_DOOR,false);
        c.door(45,1,12,Direction.WEST,net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT,Blocks.BIRCH_DOOR,false);

        for(int x=51;x<=52;x++)for(int y=1;y<=3;y++)c.set(x,y,4,Blocks.STRIPPED_DARK_OAK_LOG);
        // Living room: conversation seating, low tables, media wall and books.
        for(int z=-11;z<=-5;z++)deco(c,29,1,z,"sofa",Direction.EAST);
        for(int z=-11;z<=-7;z++)deco(c,37,1,z,"sofa",Direction.WEST);
        for(int z=-10;z<=-7;z+=2)deco(c,33,1,z,"coffee_table",Direction.NORTH);
        for(int z=-13;z<=-7;z+=2)deco(c,43,1,z,"bookcase",Direction.WEST);
        deco(c,34,2,-16,"television",Direction.SOUTH);
        for(int x=32;x<=37;x++)deco(c,x,1,-16,"cabinet",Direction.SOUTH);
        for(int x=30;x<=38;x++)for(int z=-12;z<=-4;z++)
            if(l.getBlockState(new BlockPos(ox+x,by+1,oz+z)).isAir())c.set(x,1,z,Blocks.LIGHT_GRAY_CARPET);
        deco(c,28,1,13,"armchair",Direction.EAST);deco(c,31,1,13,"coffee_table",Direction.NORTH);
        deco(c,31,1,16,"planter",Direction.NORTH);
        // Entry wardrobe, bench, lighting, planters; entrance axis z=-2 stays clear.
        deco(c,27,1,-4,"console",Direction.EAST);deco(c,27,2,-4,"mirror",Direction.EAST);
        deco(c,27,1,2,"armchair",Direction.EAST);
        for(int[] p:new int[][]{{27,-15},{27,15},{43,15},{43,-15}})deco(c,p[0],1,p[1],"planter",Direction.NORTH);
        for(int z:new int[]{-13,12})deco(c,39,1,z,"floor_lamp",Direction.NORTH);
        // Kitchen with continuous worktop, island, appliances and six dining seats.
        for(int z=-15;z<=-6;z++)deco(c,58,1,z,"cabinet",Direction.WEST);
        deco(c,58,2,-12,"sink",Direction.WEST);deco(c,58,2,-8,"hob",Direction.WEST);
        deco(c,58,3,-8,"hood",Direction.WEST);deco(c,57,1,-16,"fridge",Direction.SOUTH);
        deco(c,58,1,-8,"oven",Direction.WEST);
        for(int x=50;x<=54;x++)deco(c,x,1,-7,"cabinet",Direction.NORTH);
        deco(c,52,2,-7,"kettle",Direction.NORTH);
        for(int z=-14;z<=-11;z++) {
            deco(c,50,1,z,"dining_table",Direction.NORTH);
            if(z%2==0){deco(c,48,1,z,"dining_chair",Direction.EAST);deco(c,52,1,z,"dining_chair",Direction.WEST);}
        }
        // Private bedroom: functional double bed, bedside storage, wardrobe and desk.
        for(int x=51;x<=52;x++) {
            var bed=Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING,Direction.SOUTH);
            c.set(x,1,2,bed.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.FOOT));
            c.set(x,1,3,bed.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }
        deco(c,50,1,3,"cabinet",Direction.NORTH);deco(c,53,1,3,"cabinet",Direction.NORTH);
        deco(c,50,2,3,"table_lamp",Direction.NORTH);deco(c,53,2,3,"table_lamp",Direction.NORTH);
        for(int z=-2;z<=1;z++)deco(c,58,1,z,"wardrobe",Direction.WEST);
        deco(c,57,1,6,"desk",Direction.NORTH);deco(c,57,1,4,"dining_chair",Direction.SOUTH);
        deco(c,57,2,6,"mirror",Direction.NORTH);
        // Bathroom: closed toilet, separate glazed shower, vanity, towels and bathmat.
        deco(c,57,1,14,"toilet",Direction.WEST);deco(c,58,2,13,"paper_holder",Direction.WEST);
        deco(c,49,1,15,"shower",Direction.NORTH);deco(c,53,1,15,"cabinet",Direction.NORTH);
        deco(c,53,2,15,"sink",Direction.NORTH);deco(c,53,3,16,"mirror",Direction.NORTH);
        deco(c,56,2,16,"towels",Direction.NORTH);
        for(int x=50;x<=54;x++)c.set(x,1,12,Blocks.CYAN_CARPET);
        // Working bedroom storage, intentionally empty (not a free progression loot cache).
        c.lootBox(57,1,2,ModBlocks.TRAIN_KITCHEN_CABINET.get(),Direction.WEST,null);
        christmasTree(c,35,1,9);
        // Short entrance landing stays on the mansion parcel, clear of the departure depot.
        for(int z=-2;z<=-1;z++)c.set(25,0,z,Blocks.POLISHED_ANDESITE);
    }
    private static void christmasTree(StationBuilder.Canvas c,int x,int y,int z) {
        for(int dy=0;dy<8;dy++)c.set(x,y+dy,z,Blocks.SPRUCE_LOG);
        for(int dy=1;dy<=7;dy++) {
            int radius=dy<3?3:dy<5?2:1;
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++) {
                if(dx==0&&dz==0||Math.abs(dx)+Math.abs(dz)>radius+1)continue;
                c.set(x+dx,y+dy,z+dz,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
            }
            for(int side=-1;side<=1;side+=2) {
                deco(c,x+radius,y+dy,z+side,"ornament_red",Direction.NORTH);
                deco(c,x-radius,y+dy,z+side,"ornament_gold",Direction.NORTH);
            }
        }
        c.set(x,y+8,z,Blocks.GLOWSTONE);deco(c,x,y+9,z,"star",Direction.NORTH);
        for(int[] p:new int[][]{{-2,-2},{-1,-3},{2,1},{1,-2}})deco(c,x+p[0],y,z+p[1],"gift",Direction.NORTH);
    }
}
