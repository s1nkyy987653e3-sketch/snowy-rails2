package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** Budgeted exact player-authored schematic; existing completed sites remain protected. */
public final class StartingMansion {
    public static final int MIN_X=-139,MAX_X=-105,MIN_Z=-18,MAX_Z=18,MAX_Y=26;
    public static final int SPAWN_X=-123,SPAWN_Z=0;
    private static final int WIDTH=37,HOUSE_COLUMNS=35*37;
    private static final int MARGIN=HouseLandscapeBlend.MARGIN,APRON_WIDTH=35+2*MARGIN,APRON_LENGTH=37+2*MARGIN;
    private static final int COLUMNS=HOUSE_COLUMNS+APRON_WIDTH*APRON_LENGTH;
    private StartingMansion(){}
    private static final class Progress extends SavedData {
        final CompoundTag sites=new CompoundTag();
        static Progress load(CompoundTag tag){var p=new Progress();p.sites.merge(tag);return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.merge(sites);return tag;}
    }
    private static Progress progress(ServerLevel l){return l.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_start_house_left_105_v1");}
    private static String key(RouteSavedData r){return r.getOriginX()+","+r.getOriginZ();}
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(!route.isInitialized()||level.getGameTime()%10!=0||level.players().stream().noneMatch(p->
                Math.abs(p.getX()-(route.getOriginX()+(MIN_X+MAX_X)/2))<128&&Math.abs(p.getZ()-route.getOriginZ())<100))return;
        if(buildStep(level,route,64)) {
            MansionEntryRelight.visit(level,route);

        }
    }
    /** Ensure house on every login, independently of player flags. Completed plots are never reloaded/rebuilt. */
    public static boolean prepareArrival(ServerLevel level,RouteSavedData route) {
        if(!route.isInitialized())return false;
        if(progress(level).sites.getCompound(key(route)).getBoolean("Complete")){
            boolean done=buildStep(level,route,1);
            if(done)prepareField(level,route);
            return done;
        }
        for(int x=Math.floorDiv(route.getOriginX()+MIN_X-MARGIN,16);x<=Math.floorDiv(route.getOriginX()+MAX_X+MARGIN,16);x++)
            for(int z=Math.floorDiv(route.getOriginZ()+MIN_Z-MARGIN,16);z<=Math.floorDiv(route.getOriginZ()+MAX_Z+MARGIN,16);z++)level.getChunk(x,z);
        boolean done=false;
        for(int n=0;n<64&&!done;n++)done=buildStep(level,route,128);
        if(done)prepareField(level,route);
        if(done)level.setDefaultSpawnPos(new BlockPos(route.getOriginX()+SPAWN_X,route.getBedY()+1,route.getOriginZ()+SPAWN_Z),90F);
        return done;
    }
    /** One-time synchronous preparation before login/arrival, never grown in gameplay ticks. */
    private static void prepareField(ServerLevel level,RouteSavedData route){
        var saved=progress(level);var state=saved.sites.getCompound(key(route));
        if(state.getInt("SoftMansionReliefVersion")<1){
            MansionOpenField.prepareComplete(level,route);
            state.putInt("SoftMansionReliefVersion",1);
        }
        if(state.getInt("WholeMansionWoodlandVersion")<1){
            MansionWoodland.prepareComplete(level,route);
            state.putInt("WholeMansionWoodlandVersion",1);
            state.putInt("RandomMansionWoodlandVersion",1);
        } else if(state.getInt("RandomMansionWoodlandVersion")<1){
            MansionWoodland.randomizeExisting(level,route);
            state.putInt("RandomMansionWoodlandVersion",1);
        }
        saved.sites.put(key(route),state);saved.setDirty();
    }
    private static boolean loaded(ServerLevel l,RouteSavedData r) {
        for(int x=Math.floorDiv(r.getOriginX()+MIN_X-MARGIN,16);x<=Math.floorDiv(r.getOriginX()+MAX_X+MARGIN,16);x++)
            for(int z=Math.floorDiv(r.getOriginZ()+MIN_Z-MARGIN,16);z<=Math.floorDiv(r.getOriginZ()+MAX_Z+MARGIN,16);z++)
                if(!l.getChunkSource().hasChunk(x,z))return false;
        return true;
    }
    /** Explicit destructive reset. Caller must require operator permission and confirmation. */
    public static boolean replaceConfirmed(ServerLevel l,RouteSavedData r) {
        if(!r.isInitialized()||!loaded(l,r))return false;
        int ox=r.getOriginX(),by=r.getBedY(),oz=r.getOriginZ();
        if(l.players().stream().anyMatch(p->p.getX()>=ox+MIN_X&&p.getX()<=ox+MAX_X+1&&p.getZ()>=oz+MIN_Z&&p.getZ()<=oz+MAX_Z+1&&p.getY()>=by-3&&p.getY()<=by+MAX_Y+1))return false;
        var p=progress(l);var state=new CompoundTag();state.putBoolean("Checked",true);state.putInt("ReferenceVersion",1);state.putInt("PlayerTemplateVersion",1);
        p.sites.put(key(r),state);p.setDirty();
        r.removeWarmShelter(new RouteConstants.ShelterBox(ox+33,by+1,oz-16,ox+58,by+5,oz+16));
        r.removeWarmShelter(new RouteConstants.ShelterBox(ox+26,by+1,oz-16,ox+44,by+11,oz+11));
        return true;
    }
    public static boolean contains(RouteSavedData r,BlockPos p) {
        return r.isInitialized()&&p.getX()>=r.getOriginX()+MIN_X&&p.getX()<=r.getOriginX()+MAX_X
                &&p.getZ()>=r.getOriginZ()+MIN_Z&&p.getZ()<=r.getOriginZ()+MAX_Z
                &&p.getY()>=r.getBedY()-2&&p.getY()<=r.getBedY()+MAX_Y;
    }
    /** Authored tall halls exceed the generic 12-block shelter probe. No warmth in uncovered yard. */
    public static boolean isSheltered(ServerLevel level,BlockPos feet) {
        return isSheltered(level,RouteSavedData.get(level),feet);
    }
    public static boolean isSheltered(ServerLevel level,RouteSavedData route,BlockPos feet) {
        if(!contains(route,feet)||level.getChunkSource().getChunkNow(feet.getX()>>4,feet.getZ()>>4)==null)return false;
        for(int y=feet.getY()+2;y<=Math.min(level.getMaxBuildHeight()-1,route.getBedY()+MAX_Y);y++){
            var pos=new BlockPos(feet.getX(),y,feet.getZ());var state=level.getBlockState(pos);
            if(!state.is(BlockTags.LEAVES)&&!state.is(BlockTags.LOGS)&&!state.getCollisionShape(level,pos).isEmpty())return true;
        }
        return false;
    }
    public static boolean lightsOff(ServerLevel l) {
        var r=RouteSavedData.get(l);var s=progress(l).sites.getCompound(key(r));
        return r.isInitialized()&&s.getBoolean("Complete")&&s.getBoolean("LightsOff");
    }
    public static int remainingHeat(long now,long deadline) {return (int)Math.max(0,Math.min(600,deadline-now));}
    public static int coolingTicks(ServerLevel l,BlockPos pos) {
        var r=RouteSavedData.get(l);if(!contains(r,pos)||!lightsOff(l))return 0;
        return remainingHeat(l.getGameTime(),progress(l).sites.getCompound(key(r)).getLong("HeatUntil"));
    }
    public static boolean storageLocked(ServerLevel l,BlockPos pos) {
        var r=RouteSavedData.get(l);return contains(r,pos)&&progress(l).sites.getCompound(key(r)).getBoolean("Complete")&&!lightsOff(l);
    }
    public static int controlLights(net.minecraft.commands.CommandSourceStack source,String mode) {
        var level=source.getLevel();var route=RouteSavedData.get(level);var saved=progress(level);var state=saved.sites.getCompound(key(route));
        if(!route.isInitialized()||!state.getBoolean("Complete")) {
            source.sendFailure(net.minecraft.network.chat.Component.literal("Сначала нужен полностью построенный стартовый особняк в этом измерении."));return 0;
        }
        for(int x=Math.floorDiv(route.getOriginX()+MIN_X,16);x<=Math.floorDiv(route.getOriginX()+MAX_X,16);x++)
            for(int z=Math.floorDiv(route.getOriginZ()+MIN_Z,16);z<=Math.floorDiv(route.getOriginZ()+MAX_Z,16);z++)level.getChunk(x,z);
        int changed=setLights(level,route,mode);
        boolean on=!lightsOff(level);
        source.sendSuccess(()->net.minecraft.network.chat.Component.literal("Свет и камин в особняке "+(on?"включены":"выключены")+". Изменено источников: "+changed),true);return 1;
    }
    /** Physical interaction is local, survival-safe and never force-loads the house. */
    public static boolean toggleLightsFromFixture(ServerLevel level,BlockPos pos,net.minecraft.world.entity.player.Player player) {
        if(level==null||pos==null||player==null||player.level()!=level||!player.isAlive()||player.isRemoved()
                ||player.isSpectator()||!player.mayBuild()||com.snowyrails.cold.PlayerActionState.isIncapacitated(player)
                ||!com.snowyrails.train.ShipInteractionReach.within(player.position(),net.minecraft.world.phys.Vec3.atCenterOf(pos),36)
                ||level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null)return false;
        var route=RouteSavedData.get(level);
        if(!contains(route,pos)||!progress(level).sites.getCompound(key(route)).getBoolean("Complete")
                ||!MansionLighting.controlled(level.getBlockState(pos)))return false;
        for(int x=Math.floorDiv(route.getOriginX()+MIN_X,16);x<=Math.floorDiv(route.getOriginX()+MAX_X,16);x++)
            for(int z=Math.floorDiv(route.getOriginZ()+MIN_Z,16);z<=Math.floorDiv(route.getOriginZ()+MAX_Z,16);z++)
                if(level.getChunkSource().getChunkNow(x,z)==null){
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.snowyrails.mansion_switch_unloaded"),true);return false;
                }
        setLights(level,route,"toggle");
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(lightsOff(level)
                ?"message.snowyrails.mansion_switch_off":"message.snowyrails.mansion_switch_on"),true);
        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.LEVER_CLICK,net.minecraft.sounds.SoundSource.BLOCKS,.6F,lightsOff(level)?.6F:.8F);
        return true;
    }
    private static int setLights(ServerLevel level,RouteSavedData route,String mode) {
        var saved=progress(level);var state=saved.sites.getCompound(key(route));
        MansionLighting.migrate(level,route);
        boolean on=mode.equals("on")||(mode.equals("toggle")&&state.getBoolean("LightsOff"));
        boolean startingCooldown=!on&&!state.getBoolean("LightsOff");
        int changed=MansionLighting.apply(level,route,on);
        if(!on&&!state.getBoolean("LightsOff"))state.putLong("HeatUntil",level.getGameTime()+600);
        if(on)state.remove("HeatUntil");
        if(on)for(var player:level.players())if(contains(route,player.blockPosition())&&player.containerMenu!=player.inventoryMenu)player.closeContainer();
        MansionSupplies.populate(level,route);
        state.putBoolean("LightsOff",!on);state.putInt("LightingVersion",1);saved.sites.put(key(route),state);saved.setDirty();
        if(startingCooldown)for(var player:level.players())if(contains(route,player.blockPosition()))
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.snowyrails.mansion_urgent")
                    .withStyle(net.minecraft.ChatFormatting.GOLD,net.minecraft.ChatFormatting.BOLD));
        return changed;
    }
    public static boolean buildStep(ServerLevel level,RouteSavedData route,int budget) {
        var progress=progress(level);var state=progress.sites.getCompound(key(route));
        if(state.getBoolean("Complete")) {
            if(state.getInt("FestiveRefreshVersion")<1&&HouseFestiveRefresh.apply(level,route)) {
                state.putInt("FestiveRefreshVersion",1);progress.sites.put(key(route),state);progress.setDirty();
            }
            if(state.getInt("SuppliesVersion")<1&&MansionSupplies.populate(level,route)) {
                state.putInt("SuppliesVersion",1);progress.sites.put(key(route),state);progress.setDirty();
            }
            if(state.getInt("LightingVersion")<1&&MansionLighting.migrate(level,route)) {
                if(state.getBoolean("LightsOff"))MansionLighting.apply(level,route,false);
                state.putInt("LightingVersion",1);progress.sites.put(key(route),state);progress.setDirty();
            }
            if(state.getInt("CarpetBackingVersion")<1&&PlayerHouseTemplate.load(level).applyCarpetBackingIfLoaded(level,
                    route.getOriginX()+MIN_X,route.getBedY()-PlayerHouseTemplate.GROUND_LAYER,route.getOriginZ()+MIN_Z)) {
                state.putInt("CarpetBackingVersion",1);progress.sites.put(key(route),state);progress.setDirty();
            }
            if(state.getInt("TreeGiftsVersion")<1&&PlayerHouseTemplate.load(level).applyTreeGiftsIfLoaded(level,
                    route.getOriginX()+MIN_X,route.getBedY()-PlayerHouseTemplate.GROUND_LAYER,route.getOriginZ()+MIN_Z)) {
                state.putInt("TreeGiftsVersion",1);progress.sites.put(key(route),state);progress.setDirty();
            }
            return true;
        }
        // An old partial build is also a protected old site, not permission to bulldoze it.
        if(state.getBoolean("Checked")&&state.getInt("PlayerTemplateVersion")==0)return false;
        if(!loaded(level,route))return false;
        int ox=route.getOriginX(),by=route.getBedY(),oz=route.getOriginZ();
        if(!state.getBoolean("Checked")) {
            for(int x=MIN_X;x<=MAX_X;x++)for(int z=MIN_Z;z<=MAX_Z;z++)for(int y=-3;y<=MAX_Y;y++) {
                var p=new BlockPos(ox+x,by+y,oz+z);var s=level.getBlockState(p);
                boolean natural=s.isAir()||s.canBeReplaced()||s.is(BlockTags.DIRT)||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)
                        ||s.is(Blocks.STONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)
                        ||s.is(Blocks.ICE)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.BLUE_ICE)||s.is(Blocks.WATER)||s.is(Blocks.DEEPSLATE)
                        ||s.is(Blocks.ANDESITE)||s.is(Blocks.COBBLESTONE)||s.is(Blocks.CLAY);
                if(!natural||level.getBlockEntity(p)!=null)return false;
            }
            state.putBoolean("Checked",true);state.putInt("ReferenceVersion",1);state.putInt("PlayerTemplateVersion",1);
        }
        var template=PlayerHouseTemplate.load(level);
        int column=state.getInt("Column");
        for(int n=0;n<Math.max(1,Math.min(128,budget))&&column<COLUMNS;n++,column++) {
            if(column>=HOUSE_COLUMNS) {
                int index=column-HOUSE_COLUMNS,x=MIN_X-MARGIN+index/APRON_LENGTH,z=MIN_Z-MARGIN+index%APRON_LENGTH;
                if(x<MIN_X||x>MAX_X||z<MIN_Z||z>MAX_Z)HouseLandscapeBlend.column(level,ox,by,oz,x,z);
                continue;
            }
            int x=MIN_X+column/WIDTH,z=MIN_Z+column%WIDTH;
            for(int y=-3;y<=MAX_Y;y++) {
                var p=new BlockPos(ox+x,by+y,oz+z);
                // Explicit replacement removes old furniture inventories, with no item duplication.
                if(level.getBlockEntity(p)!=null)level.removeBlockEntity(p);
                level.setBlock(p,template.placementState(x-MIN_X,y+PlayerHouseTemplate.GROUND_LAYER,z-MIN_Z),2|16);
            }
        }
        state.putInt("Column",column);
        if(column==COLUMNS) {
            template.restoreBlockEntities(level,ox+MIN_X,by-PlayerHouseTemplate.GROUND_LAYER,oz+MIN_Z);
            state.putInt("PlayerTemplateVersion",1);
            template.applyCarpetBackingIfLoaded(level,ox+MIN_X,by-PlayerHouseTemplate.GROUND_LAYER,oz+MIN_Z);
            template.applyTreeGiftsIfLoaded(level,ox+MIN_X,by-PlayerHouseTemplate.GROUND_LAYER,oz+MIN_Z);
            state.putInt("FestiveRefreshVersion",1);state.putInt("LightingVersion",1);state.putInt("CarpetBackingVersion",1);state.putInt("TreeGiftsVersion",1);state.putBoolean("Complete",true);
        }
        progress.sites.put(key(route),state);progress.setDirty();return state.getBoolean("Complete");
    }
}
