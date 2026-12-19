package com.snowyrails.world;

import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.block.VillageBilliardTableBlock;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.StationBuilder.Canvas;
import com.snowyrails.world.VillageLayout.House;
import com.snowyrails.world.VillageLayout.HouseType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The existing streamed campaign station, now a large, abandoned Soviet village. */
final class StationTwoVillage {
    private StationTwoVillage() { }

    static void build(ServerLevel level, int ox, int by, int sz, List<ShelterBox> coldRuins) {
        Canvas c = new Canvas(level, ox, by, sz, 0x2200A802L);

        // Paths are prepared before the houses, locally rather than by levelling the
        // entire village. No path or parcel enters the rails/power-line envelope.
        Set<Long> prepared = new HashSet<>();
        for(long path:VillageLayout.paths())pathColumn(c,prepared,(int)(path>>32),(int)path);
        // Join the two halves on foot at the track bed. Leave the actual railway
        // untouched and only clear natural snow at the low power-line shoulder;
        // this crossway is midway between the 32-block-spaced pylons.
        for (int z = -1; z <= 1; z++) {
            for (int x = -15; x <= 15; x++) {
                if (x >= -4 && x <= 4) continue;
                if (x >= -12 && x <= 8) crossingShoulder(c, x, z);
                else pathColumn(c, prepared, x, z);
            }
        }
        // The east square occupies a deliberately empty parcel.
        for (int x = 34; x <= 40; x++) {
            for (int z = -1; z <= 1; z++) pathColumn(c, prepared, x, z);
        }

        for (House house : VillageLayout.houses()) buildHouse(c, house, coldRuins);
        trimVillageSnow(c);
        // The winter preset grows its forest ring in biome decoration. Other
        // generators use the vanilla spruce feature at this route-relative site.
        VillageForest.plantInClassicWorld(c);
        buildWell(c, 42, 0);
        c.essentialCampfire(38, 1, 3, Direction.WEST);
        // Three additional player-lit rests for 35 houses, far sparser than the tower's 14 floors.
        for(int z:new int[]{-48,0,48})c.coldCampfire(-14,1,z,Direction.EAST);
        // Existing Tier-2 bandits patrol the lanes; no new entity or zombie replacement.
        var patrols=new java.util.ArrayList<>(VillageLayout.paths());
        int patrolCount=CampaignCampfires.villagePatrolCount(level.getDifficulty());
        for(int n=0;n<patrolCount;n++) {
            long key=patrols.get(n*patrols.size()/patrolCount);
            int x=(int)(key>>32),z=(int)key;
            c.set(x,1,z,Blocks.AIR);c.set(x,2,z,Blocks.AIR);
            c.spawnBandit(x,1,z,x,1,z,5,2);
        }
        c.ensureTrackCorridorClear(-70, 70);
    }

    /** Rescue already saved village bandits from old full-block drifts, loaded chunks only. */
    static void tick(ServerLevel level,RouteSavedData route) {
        if(!route.isStationBuilt(2)||level.getGameTime()%40!=0)return;
        int ox=route.getOriginX(),by=route.getBedY(),sz=route.getOriginZ()+10000;
        if(level.players().stream().noneMatch(p->Math.abs(p.getX()-ox)<100&&Math.abs(p.getZ()-sz)<110))return;
        // Remove only weather snow beneath an intact roof; never clear containers/furniture.
        for(House h:VillageLayout.houses())for(int x=h.minX()+1;x<h.maxX();x++)for(int z=h.minZ()+1;z<h.maxZ();z++) {
            boolean covered=false;
            for(int y=h.wallTop()+10;y>=1;y--) {
                BlockPos p=new BlockPos(ox+x,by+y,sz+z);if(!level.hasChunkAt(p))continue;
                var state=level.getBlockState(p);
                if(state.is(ModBlocks.RURAL_ROOF.get())||state.is(ModBlocks.RURAL_FLUE_ROOF.get()))covered=true;
                else if(covered&&(state.is(Blocks.SNOW)||state.is(Blocks.POWDER_SNOW)))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            }
        }
        for(var bandit:level.getEntitiesOfClass(com.snowyrails.entity.BanditEntity.class,
                new net.minecraft.world.phys.AABB(ox-55,by-2,sz-70,ox+55,by+25,sz+70))) {
            BlockPos feet=bandit.blockPosition();
            if(!isSnow(level.getBlockState(feet))&&!isSnow(level.getBlockState(feet.above())))continue;
            BlockPos best=null;double distance=Double.MAX_VALUE;
            for(long key:VillageLayout.paths()) {
                BlockPos target=new BlockPos(ox+(int)(key>>32),by+1,sz+(int)key);
                if(!level.hasChunkAt(target)||!level.getBlockState(target).isAir()||!level.getBlockState(target.above()).isAir()
                        ||!level.getBlockState(target.below()).isFaceSturdy(level,target.below(),Direction.UP))continue;
                double d=target.distSqr(feet);if(d<distance){distance=d;best=target;}
            }
            if(best!=null){bandit.getNavigation().stop();bandit.moveTo(best.getX()+0.5,best.getY()+0.05,best.getZ()+0.5,bandit.getYRot(),0);}
        }
    }
    private static boolean isSnow(BlockState s){return s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)
            ||s.is(Blocks.SNOW)&&s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS)>=6;}

    private static void trimVillageSnow(Canvas c) {
        for(House h:VillageLayout.houses())for(int x=h.minX()-3;x<=h.maxX()+3;x++)for(int z=h.minZ()-3;z<=h.maxZ()+3;z++) {
            if(x>=-12&&x<=8)continue;
            boolean inside=false;
            for(House b:VillageLayout.houses())if(x>=b.minX()&&x<=b.maxX()&&z>=b.minZ()&&z<=b.maxZ()){inside=true;break;}
            if(inside)continue;
            for(int y=1;y<=12;y++) {
                BlockPos p=new BlockPos(c.ox+x,c.by+y,c.oz+z);
                BlockState old=c.level.getBlockState(p);
                if(old.is(Blocks.SNOW_BLOCK)||old.is(Blocks.SNOW)||old.is(Blocks.POWDER_SNOW))
                    c.set(x,y,z,Blocks.AIR);
            }
            if(c.level.getBlockState(new BlockPos(c.ox+x,c.by+1,c.oz+z)).isAir()
                    &&!VillageLayout.paths().contains(VillageLayout.key(x,z)))c.snow(x,1,z,1+Math.floorMod(x+z,3));
        }
    }

    private static void pathColumn(Canvas c, Set<Long> prepared, int x, int z) {
        if (x >= -12 && x <= 8) return;
        for(House h:VillageLayout.houses())if(x>=h.minX()&&x<=h.maxX()&&z>=h.minZ()&&z<=h.maxZ())return;
        long key = ((long) x << 32) ^ (z & 0xffffffffL);
        if (!prepared.add(key)) return;
        int wx = c.ox + x, wz = c.oz + z;
        int top = Math.min(c.by + 15, c.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz));
        for (int y = c.by + 1; y < top; y++) {
            c.cursor.set(wx, y, wz);
            BlockState old = c.level.getBlockState(c.cursor);
            if (!old.isAir() && !old.hasBlockEntity()) {
                c.level.setBlock(c.cursor, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        c.supportDown(x, z, x, z, -1, 20, Blocks.STONE.defaultBlockState());
        int mottled = Math.floorMod(x * 23 + z * 37, 9);
        c.set(x, 0, z, mottled < 2 ? Blocks.COARSE_DIRT : mottled == 2 ? Blocks.COBBLESTONE : ModBlocks.RURAL_ROAD.get());
        if (mottled == 0) c.snow(x, 1, z, 1);
    }

    private static void crossingShoulder(Canvas c, int x, int z) {
        BlockPos ground = new BlockPos(c.ox + x, c.by, c.oz + z);
        BlockState old = c.level.getBlockState(ground);
        // Do not damage the line's foundations or a player's structures.
        if (old.hasBlockEntity() || !(old.is(BlockTags.DIRT) || old.is(Blocks.STONE)
                || old.is(Blocks.GRAVEL) || old.is(Blocks.SNOW_BLOCK) || old.is(Blocks.SNOW))) return;
        c.set(x, 0, z, Blocks.GRAVEL);
        for (int dy = 1; dy <= 2; dy++) {
            BlockPos p = ground.above(dy);
            BlockState above = c.level.getBlockState(p);
            if (above.is(Blocks.SNOW) || above.is(Blocks.SNOW_BLOCK)) {
                c.level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    static void buildHouse(Canvas c, House h, List<ShelterBox> coldRuins) {
        int x0 = h.minX(), x1 = h.maxX(), z0 = h.minZ(), z1 = h.maxZ();
        int top = h.wallTop();
        Random random = new Random(c.level.getSeed() ^ (0x72B43D18L * h.number()));
        c.clearAir(x0 - 1, 1, z0 - 1, x1 + 1, top + 11, z1 + 1);
        c.supportDown(x0, z0, x1, z1, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                Block floor = edge ? ModBlocks.RURAL_STONE.get() : floorBlock(h);
                c.set(x, 0, z, floor);
                if (!edge) continue;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                boolean door = x == h.frontX() && z == h.z();
                boolean window = isWindow(h, x, z);
                for (int y = 1; y <= top; y++) {
                    if (door && y <= 2) continue;
                    boolean windowHeight = y == 2 || y == 3 || h.type().twoStorey() && (y == 6 || y == 7);
                    if (window && windowHeight) {
                        // Some panes remain, others are broken or boarded.
                        if (y % 4 == 2 && random.nextInt(4) == 0) c.set(x,y,z,Blocks.GLASS_PANE.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH,x==x0||x==x1)
                                .setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH,x==x0||x==x1)
                                .setValue(net.minecraft.world.level.block.IronBarsBlock.EAST,z==z0||z==z1)
                                .setValue(net.minecraft.world.level.block.IronBarsBlock.WEST,z==z0||z==z1));
                        else if (random.nextInt(9) == 0) c.set(x, y, z, ModBlocks.RURAL_BOARDS.get());
                        continue;
                    }
                    c.set(x, y, z, wallState(h, x, z, y, corner));
                }
            }
        }

        // Upper floor is a real walkable room, reached by a ladder through its floor.
        if (h.type().twoStorey()) {
            for (int x = x0 + 1; x < x1; x++) {
                for (int z = z0 + 1; z < z1; z++) {
                    if (x == x0 + 1 && z == z0 + 1) continue;
                    c.set(x, 4, z, floorBlock(h));
                }
            }
            for (int y = 1; y <= 5; y++) {
                c.set(x0 + 1, y, z0 + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            }
        }

        Direction outward = h.side() < 0 ? Direction.EAST : Direction.WEST;
        if (h.number() % 7 != 0) {
            c.door(h.frontX(), 1, h.z(), outward, DoorHingeSide.LEFT, Blocks.SPRUCE_DOOR, h.number() % 4 == 0);
        }
        buildPorchAndSign(c, h, outward);
        buildRoof(c, h, random);
        if(h.type()==HouseType.SHOP_HOUSE)furnishShop(c,h);else furnish(c,h,random);
        if (h.buriedInSnow()) snowAgainstHouse(c, h);
        if (h.collapsedRoof()) {
            // Snow and fallen timbers landed under the opening; keep the doorway clear.
            c.set(h.x() + 2, 1, h.z() - 1, Blocks.SNOW_BLOCK);
            c.snow(h.x() + 2, 2, h.z() - 1, 3);
            c.set(h.x() + 1, 1, h.z() - 2, Blocks.SPRUCE_SLAB);
        }
        brokenFence(c, h);
        decorateYard(c, h);
        coldRuins.add(c.box(x0, 1, z0, x1, top + 7, z1));
    }

    private static Block floorBlock(House h) { return ModBlocks.RURAL_FLOOR.get(); }

    private static boolean isWindow(House h, int x, int z) {
        if (x == h.minX() || x == h.maxX()) return Math.abs(z - h.z()) == 2;
        // End-wall windows do not sit behind the 3x2 hanging carpet.
        return (z == h.minZ() || z == h.maxZ()) && Math.abs(x - h.x()) == 2;
    }

    private static BlockState wallState(House h,int x,int z,int y,boolean corner) {
        if(corner)return ModBlocks.RURAL_TIMBER.get().defaultBlockState();
        int mark=Math.floorMod(x*31+z*17+h.number(),19);
        if(y==2&&mark==0)return ModBlocks.RURAL_MARKINGS.get((h.number()+x+z&Integer.MAX_VALUE)%10).get().defaultBlockState();
        if(h.number()%5>=2)return ModBlocks.RURAL_PALETTES.get(h.number()%3).get().defaultBlockState();
        return (h.type()==HouseType.TWO_STOREY_PLASTER||h.type()==HouseType.FARMHOUSE
                ?ModBlocks.RURAL_PLASTER.get():h.number()%2==0?ModBlocks.RURAL_BOARDS.get():ModBlocks.RURAL_TIMBER.get()).defaultBlockState();
    }

    private static void buildPorchAndSign(Canvas c, House h, Direction outward) {
        int porchX = h.frontX() + outward.getStepX();
        c.supportDown(porchX, h.z() - 1, porchX, h.z() + 1, -1, 18, Blocks.COBBLESTONE.defaultBlockState());
        for (int dz = -1; dz <= 1; dz++) {
            c.set(porchX, 0, h.z() + dz, ModBlocks.RURAL_FLOOR.get());
            if(h.number()%4!=1) {
                c.set(porchX,3,h.z()+dz,Blocks.SPRUCE_SLAB);
                c.snow(porchX,4,h.z()+dz,1);
            }
        }
        for (int dz : new int[]{-1, 1}) {
            c.set(porchX, 1, h.z() + dz, Blocks.SPRUCE_FENCE);
            c.set(porchX, 2, h.z() + dz, Blocks.SPRUCE_FENCE);
        }
        // Separate snow-capped, broken address post beside the gate, never over the door.
        c.deco(porchX,1,h.z()+3,ModBlocks.RURAL_ADDRESSES.get(h.number()-1).get(),outward);
        // Blue/white wooden trim makes the fronts read as old rural houses.
        Block trim = h.number() % 3 == 0 ? Blocks.LIGHT_BLUE_TERRACOTTA
                : h.number() % 3 == 1 ? Blocks.WHITE_TERRACOTTA : Blocks.CYAN_TERRACOTTA;
        for (int dz : new int[]{-2, 2}) {
            c.set(h.frontX(), 4, h.z() + dz, trim);
            if (h.type().twoStorey()) c.set(h.frontX(), 8, h.z() + dz, trim);
        }
        if (h.type() == HouseType.SHOP_HOUSE) {
            c.deco(porchX,4,h.z(),ModBlocks.RURAL_SHOP_SIGN.get(),outward);
            // Faded striped shop awning, with a taller open space at the door.
            for (int dz : new int[]{-3, -2, 2, 3}) {
                c.set(porchX, 3, h.z() + dz, Math.abs(dz) == 2 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
                c.snow(porchX, 4, h.z() + dz, 1);
            }
        } else if (h.type().twoStorey() && h.number() % 2 == 0) {
            // A narrow upper balcony gives some two-storey houses a different silhouette.
            for (int dz : new int[]{-3, -2, 2, 3}) {
                c.slab(porchX, 4, h.z() + dz, Blocks.SPRUCE_SLAB, true);
                c.set(porchX, 5, h.z() + dz, Blocks.SPRUCE_FENCE);
            }
        }
    }

    private static void buildRoof(Canvas c, House h, Random random) {
        int x0 = h.minX() - 1, x1 = h.maxX() + 1;
        int z0 = h.minZ() - 1, z1 = h.maxZ() + 1;
        int eave = h.wallTop() + 1;
        Block roof=ModBlocks.RURAL_ROOF.get();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int rise = h.gableAlongZ() ? Math.min(x - x0, x1 - x) : Math.min(z - z0, z1 - z);
                int y = eave + rise;
                int across = h.gableAlongZ() ? x - h.x() : z - h.z();
                int along = h.gableAlongZ() ? z - h.z() : x - h.x();
                int collapsedSlope = h.number() % 2 == 0 ? 2 : -2;
                boolean opening = h.collapsedRoof() && Math.abs(across - collapsedSlope) <= 1 && Math.abs(along) <= 1;
                if (opening) continue;
                c.set(x, y, z, roof);
                if (random.nextInt(5) != 0) c.snow(x, y + 1, z, random.nextInt(5) == 0 ? 2 : 1);
            }
        }
        // Close the triangular gable end walls; the interior remains open up to the roof.
        if (h.gableAlongZ()) {
            for (int x = h.minX(); x <= h.maxX(); x++) {
                int rise = Math.min(x - x0, x1 - x);
                for (int y = eave; y < eave + rise; y++) {
                    c.set(x, y, h.minZ(), ModBlocks.RURAL_BOARDS.get());
                    c.set(x, y, h.maxZ(), ModBlocks.RURAL_BOARDS.get());
                }
            }
        } else {
            for (int z = h.minZ(); z <= h.maxZ(); z++) {
                int rise = Math.min(z - z0, z1 - z);
                for (int y = eave; y < eave + rise; y++) {
                    c.set(h.minX(), y, z, ModBlocks.RURAL_BOARDS.get());
                    c.set(h.maxX(), y, z, ModBlocks.RURAL_BOARDS.get());
                }
            }
        }
        int peak = eave + (h.gableAlongZ() ? h.type().width() / 2 + 1 : h.type().depth() / 2 + 1);
        c.set(h.x(), peak, h.z(), roof);
        // No red roof beacon in the abandoned village.
    }

    private static void furnish(Canvas c, House h, Random random) {
        int x0 = h.minX(), x1 = h.maxX(), z0 = h.minZ(), z1 = h.maxZ();
        // The two-part bed, usable table/chair, stocked dresser and a cold brick stove.
        bed(c, ModBlocks.RURAL_BED.get(),
                x0 + 1, 1, z1 - 1, Direction.EAST);
        int tableZ=h.number()%2==0?z0+1:z1-1;
        int chairZ=h.number()%2==0?z0+2:z1-2;
        c.deco(h.x(),1,tableZ,ModBlocks.RURAL_TABLE.get(),Direction.SOUTH);
        c.set(h.x(), 1, chairZ, ModBlocks.RURAL_STOOL.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.WEST));
        if(h.number()%3==0)c.set(h.x()-1,1,z0+2,Blocks.BROWN_CARPET);
        // Optional household identities; the bed/table/seat/stove/storage remain universal.
        if(h.number()%4==0)c.deco(x0+1,1,h.z()+1,ModBlocks.RURAL_EXTRAS.get(0).get(),Direction.EAST);
        if(h.number()%4==1)c.deco(x0+1,1,h.z()+1,ModBlocks.RURAL_EXTRAS.get(1).get(),Direction.EAST);
        if(h.number()%5==2)c.deco(x0+1,1,h.z()-1,ModBlocks.RURAL_EXTRAS.get(2).get(),Direction.EAST);
        if(h.number()%5==3)c.deco(x0+1,1,h.z()+1,ModBlocks.RURAL_EXTRAS.get(3).get(),Direction.EAST);
        if(h.number()%6==0)c.deco(x1-2,1,z1-1,ModBlocks.RURAL_EXTRAS.get(4).get(),Direction.NORTH);
        if(h.number()%6==1)c.deco(x0+1,2,h.z()+1,ModBlocks.RURAL_EXTRAS.get(5).get(),Direction.EAST);

        c.deco(x1-1,1,z0+1,ModBlocks.RURAL_STOVE.get(),Direction.WEST);
        for(int y=2;y<=h.wallTop()+5;y++) {
            var old=c.level.getBlockState(new BlockPos(c.ox+x1-1,c.by+y,c.oz+z0+1));
            Block flue=old.is(ModBlocks.RURAL_FLOOR.get())?ModBlocks.RURAL_FLUE_FLOOR.get():
                    old.is(ModBlocks.RURAL_ROOF.get())?ModBlocks.RURAL_FLUE_ROOF.get():ModBlocks.RURAL_FLUE.get();
            if(old.isAir()||old.is(ModBlocks.RURAL_FLOOR.get())||old.is(ModBlocks.RURAL_ROOF.get())||old.is(Blocks.SNOW))
                c.deco(x1-1,y,z0+1,flue,Direction.WEST);
        }

        // The iron stove has its own closed firebox; no extra campfire in the aisle.

        ResourceLocation loot = h.number() % 4 == 0 ? RouteConstants.LOOT_RUINED_HOUSE : RouteConstants.LOOT_STATION_2;
        Block storage = ModBlocks.RURAL_CHEST.get();
        c.lootBox(x1 - 1, 1, z1 - 1, storage, Direction.WEST, loot);
        if (h.number() % 3 == 0) {
            c.lootBox(x0 + 1, 1, z0 + 2, ModBlocks.RURAL_CHEST.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        }
        // Preserve both old guaranteed station-two caches, now in two central houses.
        if (h.row() == 4 && h.column() == 1) {
            c.bonusCrate(h.x() + 1, 1, z1 - 1, ModBlocks.RURAL_CHEST.get(), Direction.WEST,
                    new ItemStack(ModItems.TRAIN_COAL.get(), 6), new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                    new ItemStack(ModItems.MEDKIT.get(), 2), new ItemStack(ModItems.AMMO_BULLET.get(), 24));
        } else if (h.row() == 4 && h.column() == 2) {
            c.bonusCrate(h.x() + 1, 1, z1 - 1, ModBlocks.RURAL_CHEST.get(), Direction.WEST,
                    StationBuilder.buildBonusCacheForTier(2, true));
        }
        c.deco(h.x(),2,z1-1, ModBlocks.RURAL_NOTICES.get((h.number()-1)%ModBlocks.RURAL_NOTICES.size()).get(),Direction.NORTH);
        c.deco(x1-1,3,h.z()+1,ModBlocks.RURAL_COAT_PEGS.get(),Direction.WEST);
        c.set(x0+1,3,z1-1,Blocks.COBWEB);
        if(h.number()%3==0)c.deco(x1-1,1,h.z()-1,ModBlocks.RURAL_SEWING_DESK.get(),Direction.WEST);
        switch (h.type()) {
            case WORKSHOP -> {
                c.set(x0+1,1,h.z()-1,Blocks.CRAFTING_TABLE);
                c.set(x0+1,1,h.z()-2,Blocks.FURNACE);
                c.deco(h.x() + 1, 2, z1 - 1, ModBlocks.RURAL_COAT_PEGS.get(), Direction.NORTH);
            }
            case FARMHOUSE -> {
                c.set(x1-1,1,h.z()-1,ModBlocks.RURAL_CHEST.get()
                        .defaultBlockState().setValue(TrainStorageBlock.FACING, Direction.SOUTH));
                c.deco(x1-1,1,h.z()+1,ModBlocks.RURAL_WASHSTAND.get(),Direction.WEST);
            }
            case SHOP_HOUSE -> { /* dedicated shop is furnished below */ }
            case CLUB_HOUSE -> {
                c.deco(x1-1,1,h.z()-1,ModBlocks.RURAL_SEWING_DESK.get(),Direction.WEST);
                c.deco(x1-1,1,h.z()+1,ModBlocks.RURAL_CUPBOARD.get(),Direction.WEST);
                c.deco(x1-2,1,h.z()-1,ModBlocks.RURAL_STOOL.get(),Direction.EAST);
            }
            default -> {
                if (h.number() % 2 == 0) c.deco(x1-1,1,h.z()-1,ModBlocks.RURAL_CUPBOARD.get(),Direction.WEST);
            }
        }
        if (h.type().twoStorey()) {
            bed(c, ModBlocks.RURAL_BED.get(), x0 + 2, 5, z1 - 1, Direction.EAST);
            c.set(x1 - 1, 5, z1 - 1, ModBlocks.RURAL_BENCH.get().defaultBlockState()
                    .setValue(com.snowyrails.block.TrainSofaBlock.FACING, Direction.WEST));
            c.deco(h.x(),5,z0+1,ModBlocks.RURAL_TABLE.get(),Direction.SOUTH);
            c.set(h.x(),5,z0+2,ModBlocks.RURAL_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
            c.deco(h.x(),6,z1-1,ModBlocks.RURAL_NOTICES.get((h.number()+5)%ModBlocks.RURAL_NOTICES.size()).get(),Direction.NORTH);
            if (h.collapsedRoof()&&random.nextBoolean()) c.snow(x1 - 2, 5, z0 + 2, 1);
        }
    }

    private static void furnishShop(Canvas c,House h) {
        int x=h.x(),z=h.z();
        c.clearAir(h.minX()+1,1,h.minZ()+1,h.maxX()-1,3,h.maxZ()-1);
        // Counter faces the entrance. A full aisle remains on BOTH sides of it.
        for(int dz=-3;dz<=0;dz++)c.deco(x,1,z+dz,ModBlocks.RURAL_COUNTER.get(),Direction.WEST);
        c.deco(x,2,z-1,ModBlocks.RURAL_TILL.get(),Direction.EAST);
        // Partition with staff doorway, aligned with rear exit; not behind a fridge.
        for(int dz=-4;dz<=4;dz++)for(int y=1;y<=4;y++) {
            if(dz==2&&y<=2)continue;
            c.set(x+2,y,z+dz,ModBlocks.RURAL_BOARDS.get());
        }
        c.set(h.maxX(),1,z+2,Blocks.AIR);c.set(h.maxX(),2,z+2,Blocks.AIR);
        c.door(h.maxX(),1,z+2,Direction.EAST,DoorHingeSide.RIGHT,Blocks.SPRUCE_DOOR,true);
        c.deco(x-3,1,z-4,ModBlocks.RURAL_SHELF_TINS.get(),Direction.SOUTH);
        c.deco(x-2,1,z-4,ModBlocks.RURAL_SHELF_GRAIN.get(),Direction.SOUTH);
        c.deco(x-1,1,z-4,ModBlocks.RURAL_SHELF_BREAD.get(),Direction.SOUTH);
        c.deco(x-3,1,z+4,ModBlocks.RURAL_SHELF_DRINKS.get(),Direction.NORTH);
        c.deco(x-2,1,z+4,ModBlocks.RURAL_FREEZER.get(),Direction.NORTH);
        c.deco(x-1,1,z+4,ModBlocks.RURAL_DRINK_FRIDGE.get(),Direction.NORTH);
        // Separate stock products, one kind per shrink-wrapped pallet/rack.
        c.deco(x+4,1,z-3,ModBlocks.RURAL_STOCK_CHIPS.get(),Direction.WEST);
        c.deco(x+4,1,z-1,ModBlocks.RURAL_STOCK_DRINKS.get(),Direction.WEST);
        c.deco(x+3,1,z+4,ModBlocks.RURAL_STOCK_GRAIN.get(),Direction.WEST);
        c.lootBox(h.maxX()-1,1,h.maxZ()-1,ModBlocks.RURAL_CHEST.get(),Direction.WEST,h.number()%4==0?RouteConstants.LOOT_RUINED_HOUSE:RouteConstants.LOOT_STATION_2);
        c.deco(x-3,2,z-4,ModBlocks.RURAL_POSTER_SHOP.get(),Direction.SOUTH);
        c.set(x+3,3,z-4,Blocks.COBWEB);
        c.set(x-4,1,z+3,Blocks.SNOW);
    }

    private static void bed(Canvas c, Block block, int x, int y, int z, Direction facing) {
        BlockState foot = block.defaultBlockState().setValue(TrainBedBlock.FACING, facing)
                .setValue(TrainBedBlock.PART, BedPart.FOOT).setValue(TrainBedBlock.OCCUPIED, false);
        c.set(x, y, z, foot);
        c.set(x + facing.getStepX(), y, z + facing.getStepZ(), foot.setValue(TrainBedBlock.PART, BedPart.HEAD));
    }

    private static void snowAgainstHouse(Canvas c,House h) {
        int back=h.side()<0?h.minX()-1:h.maxX()+1;
        for(int z=h.minZ()+1;z<=h.minZ()+2;z++)c.snow(back,1,z,2+Math.floorMod(h.number()+z,3));
    }

    private static void brokenFence(Canvas c, House h) {
        if (h.type()==HouseType.SHOP_HOUSE || h.number() % 3 != 1 || h.buriedInSnow()) return;
        int back = h.side() < 0 ? h.minX() - 1 : h.maxX() + 1;
        for (int z = h.maxZ() - 3; z <= h.maxZ() - 1; z += 2) {
            c.set(back, 1, z, Blocks.SPRUCE_FENCE);
            c.snow(back, 2, z, 1);
        }
    }

    private static void decorateYard(Canvas c, House h) {
        int back = h.side() < 0 ? h.minX() - 1 : h.maxX() + 1;
        if (h.type() == HouseType.FARMHOUSE && !h.buriedInSnow()) {
            c.set(back, 1, h.z() + 1, Blocks.COMPOSTER);
            c.set(back, 1, h.z() + 2, Blocks.HAY_BLOCK);
            c.snow(back, 2, h.z() + 2, 1);
        } else if (h.type() == HouseType.WORKSHOP && !h.buriedInSnow()) {
            c.set(back, 1, h.z() + 1, Blocks.CHIPPED_ANVIL);
            c.barrel(back, 1, h.z() + 2, Direction.UP);
        } else if (h.type() == HouseType.LOG_COTTAGE && !h.buriedInSnow()) {
            c.pillar(back, 1, h.z() + 1, Blocks.SPRUCE_LOG, Direction.Axis.Z);
            c.pillar(back, 1, h.z() + 2, Blocks.SPRUCE_LOG, Direction.Axis.Z);
            c.snow(back, 2, h.z() + 1, 1);
        }
    }

    private static void buildWell(Canvas c, int x, int z) {
        c.clearAir(x - 2, 1, z - 2, x + 2, 7, z + 2);
        c.supportDown(x - 1, z - 1, x + 1, z + 1, -1, 20, Blocks.COBBLESTONE.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean middle = dx == 0 && dz == 0;
                c.set(x + dx, 0, z + dz, middle ? Blocks.ICE : Blocks.COBBLESTONE);
                if (!middle) c.set(x + dx, 1, z + dz, Blocks.COBBLESTONE_WALL);
                c.set(x + dx, 4, z + dz, Blocks.SPRUCE_PLANKS);
                c.snow(x + dx, 5, z + dz, 1);
            }
        }
        for (int dx : new int[]{-1, 1}) {
            c.set(x + dx, 2, z, Blocks.SPRUCE_FENCE);
            c.set(x + dx, 3, z, Blocks.SPRUCE_FENCE);
        }
        c.set(x, 2, z, Blocks.CHAIN);
        c.set(x, 3, z, Blocks.CHAIN);
    }
}
