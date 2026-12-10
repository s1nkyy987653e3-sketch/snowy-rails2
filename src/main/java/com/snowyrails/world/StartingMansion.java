package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** Budgeted photo-house shell and planned festive interior; existing completed sites remain protected. */
public final class StartingMansion {
    public static final int MIN_X=-69,MAX_X=-35,MIN_Z=-17,MAX_Z=17,MAX_Y=23;
    private static final int WIDTH=35,COLUMNS=1225;
    private StartingMansion(){}
    private static final class Progress extends SavedData {
        final CompoundTag sites=new CompoundTag();
        static Progress load(CompoundTag tag){var p=new Progress();p.sites.merge(tag);return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.merge(sites);return tag;}
    }
    private static Progress progress(ServerLevel l){return l.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_start_house_left_v2");}
    private static String key(RouteSavedData r){return r.getOriginX()+","+r.getOriginZ();}
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(!route.isInitialized()||level.getGameTime()%10!=0||level.players().stream().noneMatch(p->
                Math.abs(p.getX()-route.getOriginX())<100&&Math.abs(p.getZ()-route.getOriginZ())<100))return;
        buildStep(level,route,64);
    }
    /** Prepare only the small starting plot on first arrival; no distant route force-loading. */
    public static boolean prepareArrival(ServerLevel level,RouteSavedData route) {
        for(int x=Math.floorDiv(route.getOriginX()+MIN_X,16);x<=Math.floorDiv(route.getOriginX()+MAX_X,16);x++)
            for(int z=Math.floorDiv(route.getOriginZ()+MIN_Z,16);z<=Math.floorDiv(route.getOriginZ()+MAX_Z,16);z++)level.getChunk(x,z);
        boolean done=false;
        for(int n=0;n<12&&!done;n++)done=buildStep(level,route,128);
        if(done)level.setDefaultSpawnPos(new BlockPos(route.getOriginX()-37,route.getBedY()+1,route.getOriginZ()-1),90F);
        return done;
    }
    private static boolean loaded(ServerLevel l,RouteSavedData r) {
        for(int x=Math.floorDiv(r.getOriginX()+MIN_X,16);x<=Math.floorDiv(r.getOriginX()+MAX_X,16);x++)
            for(int z=Math.floorDiv(r.getOriginZ()+MIN_Z,16);z<=Math.floorDiv(r.getOriginZ()+MAX_Z,16);z++)
                if(!l.getChunkSource().hasChunk(x,z))return false;
        return true;
    }
    /** Explicit destructive reset. Caller must require operator permission and confirmation. */
    public static boolean replaceConfirmed(ServerLevel l,RouteSavedData r) {
        if(!r.isInitialized()||!loaded(l,r))return false;
        int ox=r.getOriginX(),by=r.getBedY(),oz=r.getOriginZ();
        if(l.players().stream().anyMatch(p->p.getX()>=ox+MIN_X&&p.getX()<=ox+MAX_X+1&&p.getZ()>=oz-17&&p.getZ()<=oz+18&&p.getY()>=by-3&&p.getY()<=by+24))return false;
        var p=progress(l);var state=new CompoundTag();state.putBoolean("Checked",true);state.putInt("ReferenceVersion",1);
        p.sites.put(key(r),state);p.setDirty();
        r.removeWarmShelter(new RouteConstants.ShelterBox(ox+33,by+1,oz-16,ox+58,by+5,oz+16));
        r.removeWarmShelter(new RouteConstants.ShelterBox(ox+26,by+1,oz-16,ox+44,by+11,oz+11));
        return true;
    }
    public static boolean buildStep(ServerLevel level,RouteSavedData route,int budget) {
        var progress=progress(level);var state=progress.sites.getCompound(key(route));
        if(state.getBoolean("Complete"))return true;
        // An old partial build is also a protected old site, not permission to bulldoze it.
        if(state.getBoolean("Checked")&&state.getInt("ReferenceVersion")==0)return false;
        if(!loaded(level,route))return false;
        int ox=route.getOriginX(),by=route.getBedY(),oz=route.getOriginZ();
        if(!state.getBoolean("Checked")) {
            for(int x=MIN_X;x<=MAX_X;x++)for(int z=MIN_Z;z<=MAX_Z;z++)for(int y=-3;y<=MAX_Y;y++) {
                var p=new BlockPos(ox+x,by+y,oz+z);var s=level.getBlockState(p);
                boolean natural=s.isAir()||s.canBeReplaced()||s.is(BlockTags.DIRT)||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)
                        ||s.is(Blocks.STONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)
                        ||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.WATER)||s.is(Blocks.DEEPSLATE);
                if(!natural||level.getBlockEntity(p)!=null)return false;
            }
            state.putBoolean("Checked",true);state.putInt("ReferenceVersion",1);
        }
        int column=state.getInt("Column");
        for(int n=0;n<Math.max(1,Math.min(128,budget))&&column<COLUMNS;n++,column++) {
            int x=MIN_X+column/WIDTH,z=MIN_Z+column%WIDTH;
            for(int y=-3;y<=MAX_Y;y++) {
                var p=new BlockPos(ox+x,by+y,oz+z);
                // Explicit replacement removes old furniture inventories, with no item duplication.
                if(level.getBlockEntity(p)!=null)level.removeBlockEntity(p);
                level.setBlock(p,ReferenceHouse.state(-10-x,y,z).mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK),2|16);
            }
        }
        state.putInt("Column",column);
        if(column==COLUMNS) {
            finish(level,ox,by,oz);ReferenceHouseInterior.build(level,ox,by,oz);state.putInt("InteriorVersion",1);state.putBoolean("Complete",true);
        }
        progress.sites.put(key(route),state);progress.setDirty();return state.getBoolean("Complete");
    }
    private static void finish(ServerLevel level,int ox,int by,int oz) {
        var c=new StationBuilder.Canvas(level,ox,by,oz,0x524546484F555345L);
        c.door(-10-(30),1,-1,Direction.EAST,net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT,Blocks.DARK_OAK_DOOR,false);
        // Deliberate entrance opening at v5,u16. Frame, handle and rain shelter.
        for(int y=3;y<=10;y++)c.set(-10-(30),y,-1,ModBlocks.REFERENCE_GLASS.get());
        // Long metal gutters and downpipes outline both intersecting roof volumes.
        for(int v=1;v<=28;v++) {
            if(v<=4)c.deco(-10-(25+v),9,2,ModBlocks.REFERENCE_DETAILS.get("gutter").get(),Direction.EAST);
            c.deco(-10-(25+v),9,17,ModBlocks.REFERENCE_DETAILS.get("gutter").get(),Direction.EAST);
        }
        for(int y=1;y<=9;y++)c.deco(-10-(53),y,17,ModBlocks.REFERENCE_DETAILS.get("downpipe").get(),Direction.NORTH);
        for(int u=1;u<=13;u++)c.deco(-10-(36),7,u-17,ModBlocks.REFERENCE_DETAILS.get("gutter").get(),Direction.NORTH);
        // Flush rooflights share the roof slope and have their own dark flashing.
        for(int u:new int[]{4,9,14}) {
            int v=16,y=9+Math.min(v-13,31-v);
            c.deco(-10-(25+v),y,u-17,ModBlocks.REFERENCE_DETAILS.get("rooflight").get(),Direction.EAST);
        }
        c.deco(-10-(35),13,5,ModBlocks.REFERENCE_DETAILS.get("rooflight").get(),Direction.NORTH);
        // Twin chimney/extractor silhouettes above the rear ridge.
        for(int y=18;y<=20;y++)c.deco(-10-(47),y,-7,ModBlocks.REFERENCE_DETAILS.get("flue").get(),Direction.NORTH);
        c.deco(-10-(47),21,-7,ModBlocks.REFERENCE_DETAILS.get("flue_cap").get(),Direction.NORTH);
        for(int y=16;y<=19;y++)c.set(-10-(46),y,-10,ModBlocks.REFERENCE_FRAME.get());
        // Garage control, entry wall lights and paving/tire-track detailing.
        c.deco(-10-(32),3,-4,ModBlocks.REFERENCE_DETAILS.get("wall_light").get(),Direction.EAST);
        c.deco(-10-(29),3,-3,ModBlocks.REFERENCE_DETAILS.get("wall_light").get(),Direction.EAST);
        for(int v=0;v<8;v++)for(int u:new int[]{6,10})c.set(-10-(25+v),0,u-17,Blocks.POLISHED_ANDESITE);
        // Interior is installed once, after the complete exterior and entrance.
    }
}
