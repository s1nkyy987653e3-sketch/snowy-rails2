package com.snowyrails.world.gen;

import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.blockentity.TimedCampfireBlockEntity;
import com.snowyrails.cold.WarmthDetector;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.train.TrainBuilder;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteRetrofitTestAccess;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.StationBuilder;
import com.snowyrails.world.StationConstructionTestAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/** Integration tests for real block use, world placement and loaded-chunk upgrades. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class CampfireTrackBeaconGameTests {
    private static final int FAST = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void campfireBurnoutPersistsAndCannotRelight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos local = new BlockPos(2, 2, 2), pos = helper.absolutePos(local);
        helper.setBlock(local, ModBlocks.STATION_CAMPFIRE.get());
        BlockState fresh = level.getBlockState(pos);
        if (fresh.getValue(TimedCampfireBlock.EXHAUSTED) || fresh.getValue(TimedCampfireBlock.BURN_STAGE) != 0) {
            throw new IllegalStateException("new campfire is not available to light");
        }
        // A state saved before this property existed must still be readable as fresh.
        CompoundTag legacy = NbtUtils.writeBlockState(fresh);
        legacy.getCompound("Properties").remove("exhausted");
        if (NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), legacy).getValue(TimedCampfireBlock.EXHAUSTED)) {
            throw new IllegalStateException("legacy cold campfire unexpectedly marked exhausted");
        }

        var player = helper.makeMockSurvivalPlayer();
        helper.useBlock(local, player);
        TimedCampfireBlockEntity fire = fireAt(level, pos);
        if (fire.getBurnTicks() != 600 || !level.getBlockState(pos).getValue(TimedCampfireBlock.LIT)) {
            throw new IllegalStateException("fresh campfire did not light for 30 seconds");
        }
        for (int i = 0; i < 520; i++) {
            TimedCampfireBlockEntity.serverTick(level, pos, level.getBlockState(pos), fire);
        }
        if (fire.getBurnTicks() != 80 || level.getBlockState(pos).getValue(TimedCampfireBlock.BURN_STAGE) != 1
                || level.getBlockState(pos).getValue(TimedCampfireBlock.EXHAUSTED)) {
            throw new IllegalStateException("embers became spent before the timer reached zero");
        }
        // Round-trip a burning state and timer as an unloaded/reloaded chunk would.
        CompoundTag burningData = fire.saveWithoutMetadata();
        BlockState burningState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),
                NbtUtils.writeBlockState(level.getBlockState(pos)));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FAST);
        level.setBlock(pos, burningState, FAST);
        fire = fireAt(level, pos);
        fire.load(burningData);
        if (fire.getBurnTicks() != 80) throw new IllegalStateException("burn timer was not saved");
        helper.useBlock(local, player);
        if (fire.getBurnTicks() != 600) throw new IllegalStateException("living embers cannot be stoked");

        for (int i = 0; i < 600; i++) {
            TimedCampfireBlockEntity.serverTick(level, pos, level.getBlockState(pos), fire);
        }
        BlockState ash = level.getBlockState(pos);
        if (!ash.getValue(TimedCampfireBlock.EXHAUSTED) || ash.getValue(TimedCampfireBlock.LIT)
                || ash.getValue(TimedCampfireBlock.BURN_STAGE) != 0 || fire.getBurnTicks() != 0) {
            throw new IllegalStateException("burnout did not produce exhausted cold ash");
        }
        CompoundTag ashData = fire.saveWithoutMetadata();
        BlockState savedAsh = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), NbtUtils.writeBlockState(ash));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FAST);
        level.setBlock(pos, savedAsh, FAST);
        fire = fireAt(level, pos);
        fire.load(ashData);
        if (fire.ignite(600)) throw new IllegalStateException("block entity re-lit burned-out ash");
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        helper.useBlock(local, player);
        if (fire.getBurnTicks() != 0 || !level.getBlockState(pos).getValue(TimedCampfireBlock.EXHAUSTED)
                || level.getBlockState(pos).getValue(TimedCampfireBlock.LIT) || flint.getDamageValue() != 0
                || level.getBlockState(pos.above()).is(Blocks.FIRE)) {
            throw new IllegalStateException("spent campfire could be re-lit or consumed the flint");
        }
        pass(helper, "campfireBurnoutPersistsAndCannotRelight");
    }

    private static TimedCampfireBlockEntity fireAt(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TimedCampfireBlockEntity fire) return fire;
        throw new IllegalStateException("missing campfire block entity at " + pos);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void poiConstructionPreservesBothRails(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int ox = 10240, bed = 200, oz = 10240;
        int[] area = {ox - 28, oz - 18, ox + 28, oz + 68};
        force(level, area, true);
        try {
            for (int sign : new int[]{-1, 1}) {
                int pz = oz + (sign < 0 ? 48 : 0);
                prepareGround(level, ox - 26, pz - 17, ox + 26, pz + 17, bed);
                for (int z = pz - 14; z <= pz + 14; z++) {
                    for (int x : new int[]{ox - 2, ox + 2}) {
                        level.setBlock(new BlockPos(x, bed, z),
                                (z & 1) == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(), FAST);
                        level.setBlock(new BlockPos(x, bed + 1, z), straightRail(), FAST);
                    }
                }
                // One pre-existing hole and one obstruction exercise reconstruction and clearing.
                level.setBlock(new BlockPos(ox - 2, bed + 1, pz + 4), Blocks.AIR.defaultBlockState(), FAST);
                level.setBlock(new BlockPos(ox, bed + 2, pz), Blocks.STONE.defaultBlockState(), FAST);
                var poi = new RouteConstants.PoiSpec(800 + sign, 0, sign * 17,
                        RouteConstants.POI_KIND_MICRO_RUIN, false, 1, sign > 0 ? 0 : 2);
                StationBuilder.buildRandomPoi(level, ox, bed, pz, poi, true, new ArrayList<>(), new ArrayList<>());
                for (int z = pz - 14; z <= pz + 14; z++) {
                    for (int x : new int[]{ox - 2, ox + 2}) assertStraightRail(level, new BlockPos(x, bed + 1, z));
                }
                if (!level.getBlockState(new BlockPos(ox, bed + 2, pz)).isAir()) {
                    throw new IllegalStateException("POI left an obstruction inside the train corridor");
                }
            }
            pass(helper, "poiConstructionPreservesBothRails");
        } finally {
            force(level, area, false);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void oldRailGapsRepairWithoutOverwritingOrLoading(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int ox = 12288, bed = 200, oz = 11264;
        int[] area = {ox - 4, oz - 2, ox + 4, oz + 42};
        force(level, area, true);
        try {
            for (int z = oz - 1; z <= oz + 41; z++) {
                for (int x : new int[]{ox - 2, ox + 2}) {
                    level.setBlock(new BlockPos(x, bed - 1, z), Blocks.STONE.defaultBlockState(), FAST);
                    level.setBlock(new BlockPos(x, bed, z), Blocks.GRAVEL.defaultBlockState(), FAST);
                    level.setBlock(new BlockPos(x, bed + 1, z), Blocks.AIR.defaultBlockState(), FAST);
                }
            }
            BlockPos chest = new BlockPos(ox - 2, bed + 1, oz + 3);
            putChest(level, chest);
            BlockPos playerBlock = new BlockPos(ox + 2, bed + 1, oz + 4);
            level.setBlock(playerBlock, Blocks.OBSIDIAN.defaultBlockState(), FAST);
            BlockPos changedBed = new BlockPos(ox + 2, bed, oz + 5);
            level.setBlock(changedBed, Blocks.OAK_PLANKS.defaultBlockState(), FAST);
            BlockPos snowy = new BlockPos(ox - 2, bed + 1, oz + 6);
            level.setBlock(snowy, Blocks.SNOW.defaultBlockState(), FAST);
            RouteSavedData route = new RouteSavedData();
            route.reset(ox, bed, oz, 42L, false);
            TrainSavedData train = new TrainSavedData();
            train.setHasTrain(true);
            train.setShipId(1234L);
            train.setTrackBounds(ox, bed, oz, oz + 40);
            RouteRetrofitTestAccess.repairRailsNear(level, route, train, oz + 20);
            for (int z = oz; z <= oz + 40; z++) {
                for (int x : new int[]{ox - 2, ox + 2}) {
                    BlockPos p = new BlockPos(x, bed + 1, z);
                    if (p.equals(chest) || p.equals(playerBlock) || p.equals(changedBed.above())) continue;
                    assertStraightRail(level, p);
                }
            }
            assertChest(level, chest);
            if (!level.getBlockState(playerBlock).is(Blocks.OBSIDIAN)
                    || !level.getBlockState(changedBed.above()).isAir()
                    || !level.getBlockState(new BlockPos(ox - 2, bed + 1, oz - 1)).isAir()
                    || !level.getBlockState(new BlockPos(ox + 2, bed + 1, oz + 41)).isAir()) {
                throw new IllegalStateException("rail repair crossed its bounds or overwrote a player block/bed");
            }
            assertStraightRail(level, snowy);
            // A static train occupies real world-space blocks; do not fill its empty cells.
            train.setShipId(-1L);
            train.setShipBounds(ox - 3, bed + 1, oz + 10, ox + 3, bed + 10, oz + 12);
            BlockPos withinTrain = new BlockPos(ox - 2, bed + 1, oz + 11);
            BlockPos outsideTrain = new BlockPos(ox - 2, bed + 1, oz + 13);
            level.setBlock(withinTrain, Blocks.AIR.defaultBlockState(), FAST);
            level.setBlock(outsideTrain, Blocks.AIR.defaultBlockState(), FAST);
            RouteRetrofitTestAccess.repairRailsNear(level, route, train, oz + 20);
            if (!level.getBlockState(withinTrain).isAir()) throw new IllegalStateException("repair entered static train");
            assertStraightRail(level, outsideTrain);

            // The final depot buffer stop and the floor behind it must never gain rails.
            int stopZ = oz + RouteConstants.BUFFER_STOP_OFFSET;
            train.setShipId(1234L);
            train.setTrackBounds(ox, bed, oz, stopZ + 10);
            for (int z = stopZ - 1; z <= stopZ + 1; z++) {
                for (int x : new int[]{ox - 2, ox + 2}) {
                    level.getChunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
                    level.setBlock(new BlockPos(x, bed - 1, z), Blocks.STONE.defaultBlockState(), FAST);
                    level.setBlock(new BlockPos(x, bed, z), Blocks.GRAVEL.defaultBlockState(), FAST);
                    level.setBlock(new BlockPos(x, bed + 1, z), Blocks.AIR.defaultBlockState(), FAST);
                }
            }
            RouteRetrofitTestAccess.repairRailsNear(level, route, train, stopZ);
            assertStraightRail(level, new BlockPos(ox - 2, bed + 1, stopZ - 1));
            if (!level.getBlockState(new BlockPos(ox - 2, bed + 1, stopZ)).isAir()
                    || !level.getBlockState(new BlockPos(ox + 2, bed + 1, stopZ + 1)).isAir()) {
                throw new IllegalStateException("rail repair crossed the depot buffer stop");
            }

            int distantZ = oz + 9000;
            int chunkX = Math.floorDiv(ox - 2, 16), chunkZ = Math.floorDiv(distantZ, 16);
            if (level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                throw new IllegalStateException("unloaded-track fixture is already loaded");
            }
            if (TrainBuilder.repairLoadedRails(level, ox, bed, distantZ, distantZ + 3) != 0
                    || level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                throw new IllegalStateException("rail repair force-loaded a distant chunk");
            }
            pass(helper, "oldRailGapsRepairWithoutOverwritingOrLoading");
        } finally {
            force(level, area, false);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void redBeaconsMarkOnlyDarkHouseRoofs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int ox = 14080, bed = 200, oz = 12288;
        int[][] areas = {{ox + 16, oz - 8, ox + 30, oz + 8},
                {ox - 36, oz + 52, ox - 18, oz + 76},
                {ox + 13, oz + 112, ox + 26, oz + 128},
                {ox + 12, oz + 166, ox + 40, oz + 194}};
        for (int[] area : areas) force(level, area, true);
        try {
            for (int[] a : areas) prepareGround(level, a[0], a[1], a[2], a[3], bed);
            var hut = new RouteConstants.PoiSpec(1, 0, 20, RouteConstants.POI_KIND_RUINED_HOUSE, false, 1, 0);
            StationBuilder.buildRandomPoi(level, ox, bed, oz, hut, true, new ArrayList<>(), new ArrayList<>());
            assertBeacon(level, new BlockPos(ox + 25, bed + 10, oz - 2));
            // The package-private panel builder exercises the negative/mirrored orientation.
            StationConstructionTestAccess.panel(level, ox, bed, oz + 64, -1, 32L, 12, 17, 2);
            assertBeacon(level, new BlockPos(ox - 21, bed + 16, oz + 64 - 7));
            var shack = new RouteConstants.PoiSpec(2, 0, 17, RouteConstants.POI_KIND_MICRO_RUIN, false, 1, 0);
            StationBuilder.buildRandomPoi(level, ox, bed, oz + 120, shack, true, new ArrayList<>(), new ArrayList<>());
            assertBeacon(level, new BlockPos(ox + 21, bed + 5, oz + 119));
            var survivor = new RouteConstants.PoiSpec(3, 0, 20, RouteConstants.POI_KIND_SURVIVOR_HOUSE, false, 1, 2);
            StationBuilder.buildRandomPoi(level, ox, bed, oz + 180, survivor, true, new ArrayList<>(), new ArrayList<>());
            boolean foundLantern = false;
            for (int x = ox + 12; x <= ox + 40; x++) {
                for (int z = oz + 168; z <= oz + 192; z++) {
                    for (int y = bed + 1; y <= bed + 15; y++) {
                        BlockState s = level.getBlockState(new BlockPos(x, y, z));
                        if (s.is(ModBlocks.ROOF_RED_BEACON.get())) throw new IllegalStateException("lit survivor house gained a red beacon");
                        if (s.is(Blocks.LANTERN)) foundLantern = true;
                    }
                }
            }
            if (!foundLantern) throw new IllegalStateException("warm survivor lighting was lost");
            pass(helper, "redBeaconsMarkOnlyDarkHouseRoofs");
        } finally {
            for (int[] area : areas) force(level, area, false);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void roofBeaconRetrofitIsLoadedSafeAndOnceOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int ox = 17408, bed = 200, oz = 16384;
        RouteSavedData route = new RouteSavedData();
        route.reset(ox, bed, oz, 42L, true);
        var poi = route.getPois().stream().filter(p -> p.kind() == RouteConstants.POI_KIND_RUINED_HOUSE)
                .findFirst().orElseThrow();
        int sign = poi.sideX() >= 0 ? 1 : -1;
        int pz = poi.worldZ(oz);
        BlockPos roof = new BlockPos(ox + poi.sideX() + sign * 5, bed + 10, pz - 2);
        int cx = Math.floorDiv(roof.getX(), 16), cz = Math.floorDiv(roof.getZ(), 16);
        if (level.getChunkSource().getChunkNow(cx, cz) != null
                || RouteRetrofitTestAccess.restoreBeaconPoi(level, route, poi)
                || level.getChunkSource().getChunkNow(cx, cz) != null) {
            throw new IllegalStateException("beacon retrofit touched an unloaded roof");
        }
        level.getChunk(cx, cz);
        level.setBlock(roof.below(), Blocks.BRICKS.defaultBlockState(), FAST);
        level.setBlock(roof, Blocks.SNOW.defaultBlockState(), FAST);
        route.markPoiBuilt(poi.id());
        if (RouteRetrofitTestAccess.retrofitRoofBeaconsNear(level, route, pz, 1) != 0
                || !route.isBeaconPoiChecked(poi.id())) {
            throw new IllegalStateException("old loaded POI was not upgraded and recorded");
        }
        assertBeacon(level, roof);
        RouteSavedData reloaded = RouteSavedData.load(route.save(new CompoundTag()));
        if (!reloaded.isBeaconPoiChecked(poi.id())) throw new IllegalStateException("beacon upgrade marker did not persist");
        level.setBlock(roof, Blocks.AIR.defaultBlockState(), FAST);
        RouteRetrofitTestAccess.retrofitRoofBeaconsNear(level, reloaded, pz, 1);
        if (!level.getBlockState(roof).isAir()) throw new IllegalStateException("removed beacon came back after upgrade");

        // A modified roof with a chest must never be overwritten or emptied.
        int otherZ = pz + 32;
        var blocked = new RouteConstants.PoiSpec(999, otherZ - oz, 20,
                RouteConstants.POI_KIND_RUINED_HOUSE, false, 1, 0);
        BlockPos chest = new BlockPos(ox + 25, bed + 10, otherZ - 2);
        level.getChunk(Math.floorDiv(chest.getX(), 16), Math.floorDiv(chest.getZ(), 16));
        level.setBlock(chest.below(), Blocks.BRICKS.defaultBlockState(), FAST);
        putChest(level, chest);
        if (!RouteRetrofitTestAccess.restoreBeaconPoi(level, route, blocked)) throw new IllegalStateException("loaded roof not inspected");
        assertChest(level, chest);
        // The old four-story station is also eligible, but the warm depot is not rebuilt.
        BlockPos stationRoof = new BlockPos(ox + 10, bed + 17, oz + 5000 - 15);
        level.getChunk(Math.floorDiv(stationRoof.getX(), 16), Math.floorDiv(stationRoof.getZ(), 16));
        level.setBlock(stationRoof.below(), Blocks.ANDESITE.defaultBlockState(), FAST);
        level.setBlock(stationRoof, Blocks.SNOW.defaultBlockState(), FAST);
        if (!RouteRetrofitTestAccess.restoreBeaconStation(level, route, 1)) throw new IllegalStateException("station roof chunk not inspected");
        assertBeacon(level, stationRoof);
        pass(helper, "roofBeaconRetrofitIsLoadedSafeAndOnceOnly");
    }

    private static void assertBeacon(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.ROOF_RED_BEACON.get()) || !state.canSurvive(level, pos)
                || state.getLightEmission() < 7 || state.getLightEmission() > 9
                || state.is(WarmthDetector.HEAT_SOURCES) || state.is(WarmthDetector.MILD_HEAT_SOURCES)) {
            throw new IllegalStateException("missing/unsupported/overbright/heating red roof beacon at " + pos + ": " + state);
        }
    }

    private static BlockState straightRail() {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
    }

    private static void assertStraightRail(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        if (!state.is(Blocks.RAIL) || state.getValue(RailBlock.SHAPE) != RailShape.NORTH_SOUTH) {
            throw new IllegalStateException("missing or wrongly oriented rail at " + p + ": " + state);
        }
    }

    private static void putChest(ServerLevel level, BlockPos p) {
        level.setBlock(p, Blocks.CHEST.defaultBlockState(), FAST);
        if (!(level.getBlockEntity(p) instanceof Container chest)) throw new IllegalStateException("missing test chest");
        chest.setItem(0, new ItemStack(Items.DIAMOND, 3));
    }

    private static void assertChest(ServerLevel level, BlockPos p) {
        if (!level.getBlockState(p).is(Blocks.CHEST) || !(level.getBlockEntity(p) instanceof Container chest)
                || !chest.getItem(0).is(Items.DIAMOND) || chest.getItem(0).getCount() != 3) {
            throw new IllegalStateException("player chest or contents changed at " + p);
        }
    }

    private static void prepareGround(ServerLevel level, int x0, int z0, int x1, int z1, int y) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            level.setBlock(p.set(x, y - 1, z), Blocks.STONE.defaultBlockState(), FAST);
            level.setBlock(p.set(x, y, z), Blocks.SNOW_BLOCK.defaultBlockState(), FAST);
        }
    }

    private static void force(ServerLevel level, int[] area, boolean enabled) {
        for (int x = Math.floorDiv(area[0], 16); x <= Math.floorDiv(area[2], 16); x++) {
            for (int z = Math.floorDiv(area[1], 16); z <= Math.floorDiv(area[3], 16); z++) {
                level.setChunkForced(x, z, enabled);
                if (enabled) level.getChunk(x, z);
            }
        }
    }

    private static void pass(GameTestHelper helper, String name) {
        helper.succeed();
        System.out.println("SNOWYRAILS_GAME_TEST_PASS " + name);
    }
}
