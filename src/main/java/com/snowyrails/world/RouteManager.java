package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.train.TrainBuilder;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.world.RouteConstants.GateSpec;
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
 * Orchestrates lazy lag-free streaming generation of the cozy winter railway world:
 * Starting Depot, 3 progression-gated stations, 1 finale camp teaser ("Надежда"),
 * 3 animated openable railway semaphore gates, 8 charming roadside vignettes,
 * station arrival bells, and guaranteed cozy warm shelter zones.
 */
public final class RouteManager {
    private static long lastGateWarnTick = -200L;

    private RouteManager() {
    }

    /**
     * Called when a brand new train is spawned at (originX, bedY, originZ).
     */
    public static void initForNewTrain(ServerLevel level, int originX, int bedY, int originZ) {
        RouteSavedData route = RouteSavedData.get(level);
        route.reset(originX, bedY, originZ);

        // Immediately build the cozy starting boarding platform beside the newly spawned train
        StationBuilder.buildStartingDepot(level, originX, bedY, originZ);
        route.setDepotBuilt(true);

        // Pre-build the very first nearby roadside vignette if already inside track bounds
        TrainSavedData train = TrainSavedData.get(level);
        streamAhead(level, route, train, originZ + 30.0);
        SnowyRailsMod.LOGGER.info("Initialized Snowy Rails winter route anchored at ({}, {}, {})", originX, bedY, originZ);
    }

    /**
     * Automatically adopts an existing 0.5.x world's train without requiring a rebuild.
     */
    public static RouteSavedData ensureInitialized(ServerLevel level, TrainSavedData train) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized() && train.hasTrain()) {
            int anchorZ = (int) Math.round(train.getLastShipWorldZ());
            route.reset(train.getTrackOriginX(), train.getTrackBedY(), anchorZ);
            route.setDepotBuilt(true); // Don't overwrite blocks right next to an already parked train
            SnowyRailsMod.LOGGER.info("Adopted existing train into winter route anchored at Z={}", anchorZ);
        }
        return route;
    }

    /**
     * Per-tick hook invoked by TrainManager on the Overworld server thread.
     */
    public static void tickRoute(ServerLevel level, TrainSavedData train, double shipWorldZ, int tickCounter) {
        if (level.dimension() != Level.OVERWORLD || !train.hasTrain()) {
            return;
        }
        RouteSavedData route = ensureInitialized(level, train);
        if (!route.isInitialized()) {
            return;
        }

        // Stream structures lazily ahead of the locomotive (check every 10 ticks to keep CPU negligible)
        if (tickCounter % 10 == 0) {
            streamAhead(level, route, train, shipWorldZ + 30.0);
            checkStationArrivals(level, route, shipWorldZ);
        }

        // Keep Overworld gently free of harsh thunderstorms so the vibe stays cozy & wintery
        if (tickCounter % 200 == 0 && level.isThundering()) {
            level.setWeatherParameters(0, 6000, route.isSnowfallEnabled(), false);
        }
    }

    private static void streamAhead(ServerLevel level, RouteSavedData route, TrainSavedData train, double frontZ) {
        int ox = route.getOriginX();
        int by = route.getBedY();
        int oz = route.getOriginZ();
        int stage = ProgressionSavedData.get(level).getStageLevel();

        // 1. Roadside vignettes (build at most ONE per stream call for smooth zero-stutter cruising)
        for (int i = 0; i < RouteConstants.VIGNETTE_OFFSETS.length; i++) {
            if (!route.isVignetteBuilt(i)) {
                int vz = oz + RouteConstants.VIGNETTE_OFFSETS[i];
                if (frontZ + RouteConstants.VIGNETTE_STREAM_AHEAD >= vz) {
                    ensureTrackCovers(level, train, ox, by, vz + 16);
                    List<ShelterBox> boxes = new ArrayList<>();
                    StationBuilder.buildRoadsideVignette(level, ox, by, vz, i, boxes);
                    boxes.forEach(route::addShelter);
                    route.markVignetteBuilt(i);
                    return;
                }
            }
        }

        // 2. Semaphore progression gates
        for (GateSpec gate : RouteConstants.GATES) {
            if (!route.isGateBuilt(gate.number())) {
                int gz = gate.worldZ(oz);
                if (frontZ + RouteConstants.GATE_STREAM_AHEAD >= gz) {
                    ensureTrackCovers(level, train, ox, by, gz + 12);
                    boolean open = stage >= gate.requiredStage();
                    StationBuilder.buildSemaphoreGate(level, ox, by, gz, open);
                    route.markGateBuilt(gate.number());
                    route.setGateOpen(gate.number(), open);
                    return;
                }
            }
        }

        // 3. Major stations (1, 2, 3, and Finale Camp "Надежда")
        for (StationSpec st : RouteConstants.STATIONS) {
            if (!route.isStationBuilt(st.number())) {
                int sz = st.worldZ(oz);
                if (frontZ + RouteConstants.STATION_STREAM_AHEAD >= sz) {
                    buildStationNow(level, route, train, st);
                    return;
                }
            }
        }
    }

    private static void ensureTrackCovers(ServerLevel level, TrainSavedData train, int ox, int by, int neededMaxZ) {
        RouteSavedData route = RouteSavedData.get(level);
        int cap = route.isInitialized() ? route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET : neededMaxZ;
        int target = Math.min(neededMaxZ, cap);
        if (target > train.getTrackMaxZ()) {
            int start = train.getTrackMaxZ() + 1;
            TrainBuilder.layTrackSegment(level, ox, by, start, target, true);
            train.setTrackMaxZ(target);
        }
    }

    public static void buildStationNow(ServerLevel level, RouteSavedData route, TrainSavedData train, StationSpec st) {
        if (route.isStationBuilt(st.number())) {
            return;
        }
        int ox = route.getOriginX();
        int by = route.getBedY();
        int sz = st.worldZ(route.getOriginZ());
        int spanEnd = sz + st.halfLengthZ() + 8;
        if (st.isFinale()) {
            spanEnd = Math.max(spanEnd, route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET);
        }

        // First lay clean rails right through the station footprint (skipping stray side lamp posts)
        int trackStart = sz - st.halfLengthZ() - 4;
        TrainBuilder.layTrackSegment(level, ox, by, trackStart, spanEnd, true);
        if (spanEnd > train.getTrackMaxZ()) {
            // Note: don't blindly overwrite gap between train and station if teleported directly;
            // only advance trackMaxZ if contiguous!
            if (trackStart <= train.getTrackMaxZ() + 4) {
                train.setTrackMaxZ(spanEnd);
            }
        }

        List<ShelterBox> shelters = new ArrayList<>();
        switch (st.number()) {
            case 1 -> StationBuilder.buildStation1BirchHalt(level, ox, by, sz, shelters);
            case 2 -> StationBuilder.buildStation2PineJunction(level, ox, by, sz, shelters);
            case 3 -> StationBuilder.buildStation3PolarObservatory(level, ox, by, sz, shelters);
            case 4 -> StationBuilder.buildStation4HopeCamp(level, ox, by, sz, shelters);
            default -> {
            }
        }
        shelters.forEach(route::addShelter);
        route.markStationBuilt(st.number());

        // Restore crisp continuous rails right down the centerline
        int railEnd = st.isFinale() ? route.getOriginZ() + RouteConstants.BUFFER_STOP_OFFSET - 1 : sz + st.halfLengthZ() + 4;
        TrainBuilder.layRailsOnly(level, ox, by, sz - st.halfLengthZ() - 4, railEnd);
        SnowyRailsMod.LOGGER.info("Built Station {} at ({}, {}, {}) with {} cozy shelters",
                st.number(), ox, by, sz, shelters.size());
    }

    /**
     * Checks if the locomotive nose is approaching a locked progression semaphore gate.
     * Returns the blocking {@link GateSpec} if the train should gently brake now, else null.
     */
    @Nullable
    public static GateSpec findBlockingGate(ServerLevel level, double frontZ) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return null;
        }
        int stage = ProgressionSavedData.get(level).getStageLevel();
        int oz = route.getOriginZ();
        for (GateSpec gate : RouteConstants.GATES) {
            if (stage < gate.requiredStage()) {
                double gz = gate.worldZ(oz);
                if (frontZ >= gz - 4.5 && frontZ <= gz + 12.0) {
                    // Ensure gate visuals exist physically if somehow reached fast
                    if (!route.isGateBuilt(gate.number())) {
                        StationBuilder.buildSemaphoreGate(level, route.getOriginX(), route.getBedY(), (int) gz, false);
                        route.markGateBuilt(gate.number());
                        route.setGateOpen(gate.number(), false);
                    }
                    return gate;
                }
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

    /**
     * Maximum forward Z the train nose is allowed to reach (cozy buffer-stop at Camp "Надежда").
     */
    public static double getBufferStopWorldZ(ServerLevel level) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return Double.MAX_VALUE;
        }
        return route.getOriginZ() + RouteConstants.BUFFER_STOP_OFFSET;
    }

    /**
     * Called when team progression advances (or via /snowyrails progression set/reset).
     * Physically raises/lowers every already-built semaphore gate and switches signal lanterns red <-> green!
     */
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
            boolean wasOpen = route.isGateOpen(gate.number());
            if (route.isGateBuilt(gate.number()) && shouldBeOpen != wasOpen) {
                StationBuilder.buildSemaphoreGate(level, ox, by, gate.worldZ(oz), shouldBeOpen);
                route.setGateOpen(gate.number(), shouldBeOpen);
                if (shouldBeOpen && announceOpen) {
                    StationSpec target = RouteConstants.getStation(gate.targetStationNumber());
                    Component targetName = target != null
                            ? Component.translatable(target.nameKey())
                            : Component.literal("Station " + gate.targetStationNumber());
                    Component msg = Component.translatable("message.snowyrails.gate.opened", targetName)
                            .withStyle(ChatFormatting.GREEN);
                    for (ServerPlayer sp : level.players()) {
                        sp.sendSystemMessage(msg);
                        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                ModSounds.STATION_BELL.get(), SoundSource.BLOCKS, 0.55F, 1.08F);
                    }
                }
            }
        }
    }

    private static void checkStationArrivals(ServerLevel level, RouteSavedData route, double shipWorldZ) {
        int oz = route.getOriginZ();
        for (StationSpec st : RouteConstants.STATIONS) {
            if (route.isStationAnnounced(st.number())) {
                continue;
            }
            double dist = Math.abs(shipWorldZ - st.worldZ(oz));
            if (dist <= RouteConstants.STATION_ANNOUNCE_DIST) {
                route.markStationAnnounced(st.number());
                Component banner = st.isFinale()
                        ? Component.translatable("message.snowyrails.station.arrive_finale",
                                Component.translatable(st.nameKey())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        : Component.translatable("message.snowyrails.station.arrive",
                                st.number(), Component.translatable(st.nameKey())).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer sp : level.players()) {
                    sp.displayClientMessage(banner, true);
                    sp.sendSystemMessage(banner);
                    sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                            ModSounds.STATION_BELL.get(), SoundSource.BLOCKS, 0.72F, 1.0F);
                }
            }
        }
    }

    /**
     * Forces full construction of the given station (1..4) and returns its safe boarding platform BlockPos.
     */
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
                route.reset(0, 64, 0);
            }
        }
        buildStationNow(level, route, train, st);
        return new BlockPos(route.getOriginX() + 7, route.getBedY() + 3, st.worldZ(route.getOriginZ()));
    }

    /**
     * Used by {@link TrainBuilder#layTrackSegment} to avoid placing stray side lamps inside station platforms.
     */
    public static boolean isZInSpecialZone(ServerLevel level, int worldZ) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        return route.isInitialized() && RouteConstants.isSpecialZoneZ(worldZ, route.getOriginZ(), 4);
    }

    /**
     * Used by {@link TrainBuilder#layTrackSegment} so re-laying track never overwrites a built platform edge.
     */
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
     * Checks whether the player is currently standing inside a heated station refuge cabin.
     */
    public static boolean isPlayerInStationShelter(ServerPlayer player, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return false;
        }
        return route.isInsideAnyShelter(player.getX(), player.getY() + 0.5, player.getZ());
    }

    public static void resetRuntimeState() {
        lastGateWarnTick = -200L;
    }
}
