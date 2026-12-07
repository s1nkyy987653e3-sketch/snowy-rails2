package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.train.TrainBuilder;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.world.RouteConstants.GateSpec;
import com.snowyrails.world.RouteConstants.PoiSpec;
import com.snowyrails.world.RouteConstants.ShelterBox;
import com.snowyrails.world.RouteConstants.StationSpec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates lazy streaming of the lootless Starting Depot, four grim 3-story Soviet panel
 * stations spaced 5,000 blocks apart, progression-gated semaphore barriers, random roadside &
 * distant backdrop POIs, masked bandit spawns, arrival bells, and cold-ruin warmth checks.
 */
public final class RouteManager {
    private static long lastGateWarnTick = -1000L;

    private RouteManager() {
    }

    public static void initForNewTrain(ServerLevel level, int originX, int bedY, int originZ) {
        RouteSavedData route = RouteSavedData.get(level);
        route.reset(originX, bedY, originZ, level.getSeed());
        buildDepotIfNeeded(level, route);
        // Pre-stream any immediate POIs if one happened to fall close to spawn
        streamNearbyFeatures(level, route, TrainSavedData.get(level), originZ + 30.0, 2);
    }

    public static RouteSavedData ensureInitialized(ServerLevel level, TrainSavedData train) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized() && train.hasTrain()) {
            int ox = train.getTrackOriginX();
            int by = train.getTrackBedY();
            int oz = (int) Math.round(train.getLastShipWorldZ());
            route.reset(ox, by, oz, level.getSeed());
            buildDepotIfNeeded(level, route);
            SnowyRailsMod.LOGGER.info("Adopted existing Snowy Rails train into 0.7.0 winter route at ({}, {}, {})", ox, by, oz);
        }
        return route;
    }

    public static void tickRoute(ServerLevel level, TrainSavedData train, double shipWorldZ, int tickCounter) {
        if (!train.hasTrain() || level.dimension() != Level.OVERWORLD) {
            return;
        }
        // Throttle streaming checks to twice per second and build at most 1 structure per pulse (smooth FPS!)
        if ((tickCounter % 10) != 0) {
            return;
        }
        RouteSavedData route = ensureInitialized(level, train);
        if (!route.isInitialized()) {
            return;
        }

        buildDepotIfNeeded(level, route);

        double frontZ = shipWorldZ + 30.0;
        streamNearbyFeatures(level, route, train, frontZ, 1);

        // Also gently stream POIs ahead of any player exploring on foot
        for (ServerPlayer sp : level.players()) {
            if (Math.abs(sp.getX() - route.getOriginX()) < 90.0 && Math.abs(sp.getZ() - frontZ) > 90.0) {
                streamNearbyFeatures(level, route, train, sp.getZ(), 1);
                break;
            }
        }

        // Station arrival bronze bell & grim notice
        for (StationSpec st : RouteConstants.STATIONS) {
            if (route.isStationAnnounced(st.number())) {
                continue;
            }
            int sz = st.worldZ(route.getOriginZ());
            if (Math.abs(shipWorldZ - sz) <= RouteConstants.STATION_ANNOUNCE_DIST) {
                route.markStationAnnounced(st.number());
                announceStationArrival(level, st, route.getOriginX(), route.getBedY() + 6, sz);
            }
        }
    }

    private static void buildDepotIfNeeded(ServerLevel level, RouteSavedData route) {
        if (route.isDepotBuilt()) {
            return;
        }
        List<ShelterBox> ruins = new ArrayList<>();
        StationBuilder.buildStartingDepot(level, route.getOriginX(), route.getBedY(), route.getOriginZ(), ruins);
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }
        route.setDepotBuilt(true);
    }

    private static void streamNearbyFeatures(ServerLevel level, RouteSavedData route, TrainSavedData train,
                                             double refZ, int maxBuildsPerCall) {
        int built = 0;
        int ox = route.getOriginX();
        int by = route.getBedY();
        int oz = route.getOriginZ();
        int stage = ProgressionSavedData.get(level).getStageLevel();

        // 1. Major 3-story Khrushchyovka stations (every 5,000 blocks)
        for (StationSpec st : RouteConstants.STATIONS) {
            if (built >= maxBuildsPerCall) return;
            if (route.isStationBuilt(st.number())) continue;
            int sz = st.worldZ(oz);
            if (refZ + RouteConstants.STATION_STREAM_AHEAD >= sz - st.halfLengthZ()
                    && refZ - 140 <= sz + st.halfLengthZ()) {
                buildStationNow(level, route, train, st, false);
                built++;
            }
        }

        // 2. Progression-gated semaphore barriers
        for (GateSpec gate : RouteConstants.GATES) {
            if (built >= maxBuildsPerCall) return;
            if (route.isGateBuilt(gate.number())) continue;
            int gz = gate.worldZ(oz);
            if (refZ + RouteConstants.GATE_STREAM_AHEAD >= gz && refZ - 120 <= gz) {
                ensureTrackSpan(level, train, ox, by, gz - 12, gz + 12, false);
                boolean open = stage >= gate.requiredStage();
                StationBuilder.buildSemaphoreGate(level, ox, by, gz, open);
                route.markGateBuilt(gate.number());
                route.setGateOpen(gate.number(), open);
                built++;
            }
        }

        // 3. Random roadside lootable POIs & distant atmospheric silhouettes
        for (PoiSpec poi : route.getPois()) {
            if (built >= maxBuildsPerCall) return;
            if (route.isPoiBuilt(poi.id())) continue;
            int pz = poi.worldZ(oz);
            if (refZ + RouteConstants.POI_STREAM_AHEAD >= pz && refZ - 120 <= pz) {
                buildPoiNow(level, route, poi);
                built++;
            }
        }
    }

    public static void buildStationNow(ServerLevel level, RouteSavedData route, TrainSavedData train,
                                       StationSpec st, boolean localTrackOnly) {
        if (route.isStationBuilt(st.number())) {
            return;
        }
        int ox = route.getOriginX();
        int by = route.getBedY();
        int sz = st.worldZ(route.getOriginZ());
        int spanStart = sz - st.halfLengthZ() - 18;
        int spanEnd = Math.min(route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET, sz + st.halfLengthZ() + 20);

        ensureTrackSpan(level, train, ox, by, spanStart, spanEnd, localTrackOnly);

        List<ShelterBox> ruins = new ArrayList<>();
        switch (st.number()) {
            case 1 -> StationBuilder.buildStation1Khrushchyovka(level, ox, by, sz, ruins);
            case 2 -> StationBuilder.buildStation2PineBlock(level, ox, by, sz, ruins);
            case 3 -> StationBuilder.buildStation3North7Complex(level, ox, by, sz, ruins);
            case 4 -> StationBuilder.buildStation4HopeDistrict(level, ox, by, sz, ruins);
            default -> {
            }
        }
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }

        // Guarantee pristine steel rails straight through the center corridor
        TrainBuilder.layRailsOnly(level, ox, by, sz - st.halfLengthZ() - 2, sz + st.halfLengthZ() + 2);
        route.markStationBuilt(st.number());
        SnowyRailsMod.LOGGER.info("Built grim post-Soviet Station {} at Z={}", st.number(), sz);
    }

    private static void buildPoiNow(ServerLevel level, RouteSavedData route, PoiSpec poi) {
        if (route.isPoiBuilt(poi.id())) {
            return;
        }
        int ox = route.getOriginX();
        int by = route.getBedY();
        int pz = poi.worldZ(route.getOriginZ());
        List<ShelterBox> ruins = new ArrayList<>();
        StationBuilder.buildRandomPoi(level, ox, by, pz, poi, ruins);
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }
        route.markPoiBuilt(poi.id());
    }

    private static void ensureTrackSpan(ServerLevel level, TrainSavedData train, int ox, int by,
                                        int spanStart, int spanEnd, boolean localTrackOnly) {
        if (localTrackOnly || !train.hasTrain() || spanStart - train.getTrackMaxZ() > 400) {
            // Instant local track pad for command teleports across 5,000-20,000 blocks (no CPU freeze!)
            TrainBuilder.layTrackSegment(level, ox, by, spanStart, spanEnd, true);
            return;
        }
        int start = Math.max(train.getTrackMaxZ() + 1, spanStart);
        if (start <= spanEnd) {
            TrainBuilder.layTrackSegment(level, ox, by, start, spanEnd, true);
            if (spanEnd > train.getTrackMaxZ()) {
                train.setTrackMaxZ(spanEnd);
            }
        }
    }

    @Nullable
    public static GateSpec findBlockingGate(ServerLevel level, double frontZ) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return null;
        }
        int stage = ProgressionSavedData.get(level).getStageLevel();
        for (GateSpec gate : RouteConstants.GATES) {
            if (stage >= gate.requiredStage()) {
                continue;
            }
            int gz = gate.worldZ(route.getOriginZ());
            if (frontZ >= gz - 7.0 && frontZ <= gz + 5.0) {
                return gate;
            }
        }
        return null;
    }

    public static void warnGateLocked(ServerLevel level, GateSpec gate) {
        long now = level.getGameTime();
        if (now - lastGateWarnTick < 60L) {
            return;
        }
        lastGateWarnTick = now;
        ProgressionSavedData prog = ProgressionSavedData.get(level);
        int owned = ProgressionSavedData.countBits(prog.getTierMask(gate.requiredArmorTier()));
        StationSpec target = RouteConstants.getStation(gate.targetStationNumber());
        Component targetName = target != null
                ? Component.translatable(target.nameKey())
                : Component.literal("Station " + gate.targetStationNumber());
        Component msg = Component.translatable(
                "message.snowyrails.gate.locked",
                targetName,
                gate.requiredArmorTier(),
                owned
        ).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(msg, true);
            sp.sendSystemMessage(msg);
        }
    }

    public static double getBufferStopWorldZ(ServerLevel level) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return Double.MAX_VALUE;
        }
        return route.getOriginZ() + RouteConstants.BUFFER_STOP_OFFSET;
    }

    public static void syncAllBuiltGates(ServerLevel level, int newStageLevel, boolean announceOpen) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return;
        }
        int ox = route.getOriginX();
        int by = route.getBedY();
        int oz = route.getOriginZ();

        for (GateSpec gate : RouteConstants.GATES) {
            boolean shouldBeOpen = newStageLevel >= gate.requiredStage();
            if (!route.isGateBuilt(gate.number())) {
                route.setGateOpen(gate.number(), shouldBeOpen);
                continue;
            }
            boolean wasOpen = route.isGateOpen(gate.number());
            if (wasOpen != shouldBeOpen) {
                int gz = gate.worldZ(oz);
                StationBuilder.buildSemaphoreGate(level, ox, by, gz, shouldBeOpen);
                route.setGateOpen(gate.number(), shouldBeOpen);

                if (shouldBeOpen && announceOpen) {
                    StationSpec target = RouteConstants.getStation(gate.targetStationNumber());
                    Component targetName = target != null
                            ? Component.translatable(target.nameKey())
                            : Component.literal("Station " + gate.targetStationNumber());
                    Component msg = Component.translatable("message.snowyrails.gate.opened", targetName)
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                    for (ServerPlayer sp : level.players()) {
                        sp.displayClientMessage(msg, true);
                        sp.sendSystemMessage(msg);
                        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.STATION_BELL.get(), SoundSource.BLOCKS, 0.70F, 1.05F);
                    }
                }
            }
        }
    }

    private static void announceStationArrival(ServerLevel level, StationSpec st, int x, int y, int z) {
        Component msg = st.isFinale()
                ? Component.translatable("message.snowyrails.station.arrive_finale",
                        Component.translatable(st.nameKey())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : Component.translatable("message.snowyrails.station.arrive",
                        st.number(), Component.translatable(st.nameKey())).withStyle(ChatFormatting.GRAY);
        for (ServerPlayer sp : level.players()) {
            sp.displayClientMessage(msg, true);
            sp.sendSystemMessage(msg);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    ModSounds.STATION_BELL.get(), SoundSource.BLOCKS, 0.52F, 0.86F);
        }
    }

    @Nullable
    public static BlockPos forceBuildStation(ServerLevel level, int stationNum) {
        StationSpec st = RouteConstants.getStation(stationNum);
        if (st == null) {
            return null;
        }
        TrainSavedData train = TrainSavedData.get(level);
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            if (train.hasTrain()) {
                route = ensureInitialized(level, train);
            } else {
                route.reset(0, 64, 0, level.getSeed());
            }
        }
        buildStationNow(level, route, train, st, true);
        return new BlockPos(route.getOriginX() + 7, route.getBedY() + 3, st.worldZ(route.getOriginZ()));
    }

    @Nullable
    public static BlockPos forceBuildPoi(ServerLevel level, int poiId) {
        TrainSavedData train = TrainSavedData.get(level);
        RouteSavedData route = ensureInitialized(level, train);
        if (!route.isInitialized()) {
            route.reset(0, 64, 0, level.getSeed());
        }
        List<PoiSpec> pois = route.getPois();
        if (poiId < 0 || poiId >= pois.size()) {
            return null;
        }
        PoiSpec poi = pois.get(poiId);
        int ox = route.getOriginX();
        int by = route.getBedY();
        int pz = poi.worldZ(route.getOriginZ());
        ensureTrackSpan(level, train, ox, by, pz - 40, pz + 40, true);
        buildPoiNow(level, route, poi);
        int landX = ox + (poi.sideX() > 0 ? Math.max(6, poi.sideX() - 4) : Math.min(-6, poi.sideX() + 4));
        return new BlockPos(landX, by + 2, pz);
    }

    public static boolean isZInSpecialZone(ServerLevel level, int worldZ) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        return route.isInitialized()
                && RouteConstants.isSpecialZoneZ(worldZ, route.getOriginZ(), route.getPois(), 6);
    }

    public static boolean isBuiltStationAtZ(ServerLevel level, int worldZ) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return false;
        }
        if (route.isDepotBuilt() && RouteConstants.isNearStartingDepot(worldZ, route.getOriginZ())) {
            return true;
        }
        StationSpec st = RouteConstants.findStationAtZ(worldZ, route.getOriginZ(), 2);
        return st != null && route.isStationBuilt(st.number());
    }

    /**
     * Returns true when the player stands inside an abandoned station or grim roadside POI ruin.
     * Used by {@link com.snowyrails.cold.WarmthDetector} so cold ruins NEVER grant free indoor warmth.
     */
    public static boolean isPlayerInColdRuin(ServerPlayer player, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        return route.isInitialized()
                && route.isInsideAnyColdRuin(player.getX(), player.getY() + 0.5, player.getZ());
    }

    public static void resetRuntimeState() {
        lastGateWarnTick = -1000L;
    }
}
