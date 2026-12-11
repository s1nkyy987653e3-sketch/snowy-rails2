package com.snowyrails.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteConstants.RiverSpec;
import com.snowyrails.world.VillageLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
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

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Custom independent ChunkGenerator for the "Snowy Rails" winter world preset:
 * <ul>
 *   <li>The railway, power line and actual structure foundations stay level at {@link #GROUND_Y} = 63;
 *       nearby snowdrifts and rolling ground blend into the surrounding terrain.</li>
 *   <li>Varied cold relief: rolling snowy hills, dramatic distant rocky snow-capped mountain ridges,
 *       12 meandering frozen rivers spanned by heavy iron-truss railway bridges, and organic frozen lakes.</li>
 *   <li>Continuous overhead power line (ЛЭП) along {@code X = -9} with steel-concrete lattice pylons
 *       and sagging {@code CHAIN} cables running all the way into Station 4 "The Depot" ({@code Z = 19966}).</li>
 *   <li>Sparse, deliberate glacial boulders and dead trees (greatly reduced clutter) paired with
 *       4 distinct Siberian spruce tree silhouettes climbing up hills &amp; lower mountain slopes.</li>
 *   <li>Strict zero-structures-in-Forest guarantee shared with {@link RouteConstants}.</li>
 * </ul>
 */
public class SnowyPlainsChunkGenerator extends ChunkGenerator {
    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384;
    /** Exact solid trackbed / structure terrace elevation shared across the whole route. */
    public static final int GROUND_Y = 63;
    /** Ice surface Y inside meandering frozen rivers (6 blocks below bridge trackbed!). */
    public static final int RIVER_ICE_Y = 57;
    /** Ice surface Y inside natural frozen Plains lakes. */
    public static final int LAKE_ICE_Y = 60;
    /** Alpine timberline above which bare wind-scoured mountain rock & snow dominate. */
    private static final int TIMBERLINE_Y = 78;

    public static final Codec<SnowyPlainsChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, SnowyPlainsChunkGenerator::new)
    );

    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    private static final BlockState DEEPSLATE_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState DEEPSLATE_WALL = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState POLISHED_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState ANDESITE_WALL = Blocks.ANDESITE_WALL.defaultBlockState();
    private static final BlockState GRAY_CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState CLAY = Blocks.CLAY.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState ICE = Blocks.ICE.defaultBlockState();
    private static final BlockState PACKED_ICE = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState BLUE_ICE = Blocks.BLUE_ICE.defaultBlockState();
    private static final BlockState SLEEPER = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState RAIL_NS = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);
    private static final BlockState RAIL_EW = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState DEAD_LOG = Blocks.ACACIA_LOG.defaultBlockState();
    private static final BlockState SPRUCE_LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState SPRUCE_FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState COBBLE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState COBBLE_SLAB = Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    private static final BlockState COBBLE_WALL = Blocks.COBBLESTONE_WALL.defaultBlockState();
    private static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED_BRICKS = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState CHAIN_Z = Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
    private static final BlockState LIGHTNING_ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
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
    private static final int CONNECT_FLAGS = Block.UPDATE_ALL;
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
        // No vanilla caves or ravines under the railway bed.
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

    /**
     * Fast direct-chunk terrain sculpting: carves meandering frozen rivers &amp; natural frozen lakes,
     * raises soft rolling snowy hills and distant mountain ridges, flattening only the railway,
     * power-line shoulder and actual structure foundations to {@link #GROUND_Y} = 63.
     */
    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState random, ChunkAccess chunk) {
        sculptSurface(region.getSeed(), chunk);
    }

    // Package-visible so a headless Forge GameTest can verify the actual chunk and heightmaps.
    static void sculptSurface(long seed, ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int lz = 0; lz < 16; lz++) {
            int wz = baseZ + lz;
            for (int lx = 0; lx < 16; lx++) {
                int wx = baseX + lx;
                int absX = Math.abs(wx);
                // Rounded clearing and straight open approach, smoothly fading into natural relief.
                double mansionRelief=com.snowyrails.world.MansionFieldMath.reliefWeight(wx,wz);
                if(mansionRelief==0)continue;


                float riverD = RouteConstants.riverTerrainDepth(seed, wx, wz)*(float)mansionRelief;
                int reservationDistance = RouteConstants.distanceToAnyFlatClearing(seed, wx, wz);
                int foundationDistance = RouteConstants.distanceToTerrainFoundation(seed, wx, wz);
                float waterFade = RouteConstants.reliefFadeForDistance(reservationDistance, 10.0F)*(float)mansionRelief;
                float driftFade = RouteConstants.reliefFadeForDistance(foundationDistance, 5.0F);
                float hillFade = RouteConstants.reliefFadeForDistance(foundationDistance, 12.0F);
                float mtnFade = RouteConstants.terrainMountainFade(wx, foundationDistance);

                double cityBlend = com.snowyrails.world.DepotLandscape.weight(wx,wz);
                riverD *= (float)(1-cityBlend);

                // 1) Frozen River channel (carves straight underneath railway bridges too!)
                if (riverD > 0.01F) {
                    float nDetail = RouteConstants.smoothValueNoise(seed ^ 0x881122L, wx / 7.0F, wz / 7.0F);
                    float bankDrop = riverD * 12.2F; // 0 -> 12.2 blocks below GROUND_Y (down to Y=51)
                    int bedY = Math.max(50, GROUND_Y - Math.round(bankDrop));
                    for (int y = bedY + 1; y <= GROUND_Y; y++) {
                        BlockState fill;
                        if (y < RIVER_ICE_Y) {
                            fill = WATER;
                        } else if (y == RIVER_ICE_Y) {
                            fill = pickIceBlock(seed, wx, wz, nDetail);
                        } else {
                            fill = AIR;
                        }
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, y, lz, fill);
                    }
                    // Natural river bed & sloped gravel/snow banks
                    if (bedY < RIVER_ICE_Y) {
                        BlockState floor = nDetail < 0.45F ? GRAVEL : (nDetail < 0.72F ? CLAY : COBBLE);
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY, lz, floor);
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY - 1, lz, STONE);
                        // Delicate wind-drifted snow ribbons on the frozen river ice (clear directly under bridge rails)
                        if (absX > 6 && nDetail > 0.66F && riverD < 0.85F) {
                            int sl = nDetail > 0.82F ? 2 : 1;
                            setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, RIVER_ICE_Y + 1, lz, SNOW_LAYERS[sl]);

                        }


                    } else {
                        BlockState bank = (bedY <= RIVER_ICE_Y + 1 && nDetail < 0.55F) ? GRAVEL : SNOW_BLOCK;
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY, lz, bank);
                        if (bank == SNOW_BLOCK && absX > 6 && nDetail > 0.45F) {
                            setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY + 1, lz, SNOW_LAYERS[1 + (int) (nDetail * 3.0F)]);
                        }


                    }
                    continue;
                }

                // The actual floor/rail/power footprint stays exact Y = 63, not its entire apron.
                if (driftFade <= 0.005F && cityBlend <= 0) {
                    continue;
                }

                // Lakes still use the larger safety reservation, independent of the smaller
                // relief footprint, so a naturally hilly apron never floods a building.
                float lakeD = RouteConstants.lakeTerrainDepth(seed, wx, wz) * waterFade * (float)(1-cityBlend);
                if (lakeD > 0.04F) {
                    float nDetail = RouteConstants.smoothValueNoise(seed ^ 0x44A10CL, wx / 8.0F, wz / 8.0F);
                    int bedY = Math.max(56, GROUND_Y - Math.round(lakeD * 7.2F));
                    for (int y = bedY + 1; y <= GROUND_Y; y++) {
                        BlockState fill;
                        if (y < LAKE_ICE_Y) {
                            fill = WATER;
                        } else if (y == LAKE_ICE_Y) {
                            fill = pickIceBlock(seed ^ 0x19L, wx, wz, nDetail);
                        } else {
                            fill = AIR;
                        }
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, y, lz, fill);
                    }
                    if (bedY < LAKE_ICE_Y) {
                        BlockState floor = nDetail < 0.55F ? GRAVEL : CLAY;
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY, lz, floor);
                        if (nDetail > 0.68F && lakeD < 0.78F) {
                            setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, LAKE_ICE_Y + 1, lz, SNOW_LAYERS[1]);
                        }


                    } else {
                        BlockState shore = (bedY == LAKE_ICE_Y && nDetail < 0.60F) ? GRAVEL : SNOW_BLOCK;
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY, lz, shore);
                        if (shore == SNOW_BLOCK && nDetail > 0.5F) {
                            setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, bedY + 1, lz, SNOW_LAYERS[2]);
                        }


                    }
                    continue;
                }

                // The carved branches end at the base ground height. Fade the raised
                // uplands over a wide valley *outside* their edges, not just where the
                // depth factor is nonzero, to avoid vertical walls at frozen water.
                float waterSuppress = Math.min(RouteConstants.riverUplandFade(seed, wx, wz),
                        RouteConstants.lakeUplandFade(seed, wx, wz));

                // 3) Multi-octave noise for drifts, plowed embankments, rolling hills & dramatic horizon mountains
                float detail = RouteConstants.smoothValueNoise(seed ^ 0x98FE76L, wx / 11.0F, wz / 11.0F);
                float broad = RouteConstants.smoothValueNoise(seed ^ 0x12AB34L, wx / 28.0F, wz / 28.0F);
                float hillLow = RouteConstants.smoothValueNoise(seed ^ 0x61C88647L, wx / 74.0F, wz / 74.0F);
                float hillMid = RouteConstants.smoothValueNoise(seed ^ 0x2B992DDFL, wx / 38.0F, wz / 38.0F);

                // Soft snowdrift height (0 .. ~1.5 blocks)
                float forestD = RouteConstants.sampleFlatTreeDensityAt(seed, wx, wz);
                float drift = forestD > 0.25F
                        ? (broad * 0.55F + detail * 0.45F) * 0.45F
                        : Math.max(0.0F, (broad * 0.68F + detail * 0.32F) - 0.35F) * 1.95F;

                // Gentle snowplow embankment shoulders just outside the track (east X=9..14, west X=-17..-13 behind ЛЭП)
                float ridge = 0.0F;
                if (wx >= 9 && wx <= 14) {
                    float t = 1.0F - Math.abs(wx - 11.4F) / 2.8F;
                    if (t > 0.0F) ridge = t * (0.45F + 0.55F * detail) * 0.85F;
                } else if (wx <= -13 && wx >= -18) {
                    float t = 1.0F - Math.abs(wx + 15.2F) / 2.8F;
                    if (t > 0.0F) ridge = t * (0.45F + 0.55F * detail) * 0.85F;
                }

                // Low irregular snowbanks in the otherwise tree/water-free structure
                // reservations. They rise gradually from the small foundation footprint,
                // rather than outlining the old rectangular clearing.
                float apronNoise = RouteConstants.smoothValueNoise(seed ^ 0x70A9B1L, wx / 13.0F, wz / 13.0F);
                float apronBlend = 1.0F - RouteConstants.reliefFadeForDistance(reservationDistance, 10.0F);
                float apronDrift = Math.max(0.0F, apronNoise - 0.18F) * 2.0F * apronBlend * driftFade;

                // Rolling snow-blanketed hills (+0 .. +9.5 blocks)
                float hillVal = Math.max(0.0F, (hillLow * 0.68F + hillMid * 0.32F) - 0.32F);
                float hillH = hillVal * hillVal * 22.0F * hillFade * waterSuppress;
                hillH = Math.min(10.5F, hillH);

                // Distant jagged alpine mountain ridges (+0 .. +34 blocks, framing the horizon at |X| >= 56!)
                float mtnH = 0.0F;
                if (mtnFade > 0.005F) {
                    float mMacro = RouteConstants.smoothValueNoise(seed ^ 0xA4093822L, wx / 128.0F, wz / 128.0F);
                    float mRidge1 = 1.0F - Math.abs(RouteConstants.smoothValueNoise(seed ^ 0x299F31D0L, wx / 62.0F, wz / 62.0F) * 2.0F - 1.0F);
                    float mRidge2 = 1.0F - Math.abs(RouteConstants.smoothValueNoise(seed ^ 0x082EFA98L, wx / 27.0F, wz / 27.0F) * 2.0F - 1.0F);
                    float rangeMask = Math.max(0.0F, (mMacro - 0.24F) / 0.76F);
                    float ridged = (mRidge1 * mRidge1 * 0.72F + mRidge2 * mRidge2 * 0.28F);
                    mtnH = rangeMask * ridged * 38.0F * mtnFade * waterSuppress;
                }

                // Subtle frost/gravel windswept rim next to east shoulder
                if (cityBlend <= 0 && wx >= 9 && wx <= 11 && detail > 0.82F && broad < 0.34F && hillH < 0.3F) {
                    setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, GROUND_Y, lz, wx == 9 ? GRAVEL : PACKED_ICE);
                    continue;
                }

                float totalH = ((drift + ridge) * driftFade + apronDrift) * waterSuppress + hillH + mtnH;
                if (cityBlend > 0) totalH = (float)(totalH*(1-cityBlend)
                        + com.snowyrails.world.DepotLandscape.height(seed,wx,wz)*cityBlend);
                totalH *= (float)mansionRelief;
                int fullBlocks = (int) Math.floor(totalH);
                int snowLayers = Math.round((totalH - fullBlocks) * 8.0F);
                if (snowLayers >= 8) {
                    fullBlocks++;
                    snowLayers = 0;
                }
                int topY = Math.min(chunk.getMaxBuildHeight() - 6, GROUND_Y + fullBlocks);

                if (fullBlocks > 0) {
                    boolean rockyMountain = (mtnH > 7.5F && topY >= 73);
                    for (int y = GROUND_Y; y <= topY; y++) {
                        int depth = topY - y;
                        BlockState st;
                        if (rockyMountain) {
                            if (depth == 0) {
                                // Snow-capped peaks & terraces; exposed slate/andesite/packed ice on raw upper crags
                                if (topY >= 86 || detail > 0.38F) {
                                    st = SNOW_BLOCK;
                                } else if (detail < 0.14F && topY >= 78) {
                                    st = PACKED_ICE;
                                } else {
                                    st = (y % 3 == 0) ? ANDESITE : STONE;
                                }
                            } else if (depth == 1 && topY >= 84) {
                                st = SNOW_BLOCK;
                            } else if (depth <= 2 && detail < 0.30F) {
                                st = ANDESITE;
                            } else {
                                st = (y > 77 && detail > 0.72F) ? DEEPSLATE : STONE;
                            }
                        } else if (fullBlocks >= 4) {
                            // Hills: stone core, thin dirt mantle, crisp white snow cover
                            if (depth == 0) {
                                st = (detail < 0.08F && topY >= 70) ? ANDESITE : SNOW_BLOCK;
                            } else if (depth <= 2) {
                                st = DIRT;
                            } else {
                                st = STONE;
                            }
                        } else {
                            // Snowdrifts & plowed embankments
                            st = SNOW_BLOCK;
                        }
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, y, lz, st);


                    }
                }

                if (snowLayers >= 1 && topY + 1 < chunk.getMaxBuildHeight() - 2) {
                    BlockState topMat = chunk.getBlockState(cursor.set(lx, topY, lz));
                    if (topMat == SNOW_BLOCK || topMat == ANDESITE || topMat == STONE) {
                        BlockState sl = SNOW_LAYERS[Math.min(7, snowLayers)];
                        setSurfaceBlock(chunk, oceanFloor, worldSurface, cursor, lx, topY + 1, lz, sl);

                    }
                }
            }
        }
    }

    /** Update the actual block and both world-generation heightmaps, including removals. */
    private static void setSurfaceBlock(ChunkAccess chunk, Heightmap oceanFloor, Heightmap worldSurface,
                                        BlockPos.MutableBlockPos cursor, int x, int y, int z, BlockState state) {
        chunk.setBlockState(cursor.set(x, y, z), state, false);
        oceanFloor.update(x, y, z, state);
        worldSurface.update(x, y, z, state);
    }

    private static BlockState pickIceBlock(long seed, int wx, int wz, float detail) {
        float vein = RouteConstants.smoothValueNoise(seed ^ 0x1CEB10E7L, wx / 5.5F, wz / 5.5F);
        if (vein > 0.84F) return BLUE_ICE;
        if (detail > 0.42F) return PACKED_ICE;
        return ICE;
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
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        long seed = level.getSeed();
        ChunkPos cp = chunk.getPos();
        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();

        long chunkSeed = seed ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L) ^ 0x510FA010L;
        Random rng = new Random(chunkSeed);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 1. Continuous railway track & heavy iron-truss railway bridges over frozen rivers (Z = -42..20048)
        if (baseX <= 6 && baseX + 15 >= -6) {
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                if (wz < -42 || wz > RouteConstants.BUFFER_STOP_OFFSET) {
                    continue;
                }
                RiverSpec bridgeRiver = RouteConstants.findBridgeRiverAtZ(seed, wz);
                if (bridgeRiver != null) {
                    buildBridgeRowInChunk(level, cursor, baseX, wz, bridgeRiver);
                } else {
                    buildFlatTrackRowInChunk(level, cursor, baseX, wz);
                }
            }
        }

        // 2. Continuous overhead power line (ЛЭП) along X = -9 straight into Station 4 "The Depot" (Z = -32..19966)
        if (baseX <= RouteConstants.POWER_LINE_X + 3 && baseX + 15 >= RouteConstants.POWER_LINE_X - 3) {
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                if (wz < RouteConstants.POWER_LINE_START_Z || wz > RouteConstants.POWER_LINE_END_Z) {
                    continue;
                }
                placePowerLineAtZ(level, cursor, 0, GROUND_Y, wz, wz, true);
            }
        }

        com.snowyrails.world.DepotApproachDistrict.decorate(seed, chunk, GROUND_Y);

        // Do not add decoration in the small house clearing/straight approach.
        if(baseX<=com.snowyrails.world.MansionFieldMath.X1+8&&baseX+15>=com.snowyrails.world.MansionFieldMath.X0-8
                &&baseZ<=com.snowyrails.world.MansionFieldMath.Z1+8&&baseZ+15>=com.snowyrails.world.MansionFieldMath.Z0-8)return;

        // 3. Varied dark Siberian spruce forests in Forest zones (climbs hills up to timberline, ZERO structures in Forest!)
        for (int gz = 1; gz < 16; gz += 4) {
            for (int gx = 1; gx < 16; gx += 4) {
                int wx = baseX + gx + rng.nextInt(3) - 1;
                int wz = baseZ + gz + rng.nextInt(3) - 1;
                if (com.snowyrails.world.DepotApproachLayout.noTrees(wx, wz)) continue;
                if (wx >= -13 && wx <= 8) continue; // Keep track & overhead power line clear of trees!

                // A forest ring around Station 2 uses this same natural spruce feature,
                // without changing the saved POI layout's forest classification.
                float density = Math.max(RouteConstants.sampleFlatTreeDensityAt(seed, wx, wz),
                        VillageLayout.surroundingForestDensity(wx, wz - VillageLayout.STATION_Z));
                if (com.snowyrails.world.DepotApproachLayout.forestSide(wx, wz)) density = Math.max(density, 0.88F);
                if (density <= 0.06F) continue;
                // Leave space for the full crown and fallen logs, not only the trunk.
                if (RouteConstants.distanceToAnyFlatClearing(seed, wx, wz) < 5) continue;

                int sy = findDrySurfaceY(level, cursor, wx, wz);
                if (sy < GROUND_Y - 1 || sy > TIMBERLINE_Y) continue; // Never grow on river/lake ice or alpine cliffs!

                float edgeJitter = RouteConstants.hashFloat(seed ^ 0x771234L, wx >> 3, wz >> 3) * 0.16F - 0.08F;
                float altitudeFade = sy > 72 ? Math.max(0.25F, 1.0F - (sy - 72) / 8.0F) : 1.0F;
                float chance = Math.max(0.0F, Math.min(0.92F, (density * 0.56F + edgeJitter) * altitudeFade));
                if (rng.nextFloat() < chance) {
                    int style = rng.nextInt(4);
                    plantVariedSpruce(level, cursor, wx, sy, wz, rng, style, density > 0.55F);
                } else if (density > 0.65F && rng.nextFloat() < 0.025F) {
                    placeFallenLog(level, cursor, wx, sy, wz, rng.nextBoolean(), SPRUCE_LOG);
                }
            }
        }

        // 4. Refined Plains detailing: REDUCED stones & dried trees, varied lone snowy spruces, scenic lake/bank accents
        int cx = baseX + 8;
        int cz = baseZ + 8;
        if (!com.snowyrails.world.DepotApproachLayout.ruinOverlaps(baseX-16,baseX+31,baseZ-16,baseZ+31)
                && com.snowyrails.world.DepotApproachLayout.distance(cx, cz) > 24
                && (cx < -13 || cx > 9) && RouteConstants.sampleFlatTreeDensityAt(seed, cx, cz) <= 0.04F
                && VillageLayout.surroundingForestDensity(cx, cz - VillageLayout.STATION_Z) <= 0.04F) {
            // 4a. Sparse, expressive glacial boulders (~4x rarer than 0.9.0 — no rocky spam!)
            int bx = baseX + 3 + rng.nextInt(10);
            int bz = baseZ + 3 + rng.nextInt(10);
            if ((bx < -14 || bx > 11) && !RouteConstants.isForestAt(seed, bx, bz)
                    && RouteConstants.flatReliefFade(seed, bx, bz) >= 0.55F) {
                float prob = Math.abs(bx) <= 28 ? 0.095F : 0.055F;
                if (rng.nextFloat() < prob) {
                    int sy = findDrySurfaceY(level, cursor, bx, bz);
                    if (sy >= GROUND_Y - 3 && sy <= TIMBERLINE_Y + 4) {
                        int size = rng.nextFloat() < 0.28F ? 2 : (rng.nextFloat() < 0.60F ? 1 : 0);
                        placeBoulder(level, cursor, bx, sy, bz, rng, size);
                    }
                }
            }

            // 4b. Rare lone dead trees (~3.5x rarer!) + varied solitary snowy spruces on Plains & hills
            if (Math.abs(cx) >= 20) {
                int tx = baseX + 3 + rng.nextInt(10);
                int tz = baseZ + 3 + rng.nextInt(10);
                if (Math.abs(tx) >= 20 && !RouteConstants.isForestAt(seed, tx, tz)
                        && RouteConstants.flatReliefFade(seed, tx, tz) > 0.65F) {
                    int sy = findDrySurfaceY(level, cursor, tx, tz);
                    if (sy >= GROUND_Y && sy <= TIMBERLINE_Y - 1) {
                        float r = rng.nextFloat();
                        if (r < 0.038F) {
                            placeDeadTree(level, cursor, tx, sy, tz, rng);
                        } else if (r < 0.125F) {
                            // Varied solitary winter spruce (wide alpine / spire / old squat / tall pine)
                            plantVariedSpruce(level, cursor, tx, sy, tz, rng, rng.nextInt(4), false);
                        } else if (r < 0.150F) {
                            if (rng.nextBoolean()) {
                                safeSet(level, cursor, tx, sy, tz, DEAD_LOG);
                                safeSetIfAir(level, cursor, tx, sy + 1, tz, SNOW_LAYERS[2]);
                            } else {
                                placeFallenLog(level, cursor, tx, sy, tz, rng.nextBoolean(), DEAD_LOG);
                            }
                        }
                    }
                }
            }

            // 4c. Subtle roadside micro-structures on dry level Plains (fences, wall rubble, fallen poles, old carts, tiny shacks)
            if (Math.abs(cx) >= 14 && Math.abs(cx) <= 68 && rng.nextFloat() < 0.21F) {
                int mx = baseX + 4 + rng.nextInt(8);
                int mz = baseZ + 4 + rng.nextInt(8);
                if ((mx <= -16 || mx >= 14) && !RouteConstants.isForestAt(seed, mx, mz)
                        && RouteConstants.flatReliefFade(seed, mx, mz) > 0.78F) {
                    int sy = findDrySurfaceY(level, cursor, mx, mz);
                    // Only spawn micro-structures on gentle flat ground (never floating on steep hill/mountain sides!)
                    if (sy >= GROUND_Y && sy <= GROUND_Y + 3 && isGroundGentle(level, cursor, mx, mz, sy)) {
                        float pick = rng.nextFloat();
                        if (pick < 0.38F) {
                            placeBrokenFence(level, cursor, mx, sy, mz, rng);
                        } else if (pick < 0.64F) {
                            placeTinyWallRuin(level, cursor, mx, sy, mz, rng);
                        } else if (pick < 0.80F) {
                            placeFallenPole(level, cursor, mx, sy, mz, rng);
                        } else if (pick < 0.92F && Math.abs(mx) >= 17) {
                            placeDerelictMinecartDeco(level, cursor, mx, sy, mz, rng);
                        } else if (Math.abs(mx) >= 24) {
                            placeTinyShackDeco(level, cursor, mx, sy, mz, rng);
                        }
                    }
                }
            }
        }
    }

    // ==================== RAILWAY TRACK & IRON-TRUSS RIVER BRIDGES ====================

    private static void buildFlatTrackRowInChunk(WorldGenLevel level, BlockPos.MutableBlockPos cursor, int baseX, int wz) {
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

    /**
     * Builds one Z-row of a heavy post-Soviet riveted iron-truss railway bridge over a frozen river.
     * Train clearance ({@code |X| <= 4, Y = 64..72}) stays 100% open air! Overhead portal beams sit at {@code Y = 74}.
     */
    // Package-visible to exercise actual world block placement in a headless GameTest.
    static void buildBridgeRowInChunk(WorldGenLevel level, BlockPos.MutableBlockPos cursor,
                                      int baseX, int wz, RiverSpec river) {
        int minZ = river.bridgeMinZ();
        int maxZ = river.bridgeMaxZ();
        int distEdge = Math.min(wz - minZ, maxZ - wz);
        boolean isAbutment = distEdge <= 2;
        boolean isPortal = (distEdge == 3) || Math.floorMod(wz - river.centerZ(), 6) == 0;
        boolean isPier = !isAbutment && Math.floorMod(wz - river.centerZ(), 10) == 0;
        boolean isSleeper = Math.floorMod(wz, 2) == 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            int absX = Math.abs(wx);
            if (absX > 6) continue;

            // Stone wing-walls / bridge abutments anchoring cleanly into both snowy riverbanks
            if (isAbutment) {
                if (absX <= 5) {
                    for (int y = 52; y <= GROUND_Y; y++) {
                        cursor.set(wx, y, wz);
                        if (!level.ensureCanWrite(cursor)) continue;
                        BlockState cur = level.getBlockState(cursor);
                        if (y >= GROUND_Y - 1 || cur.isAir() || cur.is(Blocks.WATER) || cur.is(Blocks.ICE) || cur.is(Blocks.PACKED_ICE)) {
                            level.setBlock(cursor, (absX == 5 || y == GROUND_Y) ? DEEPSLATE_BRICKS : STONE_BRICKS, FAST_FLAGS);
                        }
                    }
                }
                if (absX == 5) {
                    safeSet(level, cursor, wx, GROUND_Y + 1, wz, DEEPSLATE_BRICKS);
                    safeSet(level, cursor, wx, GROUND_Y + 2, wz, STONE_BRICKS);
                    if (distEdge == 2) {
                        safeSet(level, cursor, wx, GROUND_Y + 3, wz, DEEPSLATE_BRICKS);
                        safeSet(level, cursor, wx, GROUND_Y + 4, wz, SNOW_LAYERS[2]);
                    } else {
                        safeSet(level, cursor, wx, GROUND_Y + 3, wz, SNOW_LAYERS[1]);
                    }
                }
                if (absX == 6 && distEdge <= 1) {
                    for (int y = GROUND_Y - 4; y <= GROUND_Y + 1; y++) {
                        safeSet(level, cursor, wx, y, wz, STONE_BRICKS);
                    }
                }
            } else {
                // Suspended steel-and-stone bridge girder deck (Y = 62..63)
                if (absX <= 5) {
                    BlockState under = (absX == 5 || absX == 3) ? DEEPSLATE_BRICKS : POLISHED_ANDESITE;
                    safeSet(level, cursor, wx, GROUND_Y - 1, wz, under);
                }
                // Deep masonry river piers with ice-breakers every 10 blocks
                if (isPier && absX <= 5) {
                    int maxPierX = (absX == 5) ? 5 : 4;
                    if (absX <= maxPierX) {
                        for (int y = 50; y <= GROUND_Y - 2; y++) {
                            BlockState mat = (y <= RIVER_ICE_Y + 1 || absX >= 4) ? DEEPSLATE_BRICKS : STONE_BRICKS;
                            safeSet(level, cursor, wx, y, wz, mat);
                        }
                    }
                }
                // Slight arch haunch bracket under deck adjacent to each pier
                if (!isPier && Math.abs(Math.floorMod(wz - river.centerZ() + 5, 10) - 5) == 1 && (absX == 3 || absX == 5)) {
                    safeSet(level, cursor, wx, GROUND_Y - 2, wz, DEEPSLATE_BRICKS);
                }

                // Side steel truss chords & protective iron railing at |X| = 5 (full block outside train ladders!)
                if (absX == 5) {
                    safeSet(level, cursor, wx, GROUND_Y, wz, DEEPSLATE_BRICKS);
                    safeSet(level, cursor, wx, GROUND_Y + 1, wz, DEEPSLATE_BRICKS);
                    safeSet(level, cursor, wx, GROUND_Y + 2, wz, IRON_BARS);
                    if (isPortal) {
                        for (int y = GROUND_Y + 2; y <= GROUND_Y + 10; y++) {
                            safeSet(level, cursor, wx, y, wz, (y % 3 == 0) ? DEEPSLATE_BRICKS : DEEPSLATE_WALL);
                        }
                    } else {
                        // Subtle diagonal steel lattice hints inside truss bays
                        int phase = Math.floorMod(wz - river.centerZ(), 6);
                        int diagY = GROUND_Y + 3 + (phase <= 3 ? phase * 2 : (6 - phase) * 2);
                        if (diagY <= GROUND_Y + 9) {
                            safeSet(level, cursor, wx, diagY, wz, IRON_BARS);
                        }
                    }
                    // Continuous upper steel truss chord at Y = 73 (with crisp frost dusting!)
                    safeSet(level, cursor, wx, GROUND_Y + 10, wz, DEEPSLATE_BRICKS);
                    safeSet(level, cursor, wx, GROUND_Y + 11, wz, SNOW_LAYERS[1]);
                }

                // High overhead steel portal crossbeam at Y = 74 (dy = +11 — generous clearance above smokestack dy = +8!)
                if (isPortal && absX <= 5) {
                    safeSet(level, cursor, wx, GROUND_Y + 11, wz, DEEPSLATE_BRICKS);
                    // Keep the full |X| <= 4, dy <= 10 envelope clear for the moving train.
                    if (absX <= 4) {
                        safeSet(level, cursor, wx, GROUND_Y + 12, wz, SNOW_LAYERS[1]);
                    }
                }
            }

            // Trackbed Y = 63, clear air Y = 64..72, and unbroken rails at X = +-2, Y = 64
            if (absX <= 4) {
                BlockState deck;
                if (absX <= 2 && isSleeper) {
                    deck = SLEEPER;
                } else if (absX == 3) {
                    deck = DEEPSLATE_BRICKS;
                } else if (absX == 4) {
                    deck = isAbutment ? POLISHED_ANDESITE : DEEPSLATE_BRICKS;
                } else {
                    deck = GRAVEL;
                }
                safeSet(level, cursor, wx, GROUND_Y, wz, deck);
                for (int y = GROUND_Y + 1; y <= GROUND_Y + 9; y++) {
                    safeSet(level, cursor, wx, y, wz, AIR);
                }
                if (absX == 2) {
                    safeSet(level, cursor, wx, GROUND_Y + 1, wz, RAIL_NS);
                }
            }
        }
    }

    // ==================== CONTINUOUS OVERHEAD POWER LINE (ЛЭП, X = -9) ====================

    /**
     * Re-places (or constructs in classic worlds) the overhead power line along
     * {@code [zStart..zEnd]} relative to {@code (originX, bedY, routeOriginZ)}.
     * Existing obstructions are left in place, so wires can have gaps.
     */
    public static void placePowerLineSpan(ServerLevel level, int originX, int bedY, int routeOriginZ,
                                          int zStart, int zEnd) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int clampedStart = Math.max(zStart, routeOriginZ + RouteConstants.POWER_LINE_START_Z);
        int clampedEnd = Math.min(zEnd, routeOriginZ + RouteConstants.POWER_LINE_END_Z);
        for (int wz = clampedStart; wz <= clampedEnd; wz++) {
            int relZ = wz - routeOriginZ;
            placePowerLineAtZ(level, cursor, originX, bedY, relZ, wz, false);
        }
    }

    private static void placePowerLineAtZ(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                          int originX, int bedY, int relZ, int wz, boolean worldGen) {
        int px = originX + RouteConstants.POWER_LINE_X; // -9
        int step = RouteConstants.POWER_LINE_STEP;      // 32
        int local = Math.floorMod(relZ, step);
        boolean isPoleRow = (local == 0) && !RouteConstants.isPowerLinePoleSuppressed(relZ);
        // Generated chunks are ours to decorate. A streamed/retrofitted line, however,
        // must not turn an existing building or inventory into a pylon.
        if (isPoleRow && !worldGen && !canInstallRuntimePole(level, p, px, bedY, wz)) {
            isPoleRow = false;
        }

        if (isPoleRow) {
            // Sunk concrete/masonry pier reaching solid ground (or riverbed right through frozen ice!)
            for (int y = bedY; y >= Math.max(level.getMinBuildHeight() + 2, bedY - 18); y--) {
                p.set(px, y, wz);
                if (worldGen && !level.ensureCanWrite(p)) break;
                BlockState cur = level.getBlockState(p);
                if (!worldGen && cur.hasBlockEntity()) break;
                if (y < bedY - 1 && cur.isSolidRender(level, p) && cur.getFluidState().isEmpty()
                        && !cur.is(Blocks.SNOW_BLOCK) && !cur.is(Blocks.ICE)
                        && !cur.is(Blocks.PACKED_ICE) && !cur.is(Blocks.BLUE_ICE)) {
                    break;
                }
                level.setBlock(p, y >= bedY - 1 ? GRAY_CONCRETE : DEEPSLATE_BRICKS, FAST_FLAGS);
            }

            // Steel-and-concrete Soviet 110kV lattice mast (Y = bedY+1 .. bedY+13)
            setPower(level, p, px, bedY + 1, wz, GRAY_CONCRETE, false, worldGen);
            setPower(level, p, px, bedY + 2, wz, DEEPSLATE_BRICKS, false, worldGen);
            setPower(level, p, px, bedY + 3, wz, DEEPSLATE_BRICKS, false, worldGen);
            // Diagonal buttress struts at the foot of the pylon
            setPower(level, p, px - 1, bedY + 1, wz, DEEPSLATE_WALL, true, worldGen);
            setPower(level, p, px + 1, bedY + 1, wz, DEEPSLATE_WALL, true, worldGen);
            setPower(level, p, px - 1, bedY + 2, wz, IRON_BARS, true, worldGen);
            setPower(level, p, px + 1, bedY + 2, wz, IRON_BARS, true, worldGen);

            for (int dy = 4; dy <= 13; dy++) {
                BlockState shaft = (dy == 9 || dy == 12) ? DEEPSLATE_BRICKS : ANDESITE_WALL;
                setPower(level, p, px, bedY + dy, wz, shaft, dy != 9 && dy != 12, worldGen);
            }
            // Top lightning arrestor finial
            setPower(level, p, px, bedY + 14, wz, LIGHTNING_ROD, false, worldGen);

            // Lower wide crossarm (dy = +9 -> Y=72, x = -12..-6) with hanging insulators at ends
            for (int dx = -3; dx <= 3; dx++) {
                if (dx == 0) continue;
                BlockState arm = Math.abs(dx) == 3 ? DEEPSLATE_WALL : IRON_BARS;
                setPower(level, p, px + dx, bedY + 9, wz, arm, true, worldGen);
            }
            setPower(level, p, px - 3, bedY + 8, wz, COBBLE_WALL, false, worldGen); // outer insulator
            setPower(level, p, px + 3, bedY + 8, wz, COBBLE_WALL, false, worldGen); // inner insulator
            setPower(level, p, px - 2, bedY + 10, wz, SNOW_LAYERS[1], false, worldGen);
            setPower(level, p, px + 2, bedY + 10, wz, SNOW_LAYERS[1], false, worldGen);

            // Upper narrow crossarm (dy = +12 -> Y=75, x = -11..-7) for stark unmistakable silhouette
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0) continue;
                setPower(level, p, px + dx, bedY + 12, wz, IRON_BARS, true, worldGen);
            }
            setPower(level, p, px - 2, bedY + 13, wz, SNOW_LAYERS[1], false, worldGen);
            setPower(level, p, px + 2, bedY + 13, wz, SNOW_LAYERS[1], false, worldGen);
        } else {
            // Smooth parabolic sag along the 32-block wire span using thin horizontal CHAIN (AXIS=Z)!
            int phaseY = bedY + RouteConstants.powerLinePhaseOffsetY(relZ); // 71 -> 69 -> 71
            int topY = bedY + RouteConstants.powerLineShieldOffsetY(relZ); // 76 -> 74 -> 76

            // Inner phase cable (x = -6, clear of train |X| <= 4 by 2 full blocks!)
            setPowerIfClear(level, p, px + 3, phaseY, wz, CHAIN_Z, worldGen);
            // Upper earth/shield wire (x = -9)
            setPowerIfClear(level, p, px, topY, wz, CHAIN_Z, worldGen);

            // Outer phase cable (x = -12). All three conductors remain present across every span.
            setPowerIfClear(level, p, px - 3, phaseY, wz, CHAIN_Z, worldGen);
        }
    }

    private static boolean canInstallRuntimePole(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                                 int px, int bedY, int wz) {
        if (bedY - 1 <= level.getMinBuildHeight() + 1 || bedY + 14 >= level.getMaxBuildHeight() - 1) return false;
        // Only replace ordinary ground at the two top foundation cells. Other solid ground
        // below is left in place; block entities always stop the downward support.
        for (int y = bedY - 1; y <= bedY; y++) {
            BlockState s = level.getBlockState(p.set(px, y, wz));
            if (s.hasBlockEntity() || !(s.isAir() || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK)
                    || s.is(Blocks.WATER) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE)
                    || s.is(Blocks.BLUE_ICE) || s.is(Blocks.DIRT) || s.is(Blocks.GRASS_BLOCK)
                    || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.GRAVEL) || s.is(Blocks.STONE)
                    || s.is(Blocks.DEEPSLATE) || s.is(Blocks.GRAY_CONCRETE) || s.is(Blocks.DEEPSLATE_BRICKS))) {
                return false;
            }
        }
        // An unrelated blocked cell suppresses the mast instead of cutting through a
        // station, house or player-built structure. Existing line materials are allowed;
        // placement still skips solids that don't match the intended mast part.
        for (int x = px - 3; x <= px + 3; x++) {
            for (int y = bedY + 1; y <= bedY + 14; y++) {
                BlockState s = level.getBlockState(p.set(x, y, wz));
                if (s.hasBlockEntity()) return false;
                if (s.isAir() || s.is(Blocks.SNOW) || s.is(BlockTags.LEAVES)
                        || s.is(Blocks.CHAIN) || s.is(Blocks.GRAY_CONCRETE)
                        || s.is(Blocks.DEEPSLATE_BRICKS) || s.is(Blocks.DEEPSLATE_BRICK_WALL)
                        || s.is(Blocks.ANDESITE_WALL) || s.is(Blocks.COBBLESTONE_WALL)
                        || s.is(Blocks.IRON_BARS) || s.is(Blocks.LIGHTNING_ROD)) continue;
                return false;
            }
        }
        return true;
    }

    private static void setPower(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z,
                                 BlockState st, boolean connect, boolean worldGen) {
        if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) return;
        p.set(x, y, z);
        if (worldGen && !level.ensureCanWrite(p)) return;
        if (!worldGen) {
            BlockState existing = level.getBlockState(p);
            // Repeated streaming is idempotent and never replaces unrelated solid blocks.
            if (existing.is(st.getBlock())) return;
            if (existing.hasBlockEntity() || !(existing.isAir() || existing.is(Blocks.SNOW)
                    || existing.is(BlockTags.LEAVES) || existing.is(Blocks.CHAIN))) return;
        }
        level.setBlock(p, st, connect ? CONNECT_FLAGS : FAST_FLAGS);
    }

    private static void setPowerIfClear(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z,
                                        BlockState st, boolean worldGen) {
        if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) return;
        p.set(x, y, z);
        if (worldGen && !level.ensureCanWrite(p)) return;
        BlockState existing = level.getBlockState(p);
        if (!existing.hasBlockEntity()
                && (existing.isAir() || existing.is(Blocks.SNOW) || existing.is(BlockTags.LEAVES))) {
            level.setBlock(p, st, FAST_FLAGS);
        }
    }

    // ==================== SURFACE QUERIES & SAFE PLACEMENT ====================

    /** Returns Y of the first air/snow-layer block above dry solid ground, or -1 if water/ice/invalid. */
    private static int findDrySurfaceY(WorldGenLevel level, BlockPos.MutableBlockPos p, int wx, int wz) {
        int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
        int startY = Math.min(level.getMaxBuildHeight() - 4, Math.max(GROUND_Y + 4, h + 1));
        for (int y = startY; y >= 52; y--) {
            p.set(wx, y, wz);
            if (!level.ensureCanWrite(p)) return -1;
            BlockState st = level.getBlockState(p);
            if (st.isAir() || st.is(Blocks.SNOW)) continue;
            if (st.is(Blocks.ICE) || st.is(Blocks.PACKED_ICE) || st.is(Blocks.BLUE_ICE) || st.is(Blocks.WATER)
                    || st.is(Blocks.SPRUCE_LOG) || st.is(Blocks.ACACIA_LOG) || st.is(Blocks.SPRUCE_LEAVES)) {
                return -1;
            }
            if (st.isSolidRender(level, p)) {
                return y + 1;
            }
        }
        return -1;
    }

    private static boolean isGroundGentle(WorldGenLevel level, BlockPos.MutableBlockPos p, int wx, int wz, int centerSy) {
        int[][] offsets = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int[] o : offsets) {
            int sy = findDrySurfaceY(level, p, wx + o[0], wz + o[1]);
            if (sy < 0 || Math.abs(sy - centerSy) > 1) return false;
        }
        return true;
    }

    private static void safeSet(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState st) {
        if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) return;
        p.set(x, y, z);
        if (level.ensureCanWrite(p)) {
            level.setBlock(p, st, FAST_FLAGS);
        }
    }

    private static void safeSetIfAir(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState st) {
        if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) return;
        p.set(x, y, z);
        if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
            level.setBlock(p, st, FAST_FLAGS);
        }
    }

    private static void safeSetSnowTop(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int y, int z, int layers) {
        safeSetIfAir(level, p, x, y, z, SNOW_LAYERS[Math.max(1, Math.min(8, layers))]);
    }

    // ==================== VARIED SIBERIAN SPRUCES (4 SILHOUETTES) ====================

    private static void plantVariedSpruce(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                          int wx, int wy, int wz, Random rng, int style, boolean tallForest) {
        int height = switch (style) {
            case 0 -> (tallForest ? 13 : 9) + rng.nextInt(7);   // Tall narrow taiga spire
            case 2 -> (tallForest ? 6 : 5) + rng.nextInt(4);    // Squat old heavy-snow alpine spruce
            case 3 -> (tallForest ? 13 : 10) + rng.nextInt(6);  // High bare-trunk wind-swept timber pine
            default -> (tallForest ? 9 : 7) + rng.nextInt(6);   // Classic layered bushy spruce
        };
        if (wy + height + 4 >= level.getMaxBuildHeight() || (wx >= -12 && wx <= 8)) {
            return;
        }
        p.set(wx, wy, wz);
        if (!level.ensureCanWrite(p)) return;
        BlockState startSt = level.getBlockState(p);
        if (!startSt.isAir() && !startSt.is(Blocks.SNOW)) {
            return;
        }

        // Do not write half a feature at a chunk/rail boundary or through occupied blocks.
        // Radius3 is the widest of all four silhouettes, plus one cell for the snow cap.
        if(wx-3<=8&&wx+3>=-12)return;
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)for(int dy=0;dy<=height+2;dy++){
            p.set(wx+dx,wy+dy,wz+dz);
            if(!level.ensureCanWrite(p))return;
            var old=level.getBlockState(p);
            if(!old.isAir()&&!old.is(Blocks.SNOW))return;
        }
        for (int y = 0; y < height; y++) {
            safeSet(level, p, wx, wy + y, wz, SPRUCE_LOG);
        }

        // Bare-trunk pine: sparse gnarled dead twigs lower down the dark trunk
        if (style == 3 && height >= 11) {
            for (int ty = 3; ty <= height / 2; ty += 2) {
                if (rng.nextFloat() < 0.45F) {
                    int sideX = rng.nextBoolean() ? 1 : -1;
                    int tx = wx + sideX;
                    if (tx < -12 || tx > 7) safeSetIfAir(level, p, tx, wy + ty, wz, SPRUCE_FENCE);
                }
            }
        }

        int crownStart = switch (style) {
            case 0 -> Math.max(3, height / 4);
            case 2 -> 1;
            case 3 -> Math.max(5, (height * 3) / 5);
            default -> Math.max(2, height / 4);
        };

        for (int y = crownStart; y <= height + 1; y++) {
            int fromTop = (height + 1) - y;
            int rad;
            if (fromTop == 0) {
                rad = 0;
            } else if (fromTop == 1) {
                rad = (style == 2) ? 1 : (style == 0 ? 0 : 1);
            } else {
                rad = switch (style) {
                    case 0 -> (y % 2 == 0) ? Math.min(2, 1 + fromTop / 6) : 1; // crisp narrow needle spire
                    case 2 -> Math.min(3, 1 + (fromTop / 2));                  // thick wide low skirt
                    case 3 -> (fromTop <= 3) ? 2 : (fromTop <= 5 ? 3 : 1);      // umbrella crown up high
                    default -> Math.min(3, 1 + ((fromTop + ((y & 1) == 0 ? 1 : 0)) / 3));
                };
            }
            if (style == 0 && fromTop == 2) rad = 1;

            for (int dx = -rad; dx <= rad; dx++) {
                int lx = wx + dx;
                // Keep railway (|X| <= 6) AND overhead power cables (X = -12..-6) free of clipping foliage
                if (lx >= -12 && lx <= 8) continue;
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && y < height) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rad >= 2) continue;
                    if (style == 2 && rad == 3 && (Math.abs(dx) + Math.abs(dz) >= 5)) continue;
                    p.set(lx, wy + y, wz + dz);
                    if (level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, SPRUCE_LEAVES, FAST_FLAGS);
                        float snowChance = (style == 2) ? 0.80F : 0.56F;
                        if ((dx!=0||dz!=0||y==height+1) && (fromTop <= 1 || ((y & 1) == 0 && rng.nextFloat() < snowChance))) {
                            int sl = (style == 2 && fromTop <= 2) ? 2 : 1;
                            safeSetIfAir(level, p, lx, wy + y + 1, wz + dz, SNOW_LAYERS[sl]);
                        }
                    }
                }
            }
        }
        // Do not add a second leaf above the snow cap: that creates a floating crown.

    }

    // ==================== SPARSE BOULDERS, DEAD TREES & MICRO-DECOR ====================

    private static void placeBoulder(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                     int wx, int sy, int wz, Random rng, int size) {
        if (size == 0) {
            safeSet(level, p, wx, sy, wz, rng.nextBoolean() ? COBBLE_SLAB : COBBLE);
            if (rng.nextFloat() < 0.55F) safeSetSnowTop(level, p, wx, sy + 1, wz, 1);
            return;
        }
        int rad = size == 2 ? 2 : 1;
        for (int dz = -rad; dz <= rad; dz++) {
            for (int dx = -rad; dx <= rad; dx++) {
                int x = wx + dx, z = wz + dz;
                if (x >= -13 && x <= 9) continue;
                int dist2 = dx * dx + dz * dz;
                if (dist2 > rad * rad + (size == 2 ? 0 : 1)) continue;
                if (dist2 == rad * rad && rng.nextFloat() < 0.45F) continue;
                int h = (dx == 0 && dz == 0) ? (size == 2 ? 3 : 2) : (dist2 <= 1 ? (size == 2 ? 2 : 1) : 1);
                // Anchor stone into sloped snow underneath so it never floats
                safeSet(level, p, x, sy - 1, z, STONE);
                for (int dy = 0; dy < h; dy++) {
                    BlockState st = rng.nextFloat() < 0.45F ? ANDESITE
                            : (rng.nextFloat() < 0.72F ? COBBLE : STONE);
                    safeSet(level, p, x, sy + dy, z, st);
                }
                if (rng.nextFloat() < 0.70F) {
                    safeSetSnowTop(level, p, x, sy + h, z, 1 + rng.nextInt(2));
                }
            }
        }
    }

    private static void placeDeadTree(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                      int wx, int sy, int wz, Random rng) {
        int h = 4 + rng.nextInt(4);
        for (int y = 0; y < h; y++) {
            safeSet(level, p, wx, sy + y, wz, DEAD_LOG);
        }
        int b1 = Math.max(2, h - 2);
        int dirX = rng.nextBoolean() ? 1 : -1;
        int dirZ = rng.nextBoolean() ? 1 : -1;
        safeSetIfAir(level, p, wx + dirX, sy + b1, wz, SPRUCE_FENCE);
        if (rng.nextBoolean()) safeSetIfAir(level, p, wx + dirX, sy + b1 + 1, wz, SPRUCE_FENCE);
        safeSetIfAir(level, p, wx, sy + h - 1, wz + dirZ, SPRUCE_FENCE);
        safeSetSnowTop(level, p, wx, sy + h, wz, 1);
    }

    private static void placeBrokenFence(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                         int wx, int sy, int wz, Random rng) {
        boolean alongZ = rng.nextBoolean();
        int len = 4 + rng.nextInt(5);
        for (int i = 0; i < len; i++) {
            if (rng.nextFloat() < 0.28F) continue;
            int x = alongZ ? wx : wx + i;
            int z = alongZ ? wz + i : wz;
            if (x >= -14 && x <= 11) continue;
            safeSet(level, p, x, sy, z, (i == 0 || i == len - 1) ? DEAD_LOG : SPRUCE_FENCE);
            if (rng.nextFloat() < 0.45F) safeSetSnowTop(level, p, x, sy + 1, z, 1);
        }
    }

    private static void placeTinyWallRuin(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                          int wx, int sy, int wz, Random rng) {
        boolean alongZ = rng.nextBoolean();
        int len = 3 + rng.nextInt(3);
        for (int i = 0; i < len; i++) {
            int x = alongZ ? wx : wx + i;
            int z = alongZ ? wz + i : wz;
            if (x >= -14 && x <= 11) return;
            safeSet(level, p, x, sy - 1, z, COBBLE);
            int h = 1 + rng.nextInt(3);
            for (int dy = 0; dy < h; dy++) {
                safeSet(level, p, x, sy + dy, z, rng.nextFloat() < 0.55F ? CRACKED_BRICKS : COBBLE);
            }
            if (rng.nextFloat() < 0.35F) {
                safeSet(level, p, x, sy + h, z, IRON_BARS);
            } else {
                safeSetSnowTop(level, p, x, sy + h, z, 1);
            }
        }
    }

    private static void placeFallenPole(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                        int wx, int sy, int wz, Random rng) {
        boolean alongX = rng.nextBoolean();
        BlockState log = DEAD_LOG.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 5; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (x >= -14 && x <= 11) return;
            safeSet(level, p, x, sy, z, log);
            if (i == 4) {
                int cx1 = alongX ? x : x - 1;
                int cz1 = alongX ? z - 1 : z;
                int cx2 = alongX ? x : x + 1;
                int cz2 = alongX ? z + 1 : z;
                if (cx1 < -14 || cx1 > 11) safeSet(level, p, cx1, sy, cz1, IRON_BARS);
                if (cx2 < -14 || cx2 > 11) safeSet(level, p, cx2, sy, cz2, IRON_BARS);
            } else if (rng.nextFloat() < 0.65F) {
                safeSetSnowTop(level, p, x, sy + 1, z, 1);
            }
        }
    }

    private static void placeDerelictMinecartDeco(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                                  int wx, int sy, int wz, Random rng) {
        boolean alongZ = rng.nextBoolean();
        for (int i = -2; i <= 2; i++) {
            int x = alongZ ? wx : wx + i;
            int z = alongZ ? wz + i : wz;
            if (x >= -15 && x <= 12) return;
            safeSet(level, p, x, sy - 1, z, i % 2 == 0 ? SLEEPER : GRAVEL);
            if (i != 0 && rng.nextFloat() < 0.78F) {
                safeSet(level, p, x, sy, z, alongZ ? RAIL_NS : RAIL_EW);
            }
        }
        safeSet(level, p, wx, sy, wz, CAULDRON);
        int ox = wx + (alongZ ? 1 : 0);
        int oz = wz + (alongZ ? 0 : 1);
        if (ox < -15 || ox > 12) {
            safeSet(level, p, ox, sy, oz, COAL_BLOCK);
            safeSetSnowTop(level, p, ox, sy + 1, oz, 1);
        }
    }

    private static void placeTinyShackDeco(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                           int wx, int sy, int wz, Random rng) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = wx + dx, z = wz + dz;
                if (x >= -16 && x <= 13) return;
                safeSet(level, p, x, sy - 1, z, COBBLE);
                safeSet(level, p, x, sy - 2, z, STONE);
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

    private static void placeFallenLog(WorldGenLevel level, BlockPos.MutableBlockPos p,
                                       int wx, int wy, int wz, boolean alongX, BlockState baseLog) {
        BlockState log = baseLog.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int i = 0; i < 4; i++) {
            int x = alongX ? wx + i : wx;
            int z = alongX ? wz : wz + i;
            if (x >= -14 && x <= 10) return;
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
        return RIVER_ICE_Y;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return GROUND_Y + 1;
    }

    // Minecraft asks these methods for the NOISE-stage column, before buildSurface receives
    // the world seed and sculpts the rivers and relief. They deliberately describe the flat
    // baseline from fillFromNoise, not the final terrain or features. Consumers needing the
    // finished height must query a generated chunk's heightmap instead.
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int minY = Math.max(level.getMinBuildHeight(), MIN_Y);
        int maxY = Math.min(level.getMaxBuildHeight(), GROUND_Y + 1);
        return maxY > minY ? maxY : level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int minY = Math.max(level.getMinBuildHeight(), MIN_Y);
        int maxY = Math.min(level.getMaxBuildHeight(), GROUND_Y + 1);
        if (maxY <= minY) return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]);
        // NoiseColumn exposes setBlock; sharing COLUMN_STATES would let another consumer
        // mutate the template used to fill every subsequently generated chunk.
        return new NoiseColumn(minY, Arrays.copyOfRange(COLUMN_STATES, minY - MIN_Y, maxY - MIN_Y));
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState random, BlockPos pos) {
        list.add("Snowy Rails 0.10.0: Hills, Mountains, Frozen Rivers/Lakes & Power Line (Rail Y=" + GROUND_Y + ")");
    }
}
