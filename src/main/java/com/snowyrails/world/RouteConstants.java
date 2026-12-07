package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shared route layout & coordinate constants for the endless winter railway campaign.
 * All Z positions are offsets relative to {@code routeOriginZ} (where the train started).
 */
public final class RouteConstants {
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

    public record ShelterBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX + 1.0
                    && y >= minY - 0.5 && y <= maxY + 1.2
                    && z >= minZ && z <= maxZ + 1.0;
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
                    1, 320, 29, 0,
                    "station.snowyrails.1.name",
                    "station.snowyrails.1.short",
                    LOOT_STATION_1
            ),
            new StationSpec(
                    2, 780, 33, 1,
                    "station.snowyrails.2.name",
                    "station.snowyrails.2.short",
                    LOOT_STATION_2
            ),
            new StationSpec(
                    3, 1320, 37, 2,
                    "station.snowyrails.3.name",
                    "station.snowyrails.3.short",
                    LOOT_STATION_3
            ),
            new StationSpec(
                    4, 1820, 36, 3,
                    "station.snowyrails.4.name",
                    "station.snowyrails.4.short",
                    null
            )
    );

    public static final List<GateSpec> GATES = List.of(
            new GateSpec(1, 410, 1, 2, 2),  // Blocks Station 2 until full Tier 2 set (stage 1)
            new GateSpec(2, 880, 2, 3, 3),  // Blocks Station 3 until full Tier 3 set (stage 2)
            new GateSpec(3, 1430, 3, 4, 4)  // Blocks Camp Nadezhda / Finale until full Tier 4 set (stage 3)
    );

    /**
     * Cozy roadside railway vignettes placed strictly between stations:
     * 0: Keeper's warm crossing booth, 1: Wayside coal bunker, 2: Water tower beacon, 3: Lantern pine arch.
     */
    public static final int[] VIGNETTE_OFFSETS = {
            115, 215, 515, 645, 1020, 1175, 1570, 1695
    };

    /** End-of-line wooden buffer-stop offset (right past Camp Nadezhda platform). */
    public static final int BUFFER_STOP_OFFSET = 1852;
    public static final int MAX_TRACK_OFFSET = 1862;

    /** Streaming lead distances ahead of the locomotive nose so structures materialize smoothly in the snow. */
    public static final int STATION_STREAM_AHEAD = 220;
    public static final int GATE_STREAM_AHEAD = 190;
    public static final int VIGNETTE_STREAM_AHEAD = 170;

    /** Arrival bell & banner trigger radius around station center Z. */
    public static final double STATION_ANNOUNCE_DIST = 90.0;
    public static final double STATION_AT_DIST = 38.0;

    private RouteConstants() {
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
        return rel >= -22 && rel <= 22;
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

    public static boolean isNearAnyVignette(int worldZ, int routeOriginZ, int padding) {
        int rel = worldZ - routeOriginZ;
        for (int off : VIGNETTE_OFFSETS) {
            if (Math.abs(rel - off) <= padding) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether trackside auto-trees or stray lamp posts should be suppressed at this Z.
     */
    public static boolean isSpecialZoneZ(int worldZ, int routeOriginZ, int stationPad) {
        return isNearStartingDepot(worldZ, routeOriginZ)
                || findStationAtZ(worldZ, routeOriginZ, stationPad) != null
                || isNearAnyGate(worldZ, routeOriginZ, 6)
                || isNearAnyVignette(worldZ, routeOriginZ, 9);
    }

    /**
     * Returns the nearest station currently ahead (or the station the train is docked at) for the route HUD.
     */
    public static StationSpec pickHudTargetStation(double trainWorldZ, int routeOriginZ) {
        double rel = trainWorldZ - routeOriginZ;
        for (StationSpec s : STATIONS) {
            if (Math.abs(rel - s.zOffset()) <= STATION_AT_DIST) {
                return s;
            }
        }
        for (StationSpec s : STATIONS) {
            if (s.zOffset() > rel) {
                return s;
            }
        }
        return STATIONS.get(STATIONS.size() - 1);
    }
}
