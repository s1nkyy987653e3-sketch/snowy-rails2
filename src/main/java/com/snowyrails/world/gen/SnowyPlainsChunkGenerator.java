package com.snowyrails.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.snowyrails.world.RouteConstants;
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
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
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
 * Custom independent ChunkGenerator for the "Snowy Rails (Flat Winter)" world preset (0.9.0):
 * <ul>
 *   <li>Base elevation strictly {@link #GROUND_Y} = 63 for railway, train, roads, and ALL structures.</li>
 *   <li>Pre-lays the continuous straight railway track along {@code X = 0} ({@code Z = -42..20048}),
 *       guaranteed clear of rocks, trees, and snowdrifts ({@code |X| <= 8}).</li>
 *   <li>Detailed <b>Plains</b> biome zones: rolling snowdrifts &amp; plowed trackside embankments,
 *       glacial boulders &amp; cobblestones, lone dead/snowy trees in the distance, and rich procedural
 *       micro-decor (broken fences, tiny ruined shacks, abandoned minecart rails, wall rubble, fallen poles).</li>
 *   <li><b>Forest</b> zones: dense dark Siberian spruce woods with ZERO structures or POIs inside.</li>
 * </ul>
 */
public class SnowyPlainsChunkGenerator extends ChunkGenerator {
    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384;
    /** Exact solid ground/trackbed Y shared by the railway, train, and every structure base. */
    public static final int GROUND_Y = 63;

    public static final Codec<SnowyPlainsChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, SnowyPlainsChunkGenerator::new)
    );

    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    private static final BlockState DEEPSLATE_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState SLEEPER = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState RAIL_NS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
    private static final BlockState RAIL_EW = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState PACKED_ICE = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState DEAD_LOG = Blocks.ACACIA_LOG.defaultBlockState();
    private static final BlockState SPRUCE_LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState SPRUCE_FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState COBBLE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState COBBLE_SLAB = Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    private static final BlockState COBBLE_WALL = Blocks.COBBLESTONE_WALL.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState COAL_BLOCK = Blocks.COAL_BLOCK.defaultBlockState();
    private static final BlockState CAULDRON = Blocks.CAULDRON.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static final BlockState[] SNOW_LAYERS = new BlockState[9];
    static {
        for (int i = 1; i <= 8; i++) {
            SNOW_LAYERS[i] = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, i);
        }
    }

    private static final int FAST_FLAGS = Block.UPDATE_CLIENTS;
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
        // No vanilla caves, canyons, or ravines.
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState random, ChunkAccess chunk) {
        // Base strata filled in fillFromNoise; surface snowdrifts & continuous railway in applyBiomeDecoration.
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // No vanilla animals/monsters — only custom bandits, survivors & depot traders.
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

        long chunkSeed = seed ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L) ^ 0x510F9001L;
        Random rng = new Random(chunkSeed);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 1. Continuous pre-laid railway track along X = 0 connecting all 4 stations (Z = -42..20048)
        if (baseX <= 4 && baseX + 15 >= -4) {
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                if (wz < -42 || wz > RouteConstants.BUFFER_STOP_OFFSET) {
                    continue;
                }
                boolean isSleeper = Math.floorMod(wz, 2) == 0;
                for (int lx = 0; lx < 16; lx++) {
                    int wx = baseX + lx;
                    int absX = Math.abs(wx);
                    if (absX > 4) continue;
                    BlockState bed;
                    if (absX <= 2 && isSleeper) {
                        bed = SLEEPER;
                    } else if (absX == 3) {
                        bed = DEEPSLATE_BRICKS;
                    } else if (absX == 4) {
                        bed = SNOW_BLOCK;
                    } else {
                        bed = GRAVEL;
                    }
                    safeSet(level, cursor, wx, GROUND_Y, wz, bed);
                    if (absX == 2) {
                        safeSet(level, cursor, wx, GROUND_Y + 1, wz, RAIL_NS);
                    } else if (absX == 4 && Math.floorMod(wz, 3) != 0) {
                        safeSet(level, cursor, wx, GROUND_Y + 1, wz, SNOW_LAYERS[1]);
                    }
                }
            }
        }

        // 2. Sculpt rolling snowdrifts, terrain unevenness & plowed trackside embankments on Plains
        //    (fades smoothly to flat Y = 63 along the railway |X|<=8 and around ALL stations & POIs!)
        for (int lz = 0; lz < 16; lz++) {
            int wz = baseZ + lz;
            for (int lx = 0; lx < 16; lx++) {
                int wx = baseX + lx;
                int absX = Math.abs(wx);
                if (absX <= 8) continue;

                float fade = RouteConstants.flatReliefFade(seed, wx, wz);
                if (fade <= 0.01F) continue;

                float forestD = RouteConstants.sampleFlatTreeDensityAt(seed, wx, wz);
                float broad = smoothValueNoise(seed ^ 0x12AB34L, wx / 26.0F, wz / 26.0F);
                float detail = smoothValueNoise(seed ^ 0x98FE76L, wx / 10.0F, wz / 10.0F);

                if (forestD > 0.25F) {
                    // Subtle uneven winter forest snow blanket (1..3 layers)
                    int layers = 1 + (int) Math.floor((broad * 0.65F + detail * 0.35F) * 2.6F * fade);
                    if (layers >= 1 && layers <= 4) {
                        safeSetIfAir(level, cursor, wx, GROUND_Y + 1, wz, SNOW_LAYERS[layers]);
                    }
                    continue;
                }

                // Trackside plowed embankment ridge right outside the cleared railway (|X| = 9..13)
                float ridge = 0.0F;
                if (absX >= 9 && absX <= 14) {
                    float t = 1.0F - Math.abs(absX - 11.2F) / 2.8F;
                    if (t > 0.0F) {
                        ridge = t * (0.45F + 0.55F * detail) * 0.95F;
                    }
                }

                // Open Plains snowdrifts & rolling mounds (0.0 .. ~2.1 blocks tall)
                float drift = Math.max(0.0F, (broad * 0.72F + detail * 0.28F) - 0.34F) * 2.45F;
                if (absX < 18) {
                    drift *= (absX - 8) / 10.0F; // keep near-track shoulders natural & gentle
                }
                // Rare windswept gravel/ice frost patches near embankment
                if (absX <= 11 && detail > 0.78F && broad < 0.35F) {
                    safeSet(level, cursor, wx, GROUND_Y, wz, absX == 9 ? GRAVEL : PACKED_ICE);
                    continue;
                }

                float height = (drift + ridge) * fade;
                int fullBlocks = (int) Math.floor(height);
                int layers = Math.round((height - fullBlocks) * 8.0F);
                if (layers >= 8) {
                    fullBlocks++;
                    layers = 0;
                }
                fullBlocks = Math.min(2, fullBlocks);
                for (int b = 1; b <= fullBlocks; b++) {
                    safeSet(level, cursor, wx, GROUND_Y + b, wz, SNOW_BLOCK);
                }
                if (layers >= 1) {
                    safeSetIfAir(level, cursor, wx, GROUND_Y + fullBlocks + 1, wz, SNOW_LAYERS[layers]);
                }
            }
        }

        // 3. Dense Siberian spruce forests in Forest zones (ZERO buildings/POIs inside Forest!)
        for (int gz = 1; gz < 16; gz += 4) {
            for (int gx = 1; gx < 16; gx += 4) {
                int wx = baseX + gx + rng.nextInt(3) - 1;
                int wz = baseZ + gz + rng.nextInt(3) - 1;
                int absX = Math.abs(wx);
                if (absX <= 8) continue;

                float density = RouteConstants.sampleFlatTreeDensityAt(seed, wx, wz);
                if (density <= 0.06F) continue;
                if (RouteConstants.isFlatWorldClearing(seed, wx, wz)) continue;

                float edgeJitter = RouteConstants.hashFloat(seed ^ 0x771234L, wx >> 3, wz >> 3) * 0.16F - 0.08F;
                float chance = Math.max(0.0F, Math.min(0.92F, density * 0.56F + edgeJitter));
                if (rng.nextFloat() < chance) {
                    int height = density > 0.55F ? (10 + rng.nextInt(9)) : (7 + rng.nextInt(5));
                    plantFlatSpruce(level, cursor, wx, GROUND_Y + 1, wz, rng, height);
                } else if (density > 0.62F && rng.nextFloat() < 0.04F) {
                    placeFallenLog(level, cursor, wx, GROUND_Y + 1, wz, rng.nextBoolean(), SPRUCE_LOG);
                }
            }
        }

        // 4. Rich Plains surface detailing: boulders, lone dead/snowy trees & decorative micro-structures
        //    ONLY spawns on open Plains (density <= 0.04F) and outside stations/POI clearings & track |X|<=9!
        int cx = baseX + 8;
        int cz = baseZ + 8;
        if (Math.abs(cx) >= 9 && RouteConstants.sampleFlatTreeDensityAt(seed, cx, cz) <= 0.04F) {
            // 4a. Glacial boulders & roadside cobblestones (higher concentration near tracks |X|=10..34)
            int boulderTries = Math.abs(cx) <= 36 ? 3 : 2;
            for (int i = 0; i < boulderTries; i++) {
                int bx = baseX + 2 + rng.nextInt(12);
                int bz = baseZ + 2 + rng.nextInt(12);
                int absX = Math.abs(bx);
                if (absX <= 10) continue;
                if (RouteConstants.isForestAt(seed, bx, bz)) continue;
                if (RouteConstants.flatReliefFade(seed, bx, bz) < 0.5F) continue;
                float prob = absX <= 26 ? 0.36F : 0.20F;
                if (rng.nextFloat() < prob) {
                    int size = rng.nextFloat() < 0.24F ? 2 : (rng.nextFloat() < 0.55F ? 1 : 0);
                    int sy = findSurfaceY(level, cursor, bx, bz);
                    placeBoulder(level, cursor, bx, sy, bz, rng, size);
                }
            }

            // 4b. Lone dead weathered trees & solitary snowy pines far across the Plains (|X| >= 18)
            if (Math.abs(cx) >= 18) {
                int tx = baseX + 3 + rng.nextInt(10);
                int tz = baseZ + 3 + rng.nextInt(10);
                if (Math.abs(tx) >= 18 && !RouteConstants.isForestAt(seed, tx, tz)
                        && RouteConstants.flatReliefFade(seed, tx, tz) > 0.65F) {
                    float r = rng.nextFloat();
                    int sy = findSurfaceY(level, cursor, tx, tz);
                    if (r < 0.14F) {
                        placeDeadTree(level, cursor, tx, sy, tz, rng);
                    } else if (r < 0.21F) {
                        plantFlatSpruce(level, cursor, tx, sy, tz, rng, 6 + rng.nextInt(5));
                    } else if (r < 0.27F) {
                        // Old frost-covered tree stump or fallen bleached log
                        if (rng.nextBoolean()) {
                            safeSet(level, cursor, tx, sy, tz, DEAD_LOG);
                            safeSetIfAir(level, cursor, tx, sy + 1, tz, SNOW_LAYERS[2]);
                        } else {
                            placeFallenLog(level, cursor, tx, sy, tz, rng.nextBoolean(), DEAD_LOG);
                        }
                    }
                }
            }

            // 4c. Decorative micro-structures on Plains (broken fences, rubble walls, fallen poles, derelict carts, tiny shacks)
            if (Math.abs(cx) >= 12 && Math.abs(cx) <= 72 && rng.nextFloat() < 0.26F) {
                int mx = baseX + 4 + rng.nextInt(8);
                int mz = baseZ + 4 + rng.nextInt(8);
                int absX = Math.abs(mx);
                if (absX >= 13 && !RouteConstants.isForestAt(seed, mx, mz)
                        && RouteConstants.flatReliefFade(seed, mx, mz) > 0.75F) {
                    int sy = findSurfaceY(level, cursor, mx, mz);
                    float pick = rng.nextFloat();
                    if (pick < 0.36F) {
                        placeBrokenFence(level, cursor, mx, sy, mz, rng);
                    } else if (pick < 0.62F) {
                        placeTinyWallRuin(level, cursor, mx, sy, mz, rng);
                    } else if (pick < 0.80F) {
                        placeFallenPole(level, cursor, mx, sy, mz, rng);
                    } else if (pick < 0.92F && absX >= 15) {
                        placeDerelictMinecartDeco(level, cursor, mx, sy, mz, rng);
                    } else if (absX >= 22) {
                        placeTinyShackDeco(level, cursor, mx, sy, mz, rng);
                    }
                }
            }
        }
    }

    // ==================== PLAINS RELIEF & DECORATION HELPERS ====================

    private static float smoothValueNoise(long seed, float x, float z) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        float xf = x - xi;
        float zf = z - zi;
        float u = xf * xf * (3.0F - 2.0F * xf);
        float v = zf * zf * (3.0F - 2.0F * zf);

        float n00 = RouteConstants.hashFloat(seed, xi, zi);
        float n10 = RouteConstants.hashFloat(seed, xi + 1, zi);
        float n01 = RouteConstants.hashFloat(seed, xi, zi + 1);
        float n11 = RouteConstants.hashFloat(seed, xi + 1, zi + 1);
        float nx0 = n00 + (n10 - n00) * u;
        float nx1 = n01 + (n11 - n01) * u;
        return nx0 + (nx1 - nx0) * v;
    }

    private static int findSurfaceY(WorldGenLevel level, BlockPos.MutableBlockPos p, int wx, int wz) {
        for (int y = GROUND_Y + 3; y >= GROUND_Y; y--) {
            p.set(wx, y, wz);
            if (!level.ensureCanWrite(p)) return GROUND_Y + 1;
            BlockState st = level.getBlockState(p);
            if (st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.GRAVEL) || st.is(Blocks.DIRT) || st.is(Blocks.PACKED_ICE)) {
                return y + 1;
            }
        }
        return GROUND_Y + 1;
    }

    private static void safeSet(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState st) {
        p.set(x, y, z);
        if (level.ensureCanWrite(p)) {
            level.setBlock(p, st, FAST_FLAGS);
        }
    }

    private static void safeSetIfAir(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState st) {
        p.set(x, y, z);
        if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
            level.setBlock(p, st, FAST_FLAGS);
        }
    }

    private static void safeSetSnowTop(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, int layers) {
        p.set(x, y, z);
        if (level.ensureCanWrite(p)) {
            BlockState ex = level.getBlockState(p);
            if (ex.isAir() || ex.is(Blocks.SNOW)) {
                level.setBlock(p, SNOW_LAYERS[Math.max(1, Math.min(8, layers))], FAST_FLAGS);
            }
        }
    }

    private static BlockState pickRock(Random rng) {
        float r = rng.nextFloat();
        if (r < 0.38F) return COBBLE;
        if (r < 0.72F) return ANDESITE;
        if (r < 0.90F) return STONE;
        return DEEPSLATE;
    }

    /** Places a cobblestone/andesite boulder cluster (size 0=small cobble, 1=medium, 2=large glacial rock). */
    private static void placeBoulder(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                     int cx, int sy, int cz, Random rng, int size) {
        if (size == 0) {
            if (Math.abs(cx) <= 9) return;
            safeSet(level, p, cx, sy, cz, rng.nextBoolean() ? pickRock(rng) : COBBLE_SLAB);
            if (rng.nextFloat() < 0.55F && Math.abs(cx + 1) > 9) {
                safeSet(level, p, cx + 1, sy, cz, COBBLE_SLAB);
            }
            safeSetSnowTop(level, p, cx, sy + 1, cz, 1);
            return;
        }
        int rad = size == 2 ? 2 : 1;
        int maxH = size == 2 ? 3 : 2;
        for (int dz = -rad; dz <= rad; dz++) {
            for (int dx = -rad; dx <= rad; dx++) {
                int wx = cx + dx;
                if (Math.abs(wx) <= 9) continue;
                int dist2 = dx * dx + dz * dz;
                if (size == 2 && dist2 > 4) continue;
                if (size == 1 && dist2 == 2 && rng.nextFloat() < 0.55F) continue;
                int colH = dist2 == 0 ? maxH : (dist2 <= 1 ? (1 + rng.nextInt(maxH)) : (rng.nextFloat() < 0.65F ? 1 : 0));
                if (colH <= 0) {
                    if (rng.nextFloat() < 0.45F) {
                        safeSet(level, p, wx, sy, cz + dz, COBBLE_SLAB);
                    }
                    continue;
                }
                // Ground anchor beneath drift so boulders never float
                safeSet(level, p, wx, sy - 1, cz + dz, pickRock(rng));
                for (int dy = 0; dy < colH; dy++) {
                    safeSet(level, p, wx, sy + dy, cz + dz, pickRock(rng));
                }
                if (rng.nextFloat() < 0.72F) {
                    safeSetSnowTop(level, p, wx, sy + colH, cz + dz, 1 + rng.nextInt(2));
                }
            }
        }
    }

    /** Places a stark, weathered dead/bare winter tree with crooked snow-dusted branches. */
    private static void placeDeadTree(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                      int wx, int sy, int wz, Random rng) {
        int h = 4 + rng.nextInt(4);
        safeSet(level, p, wx, sy - 1, wz, DIRT);
        int topX = wx;
        int topZ = wz;
        for (int dy = 0; dy < h; dy++) {
            if (dy == h - 2 && rng.nextFloat() < 0.55F) {
                topX += rng.nextInt(3) - 1;
                topZ += rng.nextInt(3) - 1;
            }
            if (Math.abs(topX) <= 10) return;
            safeSet(level, p, topX, sy + dy, topZ, DEAD_LOG);
        }
        safeSetSnowTop(level, p, topX, sy + h, topZ, 1);

        // 2-4 bare crooked branches
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction d : dirs) {
            if (rng.nextFloat() < 0.58F) {
                int by = sy + 2 + rng.nextInt(Math.max(1, h - 2));
                int bx = topX + d.getStepX();
                int bz = topZ + d.getStepZ();
                if (Math.abs(bx) <= 10) continue;
                safeSet(level, p, bx, by, bz, SPRUCE_FENCE);
                if (rng.nextBoolean()) {
                    safeSetSnowTop(level, p, bx, by + 1, bz, 1);
                }
                if (rng.nextFloat() < 0.42F) {
                    safeSet(level, p, bx + d.getStepX(), by + 1, bz + d.getStepZ(), SPRUCE_FENCE);
                }
            }
        }
    }

    /** Broken remnants of an old rural wooden/stone fence along X, Z, or diagonal. */
    private static void placeBrokenFence(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                         int wx, int sy, int wz, Random rng) {
        int mode = rng.nextInt(3); // 0=Z, 1=X, 2=diagonal
        int len = 4 + rng.nextInt(4);
        boolean stone = rng.nextFloat() < 0.30F;
        BlockState post = stone ? COBBLE_WALL : SPRUCE_FENCE;
        for (int i = 0; i < len; i++) {
            if (rng.nextFloat() < 0.30F) continue; // gap in broken fence
            int x = wx + (mode == 1 || mode == 2 ? i : 0);
            int z = wz + (mode == 0 || mode == 2 ? i : 0);
            if (Math.abs(x) <= 10) continue;
            int y = findSurfaceY(level, p, x, z);
            safeSet(level, p, x, y, z, post);
            if (i % 3 == 0 && rng.nextFloat() < 0.35F) {
                safeSet(level, p, x, y + 1, z, post);
            }
        }
    }

    /** Small collapsed stone-brick / cobblestone ruin fragment with rusty rebar. */
    private static void placeTinyWallRuin(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                          int wx, int sy, int wz, Random rng) {
        boolean alongZ = rng.nextBoolean();
        int len = 3 + rng.nextInt(3);
        for (int i = 0; i < len; i++) {
            int x = alongZ ? wx : wx + i;
            int z = alongZ ? wz + i : wz;
            if (Math.abs(x) <= 10) continue;
            safeSet(level, p, x, sy - 1, z, COBBLE);
            int h = (i == 0 || i == len - 1) ? 1 : (1 + rng.nextInt(2));
            for (int dy = 0; dy < h; dy++) {
                safeSet(level, p, x, sy + dy, z, rng.nextBoolean() ? STONE_BRICKS : COBBLE);
            }
            if (rng.nextFloat() < 0.35F) {
                safeSet(level, p, x, sy + h, z, IRON_BARS);
            } else {
                safeSetSnowTop(level, p, x, sy + h, z, 1);
            }
        }
        // Fallen rubble chunk beside the wall
        int rx = alongZ ? wx + (rng.nextBoolean() ? 1 : -1) : wx + 1;
        int rz = alongZ ? wz + 1 : wz + (rng.nextBoolean() ? 1 : -1);
        if (Math.abs(rx) > 10) {
            safeSet(level, p, rx, sy, rz, rng.nextBoolean() ? COBBLE_SLAB : GRAVEL);
        }
    }

    /** Toppled weathered wooden telegraph pole half-buried in snow. */
    private static void placeFallenPole(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                        int wx, int sy, int wz, Random rng) {
        boolean alongX = rng.nextBoolean();
        BlockState log = DEAD_LOG.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 5; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (Math.abs(x) <= 10) return;
            safeSet(level, p, x, sy, z, log);
            if (i == 4) {
                int cx1 = alongX ? x : x - 1;
                int cz1 = alongX ? z - 1 : z;
                int cx2 = alongX ? x : x + 1;
                int cz2 = alongX ? z + 1 : z;
                if (Math.abs(cx1) > 10) safeSet(level, p, cx1, sy, cz1, IRON_BARS);
                if (Math.abs(cx2) > 10) safeSet(level, p, cx2, sy, cz2, IRON_BARS);
            } else if (rng.nextFloat() < 0.65F) {
                safeSetSnowTop(level, p, x, sy + 1, z, 1);
            }
        }
    }

    /** Short broken rail spur with a rusted abandoned coal minecart shell. */
    private static void placeDerelictMinecartDeco(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                                  int wx, int sy, int wz, Random rng) {
        boolean alongZ = rng.nextBoolean();
        for (int i = -2; i <= 2; i++) {
            int x = alongZ ? wx : wx + i;
            int z = alongZ ? wz + i : wz;
            if (Math.abs(x) <= 11) return;
            safeSet(level, p, x, sy - 1, z, i % 2 == 0 ? SLEEPER : GRAVEL);
            if (i != 0 && rng.nextFloat() < 0.78F) {
                safeSet(level, p, x, sy, z, alongZ ? RAIL_NS : RAIL_EW);
            }
        }
        // Derailed rusted tub + spilled coal
        safeSet(level, p, wx, sy, wz, CAULDRON);
        int ox = wx + (alongZ ? 1 : 0);
        int oz = wz + (alongZ ? 0 : 1);
        if (Math.abs(ox) > 11) {
            safeSet(level, p, ox, sy, oz, COAL_BLOCK);
            safeSetSnowTop(level, p, ox, sy + 1, oz, 1);
        }
    }

    /** Tiny collapsed wooden hut shell (3x3) far out across the Plains. */
    private static void placeTinyShackDeco(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                           int wx, int sy, int wz, Random rng) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = wx + dx, z = wz + dz;
                if (Math.abs(x) <= 12) return;
                safeSet(level, p, x, sy - 1, z, COBBLE);
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                if (corner) {
                    int h = 2 + rng.nextInt(2);
                    for (int dy = 0; dy < h; dy++) safeSet(level, p, x, sy + dy, z, DEAD_LOG);
                } else if (edge && !(dx == -1 && dz == 0)) {
                    int h = 1 + rng.nextInt(2);
                    for (int dy = 0; dy < h; dy++) {
                        if (rng.nextFloat() < 0.75F) safeSet(level, p, x, sy + dy, z, SPRUCE_PLANKS);
                    }
                } else if (dx == 0 && dz == 0) {
                    safeSetSnowTop(level, p, x, sy, z, 2);
                }
            }
        }
        safeSet(level, p, wx, sy + 2, wz, COBBLE_SLAB);
    }

    private static void plantFlatSpruce(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                        int wx, int wy, int wz, Random rng, int height) {
        if (wy + height + 3 >= level.getMaxBuildHeight() || Math.abs(wx) <= 8) {
            return;
        }
        p.set(wx, wy, wz);
        if (!level.ensureCanWrite(p)) return;
        BlockState startSt = level.getBlockState(p);
        if (!startSt.isAir() && !startSt.is(Blocks.SNOW)) {
            return;
        }

        for (int y = 0; y < height; y++) {
            safeSet(level, p, wx, wy + y, wz, SPRUCE_LOG);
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
                int lx = wx + dx;
                if (Math.abs(lx) <= 6) continue; // never overhang directly onto train clearance!
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && y < height) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rad >= 2) continue;
                    p.set(lx, wy + y, wz + dz);
                    if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, SPRUCE_LEAVES, FAST_FLAGS);
                        if (fromTop <= 1 || ((y & 1) == 0 && rng.nextFloat() < 0.58F)) {
                            safeSetIfAir(level, p, lx, wy + y + 1, wz + dz, SNOW_LAYERS[1]);
                        }
                    }
                }
            }
        }
    }

    private static void placeFallenLog(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                       int wx, int wy, int wz, boolean alongX, BlockState baseLog) {
        BlockState log = baseLog.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 4; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (Math.abs(x) <= 9) return;
            p.set(x, wy, z);
            if (!level.ensureCanWrite(p)) return;
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && !st.is(Blocks.SNOW)) return;
            level.setBlock(p, log, FAST_FLAGS);
            safeSetSnowTop(level, p, x, wy + 1, z, 1);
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
        list.add("Snowy Rails 0.9.0: Plains & Forest Corridor (Rail Y=" + GROUND_Y + ")");
    }
}
