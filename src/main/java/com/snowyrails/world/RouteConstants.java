package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Shared route layout, strict Plains-vs-Forest zone math, distant &amp; micro POI specs,
 * and station metadata for Snowy Rails 0.9.0.
 * <p>
 * Rules enforced in the custom flat winter world:
 * <ul>
 *   <li>Continuous railway along {@code X = 0} connecting all 4 major stations on open Plains.</li>
 *   <li>ZERO buildings or POIs inside Forest zones — every station &amp; POI sits strictly on Plains.</li>
 *   <li>4 unique campaign stations:
 *     (1) 14-storey residential district and railway platform at Z=5000,
 *     (2) Abandoned Village (35 individually varied houses) at Z=10000,
 *     (3) Dead City (avenues, crossings, crosswalks, lights, signs, cars, garages, Khrushchyovkas) at Z=15000,
 *     (4) Covered Safe Depot (warm hub, camp, fires, barricades, generators, traders) at Z=20000.</li>
 *   <li>4 major distant POI types (|X| = 52..82) plus frequent Plains micro-ruins (|X| = 15..42).</li>
 * </ul>
 */
public final class RouteConstants {
    public static final int STATION_SPACING = 5000;

    public static final int POI_KIND_RUINED_HOUSE = 0;
    public static final int POI_KIND_SURVIVOR_HOUSE = 1;
    public static final int POI_KIND_PANEL_BLOCK = 2;
    public static final int POI_KIND_RUINED_CITY = 3;
    /** Roadside Plains micro-structure: 0=shack, 1=derailed cart, 2=foundation+fence, 3=abandoned car. */
    public static final int POI_KIND_MICRO_RUIN = 4;

    /** Legacy lateral reference retained for compatibility. */
    public static final int FLAT_STATION_SIDE_X = 52;

    /** Continuous overhead power line (ЛЭП) accompanying the railway along the west side straight into the Depot. */
    public static final int POWER_LINE_X = -9;
    public static final int POWER_LINE_STEP = 32;
    public static final int POWER_LINE_START_Z = -32;
    /** Connects directly to the Station 4 Depot front intake gantry (20000 - 34 = 19966). */
    public static final int POWER_LINE_END_Z = 19966;

    /** Frozen river crossing specification (carves river valley + triggers an iron truss railway bridge). */
    public record RiverSpec(
            int index,
            int centerZ,
            float halfWidth,
            float angleSlope,
            float waveAmp,
            float waveFreq,
            float phase
    ) {
        /** Smoothly meandering river centerline Z at world X (straightens gently right under the railway bridge). */
        public float centerZAtX(int wx) {
            float absX = Math.abs(wx);
            float straightBlend = smoothstep((absX - 8.0F) / 22.0F);
            float skew = wx * angleSlope * straightBlend;
            float meander = ((float) Math.sin(wx * waveFreq + phase) * waveAmp
                    + (float) Math.sin(wx * waveFreq * 2.13F + phase * 1.67F) * (waveAmp * 0.30F)) * straightBlend;
            return centerZ + skew + meander;
        }

        public int bridgeMinZ() {
            return Math.round(centerZ - halfWidth) - 5;
        }

        public int bridgeMaxZ() {
            return Math.round(centerZ + halfWidth) + 5;
        }
    }

    public record StationSpec(
            int number,
            int zOffset,
            int halfLengthZ,
            int clearMinX,
            int clearMaxX,
            int requiredStage,
            String nameKey,
            String shortNameKey,
            @Nullable ResourceLocation lootTable
    ) {
        public int worldZ(int routeOriginZ) {
            return routeOriginZ + zOffset;
        }

        public boolean isFinale() {
            return number == 4;
        }
    }

    public record GateSpec(
            int number,
            int zOffset,
            int requiredStage,
            int targetStationNumber,
            int requiredArmorTier
    ) {
        public int worldZ(int routeOriginZ) {
            return routeOriginZ + zOffset;
        }
    }

    /**
     * Point of interest placed along the winter route (always on Plains — never inside Forest).
     *
     * @param id       unique sequential ID persisted in {@link RouteSavedData}
     * @param zOffset  Z offset relative to {@code routeOriginZ}
     * @param sideX    signed lateral offset of front wall from track center X (negative = west, positive = east)
     * @param kind     one of {@code POI_KIND_*} (0..4)
     * @param distant  true = hollow decorative silhouette (classic world only); false = full explorable interior
     * @param tier     zone tier 1..4 matching upcoming station difficulty &amp; resources
     * @param variant  kind-specific roll (city blocks 3..4, survivors 2..3, bandit roll 0..99, micro subtype 0..3)
     */
    public record PoiSpec(
            int id,
            int zOffset,
            int sideX,
            int kind,
            boolean distant,
            int tier,
            int variant
    ) {
        public int worldZ(int routeOriginZ) {
            return routeOriginZ + zOffset;
        }

        public int clearHalfZ() {
            return switch (kind) {
                case POI_KIND_RUINED_CITY -> 30;
                case POI_KIND_PANEL_BLOCK -> 12;
                case POI_KIND_SURVIVOR_HOUSE -> 8;
                case POI_KIND_MICRO_RUIN -> 6;
                default -> 7;
            };
        }

        public int depthOutwardX() {
            return switch (kind) {
                case POI_KIND_RUINED_CITY -> 34;
                case POI_KIND_PANEL_BLOCK -> 14;
                case POI_KIND_SURVIVOR_HOUSE -> 12;
                case POI_KIND_MICRO_RUIN -> 8;
                default -> 10;
            };
        }

        // Only the actual floor, access/roof clearance and city courtyard need a level
        // foundation. Keep the larger placement/forest/water reservation above unchanged:
        // it is also part of the persisted deterministic POI layout.
        private int groundFrontOffset() {
            return switch (kind) {
                case POI_KIND_MICRO_RUIN -> 0;
                case POI_KIND_RUINED_HOUSE -> -1;
                default -> -2;
            };
        }

        private int groundBackOffset() {
            return switch (kind) {
                case POI_KIND_RUINED_CITY -> 31;
                case POI_KIND_PANEL_BLOCK -> 13;
                case POI_KIND_SURVIVOR_HOUSE -> 11;
                case POI_KIND_MICRO_RUIN -> 6;
                default -> 8;
            };
        }

        public int groundMinX() {
            int sign = sideX >= 0 ? 1 : -1;
            return Math.min(sideX + sign * groundFrontOffset(), sideX + sign * groundBackOffset());
        }

        public int groundMaxX() {
            int sign = sideX >= 0 ? 1 : -1;
            return Math.max(sideX + sign * groundFrontOffset(), sideX + sign * groundBackOffset());
        }

        public int groundHalfZ() {
            return switch (kind) {
                case POI_KIND_RUINED_CITY -> 24;
                case POI_KIND_PANEL_BLOCK -> 10;
                case POI_KIND_SURVIVOR_HOUSE -> 6;
                case POI_KIND_MICRO_RUIN -> 4;
                default -> 5;
            };
        }

        public boolean overlapsClearing(int originX, int originZ, int wx, int wz, int margin) {
            return distanceOutsideClearing(originX, originZ, wx, wz, margin) <= 0;
        }

        public int distanceOutsideClearing(int originX, int originZ, int wx, int wz, int margin) {
            int cz = originZ + zOffset;
            int dz = Math.max(0, Math.abs(wz - cz) - (clearHalfZ() + margin));
            int sign = sideX >= 0 ? 1 : -1;
            int fx = originX + sideX;
            int bx = fx + sign * depthOutwardX();
            int minX = Math.min(fx, bx) - margin;
            int maxX = Math.max(fx, bx) + margin;
            int dx = wx < minX ? (minX - wx) : (wx > maxX ? (wx - maxX) : 0);
            return Math.max(dx, dz);
        }
    }

    /**
     * Axis-aligned world box used for both cold abandoned ruins (blocks free indoor warmth)
     * and cozy safe warm zones (inhabited survivor houses &amp; the Station 4 covered Depot).
     */
    public record ShelterBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX + 1.0
                    && y >= minY - 0.5 && y <= maxY + 1.2
                    && z >= minZ && z <= maxZ + 1.0;
        }
    }

    public record CorridorDensity(float leftNear, float leftFar, float rightNear, float rightFar) {
    }

    public enum CorridorMood {
        SNOW_WASTE(0.03F, 0.04F, 0.03F, 0.04F),
        DENSE_FOREST_BOTH(0.88F, 0.92F, 0.88F, 0.92F),
        DISTANT_FOREST(0.03F, 0.88F, 0.03F, 0.88F),
        LEFT_FOREST_RIGHT_WASTE(0.88F, 0.92F, 0.03F, 0.04F),
        RIGHT_FOREST_LEFT_WASTE(0.03F, 0.04F, 0.88F, 0.92F);

        public final float leftNear;
        public final float leftFar;
        public final float rightNear;
        public final float rightFar;

        CorridorMood(float leftNear, float leftFar, float rightNear, float rightFar) {
            this.leftNear = leftNear;
            this.leftFar = leftFar;
            this.rightNear = rightNear;
            this.rightFar = rightFar;
        }
    }

    /**
     * Plains vs Forest moods in the custom "Snowy Rails" winter world:
     * structures/POIs are strictly allowed ONLY where density is 0 (Plains)!
     */
    public enum FlatCorridorMood {
        EMPTY_PLAINS(0.00F, 0.00F, 0.00F, 0.00F),
        NEAR_FOREST(0.92F, 0.94F, 0.92F, 0.94F),
        DISTANT_FOREST(0.00F, 0.90F, 0.00F, 0.90F),
        LEFT_FOREST_RIGHT_PLAINS(0.90F, 0.92F, 0.00F, 0.00F),
        RIGHT_FOREST_LEFT_PLAINS(0.00F, 0.00F, 0.90F, 0.92F);

        public final float leftNear;
        public final float leftFar;
        public final float rightNear;
        public final float rightFar;

        FlatCorridorMood(float leftNear, float leftFar, float rightNear, float rightFar) {
            this.leftNear = leftNear;
            this.leftFar = leftFar;
            this.rightNear = rightNear;
            this.rightFar = rightFar;
        }
    }

    public static final ResourceLocation LOOT_STATION_1 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_1_loot");
    public static final ResourceLocation LOOT_STATION_2 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_2_loot");
    public static final ResourceLocation LOOT_STATION_3 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_3_loot");
    public static final ResourceLocation LOOT_RUINED_HOUSE =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/ruined_house_loot");
    public static final ResourceLocation LOOT_KHRUSHCHYOVKA_RICH =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/khrushchyovka_rich_loot");

    public static final List<StationSpec> STATIONS = List.of(
            new StationSpec(
                    1, 5000, 36, -12, 62, 0,
                    "station.snowyrails.1.name",
                    "station.snowyrails.1.short",
                    LOOT_STATION_1
            ),
            new StationSpec(
                    2, 10000, 70, -54, 54, 1,
                    "station.snowyrails.2.name",
                    "station.snowyrails.2.short",
                    LOOT_STATION_2
            ),
            new StationSpec(
                    3, 15000, 80, -64, 64, 2,
                    "station.snowyrails.3.name",
                    "station.snowyrails.3.short",
                    LOOT_STATION_3
            ),
            new StationSpec(
                    4, 20000, 58, -28, 28, 3,
                    "station.snowyrails.4.name",
                    "station.snowyrails.4.short",
                    null
            )
    );

    public static final List<GateSpec> GATES = List.of(
            new GateSpec(1, 5180, 1, 2, 2),
            new GateSpec(2, 10180, 2, 3, 3),
            new GateSpec(3, 15180, 3, 4, 4)
    );

    /** End-of-line buffer-stop sits inside the warm covered Station 4 Depot hall (Z = 20048). */
    public static final int BUFFER_STOP_OFFSET = 20048;
    public static final int MAX_TRACK_OFFSET = 20050;

    /** Lazy streaming lead distances so major stations and POIs appear cleanly ahead of the train. */
    public static final int STATION_STREAM_AHEAD = 215;
    public static final int GATE_STREAM_AHEAD = 165;
    public static final int POI_STREAM_AHEAD = 185;

    /** Arrival bell &amp; banner trigger radii around station center Z. */
    public static final double STATION_ANNOUNCE_DIST = 125.0;
    public static final double STATION_AT_DIST = 64.0;

    private static final int CORRIDOR_SEG_LEN = 320;
    private static final int CORRIDOR_BLEND = 56;
    private static final float FOREST_THRESHOLD = 0.08F;

    // Publish each seed together with its immutable data. Chunk generation can run in parallel,
    // including for different worlds; separate volatile seed/list fields could return the wrong layout.
    private record PoiCache(long seed, List<PoiSpec> pois) { }
    private record RiverCache(long seed, List<RiverSpec> rivers) { }
    private static volatile PoiCache flatPoiCache;
    private static volatile PoiCache legacyFlatPoiCache;
    private static volatile RiverCache riverCache;

    private RouteConstants() {
    }

    public static ResourceLocation lootForTier(int tier) {
        return switch (tier) {
            case 2 -> LOOT_STATION_2;
            case 3, 4 -> LOOT_STATION_3;
            default -> LOOT_STATION_1;
        };
    }

    public static String poiKindLangKey(int kind) {
        return switch (kind) {
            case POI_KIND_SURVIVOR_HOUSE -> "command.snowyrails.poi.kind.survivor";
            case POI_KIND_PANEL_BLOCK -> "command.snowyrails.poi.kind.panel";
            case POI_KIND_RUINED_CITY -> "command.snowyrails.poi.kind.city";
            case POI_KIND_MICRO_RUIN -> "command.snowyrails.poi.kind.micro";
            default -> "command.snowyrails.poi.kind.hut";
        };
    }

    public static List<PoiSpec> getFlatWorldPoisCached(long seed) {
        PoiCache cache = flatPoiCache;
        if (cache != null && cache.seed() == seed) return cache.pois();
        synchronized (RouteConstants.class) {
            cache = flatPoiCache;
            if (cache == null || cache.seed() != seed) {
                cache = new PoiCache(seed, generatePois(seed, true, false));
                flatPoiCache = cache;
            }
            return cache.pois();
        }
    }

    /** Preserve the exact 0.9.0 POI IDs and positions when loading an existing save. */
    public static List<PoiSpec> getLegacyFlatWorldPoisCached(long seed) {
        PoiCache cache = legacyFlatPoiCache;
        if (cache != null && cache.seed() == seed) return cache.pois();
        synchronized (RouteConstants.class) {
            cache = legacyFlatPoiCache;
            if (cache == null || cache.seed() != seed) {
                cache = new PoiCache(seed, generatePois(seed, true, true));
                legacyFlatPoiCache = cache;
            }
            return cache.pois();
        }
    }

    // ==================== UNIFIED PLAINS VS FOREST MATH ====================

    /**
     * Returns a multiplier in {@code [0, 1]} that forces wide open Plains ({@code 0.0})
     * around the starting pad and around every major campaign station ({@code 5000, 10000, 15000, 20000}).
     */
    private static float stationForestSuppression(int worldZ) {
        float mult = 1.0F;
        int startDist = Math.abs(worldZ);
        if (startDist < 170) {
            mult = Math.min(mult, smoothstep((startDist - 110) / 60.0F));
        }
        for (StationSpec st : STATIONS) {
            int d = Math.abs(worldZ - st.zOffset());
            int inner = st.halfLengthZ() + 105;
            if (d < inner + 65) {
                mult = Math.min(mult, smoothstep((d - inner) / 65.0F));
            }
        }
        return mult;
    }

    /**
     * Exact deterministic spruce-forest density at world coordinates {@code (wx, wz)} in the flat world.
     * Shared between {@code SnowyPlainsChunkGenerator} and POI placement so ZERO buildings ever enter a Forest!
     */
    public static float sampleFlatTreeDensityAt(long seed, int wx, int wz) {
        float suppress = stationForestSuppression(wz);
        if (suppress <= 0.001F) {
            return 0.0F;
        }
        int absX = Math.abs(wx);
        CorridorDensity d = sampleFlatCorridorDensity(seed, wz);
        boolean left = wx < 0;
        float nearD = left ? d.leftNear() : d.rightNear();
        float farD = left ? d.leftFar() : d.rightFar();

        float lineShift = (hashFloat(seed ^ 0x339911L, left ? -1 : 1, Math.floorDiv(wz, 12)) - 0.5F) * 10.0F;
        float splitStart = 42.0F + lineShift;
        float splitEnd = 56.0F + lineShift;

        float base;
        if (absX <= splitStart) {
            base = nearD;
        } else if (absX >= splitEnd) {
            base = farD;
        } else {
            float t = smoothstep((absX - splitStart) / (splitEnd - splitStart));
            base = nearD + (farD - nearD) * t;
        }
        return base * suppress;
    }

    /** True when {@code (wx, wz)} belongs to the Forest zone (structures &amp; POIs forbidden!). */
    public static boolean isForestAt(long seed, int wx, int wz) {
        return sampleFlatTreeDensityAt(seed, wx, wz) > FOREST_THRESHOLD;
    }

    /**
     * Returns true when a ground power-line mast at route-relative {@code relZ} should be omitted
     * so vehicles/crossings/gates remain unobstructed (overhead cables still span continuously above!).
     */
    public static boolean isPowerLinePoleSuppressed(int relZ) {
        // Station 3 Dead City transverse asphalt level crossings (15000 - 25 and 15000 + 27)
        if (Math.abs(relZ - 14975) <= 6 || Math.abs(relZ - 15027) <= 6) {
            return true;
        }
        // Yeti avalanche between stations 3 and 4 (YetiEncounter.DRIFT_OFFSET, pinned by a
        // GameTest so the two constants cannot drift apart): no mast may be buried in it.
        if (Math.abs(relZ - 15800) <= 12) {
            return true;
        }
        // Progression semaphore gate frames
        for (GateSpec g : GATES) {
            if (Math.abs(relZ - g.zOffset()) <= 3) {
                return true;
            }
        }
        // Directly inside Station 4 Depot perimeter (intake gantry receives the wires at 19966)
        return relZ > POWER_LINE_END_Z - 2;
    }

    /** Height above the track bed of the two lower conductors at this route-relative Z. */
    public static int powerLinePhaseOffsetY(int relZ) {
        float u = Math.floorMod(relZ, POWER_LINE_STEP) / (float) POWER_LINE_STEP;
        float sag = 4.0F * u * (1.0F - u);
        return 8 - Math.round(sag * 2.0F);
    }

    /** Height above the track bed of the upper shield wire at this route-relative Z. */
    public static int powerLineShieldOffsetY(int relZ) {
        float u = Math.floorMod(relZ, POWER_LINE_STEP) / (float) POWER_LINE_STEP;
        float sag = 4.0F * u * (1.0F - u);
        return 13 - Math.round(sag * 1.6F);
    }

    /**
     * Deterministic list of 12 meandering frozen rivers crossing the railway (3 per 5,000-block leg).
     * First river bridge arrives early (~Z=620..780) so players experience a dramatic crossing right away.
     */
    public static List<RiverSpec> getFlatRiverCrossings(long seed) {
        RiverCache cache = riverCache;
        if (cache != null && cache.seed() == seed) return cache.rivers();
        synchronized (RouteConstants.class) {
            cache = riverCache;
            if (cache == null || cache.seed() != seed) {
                cache = new RiverCache(seed, buildFlatRiverCrossings(seed));
                riverCache = cache;
            }
            return cache.rivers();
        }
    }

    private static List<RiverSpec> buildFlatRiverCrossings(long seed) {
        Random rng = new Random(seed ^ 0x317E8B21D90455A1L);
        List<RiverSpec> list = new ArrayList<>(12);
        int[][] baseZones = {
                {640, 2240, 3820},
                {5960, 7560, 9040},
                {10960, 12580, 14060},
                {15940, 17520, 18980}
        };
        int idx = 0;
        for (int leg = 0; leg < 4; leg++) {
            for (int slot = 0; slot < 3; slot++) {
                int centerZ = baseZones[leg][slot] + rng.nextInt(220) - 110;
                // Keep exact clearance away from semaphore gates & station aprons
                float halfW = 9.5F + rng.nextFloat() * 5.0F; // 19..29 blocks water width (~30..40 block bridge!)
                float slope = (rng.nextFloat() - 0.5F) * 0.42F;
                float amp = 10.0F + rng.nextFloat() * 14.0F;
                float freq = 0.014F + rng.nextFloat() * 0.012F;
                float phase = rng.nextFloat() * (float) (Math.PI * 2.0);
                list.add(new RiverSpec(idx++, centerZ, halfW, slope, amp, freq, phase));
            }
        }
        return Collections.unmodifiableList(list);
    }

    /**
     * Normalized frozen-river channel depth in {@code [0, 1]} at world {@code (wx, wz)}.
     * {@code 0.0} = solid upland; {@code 0.01..0.38} = sloped snowy/gravel riverbank; {@code >0.38} = frozen channel.
     */
    public static float sampleRiverDepth(long seed, int wx, int wz) {
        // Never carve inside start pad or any major station plateau
        if (Math.abs(wz) < 160) return 0.0F;
        for (StationSpec st : STATIONS) {
            if (Math.abs(wz - st.zOffset()) < st.halfLengthZ() + 90) {
                return 0.0F;
            }
        }
        float best = 0.0F;
        for (RiverSpec r : getFlatRiverCrossings(seed)) {
            // Include the possible skew in the cheap rejection test: rivers must not abruptly
            // terminate when the player travels far to either side of the railway.
            if (Math.abs((long) wz - r.centerZ()) > 170.0 + Math.abs((double) wx * r.angleSlope())) continue;
            float cz = r.centerZAtX(wx);
            float dist = Math.abs(wz - cz);
            float bankOuter = r.halfWidth() + 8.5F;
            if (dist >= bankOuter) continue;
            float d = 1.0F - smoothstep((dist - (r.halfWidth() * 0.45F)) / (bankOuter - r.halfWidth() * 0.45F));
            if (d > best) {
                best = d;
            }
        }
        return best;
    }

    /**
     * The layout predicate above deliberately remains unchanged for saved POI IDs.
     * Taper only the generated terrain near the existing hard station/start exclusions,
     * so a distant meander cannot end in a vertical cross-section at their boundary.
     */
    public static float riverTerrainDepth(long seed, int wx, int wz) {
        float depth = sampleRiverDepth(seed, wx, wz);
        if (depth <= 0.0F) return 0.0F;
        float fade = smoothstep((Math.abs((long) wz) - 160.0F) / 40.0F);
        for (StationSpec st : STATIONS) {
            float distance = Math.abs((long) wz - st.zOffset()) - (st.halfLengthZ() + 90.0F);
            fade = Math.min(fade, smoothstep(distance / 40.0F));
        }
        return depth * fade;
    }

    /**
     * Fade hills and mountains down over a broad valley outside the river's carved banks.
     * This follows the geometric river even across a protected-zone cutoff; otherwise a
     * tall upland can abruptly reappear alongside the tapered end of a channel.
     */
    public static float riverUplandFade(long seed, int wx, int wz) {
        float fade = 1.0F;
        for (RiverSpec r : getFlatRiverCrossings(seed)) {
            if (Math.abs((long) wz - r.centerZ()) > 180.0 + Math.abs((double) wx * r.angleSlope())) continue;
            float dist = Math.abs(wz - r.centerZAtX(wx));
            float bankOuter = r.halfWidth() + 8.5F;
            fade = Math.min(fade, smoothstep((dist - bankOuter) / 48.0F));
            if (fade <= 0.0F) return 0.0F;
        }
        return fade;
    }

    @Nullable
    public static RiverSpec findBridgeRiverAtZ(long seed, int wz) {
        for (RiverSpec r : getFlatRiverCrossings(seed)) {
            if (wz >= r.bridgeMinZ() && wz <= r.bridgeMaxZ()) {
                return r;
            }
        }
        return null;
    }

    public static boolean isBridgeSpanZ(long seed, int wz) {
        return findBridgeRiverAtZ(seed, wz) != null;
    }

    /**
     * Raw frozen-lake depression factor in {@code [0, 1]} (independent of POI cache so POI generation
     * can safely reject lakes with zero circular recursion!).
     */
    public static float sampleLakeRawFactor(long seed, int wx, int wz) {
        int absX = Math.abs(wx);
        if (absX < 20) return 0.0F;
        if (Math.abs(wz) < 120) return 0.0F;
        for (StationSpec st : STATIONS) {
            if (Math.abs(wz - st.zOffset()) < st.halfLengthZ() + 45) {
                return 0.0F;
            }
        }

        final int cell = 160;
        int gx = Math.floorDiv(wx, cell);
        int gz = Math.floorDiv(wz, cell);
        float best = 0.0F;

        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cxCell = gx + dx;
                int czCell = gz + dz;
                float exists = hashFloat(seed ^ 0x51A7E001L, cxCell, czCell);
                if (exists > 0.40F) continue; // ~40% of 160x160 cells have a scenic frozen lake

                int lcx = cxCell * cell + 34 + (int) (hashFloat(seed ^ 0x51A7E002L, cxCell, czCell) * (cell - 68));
                int lcz = czCell * cell + 34 + (int) (hashFloat(seed ^ 0x51A7E003L, cxCell, czCell) * (cell - 68));
                if (Math.abs(lcx) < 38 || Math.abs(lcx) > 132) continue;

                float rx = 13.0F + hashFloat(seed ^ 0x51A7E004L, cxCell, czCell) * 12.0F;
                float rz = 15.0F + hashFloat(seed ^ 0x51A7E005L, cxCell, czCell) * 14.0F;
                float ox = (wx - lcx) / rx;
                float oz = (wz - lcz) / rz;
                float dist2 = ox * ox + oz * oz;
                if (dist2 > 2.2F) continue;

                // Keep lakes from colliding weirdly into station zones or rivers
                if (sampleRiverDepth(seed, lcx, lcz) > 0.05F) continue;

                // Organic shoreline wobble using low-frequency value noise
                float wobble = (smoothValueNoise(seed ^ 0x51A7E009L, wx / 14.0F, wz / 14.0F) - 0.5F) * 0.46F;
                float eff = (float) Math.sqrt(dist2) + wobble;
                if (eff >= 1.25F) continue;

                float factor = 1.0F - smoothstep((eff - 0.62F) / 0.63F);
                if (factor > best) {
                    best = factor;
                }
            }
        }
        return best;
    }

    /** Smooth the original lake exclusions without changing the saved POI predicate. */
    public static float lakeTerrainDepth(long seed, int wx, int wz) {
        float depth = sampleLakeRawFactor(seed, wx, wz);
        if (depth <= 0.0F) return 0.0F;
        float fade = Math.min(smoothstep((Math.abs((long) wx) - 20.0F) / 24.0F),
                smoothstep((Math.abs((long) wz) - 120.0F) / 32.0F));
        for (StationSpec st : STATIONS) {
            float distance = Math.abs((long) wz - st.zOffset()) - (st.halfLengthZ() + 45.0F);
            fade = Math.min(fade, smoothstep(distance / 32.0F));
        }
        return depth * fade;
    }

    /** Broad, continuous upland-to-shore transition for the same eligible lake shapes. */
    public static float lakeUplandFade(long seed, int wx, int wz) {
        // All lake centres lie at |X| <= 132; even the widest fade ends before 256.
        if (Math.abs((long) wx) > 256) return 1.0F;
        final int cell = 160;
        int gx = Math.floorDiv(wx, cell);
        int gz = Math.floorDiv(wz, cell);
        float fade = 1.0F;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cx = gx + dx, cz = gz + dz;
                if (hashFloat(seed ^ 0x51A7E001L, cx, cz) > 0.40F) continue;
                int lcx = cx * cell + 34 + (int) (hashFloat(seed ^ 0x51A7E002L, cx, cz) * (cell - 68));
                int lcz = cz * cell + 34 + (int) (hashFloat(seed ^ 0x51A7E003L, cx, cz) * (cell - 68));
                if (Math.abs(lcx) < 38 || Math.abs(lcx) > 132) continue;
                float rx = 13.0F + hashFloat(seed ^ 0x51A7E004L, cx, cz) * 12.0F;
                float rz = 15.0F + hashFloat(seed ^ 0x51A7E005L, cx, cz) * 14.0F;
                float minRadius = Math.min(rx, rz);
                float ox = (wx - lcx) / rx, oz = (wz - lcz) / rz;
                float dist2 = ox * ox + oz * oz;
                // Include the maximum negative shoreline wobble before rejecting a cell.
                float limit = 1.25F + 48.0F / minRadius + 0.23F;
                if (dist2 >= limit * limit || sampleRiverDepth(seed, lcx, lcz) > 0.05F) continue;
                float wobble = (smoothValueNoise(seed ^ 0x51A7E009L, wx / 14.0F, wz / 14.0F) - 0.5F) * 0.46F;
                float distance = ((float) Math.sqrt(dist2) + wobble - 1.25F) * minRadius;
                fade = Math.min(fade, smoothstep(distance / 48.0F));
                if (fade <= 0.0F) return 0.0F;
            }
        }
        return fade;
    }

    /**
     * Smooth 2D value noise in {@code [0, 1]} shared across terrain, lakes, hills &amp; mountains.
     */
    public static float smoothValueNoise(long seed, float x, float z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        float fx = x - ix;
        float fz = z - iz;
        float ux = fx * fx * (3.0F - 2.0F * fx);
        float uz = fz * fz * (3.0F - 2.0F * fz);
        float a = hashFloat(seed, ix, iz);
        float b = hashFloat(seed, ix + 1, iz);
        float c = hashFloat(seed, ix, iz + 1);
        float d = hashFloat(seed, ix + 1, iz + 1);
        return (a + (b - a) * ux) + ((c + (d - c) * ux) - (a + (b - a) * ux)) * uz;
    }

    /**
     * Returns true ONLY if the entire footprint of a candidate POI (+ buffer margin) lies on dry open Plains
     * with ZERO Forest, ZERO frozen river, and ZERO frozen lake overlap!
     */
    public static boolean isPlainsAreaForPoi(long seed, int sideX, int zOffset, int halfZ, int depthX) {
        int sign = sideX >= 0 ? 1 : -1;
        int fx = sideX;
        int bx = sideX + sign * depthX;
        int minX = Math.min(fx, bx) - 10;
        int maxX = Math.max(fx, bx) + 10;
        int minZ = zOffset - halfZ - 10;
        int maxZ = zOffset + halfZ + 10;
        // Nine corner/centre samples can miss a lake or a river that crosses the middle of
        // a large building. Check a bounded grid including both edges; the 10-block apron is
        // wider than the maximum 6-block sampling gap.
        for (int x = minX; ; x = Math.min(maxX, x + 6)) {
            for (int z = minZ; ; z = Math.min(maxZ, z + 6)) {
                if (sampleFlatTreeDensityAt(seed, x, z) > 0.05F
                        || sampleRiverDepth(seed, x, z) > 0.01F
                        || sampleLakeRawFactor(seed, x, z) > 0.04F) {
                    return false;
                }
                if (z == maxZ) break;
            }
            if (x == maxX) break;
        }
        return true;
    }

    /** The original 0.9.0 test, retained only for the deterministic layouts of existing saves. */
    public static boolean isLegacyPlainsAreaForPoi(long seed, int sideX, int zOffset, int halfZ, int depthX) {
        int sign = sideX >= 0 ? 1 : -1;
        int back = sideX + sign * depthX;
        int minX = Math.min(sideX, back) - 8;
        int maxX = Math.max(sideX, back) + 8;
        int[] xs = {minX, (minX + maxX) / 2, maxX};
        int[] zs = {zOffset - halfZ - 8, zOffset, zOffset + halfZ + 8};
        for (int x : xs) {
            for (int z : zs) {
                if (sampleFlatTreeDensityAt(seed, x, z) > 0.05F) return false;
            }
        }
        return true;
    }

    /**
     * Returns {@code true} inside the conservative flat-world reservation where trees,
     * boulders and random decorations must not spawn. Snow relief can extend into its apron.
     */
    public static boolean isFlatWorldClearing(long seed, int wx, int wz) {
        return distanceToAnyFlatClearing(seed, wx, wz) <= 0;
    }

    /**
     * Conservative distance outside the railway, power-line, station and POI reservations.
     * This larger mask keeps water and decorations away; the relief mask below uses much
     * smaller actual foundations, so the entire reservation no longer becomes a flat rectangle.
     */
    public static int distanceToAnyFlatClearing(long seed, int wx, int wz) {
        // Central railway track corridor (|X| <= 8) + west overhead power line strip (X = -12..-6)
        int minDist;
        if (wx >= -12 && wx <= 8) {
            return 0;
        }
        minDist = wx < -12 ? (-12 - wx) : (wx - 8);

        // Reserve the authored departure house plus a crown/detail margin, before decorations.
        minDist=Math.min(minDist,distanceToRectangle(wx,wz,-161,-83,-40,40));

        // Starting pad at Z=0
        if (wx >= -48 && wx <= 56 && wz >= -86 && wz <= 64) {
            int dx = wx < -12 ? (-12 - wx) : (wx > 20 ? (wx - 20) : 0);
            int dz = wz < -48 ? (-48 - wz) : (wz > 26 ? (wz - 26) : 0);
            minDist = Math.min(minDist, Math.max(dx, dz));
            if (minDist == 0) return 0;
        }

        // Semaphore gate towers
        if (Math.abs(wx) <= 44) {
            for (GateSpec g : GATES) {
                if (Math.abs(wz - g.zOffset()) > 44) continue;
                int dz = Math.max(0, Math.abs(wz - g.zOffset()) - 10);
                int dx = Math.max(0, Math.abs(wx) - 11);
                minDist = Math.min(minDist, Math.max(dx, dz));
                if (minDist == 0) return 0;
            }
        }

        // Major campaign stations: a conservative reservation for water and decorations.
        for (StationSpec st : STATIONS) {
            int hz = st.halfLengthZ() + 10;
            if (Math.abs(wz - st.zOffset()) <= hz + 36) {
                int dz = Math.max(0, Math.abs(wz - st.zOffset()) - hz);
                int dx = wx < (st.clearMinX() - 4) ? ((st.clearMinX() - 4) - wx)
                        : (wx > (st.clearMaxX() + 4) ? (wx - (st.clearMaxX() + 4)) : 0);
                minDist = Math.min(minDist, Math.max(dx, dz));
                if (minDist == 0) return 0;
            }
        }

        // Reserve only the new school apron, rather than widening the historical
        // station rectangle and changing terrain along the rest of the city edge.
        if (Math.abs((long) wz - CityLayout.STATION_Z) <= 110) {
            int d = distanceToRectangle(wx, wz - CityLayout.STATION_Z,
                    CityLayout.SCHOOL_APRON_MIN_X - 4, CityLayout.SCHOOL_APRON_MAX_X + 4,
                    CityLayout.SCHOOL_APRON_MIN_Z - 4, CityLayout.SCHOOL_APRON_MAX_Z + 4);
            minDist = Math.min(minDist, d);
            if (minDist == 0) return 0;
        }

        // All deterministic POIs (both distant major POIs and roadside Plains micro-ruins)
        for (PoiSpec poi : getFlatWorldPoisCached(seed)) {
            if (Math.abs(wz - poi.zOffset()) > poi.clearHalfZ() + 44) continue;
            int d = poi.distanceOutsideClearing(0, 0, wx, wz, 6);
            if (d < minDist) {
                minDist = d;
                if (minDist == 0) return 0;
            }
        }

        return minDist;
    }

    /**
     * Distance outside the actual level foundations used by terrain sculpting. Rounded
     * corners and short transitions let snowdrifts and small hills approach buildings,
     * while the rail/power envelope and each floor and entrance remain level. The larger
     * {@link #distanceToAnyFlatClearing} reservation still protects water and decorations.
     * Both saved POI layouts are included because the chunk generator cannot read saved route
     * data when it sculpts a chunk. This does not change any POI IDs or positions.
     */
    public static int distanceToTerrainFoundation(long seed, int wx, int wz) {
        if (wx >= -12 && wx <= 8) return 0;
        int minDist = wx < -12 ? -12 - wx : wx - 8;

        if(wx>=MansionForestApproach.X0&&wx<=-12&&Math.abs((long)wz)<=60)
            minDist=Math.min(minDist,Math.max(0,(int)Math.floor(MansionForestApproach.pathDistance(wx,wz)-8)));
        if (Math.abs((long) wz) <= 54) {
            minDist = Math.min(minDist, distanceToRectangle(wx,wz,-139,-105,-18,18));
            minDist = Math.min(minDist, distanceToRectangle(wx, wz, 5, 10, -22, 22));
        }
        if (Math.abs((long) wz - 5000) <= 55) {
            // The raised platform, ground-level parking and residential block use this footprint.
            // Terrain outside it is still free to rise into snowdrifts and hills.
            minDist = Math.min(minDist, distanceToRectangle(wx, wz - 5000, 9, 58, -25, 25));
        }
        if (Math.abs((long) wz - VillageLayout.STATION_Z) <= 90) {
            int z = wz - VillageLayout.STATION_Z;
            for (VillageLayout.House house : VillageLayout.houses()) {
                minDist = Math.min(minDist, distanceToRectangle(wx, z,
                        house.minX(), house.maxX(), house.minZ(), house.maxZ()));
                if (minDist == 0) return 0;
            }
            // The frozen well occupies the otherwise vacant eastern parcel.
            minDist = Math.min(minDist, distanceToRectangle(wx, z, 40, 44, -2, 2));
        }
        if (Math.abs((long) wz - CityLayout.STATION_Z) <= 110) {
            int z = wz - CityLayout.STATION_Z;
            minDist = Math.min(minDist, distanceToRectangle(wx, z, -60, CityLayout.CITY_MAX_X, -76, 76));
            // Flatten only the new school parcel, preserving relief elsewhere.
            minDist = Math.min(minDist, distanceToRectangle(wx, z,
                    CityLayout.SCHOOL_APRON_MIN_X, CityLayout.SCHOOL_APRON_MAX_X,
                    CityLayout.SCHOOL_APRON_MIN_Z, CityLayout.SCHOOL_APRON_MAX_Z));
        }
        if (Math.abs((long) wz - 20000) <= 90) {
            minDist = Math.min(minDist, distanceToRectangle(wx, wz - 20000, -24, 24, -50, 56));
        }
        if (minDist == 0) return 0;
        minDist = distanceToPoiFoundations(getFlatWorldPoisCached(seed), wx, wz, minDist);
        if (minDist == 0) return 0;
        return distanceToPoiFoundations(getLegacyFlatWorldPoisCached(seed), wx, wz, minDist);
    }

    private static int distanceToPoiFoundations(List<PoiSpec> pois, int wx, int wz, int minDist) {
        for (PoiSpec poi : pois) {
            // Only the nearest 30 blocks affect the widest terrain fade.
            if (Math.abs((long) wz - poi.zOffset()) > poi.groundHalfZ() + 30) continue;
            int d = distanceToRectangle(wx, wz - poi.zOffset(), poi.groundMinX(), poi.groundMaxX(),
                    -poi.groundHalfZ(), poi.groundHalfZ());
            if (d < minDist) {
                minDist = d;
                if (minDist == 0) return 0;
            }
        }
        return minDist;
    }

    private static int distanceToRectangle(int x, int z, int x0, int x1, int z0, int z1) {
        int dx = x < x0 ? x0 - x : (x > x1 ? x - x1 : 0);
        int dz = z < z0 ? z0 - z : (z > z1 ? z - z1 : 0);
        // Euclidean distance makes the transition fan out smoothly at corners.
        return (int) Math.sqrt((double) dx * dx + (double) dz * dz);
    }

    /**
     * Conservative reservation fade for decorations (10-block transition).
     */
    public static float flatReliefFade(long seed, int wx, int wz) {
        return smoothstep(distanceToAnyFlatClearing(seed, wx, wz) / 10.0F);
    }

    /** Gentle rolling-hill transition around the actual foundations. */
    public static float terrainHillFade(long seed, int wx, int wz) {
        return smoothstep(distanceToTerrainFoundation(seed, wx, wz) / 12.0F);
    }

    /** Wide horizon mask for distant ridges, graded around actual foundations. */
    public static float terrainMountainFade(long seed, int wx, int wz) {
        return terrainMountainFade(wx, distanceToTerrainFoundation(seed, wx, wz));
    }

    /** Reuse a distance lookup for smoothly graded terrain masks. */
    public static float reliefFadeForDistance(int distance, float transitionWidth) {
        return smoothstep(distance / transitionWidth);
    }

    public static float terrainMountainFade(int wx, int clearingDistance) {
        float absX = Math.abs((float) wx);
        if (absX <= 54.0F) return 0.0F;
        return smoothstep((absX - 54.0F) / 36.0F) * reliefFadeForDistance(clearingDistance, 30.0F);
    }

    public static List<PoiSpec> generatePois(long seed) {
        return generatePois(seed, false);
    }

    /**
     * Deterministically generates rich, dense, strictly-Plains POIs along all four 5,000-block legs.
     * ZERO buildings or POIs are placed inside Forest zones!
     */
    public static List<PoiSpec> generatePois(long seed, boolean flatWorld) {
        return generatePois(seed, flatWorld, false);
    }

    private static List<PoiSpec> generatePois(long seed, boolean flatWorld, boolean legacyLayout) {
        Random rng = new Random(seed ^ (flatWorld ? 0x77FA7510E00D1901L : 0x5E0E7A11C0FFEE27L));
        List<PoiSpec> list = new ArrayList<>(180);
        int id = 0;

        int[] legStarts = {200, 5260, 10260, 15260};
        int[] legEnds = {4860, 9820, 14800, 19820};

        if (flatWorld) {
            // 1) Major distant Plains POIs (strictly far from rails: |X| = 52..82, NEVER inside Forest!)
            List<Integer> introKinds = new ArrayList<>(List.of(
                    POI_KIND_RUINED_HOUSE,
                    POI_KIND_SURVIVOR_HOUSE,
                    POI_KIND_PANEL_BLOCK,
                    POI_KIND_RUINED_CITY
            ));
            Collections.shuffle(introKinds, rng);

            int introIdx = 0;
            int prevSide = rng.nextBoolean() ? 1 : -1;

            for (int leg = 0; leg < 4; leg++) {
                int tier = leg + 1;
                int z = legStarts[leg] + rng.nextInt(70);
                while (z <= legEnds[leg]) {
                    int kind;
                    if (leg == 0 && introIdx < introKinds.size()) {
                        kind = introKinds.get(introIdx);
                    } else {
                        float r = rng.nextFloat();
                        if (r < 0.31F) {
                            kind = POI_KIND_RUINED_HOUSE;
                        } else if (r < 0.50F) {
                            kind = POI_KIND_SURVIVOR_HOUSE;
                        } else if (r < 0.80F) {
                            kind = POI_KIND_PANEL_BLOCK;
                        } else {
                            kind = POI_KIND_RUINED_CITY;
                        }
                    }

                    int dist = flatDistForKind(kind, rng);
                    int prefSide = rng.nextFloat() < 0.72F ? -prevSide : prevSide;
                    int halfZ = clearHalfZForKind(kind);
                    int depthX = depthXForKind(kind);

                    int chosenSide = 0;
                    if (poiAllowed(seed, prefSide * dist, z, halfZ, depthX, legacyLayout)) {
                        chosenSide = prefSide;
                    } else if (poiAllowed(seed, -prefSide * dist, z, halfZ, depthX, legacyLayout)) {
                        chosenSide = -prefSide;
                    }

                    if (chosenSide != 0) {
                        prevSide = chosenSide;
                        int variant = rollVariantForKind(kind, rng);
                        list.add(new PoiSpec(id++, z, chosenSide * dist, kind, false, tier, variant));
                        if (leg == 0 && introIdx < introKinds.size()) {
                            introIdx++;
                        }
                        z += (kind == POI_KIND_RUINED_CITY ? 280 : 195) + rng.nextInt(105);
                    } else {
                        // Currently passing through Forest — advance quickly until open Plains resume!
                        z += 64;
                    }
                }
            }

            // 2) Secondary roadside Plains micro-structures (shacks, derailed minecarts, fences/ruins, abandoned cars)
            //    Higher density & variety along the tracks (|X| = 15..38), STRICTLY on Plains & NEVER blocking rails!
            int prevMicroSide = rng.nextBoolean() ? 1 : -1;
            for (int leg = 0; leg < 4; leg++) {
                int tier = leg + 1;
                int z = legStarts[leg] + 40 + rng.nextInt(60);
                while (z <= legEnds[leg]) {
                    int dist = legacyLayout ? 15 + rng.nextInt(24) : 17 + rng.nextInt(22);
                    int prefSide = -prevMicroSide;
                    int chosenSide = 0;
                    if (poiAllowed(seed, prefSide * dist, z, 6, 8, legacyLayout)
                            && !conflictsWithExisting(list, prefSide * dist, z, 18)) {
                        chosenSide = prefSide;
                    } else if (poiAllowed(seed, -prefSide * dist, z, 6, 8, legacyLayout)
                            && !conflictsWithExisting(list, -prefSide * dist, z, 18)) {
                        chosenSide = -prefSide;
                    }

                    if (chosenSide != 0) {
                        prevMicroSide = chosenSide;
                        int subtype = rng.nextInt(4); // 0=shack, 1=minecart, 2=ruin+fence, 3=abandoned car
                        list.add(new PoiSpec(id++, z, chosenSide * dist, POI_KIND_MICRO_RUIN, false, tier, subtype));
                        z += 125 + rng.nextInt(95);
                    } else {
                        z += 56;
                    }
                }
            }

            return Collections.unmodifiableList(list);
        }

        // Classic vanilla world generation fallback: trackside + distant backdrop POIs (biome filtered on build!)
        for (int leg = 0; leg < 4; leg++) {
            int tier = leg + 1;
            int z = legStarts[leg] + 70 + rng.nextInt(110);
            int prevSide = rng.nextBoolean() ? 1 : -1;
            while (z <= legEnds[leg] - 80) {
                int side = rng.nextFloat() < 0.72F ? -prevSide : prevSide;
                prevSide = side;
                float r = rng.nextFloat();
                int kind;
                if (r < 0.28F) {
                    kind = POI_KIND_MICRO_RUIN;
                } else if (r < 0.54F) {
                    kind = POI_KIND_RUINED_HOUSE;
                } else if (r < 0.68F) {
                    kind = POI_KIND_SURVIVOR_HOUSE;
                } else if (r < 0.90F) {
                    kind = POI_KIND_PANEL_BLOCK;
                } else {
                    kind = POI_KIND_RUINED_CITY;
                }
                int dist = switch (kind) {
                    case POI_KIND_RUINED_CITY -> 24 + rng.nextInt(10);
                    case POI_KIND_PANEL_BLOCK -> 16 + rng.nextInt(8);
                    case POI_KIND_MICRO_RUIN -> 13 + rng.nextInt(10);
                    default -> 14 + rng.nextInt(8);
                };
                list.add(new PoiSpec(id++, z, side * dist, kind, false, tier, rollVariantForKind(kind, rng)));
                z += (kind == POI_KIND_RUINED_CITY ? 380 : (kind == POI_KIND_MICRO_RUIN ? 190 : 290)) + rng.nextInt(140);
            }
        }

        return Collections.unmodifiableList(list);
    }

    private static boolean poiAllowed(long seed, int sideX, int z, int halfZ, int depthX, boolean legacyLayout) {
        return legacyLayout
                ? isLegacyPlainsAreaForPoi(seed, sideX, z, halfZ, depthX)
                : isPlainsAreaForPoi(seed, sideX, z, halfZ, depthX);
    }

    private static boolean conflictsWithExisting(List<PoiSpec> existing, int sideX, int z, int pad) {
        for (PoiSpec p : existing) {
            if (Math.abs(p.zOffset() - z) <= p.clearHalfZ() + pad) {
                if ((p.sideX() >= 0) == (sideX >= 0) && Math.abs(p.sideX() - sideX) < 18) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int clearHalfZForKind(int kind) {
        return switch (kind) {
            case POI_KIND_RUINED_CITY -> 30;
            case POI_KIND_PANEL_BLOCK -> 12;
            case POI_KIND_SURVIVOR_HOUSE -> 8;
            case POI_KIND_MICRO_RUIN -> 6;
            default -> 7;
        };
    }

    private static int depthXForKind(int kind) {
        return switch (kind) {
            case POI_KIND_RUINED_CITY -> 34;
            case POI_KIND_PANEL_BLOCK -> 14;
            case POI_KIND_SURVIVOR_HOUSE -> 12;
            case POI_KIND_MICRO_RUIN -> 8;
            default -> 10;
        };
    }

    private static int flatDistForKind(int kind, Random rng) {
        return switch (kind) {
            case POI_KIND_RUINED_HOUSE -> 52 + rng.nextInt(21);   // 52..72 blocks from track center
            case POI_KIND_SURVIVOR_HOUSE -> 54 + rng.nextInt(22); // 54..75 blocks (warm glowing beacon!)
            case POI_KIND_PANEL_BLOCK -> 58 + rng.nextInt(22);    // 58..79 blocks
            case POI_KIND_RUINED_CITY -> 62 + rng.nextInt(20);    // 62..81 blocks
            case POI_KIND_MICRO_RUIN -> 17 + rng.nextInt(22);     // 17..38 blocks
            default -> 58;
        };
    }

    private static int rollVariantForKind(int kind, Random rng) {
        return switch (kind) {
            case POI_KIND_RUINED_CITY -> 3 + rng.nextInt(2);      // 3 or 4 ruined panel buildings
            case POI_KIND_SURVIVOR_HOUSE -> 2 + rng.nextInt(2);   // 2 or 3 peaceful survivors
            case POI_KIND_PANEL_BLOCK -> rng.nextInt(100);        // < 85 -> high chance of dangerous bandits!
            default -> rng.nextInt(4);
        };
    }

    /**
     * Smoothly blends Plains and Forest segments along {@code worldZ}.
     */
    public static CorridorDensity sampleFlatCorridorDensity(long seed, int worldZ) {
        int seg = Math.floorDiv(worldZ, CORRIDOR_SEG_LEN);
        int local = Math.floorMod(worldZ, CORRIDOR_SEG_LEN);
        FlatCorridorMood cur = flatMoodForSegment(seed, seg);

        if (local < CORRIDOR_BLEND) {
            FlatCorridorMood prev = flatMoodForSegment(seed, seg - 1);
            float t = smoothstep((local + CORRIDOR_BLEND) / (float) (CORRIDOR_BLEND * 2));
            return lerpFlat(prev, cur, t);
        }
        int distEnd = CORRIDOR_SEG_LEN - local;
        if (distEnd < CORRIDOR_BLEND) {
            FlatCorridorMood next = flatMoodForSegment(seed, seg + 1);
            float t = smoothstep((CORRIDOR_BLEND - distEnd) / (float) (CORRIDOR_BLEND * 2));
            return lerpFlat(cur, next, t);
        }
        return new CorridorDensity(cur.leftNear, cur.leftFar, cur.rightNear, cur.rightFar);
    }

    private static FlatCorridorMood flatMoodForSegment(long seed, int seg) {
        // Opening showcase: detailed snowy Plains -> Plains w/ distant forest -> dense Forest (zero POIs) -> Plains
        if (seg == 0) return FlatCorridorMood.EMPTY_PLAINS;
        if (seg == 1) return FlatCorridorMood.DISTANT_FOREST;
        if (seg == 2) return FlatCorridorMood.NEAR_FOREST;
        if (seg == 3) return FlatCorridorMood.EMPTY_PLAINS;

        long h = seed ^ (seg * 0x9E3779B97F4A7C15L) ^ 0x44118822L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        int idx = Math.floorMod((int) (h >>> 16), 10);
        return switch (idx) {
            case 0, 1, 2, 3 -> FlatCorridorMood.EMPTY_PLAINS;          // 40% wide open Plains (all POIs allowed)
            case 4, 5 -> FlatCorridorMood.DISTANT_FOREST;              // 20% Plains w/ forest wall far back
            case 6, 7 -> FlatCorridorMood.NEAR_FOREST;                 // 20% dense Forest (ZERO buildings/POIs!)
            case 8 -> FlatCorridorMood.LEFT_FOREST_RIGHT_PLAINS;       // 10% POIs strictly on right Plains only
            default -> FlatCorridorMood.RIGHT_FOREST_LEFT_PLAINS;      // 10% POIs strictly on left Plains only
        };
    }

    public static CorridorDensity sampleCorridorDensity(long seed, int worldZ) {
        int seg = Math.floorDiv(worldZ, CORRIDOR_SEG_LEN);
        int local = Math.floorMod(worldZ, CORRIDOR_SEG_LEN);
        CorridorMood cur = moodForSegment(seed, seg);

        if (local < CORRIDOR_BLEND) {
            CorridorMood prev = moodForSegment(seed, seg - 1);
            float t = smoothstep((local + CORRIDOR_BLEND) / (float) (CORRIDOR_BLEND * 2));
            return lerpDensity(prev, cur, t);
        }
        int distEnd = CORRIDOR_SEG_LEN - local;
        if (distEnd < CORRIDOR_BLEND) {
            CorridorMood next = moodForSegment(seed, seg + 1);
            float t = smoothstep((CORRIDOR_BLEND - distEnd) / (float) (CORRIDOR_BLEND * 2));
            return lerpDensity(cur, next, t);
        }
        return new CorridorDensity(cur.leftNear, cur.leftFar, cur.rightNear, cur.rightFar);
    }

    private static CorridorMood moodForSegment(long seed, int seg) {
        if (seg == 0) {
            return CorridorMood.SNOW_WASTE;
        }
        long h = seed ^ (seg * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        int idx = Math.floorMod((int) (h >>> 16), 8);
        return switch (idx) {
            case 0, 1, 2 -> CorridorMood.SNOW_WASTE;
            case 3, 4 -> CorridorMood.DENSE_FOREST_BOTH;
            case 5 -> CorridorMood.DISTANT_FOREST;
            case 6 -> CorridorMood.LEFT_FOREST_RIGHT_WASTE;
            default -> CorridorMood.RIGHT_FOREST_LEFT_WASTE;
        };
    }

    public static float hashFloat(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xBF58476D1CE4E5B9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        return ((h >>> 40) & 0xFFFFFFL) / (float) 0x1000000L;
    }

    private static float smoothstep(float x) {
        float c = Math.max(0.0F, Math.min(1.0F, x));
        return c * c * (3.0F - 2.0F * c);
    }

    private static CorridorDensity lerpDensity(CorridorMood a, CorridorMood b, float t) {
        return new CorridorDensity(
                a.leftNear + (b.leftNear - a.leftNear) * t,
                a.leftFar + (b.leftFar - a.leftFar) * t,
                a.rightNear + (b.rightNear - a.rightNear) * t,
                a.rightFar + (b.rightFar - a.rightFar) * t
        );
    }

    private static CorridorDensity lerpFlat(FlatCorridorMood a, FlatCorridorMood b, float t) {
        return new CorridorDensity(
                a.leftNear + (b.leftNear - a.leftNear) * t,
                a.leftFar + (b.leftFar - a.leftFar) * t,
                a.rightNear + (b.rightNear - a.rightNear) * t,
                a.rightFar + (b.rightFar - a.rightFar) * t
        );
    }

    @Nullable
    public static StationSpec getStation(int number) {
        for (StationSpec s : STATIONS) {
            if (s.number() == number) {
                return s;
            }
        }
        return null;
    }

    @Nullable
    public static GateSpec getGateForTargetStation(int targetStationNumber) {
        for (GateSpec g : GATES) {
            if (g.targetStationNumber() == targetStationNumber) {
                return g;
            }
        }
        return null;
    }

    @Nullable
    public static StationSpec findStationAtZ(int worldZ, int routeOriginZ, int padding) {
        int rel = worldZ - routeOriginZ;
        for (StationSpec s : STATIONS) {
            if (Math.abs(rel - s.zOffset()) <= s.halfLengthZ() + padding) {
                return s;
            }
        }
        return null;
    }

    public static boolean isNearStartingDepot(int worldZ, int routeOriginZ) {
        int rel = worldZ - routeOriginZ;
        return rel >= -24 && rel <= 24;
    }

    public static boolean isNearAnyGate(int worldZ, int routeOriginZ, int padding) {
        int rel = worldZ - routeOriginZ;
        for (GateSpec g : GATES) {
            if (Math.abs(rel - g.zOffset()) <= padding) {
                return true;
            }
        }
        return false;
    }

    public static boolean isNearAnyTracksidePoi(int worldZ, int routeOriginZ, List<PoiSpec> pois, int padding) {
        int rel = worldZ - routeOriginZ;
        for (PoiSpec p : pois) {
            if (!p.distant() && Math.abs(p.sideX()) <= 28 && Math.abs(rel - p.zOffset()) <= p.clearHalfZ() + padding) {
                return true;
            }
        }
        return false;
    }

    public static boolean isSpecialZoneZ(int worldZ, int routeOriginZ, List<PoiSpec> pois, int stationPad) {
        return isNearStartingDepot(worldZ, routeOriginZ)
                || findStationAtZ(worldZ, routeOriginZ, stationPad) != null
                || isNearAnyGate(worldZ, routeOriginZ, 7)
                || isNearAnyTracksidePoi(worldZ, routeOriginZ, pois, 4);
    }
}
