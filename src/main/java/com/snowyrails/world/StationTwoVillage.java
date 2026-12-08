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
        for (int lane : new int[]{-34, -15, 15, 34}) {
            for (int z = -66; z <= 66; z++) {
                for (int dx = -1; dx <= 1; dx++) pathColumn(c, prepared, lane + dx, z);
            }
        }
        for (int side : new int[]{-1, 1}) {
            // Cross-streets occupy the gaps between rows, not the house footprints.
            for (int z : new int[]{-52, -22, 8, 37}) {
                for (int x = 15; x <= 34; x++) {
                    for (int dz = -1; dz <= 1; dz++) pathColumn(c, prepared, side * x, z + dz);
                }
            }
        }
        for (House house : VillageLayout.houses()) {
            int outside = house.frontX() - house.side();
            int a = Math.min(outside, house.laneX()), b = Math.max(outside, house.laneX());
            for (int x = a; x <= b; x++) pathColumn(c, prepared, x, house.z());
        }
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
        // The winter preset grows its forest ring in biome decoration. Other
        // generators use the vanilla spruce feature at this route-relative site.
        VillageForest.plantInClassicWorld(c);
        buildWell(c, 42, 0);
        c.coldCampfire(38, 1, 3, Direction.WEST);
        for (int z : new int[]{-52, -22, 8, 37}) {
            deadStreetLamp(c, -13, z, -1);
            deadStreetLamp(c, 13, z, 1);
        }
        for (int z : new int[]{-52, 8, 37}) {
            deadStreetLamp(c, -32, z, -1);
            deadStreetLamp(c, 32, z, 1);
        }

        // Existing Tier-2 bandits patrol the lanes; no new entity or zombie replacement.
        for (int[] patrol : new int[][]{
                {-15, -52}, {-34, -38}, {-15, -22}, {-34, 8}, {-15, 37},
                {15, -52}, {34, -38}, {15, -22}, {34, 8}, {15, 37}, {34, 54}}) {
            c.spawnBandit(patrol[0], 1, patrol[1], patrol[0], 1, patrol[1], 14, 2);
        }
        c.ensureTrackCorridorClear(-70, 70);
    }

    private static void pathColumn(Canvas c, Set<Long> prepared, int x, int z) {
        if (x >= -12 && x <= 8) return;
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
        c.set(x, 0, z, mottled < 2 ? Blocks.COARSE_DIRT : mottled == 2 ? Blocks.COBBLESTONE : Blocks.GRAVEL);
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

    private static void buildHouse(Canvas c, House h, List<ShelterBox> coldRuins) {
        int x0 = h.minX(), x1 = h.maxX(), z0 = h.minZ(), z1 = h.maxZ();
        int top = h.wallTop();
        Random random = new Random(c.level.getSeed() ^ (0x72B43D18L * h.number()));
        c.clearAir(x0 - 1, 1, z0 - 1, x1 + 1, top + 11, z1 + 1);
        c.supportDown(x0, z0, x1, z1, -1, 24, Blocks.COBBLESTONE.defaultBlockState());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                Block floor = edge ? Blocks.COBBLESTONE : floorBlock(h);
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
                        if (y % 4 == 2 && random.nextInt(4) == 0) c.setConn(x, y, z, Blocks.GLASS_PANE);
                        else if (random.nextInt(9) == 0) c.set(x, y, z, Blocks.SPRUCE_PLANKS);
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
        furnish(c, h, random);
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

    private static Block floorBlock(House h) {
        if (h.type() == HouseType.WORKSHOP) return Blocks.STONE_BRICKS;
        return h.number() % 3 == 0 ? Blocks.OAK_PLANKS : Blocks.SPRUCE_PLANKS;
    }

    private static boolean isWindow(House h, int x, int z) {
        if (x == h.minX() || x == h.maxX()) return Math.abs(z - h.z()) == 2;
        // End-wall windows do not sit behind the 3x2 hanging carpet.
        return (z == h.minZ() || z == h.maxZ()) && Math.abs(x - h.x()) == 2;
    }

    private static BlockState wallState(House h, int x, int z, int y, boolean corner) {
        if (corner) return Blocks.SPRUCE_LOG.defaultBlockState();
        HouseType type = h.type();
        boolean plaster = type == HouseType.SHOP_HOUSE || type == HouseType.CLUB_HOUSE
                || type == HouseType.TWO_STOREY_PLASTER;
        if (plaster) {
            if (y == 1 && Math.floorMod(x + z + h.number(), 5) == 0) return Blocks.COBBLESTONE.defaultBlockState();
            if (Math.floorMod(x * 3 + z * 7 + y + h.number(), 9) == 0)
                return ModBlocks.DISTRICT_PLASTER_PEELING.get().defaultBlockState();
            return ModBlocks.DISTRICT_PLASTER_PLAIN.get().defaultBlockState();
        }
        if (type == HouseType.WORKSHOP || type == HouseType.LOG_COTTAGE && h.number() % 2 == 0) {
            return (h.number() % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState();
        }
        // The small timbers run along, not through, each wall.
        Direction.Axis axis = x == h.minX() || x == h.maxX() ? Direction.Axis.Z : Direction.Axis.X;
        return ModBlocks.VILLAGE_LOG_WALL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static void buildPorchAndSign(Canvas c, House h, Direction outward) {
        int porchX = h.frontX() + outward.getStepX();
        c.supportDown(porchX, h.z() - 1, porchX, h.z() + 1, -1, 18, Blocks.COBBLESTONE.defaultBlockState());
        for (int dz = -1; dz <= 1; dz++) {
            c.set(porchX, 0, h.z() + dz, Blocks.SPRUCE_PLANKS);
            c.set(porchX, 3, h.z() + dz, Blocks.SPRUCE_SLAB);
            c.snow(porchX, 4, h.z() + dz, 1);
        }
        for (int dz : new int[]{-1, 1}) {
            c.set(porchX, 1, h.z() + dz, Blocks.SPRUCE_FENCE);
            c.set(porchX, 2, h.z() + dz, Blocks.SPRUCE_FENCE);
        }
        // The number is actual editable/synchronised sign text, not a fake texture.
        String street = h.column() == 0 || h.column() == 3 ? "ЛЕСНАЯ" : "ВОКЗАЛЬНАЯ";
        String label = switch (h.type()) {
            case SHOP_HOUSE -> "СЕЛЬПО";
            case CLUB_HOUSE -> "КЛУБ";
            case WORKSHOP -> "МАСТЕРСКАЯ";
            default -> "ул. " + street;
        };
        wallSign(c, porchX, 4, h.z(), outward, label, "дом № " + h.number(), "", "");
        // Blue/white wooden trim makes the fronts read as old rural houses.
        Block trim = h.number() % 3 == 0 ? Blocks.LIGHT_BLUE_TERRACOTTA
                : h.number() % 3 == 1 ? Blocks.WHITE_TERRACOTTA : Blocks.CYAN_TERRACOTTA;
        for (int dz : new int[]{-2, 2}) {
            c.set(h.frontX(), 4, h.z() + dz, trim);
            if (h.type().twoStorey()) c.set(h.frontX(), 8, h.z() + dz, trim);
        }
        if (h.type() == HouseType.SHOP_HOUSE) {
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
        Block roof = switch (h.type()) {
            case WORKSHOP, TWO_STOREY_PLASTER -> h.number() % 2 == 0 ? Blocks.ANDESITE : Blocks.GRAY_CONCRETE;
            case SHOP_HOUSE, CLUB_HOUSE -> Blocks.DARK_OAK_PLANKS;
            default -> h.number() % 3 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS;
        };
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
                    c.set(x, y, h.minZ(), Blocks.SPRUCE_PLANKS);
                    c.set(x, y, h.maxZ(), Blocks.SPRUCE_PLANKS);
                }
            }
        } else {
            for (int z = h.minZ(); z <= h.maxZ(); z++) {
                int rise = Math.min(z - z0, z1 - z);
                for (int y = eave; y < eave + rise; y++) {
                    c.set(h.minX(), y, z, Blocks.SPRUCE_PLANKS);
                    c.set(h.maxX(), y, z, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        int peak = eave + (h.gableAlongZ() ? h.type().width() / 2 + 1 : h.type().depth() / 2 + 1);
        c.set(h.x(), peak, h.z(), roof);
        c.roofBeacon(h.x(), peak + 1, h.z());
    }

    private static void furnish(Canvas c, House h, Random random) {
        int x0 = h.minX(), x1 = h.maxX(), z0 = h.minZ(), z1 = h.maxZ();
        // The two-part bed, usable table/chair, stocked dresser and a cold brick stove.
        bed(c, h.number() % 3 == 0 ? ModBlocks.DISTRICT_BED_RED.get() : ModBlocks.DISTRICT_BED.get(),
                x0 + 1, 1, z1 - 1, Direction.EAST);
        c.set(h.x(), 1, h.z() + 1, ModBlocks.DISTRICT_TABLE.get());
        c.set(h.x() + 1, 1, h.z() + 1, ModBlocks.DISTRICT_ARMCHAIR.get().defaultBlockState()
                .setValue(TrainChairBlock.FACING, Direction.WEST));
        c.set(h.x() - 1, 1, h.z() + 1, h.number() % 2 == 0 ? Blocks.RED_CARPET : Blocks.BROWN_CARPET);
        c.set(x1 - 1, 1, z0 + 1, Blocks.BRICKS);
        for (int y = 2; y <= h.wallTop() + 5; y++) c.set(x1 - 1, y, z0 + 1, Blocks.BRICKS);
        c.snow(x1 - 1, h.wallTop() + 6, z0 + 1, 1);
        if (!h.type().twoStorey()) c.coldCampfire(x1 - 2, 1, z0 + 1, Direction.WEST);

        ResourceLocation loot = h.number() % 4 == 0 ? RouteConstants.LOOT_RUINED_HOUSE : RouteConstants.LOOT_STATION_2;
        Block storage = h.number() % 2 == 0 ? ModBlocks.DISTRICT_DRESSER.get() : ModBlocks.DISTRICT_CABINET.get();
        c.lootBox(x1 - 1, 1, z1 - 1, storage, Direction.WEST, loot);
        if (h.number() % 3 == 0) {
            c.lootBox(x0 + 1, 1, z0 + 2, ModBlocks.TRAIN_CRATE.get(), Direction.EAST, RouteConstants.LOOT_STATION_2);
        }
        // Preserve both old guaranteed station-two caches, now in two central houses.
        if (h.row() == 4 && h.column() == 1) {
            c.bonusCrate(h.x() + 1, 1, z1 - 1, ModBlocks.TRAIN_LOCKER.get(), Direction.WEST,
                    new ItemStack(ModItems.TRAIN_COAL.get(), 6), new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1),
                    new ItemStack(ModItems.MEDKIT.get(), 2), new ItemStack(ModItems.AMMO_BULLET.get(), 24));
        } else if (h.row() == 4 && h.column() == 2) {
            c.bonusCrate(h.x() + 1, 1, z1 - 1, ModBlocks.TRAIN_CRATE.get(), Direction.WEST,
                    StationBuilder.buildBonusCacheForTier(2, true));
        }
        wallCarpet(c, h, 2);
        wallSign(c, h.x(), 2, z1 - 1, Direction.NORTH,
                h.number() % 2 == 0 ? "НЕ ЗАБЫВАЙ" : "БЕРЕГИ", "ГАСИТЬ ОГОНЬ", "", "");
        if (h.number() % 2 == 0) {
            c.deco(x1 - 1, 3, h.z() + 1, ModBlocks.SIGN_POSTER_WARMTH.get(), Direction.WEST);
        } else {
            c.set(x0 + 1, 3, z1 - 1, Blocks.COBWEB);
        }
        if (h.number() % 3 == 1) c.deco(h.x() - 1, 3, z1 - 1, ModBlocks.TRAIN_CLOCK.get(), Direction.NORTH);
        if (h.number() % 4 == 2) c.deco(x0 + 1, 3, h.z() + 1, ModBlocks.SIGN_ROUTE_MAP.get(), Direction.EAST);
        switch (h.type()) {
            case WORKSHOP -> {
                c.set(h.x() - 1, 1, h.z() - 2, Blocks.CRAFTING_TABLE);
                c.set(h.x(), 1, h.z() - 2, Blocks.FURNACE);
                c.deco(h.x() + 1, 2, z1 - 1, ModBlocks.TRAIN_TOOL_RACK.get(), Direction.NORTH);
            }
            case FARMHOUSE -> {
                c.set(h.x() - 1, 1, h.z() - 2, ModBlocks.DISTRICT_KITCHEN_DRAWER.get()
                        .defaultBlockState().setValue(TrainStorageBlock.FACING, Direction.SOUTH));
                c.set(h.x(), 1, h.z() - 2, ModBlocks.DISTRICT_SINK.get());
            }
            case SHOP_HOUSE -> {
                for (int x = h.x() - 1; x <= h.x() + 1; x++) c.set(x, 1, h.z() - 2, Blocks.SPRUCE_SLAB);
                c.deco(h.x() + 2, 1, h.z() - 2, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.SOUTH);
            }
            case CLUB_HOUSE -> billiardTable(c, h.x() - 1, 1, h.z() - 1);
            default -> {
                if (h.number() % 2 == 0) c.deco(h.x(), 1, h.z() - 2, ModBlocks.TRAIN_BOOKSHELF.get(), Direction.SOUTH);
            }
        }
        if (h.type().twoStorey()) {
            bed(c, ModBlocks.DISTRICT_BED_RED.get(), x0 + 2, 5, z1 - 1, Direction.EAST);
            c.set(x1 - 1, 5, z1 - 1, ModBlocks.DISTRICT_SOFA_GREEN.get().defaultBlockState()
                    .setValue(com.snowyrails.block.TrainSofaBlock.FACING, Direction.WEST));
            c.set(h.x(), 5, h.z() + 1, ModBlocks.DISTRICT_TABLE.get());
            c.set(h.x() + 1, 5, h.z() + 1, ModBlocks.DISTRICT_BENCH.get().defaultBlockState()
                    .setValue(TrainChairBlock.FACING, Direction.WEST));
            wallCarpet(c, h, 6);
            if (random.nextBoolean()) c.snow(x1 - 2, 5, z0 + 2, 1);
        }
    }

    private static void bed(Canvas c, Block block, int x, int y, int z, Direction facing) {
        BlockState foot = block.defaultBlockState().setValue(TrainBedBlock.FACING, facing)
                .setValue(TrainBedBlock.PART, BedPart.FOOT).setValue(TrainBedBlock.OCCUPIED, false);
        c.set(x, y, z, foot);
        c.set(x + facing.getStepX(), y, z + facing.getStepZ(), foot.setValue(TrainBedBlock.PART, BedPart.HEAD));
    }

    private static void wallCarpet(Canvas c, House h, int y) {
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                c.set(h.x() + col - 1, y + row, h.minZ() + 1,
                        ModBlocks.VILLAGE_WALL_CARPET.get().defaultBlockState()
                                .setValue(SovietCarpetBlock.FACING, Direction.SOUTH)
                                .setValue(SovietCarpetBlock.COL, col).setValue(SovietCarpetBlock.ROW, row));
            }
        }
    }

    private static void billiardTable(Canvas c, int x, int y, int z) {
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                c.set(x + col, y, z + row, ModBlocks.VILLAGE_BILLIARD_TABLE.get().defaultBlockState()
                        .setValue(VillageBilliardTableBlock.COL, col).setValue(VillageBilliardTableBlock.ROW, row));
            }
        }
    }

    private static void wallSign(Canvas c, int x, int y, int z, Direction facing, String a, String b, String d, String e) {
        BlockPos pos = new BlockPos(c.ox + x, c.by + y, c.oz + z);
        c.set(x, y, z, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing));
        if (c.level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = sign.getFrontText().setColor(DyeColor.WHITE)
                    .setMessage(0, Component.literal(a)).setMessage(1, Component.literal(b))
                    .setMessage(2, Component.literal(d)).setMessage(3, Component.literal(e));
            sign.setText(text, true);
        }
    }

    private static void snowAgainstHouse(Canvas c, House h) {
        int back = h.side() < 0 ? h.minX() - 1 : h.maxX() + 1;
        for (int z = h.minZ() + 1; z <= h.minZ() + 3; z++) {
            c.set(back, 1, z, Blocks.SNOW_BLOCK);
            c.set(back, 2, z, Blocks.SNOW_BLOCK);
            c.snow(back, 3, z, 2 + Math.floorMod(z + h.number(), 3));
        }
    }

    private static void brokenFence(Canvas c, House h) {
        if (h.number() % 3 != 1 || h.buriedInSnow()) return;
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

    private static void deadStreetLamp(Canvas c, int x, int z, int outward) {
        c.set(x, 0, z, Blocks.COBBLESTONE);
        for (int y = 1; y <= 5; y++) c.setConn(x, y, z, Blocks.IRON_BARS);
        c.set(x + outward, 5, z, Blocks.IRON_BARS);
        c.set(x + outward, 4, z, Blocks.REDSTONE_LAMP); // default LIT=false, no power source
        c.snow(x + outward, 6, z, 1);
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
