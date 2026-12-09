package com.snowyrails.world;

import com.snowyrails.block.DepotFixtureBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.world.StationBuilder.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Heated three-track terminal. No shops trade; side tracks are deliberately empty. */
final class NorthernDepot {
    static final int HALF_WIDTH = 38, FRONT = -52, BACK = 58;
    private static final Map<UUID, Long> LAST_ANNOUNCEMENT = new HashMap<>();
    private NorthernDepot() { }

    private static class Upgrade extends SavedData {
        int row = FRONT, decoration, city;
        boolean complete;
        static Upgrade load(CompoundTag tag) {
            Upgrade d = new Upgrade();
            d.row = tag.getInt("Row"); d.decoration = tag.getInt("Decoration");
            d.city = tag.getInt("City"); d.complete = tag.getBoolean("Complete");
            return d;
        }
        @Override public CompoundTag save(CompoundTag tag) {
            tag.putInt("Row", row); tag.putInt("Decoration", decoration);
            tag.putInt("City", city); tag.putBoolean("Complete", complete); return tag;
        }
    }
    private static Upgrade progress(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Upgrade::load, Upgrade::new, "snowyrails_northern_depot_v2");
    }

    static void build(ServerLevel level, int ox, int by, int sz, List<RouteConstants.ShelterBox> warm) {
        Canvas c = new Canvas(level, ox, by, sz, 0xDEC0160L);
        for (int z = FRONT; z <= BACK; z++) buildRow(c, z);
        for (int n = 0; n < 12; n++) decorate(c, n);
        // Flat-world city is now chunk-streamed by DepotApproachLayout, seven layers
        // per side. Do not build the obsolete two-row houses on top of that plan.
        if (!com.snowyrails.world.gen.SnowyPlainsChunkGenerator.isSnowyRailsWorld(level))
            for (int n = 0; n < 32; n++) cityHouse(c, n);
        populate(c);
        StationSetpieces.restoreDepotIntake(level, ox, by, sz);
        warm.add(c.box(-38, 0, FRONT, 38, 27, BACK));
        Upgrade p = progress(level); p.complete = true; p.setDirty();
    }

    /** Existing depots are rebuilt in bounded slices, resuming after a restart. */
    static void tick(ServerLevel level, RouteSavedData route, double trainZ) {
        if (!route.isStationBuilt(4)) return;
        int sz = route.getOriginZ() + 20000;
        boolean near = Math.abs(trainZ - sz) < 320;
        for (var player : level.players()) if (Math.abs(player.getZ() - sz) < 180
                && Math.abs(player.getX() - route.getOriginX()) < 150) near = true;
        if (!near) return;
        int by = route.isFlatWorld() ? com.snowyrails.world.gen.SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        Canvas c = new Canvas(level, route.getOriginX(), by, sz, 0xDEC0160L);
        Upgrade p = progress(level);
        if (!p.complete) {
            if (p.row <= BACK) {
                // Require the whole row to be loaded; no giant synchronous chunk request.
                for (int x = -38; x <= 38; x++) if (!loaded(level, c.ox + x, sz + p.row)) return;
                if (p.row == FRONT) {
                    for (var resident : level.getEntitiesOfClass(SurvivorEntity.class,
                            new AABB(c.ox-38,by,sz+FRONT,c.ox+38,by+29,sz+BACK))) {
                        if (resident.getRole() == SurvivorEntity.ROLE_DEPOT_RESIDENT) resident.discard();
                    }
                }
                buildRow(c, p.row++);
            } else if (p.decoration < 12) {
                for (int x = -38; x <= 38; x += 8) for (int z = FRONT; z <= BACK; z += 8)
                    if (!loaded(level, c.ox + x, sz + z)) return;
                decorate(c, p.decoration++);
            } else if (p.decoration == 12) {
                populate(c);
                StationSetpieces.restoreDepotIntake(level, c.ox, by, sz);
                route.addWarmShelter(c.box(-38, 0, FRONT, 38, 27, BACK));
                p.decoration++;
            } else if (p.city < 32 && !route.isFlatWorld()) {
                int n = p.city;
                int[] site = citySite(n);
                for (int x = site[0]; x <= site[0] + 14; x += 7) for (int z = site[1]; z <= site[1] + 26; z += 13)
                    if (!loaded(level, c.ox + x, sz + z)) return;
                cityHouse(c, p.city++);
            } else {
                p.complete = true;
            }
            p.setDirty();
        }
        if (p.row > BACK || p.complete) announcements(level, c.ox, by, sz);
    }
    private static boolean loaded(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(Math.floorDiv(x, 16), Math.floorDiv(z, 16)) != null;
    }
    /** Do not erase any container/block-entity inventory during the authorised replacement. */
    private static void put(Canvas c, int x, int y, int z, BlockState state) {
        // The incoming three conductors still terminate at the original intake.
        // Reserve them even where the larger hall now extends over the approach.
        if (z >= -63 && z <= -36 && ((x == -12 || x == -6)
                && y == RouteConstants.powerLinePhaseOffsetY(20000 + z)
                || x == -9 && y == RouteConstants.powerLineShieldOffsetY(20000 + z))) {
            state = Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z);
        }
        BlockPos p = new BlockPos(c.ox + x, c.by + y, c.oz + z);
        BlockState existing = c.level.getBlockState(p);
        if (!existing.equals(state) && !existing.hasBlockEntity()) c.set(x,y,z,state);
    }
    private static void put(Canvas c, int x, int y, int z, Block block) { put(c,x,y,z,block.defaultBlockState()); }
    private static BlockState facing(Block block, Direction dir) {
        return block.defaultBlockState().setValue(DepotFixtureBlock.FACING, dir);
    }

    static void buildRow(Canvas c, int z) {
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
        for (int x = -38; x <= 38; x++) {
            int lane = Math.abs(x) <= 3 ? 0 : Math.abs(x + 20) <= 3 ? -20 : Math.abs(x - 20) <= 3 ? 20 : 999;
            int roof = 23 + (38 - Math.abs(x)) / 10;
            for (int y = -4; y <= 29; y++) {
                // Shipyard train is elsewhere; this also protects a static train in the centre bay.
                if (Math.abs(x) <= 3 && y >= 1 && y <= 10 && z < 48) continue;
                BlockState state = Blocks.AIR.defaultBlockState();
                if (y < 0) state = Blocks.STONE_BRICKS.defaultBlockState();
                else if (y == 0) state = lane != 999 ? Blocks.GRAVEL.defaultBlockState() : ModBlocks.DEPOT_FLOOR.get().defaultBlockState();
                else if (lane == 999 && y <= 2) state = y == 2
                        ? ModBlocks.DEPOT_FLOOR.get().defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                else if (y == roof) state = ModBlocks.DEPOT_WALL.get().defaultBlockState();
                else if (y == roof + 1) state = Blocks.SNOW_BLOCK.defaultBlockState();
                else if ((Math.abs(x) == 38 || z == BACK || z == FRONT) && y < roof) {
                    boolean portal = z == FRONT && (Math.abs(x) <= 5 || Math.abs(x - 20) <= 4 || Math.abs(x + 20) <= 4) && y <= 11;
                    boolean doors = z == BACK && Math.abs(x - 10) <= 2 && y <= 4;
                    if (!portal && !doors) state = y >= 9 && y <= 16 && Math.floorMod(z,12) > 2
                            ? Blocks.GLASS.defaultBlockState() : ModBlocks.DEPOT_WALL.get().defaultBlockState();
                }
                put(c,x,y,z,state);
            }
            if (z == FRONT && lane == 999 && Math.abs(x)<38 && loaded(c.level,c.ox+x,c.oz+z-2)) {
                BlockState stair=Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING,Direction.SOUTH);
                put(c,x,1,z-2,stair);
                put(c,x,2,z-1,stair);
            }
            if (lane != 999 && z <= 47) {
                if (Math.abs(x - lane) == 2) put(c,x,1,z,rail);
                if (Math.floorMod(z,2) == 0) put(c,x,0,z,Blocks.DARK_OAK_PLANKS);
            }
            if (Math.abs(x) == 4 || Math.abs(x) == 16 || Math.abs(x) == 24)
                put(c,x,2,z,Blocks.YELLOW_TERRACOTTA);
            if (Math.floorMod(z + 46, 12) == 0 && (Math.abs(x) == 8 || Math.abs(x) == 30)) {
                for (int y=1;y<roof;y++) put(c,x,y,z,ModBlocks.DEPOT_COLUMN.get());
            }
            if (Math.floorMod(z + 46,12) == 0 && Math.abs(x) > 5)
                put(c,x,20,z,ModBlocks.DEPOT_TRUSS.get());
            if (Math.floorMod(z, 12) == 0 && Math.floorMod(x, 6) == 0)
                put(c,x,21,z,Blocks.SEA_LANTERN);
        }
    }

    private static void putDecor(Canvas c,int x,int y,int z,Block block) { put(c,x,y+2,z,block); }
    private static void putDecor(Canvas c,int x,int y,int z,BlockState state) { put(c,x,y+2,z,state); }

    private static void decorate(Canvas c, int section) {
        int z = -46 + section * 8;
        for (int side : new int[]{-1,1}) {
            Direction face = side < 0 ? Direction.EAST : Direction.WEST;
            // Every platform has benches, clocks and a timetable. Keep all three track envelopes empty.
            for (int x : new int[]{12,33}) {
                for (int dz=0;dz<3;dz++) putDecor(c,side*x,1,z+dz,
                        ModBlocks.DEPOT_BENCH.get().defaultBlockState().setValue(TrainChairBlock.FACING,face));
                for (int y=1;y<=3;y++) putDecor(c,side*(x+1),y,z,ModBlocks.DEPOT_COLUMN.get());
                putDecor(c,side*(x+1),3,z,facing(ModBlocks.DEPOT_TIMETABLE.get(),face));
            }
            for (int x=7;x<=35;x++) putDecor(c,side*x,7,z,facing(ModBlocks.DEPOT_GARLAND.get(),Direction.NORTH));
            putDecor(c,side*7,6,z,facing(ModBlocks.DEPOT_SIGN.get(),face));
            if (section == 2 || section == 8)
                putDecor(c,side*37,6,z,facing(ModBlocks.DEPOT_CLOCK.get(),face));
            if (section % 3 == 0) kiosk(c,side,z);
        }
        if (section == 10) tree(c);
    }

    private static void kiosk(Canvas c, int side, int z) {
        for (int dx=29;dx<=36;dx++) for (int dz=z;dz<=z+4;dz++) {
            putDecor(c,side*dx,1,dz,Blocks.SPRUCE_PLANKS);
            putDecor(c,side*dx,5,dz,Blocks.DARK_OAK_SLAB);
            if (dx == 36 || dz == z || dz == z+4) for (int y=2;y<=4;y++) putDecor(c,side*dx,y,dz,Blocks.SPRUCE_PLANKS);
            if (dx==29) { putDecor(c,side*dx,2,dz,Blocks.DARK_OAK_PLANKS);putDecor(c,side*dx,3,dz,Blocks.GLASS); }
        }
        putDecor(c,side*29,4,z+2,facing(z<0 ? ModBlocks.DEPOT_KIOSK_FOOD.get():ModBlocks.DEPOT_KIOSK_NEWS.get(),side<0?Direction.EAST:Direction.WEST));
        putDecor(c,side*32,2,z+1,ModBlocks.TRAIN_SAMOVAR.get());
        putDecor(c,side*32,2,z+3,ModBlocks.TRAIN_BOOKSHELF.get());
        putDecor(c,side*33,4,z+2,Blocks.LANTERN);
    }
    private static void tree(Canvas c) {
        int tx=11,tz=38;
        for(int y=1;y<=16;y++) putDecor(c,tx,y,tz,Blocks.SPRUCE_LOG);
        for(int y=3;y<=15;y++) {
            int r=Math.max(1,(17-y)/3);
            if(y%3==0)r++;
            for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
                if(Math.abs(dx)+Math.abs(dz)>r+1 || dx==0&&dz==0) continue;
                putDecor(c,tx+dx,y,tz+dz,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
                if ((Math.abs(dx)==r || Math.abs(dz)==r) && Math.floorMod(dx*7+dz*11+y,5)==0)
                    putDecor(c,tx+dx,y,tz+dz,(y+dx)%2==0?ModBlocks.DEPOT_ORNAMENT_RED.get():ModBlocks.DEPOT_ORNAMENT_GOLD.get());
            }
        }
        putDecor(c,tx,17,tz,ModBlocks.DEPOT_TREE_STAR.get());
        for(int dx=-3;dx<=3;dx++) if(dx!=0)putDecor(c,tx+dx,1,tz-3,dx%2==0?Blocks.RED_WOOL:Blocks.GREEN_WOOL);
    }

    private static int[] citySite(int n) {
        int slot=n/4, row=(n/2)%2, side=n%2==0?-1:1;
        int z=-300+slot*50+(row==1?18:0);
        int taper=Math.max(0,180+z)/18;
        int distance=61+row*30-taper+(slot*7+row*3)%9;
        return new int[]{side>0?distance:-distance-13,z};
    }
    private static void cityHouse(Canvas c,int n) {
        int[] site=citySite(n);int x0=site[0],z0=site[1];
        var h=new DepotApproachLayout.House(100+n,x0,z0,14,27,3+n%2,n%4,c.level.getSeed()^(n*0x632BE59BL));
        for(int x=x0;x<x0+14;x++)for(int z=z0;z<z0+27;z++) {
            for(int y=-14;y<=64;y++) {
                BlockState s=y<0?Blocks.DIRT.defaultBlockState():y==0?Blocks.SNOW_BLOCK.defaultBlockState():DepotApproachDistrict.blockAt(List.of(h),x,y,z);
                if(y==1&&s.isAir())s=Blocks.SNOW.defaultBlockState();
                put(c,x,y,z,s);
            }
        }
    }
    private static void populate(Canvas c) {
        var residents=c.level.getEntitiesOfClass(SurvivorEntity.class,new AABB(c.ox-42,c.by-2,c.oz-56,c.ox+42,c.by+30,c.oz+62));
        // Remove only old depot staff, never unrelated creatures or player mounts.
        for(var resident:residents) if(resident.getRole()!=SurvivorEntity.ROLE_HOUSE_RESIDENT) resident.discard();
        String[] names={"Дежурная по станции","Пассажир","Проводник","Встречающий"};
        for(int side:new int[]{-1,1})for(int n=0;n<6;n++) {
            int x=side*(n%2==0?11:27),z=-32+n*14;
            c.spawnDepotResident(x,3,z,x,3,z,3,n%3);
        }
        for(var resident:c.level.getEntitiesOfClass(SurvivorEntity.class,new AABB(c.ox-38,c.by,c.oz-52,c.ox+38,c.by+25,c.oz+58))) {
            if(resident.getRole()==SurvivorEntity.ROLE_DEPOT_RESIDENT) {
                resident.setCustomName(net.minecraft.network.chat.Component.literal(names[Math.floorMod(resident.getId(),names.length)]));
                resident.setCustomNameVisible(false);
            }
        }
    }
    private static void announcements(ServerLevel level,int ox,int by,int sz) {
        long now=level.getGameTime();
        for(var player:level.players()) {
            if(Math.abs(player.getX()-ox)>38||player.getZ()<sz+FRONT||player.getZ()>sz+BACK||Math.abs(player.getY()-by)>27) {
                LAST_ANNOUNCEMENT.remove(player.getUUID());continue;
            }
            Long last=LAST_ANNOUNCEMENT.get(player.getUUID());
            if(last==null||now-last>=3600||now<last) {
                player.playNotifySound(ModSounds.DEPOT_ANNOUNCEMENT.get(),SoundSource.VOICE,0.7F,1.0F);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("Станция Северная. Добро пожаловать домой!"),false);
                LAST_ANNOUNCEMENT.put(player.getUUID(),now);
            }
        }
        LAST_ANNOUNCEMENT.keySet().removeIf(id->level.getPlayerByUUID(id)==null);
    }
}
