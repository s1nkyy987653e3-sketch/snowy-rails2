package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Shared route layout & dynamic winter corridor constants for the post-Soviet railway campaign.
 * All Z positions are offsets relative to {@code routeOriginZ} (where the train spawned).
 * Major stations are spaced exactly 5,000 blocks apart with grim random POIs scattered between them.
 */
public final class RouteConstants {
    public static final int STATION_SPACING = 5000;

    public static final int POI_KIND_VILLAGE_HUT = 0;
    public static final int POI_KIND_PANEL_BLOCK = 1;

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
     * Random roadside or distant backdrop point of interest placed between stations.
     *
     * @param id       unique sequential ID used for persistence in {@link RouteSavedData}
     * @param zOffset  Z offset relative to {@code routeOriginZ}
     * @param sideX    signed lateral offset from track center X (negative = west, positive = east)
     * @param kind     {@link #POI_KIND_VILLAGE_HUT} or {@link #POI_KIND_PANEL_BLOCK}
     * @param distant  true = far atmospheric backdrop silhouette; false = near-rail lootable POI with bandits
     * @param tier     zone tier 1..4 matching the upcoming station's loot & bandit difficulty
     */
    public record PoiSpec(
            int id,
            int zOffset,
            int sideX,
            int kind,
            boolean distant,
            int tier
    ) {
        public int worldZ(int routeOriginZ) {
            return routeOriginZ + zOffset;
        }

        public int clearHalfZ() {
            return kind == POI_KIND_PANEL_BLOCK ? 11 : 7;
        }
    }

    /**
     * Bounding box of an abandoned cold ruin (Khrushchyovka station or near-rail POI) so the
     * warmth system never grants free indoor coziness through deep stairwell halls — only lit
     * 30-second campfires warm players inside abandoned buildings.
     */
    public record ShelterBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX + 1.0
                    && y >= minY - 0.5 && y <= maxY + 1.2
                    && z >= minZ && z <= maxZ + 1.0;
        }
    }

    /**
     * Smoothed lateral forest densities at a given Z along the winter railway corridor:
     * combines snowy desert with lonely spruces and dense dark taiga on near/far flanks.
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

    public static final ResourceLocation LOOT_STATION_1 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_1_loot");
    public static final ResourceLocation LOOT_STATION_2 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_2_loot");
    public static final ResourceLocation LOOT_STATION_3 =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "chests/station_3_loot");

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
            new GateSpec(1, 5180, 1, 2, 2),   // Blocks leg to Station 2 until full Tier 2 set (stage 1)
            new GateSpec(2, 10180, 2, 3, 3),  // Blocks leg to Station 3 until full Tier 3 set (stage 2)
            new GateSpec(3, 15180, 3, 4, 4)   // Blocks leg to Station 4 until full Tier 4 set (stage 3)
    );

    /** End-of-line wooden/concrete buffer-stop offset past Station 4. */
    public static final int BUFFER_STOP_OFFSET = 20048;
    public static final int MAX_TRACK_OFFSET = 20064;

    /** Lazy streaming lead distances tuned for smooth FPS on low/mid-end CPUs. */
    public static final int STATION_STREAM_AHEAD = 180;
    public static final int GATE_STREAM_AHEAD = 160;
    public static final int POI_STREAM_AHEAD = 155;

    /** Arrival bell & banner trigger radii around station center Z. */
    public static final double STATION_ANNOUNCE_DIST = 110.0;
    public static final double STATION_AT_DIST = 44.0;

    private static final int CORRIDOR_SEG_LEN = 320;
    private static final int CORRIDOR_BLEND = 72;

    private RouteConstants() {
    }

    public static ResourceLocation lootForTier(int tier) {
        return switch (tier) {
            case 2 -> LOOT_STATION_2;
            case 3, 4 -> LOOT_STATION_3;
            default -> LOOT_STATION_1;
        };
    }

    /**
     * Deterministically generates random near-rail lootable POIs and far backdrop silhouettes
     * along all four 5,000-block legs between stations.
     */
    public static List<PoiSpec> generatePois(long seed) {
        Random rng = new Random(seed ^ 0x5E0E7A11C0FFEE27L);
        List<PoiSpec> list = new ArrayList<>(72);
        int id = 0;

        int[] legStarts = {340, 5420, 10420, 15420};
        int[] legEnds = {4720, 9720, 14720, 19720};

        for (int leg = 0; leg < 4; leg++) {
            int tier = leg + 1;

            // 1. Trackside lootable POIs (investigate on foot: huts + lone 3-story panel blocks, campfires, bandits!)
            int z = legStarts[leg] + rng.nextInt(180);
            int prevSide = rng.nextBoolean() ? 1 : -1;
            while (z <= legEnds[leg]) {
                int side = rng.nextFloat() < 0.72F ? -prevSide : prevSide;
                prevSide = side;
                // Roughly 60% small grey village huts, 40% lone 3-story Soviet panel blocks
                int kind = rng.nextFloat() < 0.60F ? POI_KIND_VILLAGE_HUT : POI_KIND_PANEL_BLOCK;
                int dist = kind == POI_KIND_VILLAGE_HUT
                        ? (11 + rng.nextInt(6))
                        : (13 + rng.nextInt(5));
                list.add(new PoiSpec(id++, z, side * dist, kind, false, tier));
                z += 460 + rng.nextInt(280);
            }

            // 2. Distant atmospheric backdrop POIs (dark silhouettes far out in the snow & trees)
            int dz = legStarts[leg] - 80 + rng.nextInt(220);
            int prevBgSide = rng.nextBoolean() ? 1 : -1;
            while (dz <= legEnds[leg] + 60) {
                int side = rng.nextFloat() < 0.65F ? -prevBgSide : prevBgSide;
                prevBgSide = side;
                int kind = rng.nextFloat() < 0.50F ? POI_KIND_VILLAGE_HUT : POI_KIND_PANEL_BLOCK;
                int dist = 38 + rng.nextInt(19); // dx = +-38 .. +-56 (clearly visible through train windows!)
                list.add(new PoiSpec(id++, dz, side * dist, kind, true, tier));
                dz += 380 + rng.nextInt(280);
            }
        }

        return Collections.unmodifiableList(list);
    }

    /**
     * Smoothly blends between the 5 dynamic corridor moods (snowy waste, dense dark forest on both sides,
     * distant background forest, forest left / waste right, waste left / forest right) along {@code worldZ}.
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
        // Keep the very first departure zone slightly open with distant forest mood for a cinematic send-off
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
            if (!p.distant() && Math.abs(rel - p.zOffset()) <= p.clearHalfZ() + padding) {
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
