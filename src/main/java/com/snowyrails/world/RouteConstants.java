package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Shared route layout, distant POI specs, and dynamic winter forest corridor constants.
 * All Z positions are offsets relative to {@code routeOriginZ} (0 in the custom "Snowy Rails" flat world).
 * Major campaign stations are spaced 5,000 blocks apart; between them, 4 distinct distant POI types
 * spawn strictly far away from the railway in the custom flat winter world type:
 * <ul>
 *   <li>{@link #POI_KIND_RUINED_HOUSE} — abandoned single house with basic loot</li>
 *   <li>{@link #POI_KIND_SURVIVOR_HOUSE} — intact warm lit house with peaceful survivors &amp; locked crates</li>
 *   <li>{@link #POI_KIND_PANEL_BLOCK} — lone ruined 3-story Khrushchyovka with rich loot &amp; high bandit risk</li>
 *   <li>{@link #POI_KIND_RUINED_CITY} — cluster of 3–4 ruined 3-story panel Khrushchyovkas with abundant loot</li>
 * </ul>
 */
public final class RouteConstants {
    public static final int STATION_SPACING = 5000;

    public static final int POI_KIND_RUINED_HOUSE = 0;
    public static final int POI_KIND_SURVIVOR_HOUSE = 1;
    public static final int POI_KIND_PANEL_BLOCK = 2;
    public static final int POI_KIND_RUINED_CITY = 3;

    /** Lateral distance of station buildings in the independent flat world (strictly far from rails). */
    public static final int FLAT_STATION_SIDE_X = 52;

    public record StationSpec(
            int number,
            int zOffset,
            int halfLengthZ,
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
     * Point of interest placed along the winter route.
     *
     * @param id       unique sequential ID used for persistence in {@link RouteSavedData}
     * @param zOffset  Z offset relative to {@code routeOriginZ}
     * @param sideX    signed lateral offset of front wall from track center X (negative = west, positive = east)
     * @param kind     one of {@code POI_KIND_*} (0..3)
     * @param distant  true = hollow decorative silhouette (classic world only); false = full explorable interior
     * @param tier     zone tier 1..4 matching the upcoming station's difficulty &amp; resources
     * @param variant  kind-specific roll (city building count 3..4, survivor count 2..3, bandit roll 0..99)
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
                default -> 7;
            };
        }

        public int depthOutwardX() {
            return switch (kind) {
                case POI_KIND_RUINED_CITY -> 34;
                case POI_KIND_PANEL_BLOCK -> 14;
                case POI_KIND_SURVIVOR_HOUSE -> 12;
                default -> 10;
            };
        }

        public boolean overlapsClearing(int originX, int originZ, int wx, int wz, int margin) {
            int cz = originZ + zOffset;
            if (Math.abs(wz - cz) > clearHalfZ() + margin) {
                return false;
            }
            int sign = sideX >= 0 ? 1 : -1;
            int fx = originX + sideX;
            int bx = fx + sign * depthOutwardX();
            int minX = Math.min(fx, bx) - margin;
            int maxX = Math.max(fx, bx) + margin;
            return wx >= minX && wx <= maxX;
        }
    }

    /**
     * Axis-aligned world box used for both cold abandoned ruins (blocks free indoor warmth)
     * and cozy inhabited survivor homes (guarantees safe warmth inside).
     */
    public record ShelterBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX + 1.0
                    && y >= minY - 0.5 && y <= maxY + 1.2
                    && z >= minZ && z <= maxZ + 1.0;
        }
    }

    /**
     * Smoothed lateral forest densities at a given Z along the winter railway corridor.
     */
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
     * Distinct forest moods used by the independent "Snowy Rails" flat winter world type:
     * pure empty snow fields, dense forest close to the rails, distant background forest wall,
     * and occasional split forest/plain views.
     */
    public enum FlatCorridorMood {
        EMPTY_PLAINS(0.00F, 0.00F, 0.00F, 0.00F),
        NEAR_FOREST(0.92F, 0.94F, 0.92F, 0.94F),
        DISTANT_FOREST(0.00F, 0.92F, 0.00F, 0.92F),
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
                    1, 5000, 34, 0,
                    "station.snowyrails.1.name",
                    "station.snowyrails.1.short",
                    LOOT_STATION_1
            ),
            new StationSpec(
                    2, 10000, 38, 1,
                    "station.snowyrails.2.name",
                    "station.snowyrails.2.short",
                    LOOT_STATION_2
            ),
            new StationSpec(
                    3, 15000, 40, 2,
                    "station.snowyrails.3.name",
                    "station.snowyrails.3.short",
                    LOOT_STATION_3
            ),
            new StationSpec(
                    4, 20000, 38, 3,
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

    /** End-of-line buffer-stop offset past Station 4. */
    public static final int BUFFER_STOP_OFFSET = 20048;
    public static final int MAX_TRACK_OFFSET = 20064;

    /** Lazy streaming lead distances tuned for visibility across flat plains + smooth CPU pacing. */
    public static final int STATION_STREAM_AHEAD = 185;
    public static final int GATE_STREAM_AHEAD = 160;
    public static final int POI_STREAM_AHEAD = 175;

    /** Arrival bell & banner trigger radii around station center Z. */
    public static final double STATION_ANNOUNCE_DIST = 110.0;
    public static final double STATION_AT_DIST = 44.0;

    private static final int CORRIDOR_SEG_LEN = 320;
    private static final int CORRIDOR_BLEND = 64;

    // Lightweight single-seed cache for worker threads inside SnowyPlainsChunkGenerator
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

    /**
     * Returns true if {@code (wx, wz)} falls inside a cleared flat-world footprint (starting depot,
     * semaphore gate, distant station complex, or any of the 4 distant POI types) so chunk-level
     * spruce trees never clip into buildings or yards. Assumes default flat route origin {@code (0, 0)}.
     */
    public static boolean isFlatWorldClearing(long seed, int wx, int wz) {
        // Starting depot pad at Z=0
        if (wx >= -10 && wx <= 22 && wz >= -48 && wz <= 26) {
            return true;
        }
        // Semaphore gate towers
        if (Math.abs(wx) <= 10 && isNearAnyGate(wz, 0, 8)) {
            return true;
        }
        // Distant major station complexes (+5000, +10000, +15000, +20000)
        for (StationSpec st : STATIONS) {
            if (Math.abs(wz - st.zOffset()) <= st.halfLengthZ() + 10) {
                if (Math.abs(wx) <= 10) {
                    return true;
                }
                if (wx >= FLAT_STATION_SIDE_X - 8 && wx <= FLAT_STATION_SIDE_X + 28) {
                    return true;
                }
                if (wx <= -(FLAT_STATION_SIDE_X - 8) && wx >= -(FLAT_STATION_SIDE_X + 28)) {
                    return true;
                }
            }
        }
        // All deterministic distant POIs (ruined houses, survivor homes, lone panel blocks, ruined cities)
        for (PoiSpec poi : getFlatWorldPoisCached(seed)) {
            if (poi.overlapsClearing(0, 0, wx, wz, 5)) {
                return true;
            }
        }
        return false;
    }

    public static List<PoiSpec> generatePois(long seed) {
        return generatePois(seed, false);
    }

    /**
     * Deterministically generates POIs along all four 5,000-block legs.
     * In the independent {@code flatWorld} preset, EVERY single structure is placed far away from
     * the railway ({@code |sideX| = 54..84}) with full explorable interiors — nothing spawns near rails!
     */
    public static List<PoiSpec> generatePois(long seed, boolean flatWorld) {
        Random rng = new Random(seed ^ (flatWorld ? 0x77FA7510E00D1201L : 0x5E0E7A11C0FFEE27L));
        List<PoiSpec> list = new ArrayList<>(76);
        int id = 0;

        int[] legStarts = {250, 5360, 10360, 15360};
        int[] legEnds = {4820, 9820, 14820, 19820};

        if (flatWorld) {
            // Guarantee players see all 4 structure types early on the first leg (in seeded shuffled order!)
            List<Integer> introKinds = new ArrayList<>(List.of(
                    POI_KIND_RUINED_HOUSE,
                    POI_KIND_SURVIVOR_HOUSE,
                    POI_KIND_PANEL_BLOCK,
                    POI_KIND_RUINED_CITY
            ));
            Collections.shuffle(introKinds, rng);

            int introZ = 240;
            int prevSide = rng.nextBoolean() ? 1 : -1;
            for (int kind : introKinds) {
                int side = -prevSide;
                prevSide = side;
                int dist = flatDistForKind(kind, rng);
                int variant = rollVariantForKind(kind, rng);
                list.add(new PoiSpec(id++, introZ, side * dist, kind, false, 1, variant));
                introZ += (kind == POI_KIND_RUINED_CITY ? 380 : 320) + rng.nextInt(90);
            }

            for (int leg = 0; leg < 4; leg++) {
                int tier = leg + 1;
                int z = (leg == 0) ? introZ + 80 : legStarts[leg] + rng.nextInt(140);
                while (z <= legEnds[leg]) {
                    int side = rng.nextFloat() < 0.72F ? -prevSide : prevSide;
                    prevSide = side;
                    float r = rng.nextFloat();
                    int kind;
                    if (r < 0.32F) {
                        kind = POI_KIND_RUINED_HOUSE;
                    } else if (r < 0.52F) {
                        kind = POI_KIND_SURVIVOR_HOUSE;
                    } else if (r < 0.82F) {
                        kind = POI_KIND_PANEL_BLOCK;
                    } else {
                        kind = POI_KIND_RUINED_CITY;
                    }
                    int dist = flatDistForKind(kind, rng);
                    int variant = rollVariantForKind(kind, rng);
                    list.add(new PoiSpec(id++, z, side * dist, kind, false, tier, variant));
                    z += (kind == POI_KIND_RUINED_CITY ? 420 : 320) + rng.nextInt(180);
                }
            }
            return Collections.unmodifiableList(list);
        }

        // Classic vanilla world generation fallback: trackside + distant backdrop POIs (all 4 kinds supported)
        for (int leg = 0; leg < 4; leg++) {
            int tier = leg + 1;
            int z = legStarts[leg] + 90 + rng.nextInt(180);
            int prevSide = rng.nextBoolean() ? 1 : -1;
            while (z <= legEnds[leg] - 80) {
                int side = rng.nextFloat() < 0.72F ? -prevSide : prevSide;
                prevSide = side;
                float r = rng.nextFloat();
                int kind;
                if (r < 0.38F) {
                    kind = POI_KIND_RUINED_HOUSE;
                } else if (r < 0.54F) {
                    kind = POI_KIND_SURVIVOR_HOUSE;
                } else if (r < 0.86F) {
                    kind = POI_KIND_PANEL_BLOCK;
                } else {
                    kind = POI_KIND_RUINED_CITY;
                }
                int dist = switch (kind) {
                    case POI_KIND_RUINED_CITY -> 22 + rng.nextInt(8);
                    case POI_KIND_PANEL_BLOCK -> 14 + rng.nextInt(6);
                    default -> 12 + rng.nextInt(6);
                };
                list.add(new PoiSpec(id++, z, side * dist, kind, false, tier, rollVariantForKind(kind, rng)));
                z += (kind == POI_KIND_RUINED_CITY ? 560 : 460) + rng.nextInt(280);
            }

            int dz = legStarts[leg] + rng.nextInt(220);
            int prevBgSide = rng.nextBoolean() ? 1 : -1;
            while (dz <= legEnds[leg]) {
                int side = rng.nextFloat() < 0.65F ? -prevBgSide : prevBgSide;
                prevBgSide = side;
                int kind = rng.nextFloat() < 0.50F ? POI_KIND_RUINED_HOUSE : POI_KIND_PANEL_BLOCK;
                int dist = 42 + rng.nextInt(18);
                list.add(new PoiSpec(id++, dz, side * dist, kind, true, tier, 0));
                dz += 400 + rng.nextInt(280);
            }
        }

        return Collections.unmodifiableList(list);
    }

    private static int flatDistForKind(int kind, Random rng) {
        return switch (kind) {
            case POI_KIND_RUINED_HOUSE -> 54 + rng.nextInt(21);   // 54..74 blocks from track center
            case POI_KIND_SURVIVOR_HOUSE -> 56 + rng.nextInt(23); // 56..78 blocks (warm glowing beacon!)
            case POI_KIND_PANEL_BLOCK -> 60 + rng.nextInt(23);    // 60..82 blocks (tall 3-story silhouette)
            case POI_KIND_RUINED_CITY -> 64 + rng.nextInt(21);    // 64..84 blocks (3-4 building complex!)
            default -> 60;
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
     * Smoothly blends the independent flat-world forest zones along {@code worldZ}:
     * empty snowy fields, dense forest right beside the train, distant forest wall on the horizon,
     * plus asymmetric single-side forest views.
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
        // Cinematic opening sequence around spawn so all 3 main landscape types appear early
        if (seg == 0) return FlatCorridorMood.DISTANT_FOREST;
        if (seg == 1) return FlatCorridorMood.EMPTY_PLAINS;
        if (seg == 2) return FlatCorridorMood.NEAR_FOREST;

        long h = seed ^ (seg * 0x9E3779B97F4A7C15L) ^ 0x44118822L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        int idx = Math.floorMod((int) (h >>> 16), 10);
        return switch (idx) {
            case 0, 1, 2 -> FlatCorridorMood.EMPTY_PLAINS;
            case 3, 4, 5 -> FlatCorridorMood.NEAR_FOREST;
            case 6, 7 -> FlatCorridorMood.DISTANT_FOREST;
            case 8 -> FlatCorridorMood.LEFT_FOREST_RIGHT_PLAINS;
            default -> FlatCorridorMood.RIGHT_FOREST_LEFT_PLAINS;
        };
    }

    /**
     * Smoothly blends corridor densities for classic (non-flat) worlds.
     */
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
            return CorridorMood.DISTANT_FOREST;
        }
        long h = seed ^ (seg * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        int idx = Math.floorMod((int) (h >>> 16), 8);
        return switch (idx) {
            case 0, 1 -> CorridorMood.SNOW_WASTE;
            case 2, 3 -> CorridorMood.DENSE_FOREST_BOTH;
            case 4 -> CorridorMood.DISTANT_FOREST;
            case 5 -> CorridorMood.LEFT_FOREST_RIGHT_WASTE;
            case 6 -> CorridorMood.RIGHT_FOREST_LEFT_WASTE;
            default -> (seg & 1) == 0 ? CorridorMood.DISTANT_FOREST : CorridorMood.SNOW_WASTE;
        };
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
            if (!p.distant() && Math.abs(p.sideX()) <= 32 && Math.abs(rel - p.zOffset()) <= p.clearHalfZ() + padding) {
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
