package com.snowyrails.world.gen;

import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;

/** Headless integration coverage against Minecraft's actual 1.20.1 chunk implementation. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class SnowyTerrainGameTests {
    private static final long SEED = 42L;
    private static final Heightmap.Types[] HEIGHTS = {
            Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG
    };

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sculptedTerrainMaintainsHeightmaps(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        int riverZ = RouteConstants.getFlatRiverCrossings(SEED).get(0).centerZ();
        int[] lake = findLake();
        int[][] points = {{0, 0}, {0, riverZ}, {lake[0], lake[1]}, {160, 1100}, {-240, 2250}};
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;

        for (int[] point : points) {
            ChunkPos pos = new ChunkPos(Math.floorDiv(point[0], 16), Math.floorDiv(point[1], 16));
            ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level,
                    level.registryAccess().registryOrThrow(Registries.BIOME), null);
            chunk.setStatus(ChunkStatus.BIOMES);
            generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
            // SURFACE generation receives a chunk whose current status is NOISE.
            chunk.setStatus(ChunkStatus.NOISE);
            SnowyPlainsChunkGenerator.sculptSurface(SEED, chunk);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    for (Heightmap.Types type : HEIGHTS) {
                        int expected = level.getMinBuildHeight();
                        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                            if (type.isOpaque().test(chunk.getBlockState(cursor.set(x, y, z)))) {
                                expected = y + 1;
                                break;
                            }
                        }
                        int actual = chunk.getOrCreateHeightmapUnprimed(type).getFirstAvailable(x, z);
                        if (actual != expected) {
                            throw new IllegalStateException(type + " mismatch at " + pos + ":" + x + "," + z
                                    + " expected=" + expected + " actual=" + actual);
                        }
                        if (type == Heightmap.Types.WORLD_SURFACE_WG) {
                            lowest = Math.min(lowest, actual);
                            highest = Math.max(highest, actual);
                        }
                    }
                }
            }
            int x = Math.floorMod(point[0], 16);
            int z = Math.floorMod(point[1], 16);
            if (point[0] == 0 && point[1] == 0 && !chunk.getBlockState(cursor.set(x, 63, z)).is(Blocks.SNOW_BLOCK)) {
                throw new IllegalStateException("route origin is not a flat snowy bed");
            }
            if (point[0] == 0 && point[1] == riverZ) {
                if (!chunk.getBlockState(cursor.set(x, 55, z)).is(Blocks.WATER)
                        || chunk.getBlockState(cursor.set(x, 63, z)).isSolid()) {
                    throw new IllegalStateException("river was not carved beneath the bridge");
                }
            }
        }
        if (lowest >= 64 || highest <= 64) {
            throw new IllegalStateException("expected both excavated water and raised relief: " + lowest + ", " + highest);
        }
        helper.succeed();
    }

    private static int[] findLake() {
        for (int z = 200; z < 2000; z += 4) {
            for (int x = -150; x <= 150; x += 4) {
                if (RouteConstants.sampleLakeRawFactor(SEED, x, z) > 0.85F
                        && RouteConstants.distanceToAnyFlatClearing(SEED, x, z) > 24
                        && RouteConstants.sampleRiverDepth(SEED, x, z) == 0.0F) {
                    return new int[]{x, z};
                }
            }
        }
        throw new IllegalStateException("could not find a representative lake");
    }

    @GameTest(template = "empty")
    public static void legacyRouteStateRoundTrips(GameTestHelper helper) {
        CompoundTag old = new CompoundTag();
        old.putBoolean("Init", true);
        old.putBoolean("FlatWorld", true);
        old.putBoolean("FlatConfigured", true);
        old.putInt("OriginX", 0);
        old.putInt("BedY", 63);
        old.putInt("OriginZ", 0);
        old.putLong("RouteSeed", SEED);
        old.putInt("StationsBuilt", 3);
        old.putInt("GatesOpen", 1);
        old.putIntArray("BuiltPois", new int[]{1, 3, 7});
        RouteSavedData loaded = RouteSavedData.load(old);
        CompoundTag saved = loaded.save(new CompoundTag());
        if (saved.getInt("PoiLayoutVersion") != 0 || saved.getInt("PowerLineLayoutVersion") != 0
                || saved.getInt("StationsBuilt") != 3 || saved.getInt("GatesOpen") != 1) {
            throw new IllegalStateException("legacy route versions or progress changed");
        }
        int[] ids = saved.getIntArray("BuiltPois");
        Arrays.sort(ids);
        if (!Arrays.equals(ids, new int[]{1, 3, 7})
                || !loaded.getPois().equals(RouteConstants.getLegacyFlatWorldPoisCached(SEED))) {
            throw new IllegalStateException("legacy POI identity changed");
        }
        RouteSavedData again = RouteSavedData.load(saved);
        if (!again.getPois().equals(loaded.getPois())) {
            throw new IllegalStateException("legacy layout changed after save and reload");
        }
        helper.succeed();
    }
}
