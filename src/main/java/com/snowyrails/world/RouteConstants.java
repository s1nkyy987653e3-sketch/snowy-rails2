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
 *     (1) Four-Story Block at Z=5000,
 *     (2) Abandoned Village (~10 chaotic non-grid houses) at Z=10000,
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
                    1, 5000, 36, -12, 34, 0,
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

    private static volatile long cachedFlatSeed = Long.MIN_VALUE;
    private static volatile List<PoiSpec> cachedFlatPois = List.of();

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
        if (cachedFlatSeed == seed) {
            return cachedFlatPois;
        }
        List<PoiSpec> built = generatePois(seed, true);
        cachedFlatPois = built;
        cachedFlatSeed = seed;
        return built;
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
     * Returns true ONLY if the entire footprint of a candidate POI (+ buffer margin) lies on open Plains
     * with ZERO Forest overlap. Guarantees no building or POI ever spawns inside a Forest.
     */
    public static boolean isPlainsAreaForPoi(long seed, int sideX, int zOffset, int halfZ, int depthX) {
        int sign = sideX >= 0 ? 1 : -1;
        int fx = sideX;
        int bx = sideX + sign * depthX;
        int minX = Math.min(fx, bx) - 8;
        int maxX = Math.max(fx, bx) + 8;
        int midX = (minX + maxX) / 2;
        int minZ = zOffset - halfZ - 8;
        int maxZ = zOffset + halfZ + 8;
        int[] xs = {minX, midX, maxX};
        int[] zs = {minZ, zOffset, maxZ};
        for (int x : xs) {
            for (int z : zs) {
                if (sampleFlatTreeDensityAt(seed, x, z) > 0.05F) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Returns {@code true} if {@code (wx, wz)} is inside a reserved flat-world building/road/track footprint
     * where trees, boulders, snowdrifts, and random fences must NOT spawn.
     */
    public static boolean isFlatWorldClearing(long seed, int wx, int wz) {
        return flatReliefFade(seed, wx, wz) <= 0.001F;
    }

    /**
     * Smooth terrain-relief mask in {@code [0, 1]}:
     * {@code 0.0} = strictly flat {@code Y = 63} (track corridor, stations, roads, crossings, POI footprints);
     * {@code 1.0} = full Plains snowdrifts, mounds, boulders, lone trees &amp; micro-decor allowed.
     */
    public static float flatReliefFade(long seed, int wx, int wz) {
        // Central railway track corridor — NEVER blocked by stones, trees, or snowdrifts
        int absX = Math.abs(wx);
        if (absX <= 8) {
            return 0.0F;
        }
        int minDist = absX - 8;

        // Starting pad at Z=0
        if (wx >= -14 && wx <= 24 && wz >= -52 && wz <= 30) {
            int dx = wx < -10 ? (-10 - wx) : (wx > 18 ? (wx - 18) : 0);
            int dz = wz < -46 ? (-46 - wz) : (wz > 24 ? (wz - 24) : 0);
            minDist = Math.min(minDist, Math.max(dx, dz));
            if (minDist == 0) return 0.0F;
        }

        // Semaphore gate towers
        if (absX <= 16) {
            for (GateSpec g : GATES) {
                int dz = Math.max(0, Math.abs(wz - g.zOffset()) - 9);
                int dx = Math.max(0, absX - 10);
                minDist = Math.min(minDist, Math.max(dx, dz));
                if (minDist == 0) return 0.0F;
            }
        }

        // Major campaign stations (exact cleared rectangles matching StationSetpieces footprints!)
        for (StationSpec st : STATIONS) {
            int hz = st.halfLengthZ() + 8;
            if (Math.abs(wz - st.zOffset()) <= hz + 8) {
                int dz = Math.max(0, Math.abs(wz - st.zOffset()) - hz);
                int dx = wx < st.clearMinX() ? (st.clearMinX() - wx)
                        : (wx > st.clearMaxX() ? (wx - st.clearMaxX()) : 0);
                minDist = Math.min(minDist, Math.max(dx, dz));
                if (minDist == 0) return 0.0F;
            }
        }

        // All deterministic POIs (both distant major POIs and roadside Plains micro-ruins)
        for (PoiSpec poi : getFlatWorldPoisCached(seed)) {
            int d = poi.distanceOutsideClearing(0, 0, wx, wz, 4);
            if (d < minDist) {
                minDist = d;
                if (minDist == 0) return 0.0F;
            }
        }

        return smoothstep(minDist / 6.0F);
    }

    public static List<PoiSpec> generatePois(long seed) {
        return generatePois(seed, false);
    }

    /**
     * Deterministically generates rich, dense, strictly-Plains POIs along all four 5,000-block legs.
     * ZERO buildings or POIs are placed inside Forest zones!
     */
    public static List<PoiSpec> generatePois(long seed, boolean flatWorld) {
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
                    if (isPlainsAreaForPoi(seed, prefSide * dist, z, halfZ, depthX)) {
                        chosenSide = prefSide;
                    } else if (isPlainsAreaForPoi(seed, -prefSide * dist, z, halfZ, depthX)) {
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
                    int dist = 15 + rng.nextInt(24); // 15..38 blocks off center (well clear of track |X|<=8)
                    int prefSide = -prevMicroSide;
                    int chosenSide = 0;
                    if (isPlainsAreaForPoi(seed, prefSide * dist, z, 6, 8)
                            && !conflictsWithExisting(list, prefSide * dist, z, 18)) {
                        chosenSide = prefSide;
                    } else if (isPlainsAreaForPoi(seed, -prefSide * dist, z, 6, 8)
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
            case POI_KIND_MICRO_RUIN -> 15 + rng.nextInt(24);     // 15..38 blocks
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
