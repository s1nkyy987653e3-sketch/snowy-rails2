package com.snowyrails.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteConstants.CorridorDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Custom independent ChunkGenerator for the "Snowy Rails (Flat Winter)" world preset.
 * Produces infinite, completely flat snowy plains at a single strict ground height ({@link #GROUND_Y} = 63)
 * with zero vanilla biomes, mountains, hills, valleys, caves, lakes, or vanilla structures.
 * Visual variety comes exclusively from smoothly alternating dark Siberian spruce forests:
 * empty open snowy fields, dense forest close to the railway, and distant forest walls on the horizon.
 */
public class SnowyPlainsChunkGenerator extends ChunkGenerator {
    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384;
    /** Exact solid top snow-block Y everywhere across the world (walk/rail surface is GROUND_Y + 1 = 64). */
    public static final int GROUND_Y = 63;

    public static final Codec<SnowyPlainsChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, SnowyPlainsChunkGenerator::new)
    );

    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState SNOW_LAYER_1 = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1);
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState SPRUCE_LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final int TREE_FLAGS = Block.UPDATE_CLIENTS;

    private static final BlockState[] COLUMN_STATES = buildColumnTemplate();

    public SnowyPlainsChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    private static BlockState[] buildColumnTemplate() {
        int len = (GROUND_Y - MIN_Y) + 1;
        BlockState[] arr = new BlockState[len];
        for (int i = 0; i < len; i++) {
            int y = MIN_Y + i;
            if (y == MIN_Y) {
                arr[i] = BEDROCK;
            } else if (y <= 0) {
                arr[i] = DEEPSLATE;
            } else if (y <= 58) {
                arr[i] = STONE;
            } else if (y <= 62) {
                arr[i] = DIRT;
            } else {
                arr[i] = SNOW_BLOCK;
            }
        }
        return arr;
    }

    public static boolean isSnowyRailsWorld(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof SnowyPlainsChunkGenerator;
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random,
                             BiomeManager biomeManager, StructureManager structureManager,
                             ChunkAccess chunk, GenerationStep.Carving step) {
        // Strictly flat endless snow plain — zero caves, canyons, or ravines.
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState random, ChunkAccess chunk) {
        // Surface layers are already filled cleanly in fillFromNoise.
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // Zero vanilla passive/hostile animals; only mod bandits & peaceful survivors populate POIs.
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender,
                                                        RandomState random, StructureManager structureManager,
                                                        ChunkAccess chunk) {
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        int minY = Math.max(chunk.getMinBuildHeight(), MIN_Y);
        int maxY = Math.min(chunk.getMaxBuildHeight() - 1, GROUND_Y);

        for (int y = minY; y <= maxY; y++) {
            BlockState state = COLUMN_STATES[y - MIN_Y];
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    chunk.setBlockState(cursor.set(lx, y, lz), state, false);
                    oceanFloor.update(lx, y, lz, state);
                    worldSurface.update(lx, y, lz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        long seed = level.getSeed();
        ChunkPos cp = chunk.getPos();
        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();

        long chunkSeed = seed ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L) ^ 0x510F7A11L;
        Random rng = new Random(chunkSeed);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // Plant dark Siberian snowy spruce forests according to smooth flat-world forest zones:
        // - Empty flat snowy fields (density ~0)
        // - Dense forest close to the railway (|x| >= 9)
        // - Forest far in the background (empty plain for |x| <= 42, looming forest wall for |x| >= 44)
        for (int gz = 1; gz < 16; gz += 4) {
            for (int gx = 1; gx < 16; gx += 4) {
                int wx = baseX + gx + rng.nextInt(3) - 1;
                int wz = baseZ + gz + rng.nextInt(3) - 1;

                // Keep central railway corridor crisp & completely clear
                int absX = Math.abs(wx);
                if (absX <= 8) {
                    continue;
                }

                float density = sampleTreeDensityAt(seed, wx, wz);
                if (density <= 0.005F) {
                    continue;
                }

                // Skip deterministic station, depot, gate & distant POI footprints so no tree clips a building!
                if (RouteConstants.isFlatWorldClearing(seed, wx, wz)) {
                    continue;
                }

                // Subtle organic patch modulation so forest edges feel natural, not ruler-straight
                float edgeJitter = hashFloat(seed ^ 0x771234L, wx >> 3, wz >> 3) * 0.16F - 0.08F;
                float chance = Math.max(0.0F, Math.min(0.92F, density * 0.56F + edgeJitter));
                if (rng.nextFloat() < chance) {
                    int height = density > 0.55F ? (10 + rng.nextInt(9)) : (7 + rng.nextInt(5));
                    plantFlatSpruce(level, cursor, wx, GROUND_Y + 1, wz, rng, height);
                } else if (density > 0.62F && rng.nextFloat() < 0.04F) {
                    placeFallenLog(level, cursor, wx, GROUND_Y + 1, wz, rng.nextBoolean());
                }
            }
        }
    }

    private static float sampleTreeDensityAt(long seed, int wx, int wz) {
        int absX = Math.abs(wx);
        CorridorDensity d = RouteConstants.sampleFlatCorridorDensity(seed, wz);
        boolean left = wx < 0;
        float nearD = left ? d.leftNear() : d.rightNear();
        float farD = left ? d.leftFar() : d.rightFar();

        // Smooth edge jitter on the distant-forest tree line (around |x| = 40..50)
        float lineShift = (hashFloat(seed ^ 0x339911L, left ? -1 : 1, Math.floorDiv(wz, 12)) - 0.5F) * 10.0F;
        float splitStart = 38.0F + lineShift;
        float splitEnd = 52.0F + lineShift;

        if (absX <= splitStart) {
            return nearD;
        }
        if (absX >= splitEnd) {
            return farD;
        }
        float t = (absX - splitStart) / (splitEnd - splitStart);
        t = t * t * (3.0F - 2.0F * t);
        return nearD + (farD - nearD) * t;
    }

    private static float hashFloat(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xBF58476D1CE4E5B9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000L;
    }

    private static void plantFlatSpruce(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                        int wx, int wy, int wz, Random rng, int height) {
        if (wy + height + 3 >= level.getMaxBuildHeight()) {
            return;
        }
        p.set(wx, wy, wz);
        if (!level.ensureCanWrite(p) || !level.getBlockState(p).isAir()) {
            return;
        }

        for (int y = 0; y < height; y++) {
            p.set(wx, wy + y, wz);
            if (level.ensureCanWrite(p)) {
                level.setBlock(p, SPRUCE_LOG, TREE_FLAGS);
            }
        }

        int crownStart = Math.max(2, height / 4);
        for (int y = crownStart; y <= height + 1; y++) {
            int fromTop = (height + 1) - y;
            int rad;
            if (fromTop == 0) {
                rad = 0;
            } else if (fromTop == 1) {
                rad = 1;
            } else {
                rad = Math.min(3, 1 + ((fromTop + ((y & 1) == 0 ? 1 : 0)) / 3));
            }

            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && y < height) {
                        continue;
                    }
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rad >= 2) {
                        continue;
                    }
                    p.set(wx + dx, wy + y, wz + dz);
                    if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, SPRUCE_LEAVES, TREE_FLAGS);
                        if (fromTop <= 1 || ((y & 1) == 0 && rng.nextFloat() < 0.58F)) {
                            p.set(wx + dx, wy + y + 1, wz + dz);
                            if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                                level.setBlock(p, SNOW_LAYER_1, TREE_FLAGS);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void placeFallenLog(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                       int wx, int wy, int wz, boolean alongX) {
        BlockState log = SPRUCE_LOG.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 4; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (Math.abs(x) <= 8) {
                return;
            }
            p.set(x, wy, z);
            if (!level.ensureCanWrite(p) || !level.getBlockState(p).isAir()) {
                return;
            }
            level.setBlock(p, log, TREE_FLAGS);
            p.set(x, wy + 1, z);
            if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                level.setBlock(p, SNOW_LAYER_1, TREE_FLAGS);
            }
        }
    }

    @Override
    public int getSeaLevel() {
        return GROUND_Y;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return GROUND_Y + 1;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return GROUND_Y + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return new NoiseColumn(MIN_Y, COLUMN_STATES);
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState random, BlockPos pos) {
        list.add("Snowy Rails: Endless Flat Winter (Y=" + GROUND_Y + ")");
    }
}
