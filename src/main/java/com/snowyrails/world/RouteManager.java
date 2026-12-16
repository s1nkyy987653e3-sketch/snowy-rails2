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
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates lazy streaming of the lootless Starting Depot, 4 distant/campaign stations
 * spaced 5,000 blocks apart, progression semaphore barriers, all 4 distant POI structure types
 * (ruined houses, inhabited warm survivor homes, lone 3-story Khrushchyovkas, ruined 3–4 block cities),
 * arrival bells, automatic setup for the independent "Snowy Rails" flat world preset,
 * and cold-ruin / warm-shelter warmth checks.
 */
public final class RouteManager {
    private static long lastGateWarnTick = -1000L;

    private RouteManager() {
    }

    /**
     * Configures a brand-new "Snowy Rails (Flat Winter)" world on first load:
     * natural day/night cycle and permanent thunder-snow, disabled vanilla mob/weather cycles, default spawn
     * next to the locomotive, and auto-spawns the train at {@code (0, GROUND_Y, 0)}.
     *
     * @return true if this call just initialized a fresh flat world for the very first time
     */
    public static boolean bootstrapFlatWorldIfNeeded(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !SnowyPlainsChunkGenerator.isSnowyRailsWorld(level)) {
            return false;
        }
        // This must run on every startup, including saves configured by older versions.
        maintainWinterWeather(level);
        RouteSavedData route = RouteSavedData.get(level);
        route.enableDayNightCycle(level);
        if (route.isFlatWorldConfigured()) {
            return false;
        }
        route.setFlatWorldConfigured(true);

        // Keep ordinary time progression, while disabling vanilla mob spawning.
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(true, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());
        // Do not reset the world clock on creation or reload.

        int groundY = SnowyPlainsChunkGenerator.GROUND_Y;
        level.setDefaultSpawnPos(new BlockPos(StartingMansion.SPAWN_X, groundY + 1, -1), 90.0F);

        TrainSavedData train = TrainSavedData.get(level);
        if (!train.hasTrain()) {
            TrainBuilder.spawnTrain(level, 0, groundY, 0);
            SnowyRailsMod.LOGGER.info("Auto-spawned Snowy Rails train in custom flat winter world at (0, {}, 0)", groundY);
        }
        return true;
    }

    /** Keep thunder active in the custom winter preset, including old saves and after /weather clear. */
    public static void maintainWinterWeather(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !SnowyPlainsChunkGenerator.isSnowyRailsWorld(level)) return;
        applyPermanentBlizzard(level);
    }

    // Package-visible for a headless test of the real vanilla weather flags and gamerule.
    static void applyPermanentBlizzard(ServerLevel level) {
        GameRules rules = level.getGameRules();
        if (rules.getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        }
        if (!level.getLevelData().isRaining() || !level.getLevelData().isThundering()) {
            // Equivalent to /weather thunder; with the weather cycle off, this does not expire.
            // Vanilla interpolates and synchronizes rain/thunder strength on subsequent ticks.
            level.setWeatherParameters(0, 1_000_000, true, true);
        }
    }

    public static void initForNewTrain(ServerLevel level, int originX, int bedY, int originZ) {
        boolean flat = SnowyPlainsChunkGenerator.isSnowyRailsWorld(level);
        int fixedY = flat ? SnowyPlainsChunkGenerator.GROUND_Y : bedY;
        RouteSavedData route = RouteSavedData.get(level);
        route.reset(originX, fixedY, originZ, level.getSeed(), flat);
        buildDepotIfNeeded(level, route);
        streamNearbyFeatures(level, route, TrainSavedData.get(level), originZ + 30.0, 2);
    }

    public static RouteSavedData ensureInitialized(ServerLevel level, TrainSavedData train) {
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized() && train.hasTrain()) {
            boolean flat = SnowyPlainsChunkGenerator.isSnowyRailsWorld(level);
            int ox = train.getTrackOriginX();
            int by = flat ? SnowyPlainsChunkGenerator.GROUND_Y : train.getTrackBedY();
            int oz = (int) Math.round(train.getLastShipWorldZ());
            route.reset(ox, by, oz, level.getSeed(), flat);
            buildDepotIfNeeded(level, route);
            SnowyRailsMod.LOGGER.info("Adopted existing Snowy Rails train into 0.9.0 route at ({}, {}, {}, flat={})", ox, by, oz, flat);
        }
        return route;
    }

    public static void tickRoute(ServerLevel level, TrainSavedData train, double shipWorldZ, int tickCounter) {
        if (!train.hasTrain() || level.dimension() != Level.OVERWORLD) {
            return;
        }
        // City migration is a small column budget, not a whole structure per pulse.
        if ((tickCounter % 2) == 0) {
            RouteSavedData sceneryRoute = RouteSavedData.get(level);
            if (sceneryRoute.isInitialized()) DepotApproachRetrofit.applyNear(level, sceneryRoute, shipWorldZ);
        }
        // Throttle streaming checks to twice per second, building at most 1 structure per pulse
        if ((tickCounter % 10) != 0) {
            return;
        }
        RouteSavedData route = ensureInitialized(level, train);
        if (!route.isInitialized()) {
            return;
        }

        buildDepotIfNeeded(level, route);
        // 0.14.0: put the dining-car TV into a train that was built before it existed.
        // Only loaded chunks and the untouched kitchen wall panel are involved.
        if (train.needsTvRetrofit()) {
            com.snowyrails.train.TrainTvRetrofit.apply(level, train);
        }
        // The yeti encounter is built lazily around station 3→4 and never force-loads its chunks.
        YetiEncounter.ensureEncounter(level, route);
        YetiEncounter.tick(level, route);
        NorthernDepot.tick(level, route, shipWorldZ);
        StationTraders.tick(level,route);
        StationPopulation.tick(level,route);
        StartingMansion.tick(level,route);
        StructureWildlife.tick(level,route);
        TreeCrownRepair.tick(level);
        StationTwoVillage.tick(level,route);
        TelevisionTower.tick(level, route);
        if (route.needsPowerLineRetrofit() && !level.players().isEmpty()) {
            retrofitLoadedPowerLine(level, route, shipWorldZ);
        }

        double frontZ = shipWorldZ + 30.0;
        streamNearbyFeatures(level, route, train, frontZ, 1);

        // Also gently stream POIs ahead of any player hiking far off the train on foot
        for (ServerPlayer sp : level.players()) {
            if (Math.abs(sp.getX() - route.getOriginX()) < 140.0 && Math.abs(sp.getZ() - frontZ) > 85.0) {
                streamNearbyFeatures(level, route, train, sp.getZ(), 1);
                break;
            }
        }

        // Fix holes already saved by older POI builders, and protect the loaded line
        // around the train and players without generating distant chunks.
        repairRailsNear(level, route, train, frontZ);
        int beaconBudget = route.isFlatWorld() ? retrofitRoofBeaconsNear(level, route, frontZ, 2) : 0;
        StationOneWallRetrofit.applyNear(level, route, frontZ);
        StationThreeRoadRetrofit.applyNear(level, route, frontZ);
        StationThreeLampRetrofit.applyNear(level, route, frontZ);
        for (ServerPlayer sp : level.players()) {
            if (Math.abs(sp.getX() - route.getOriginX()) < 140.0) {
                repairRailsNear(level, route, train, sp.getZ());
                if (beaconBudget > 0) beaconBudget = retrofitRoofBeaconsNear(level, route, sp.getZ(), beaconBudget);
                StationOneWallRetrofit.applyNear(level, route, sp.getZ());
                StationThreeRoadRetrofit.applyNear(level, route, sp.getZ());
                StationThreeLampRetrofit.applyNear(level, route, sp.getZ());
            }
        }

        // Station arrival bronze bell & subtle notice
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

    /** Upgrade already-built preset roofs only once and only after their chunks load. */
    static int retrofitRoofBeaconsNear(ServerLevel level, RouteSavedData route, double anchorZ, int budget) {
        if (!route.isFlatWorld() || budget <= 0) return budget;
        for (StationSpec st : RouteConstants.STATIONS) {
            if (budget <= 0) return budget;
            if (!route.isStationBuilt(st.number()) || route.isBeaconStationChecked(st.number())
                    || Math.abs(st.worldZ(route.getOriginZ()) - anchorZ) > 160.0) continue;
            if (RoofBeaconRetrofit.restoreStationIfLoaded(level, route, st.number())) {
                route.markBeaconStationChecked(st.number());
                budget--;
            }
        }
        for (PoiSpec poi : route.getPois()) {
            if (budget <= 0) break;
            if (DepotApproachLayout.ruinFree(poi.sideX(), poi.zOffset())) continue;
            if (!route.isPoiBuilt(poi.id()) || route.isBeaconPoiChecked(poi.id())
                    || Math.abs(poi.worldZ(route.getOriginZ()) - anchorZ) > 160.0) continue;
            if (RoofBeaconRetrofit.restorePoiIfLoaded(level, route, poi)) {
                route.markBeaconPoiChecked(poi.id());
                budget--;
            }
        }
        return budget;
    }

    // Package-visible so integration tests can check route bounds and the static train.
    static void repairRailsNear(ServerLevel level, RouteSavedData route, TrainSavedData train, double anchorZ) {
        int first = Math.max(train.getTrackMinZ(), route.getOriginZ() - 41); // behind this is the starting buffer stop
        int last = Math.min(train.getTrackMaxZ(), route.getOriginZ() + RouteConstants.BUFFER_STOP_OFFSET - 1);
        // The independent preset generates its main railway in chunks even before the
        // ahead-of-train streamer has reached them (also when players explore on foot).
        if (route.isFlatWorld() && route.getOriginX() == 0 && route.getOriginZ() == 0
                && route.getBedY() == SnowyPlainsChunkGenerator.GROUND_Y) {
            last = RouteConstants.BUFFER_STOP_OFFSET - 1;
        }
        int center = (int) Math.floor(anchorZ);
        int start = Math.max(first, center - 96);
        int end = Math.min(last, center + 128);
        if (start > end) return;
        int ox = train.getTrackOriginX(), by = train.getTrackBedY();
        if (!train.isVsAssembled()) {
            // Static fallback trains are real world blocks, not shipyard blocks. Never
            // add rails inside their assembly footprint, even in apparently empty cells.
            TrainBuilder.repairLoadedRails(level, ox, by, start, Math.min(end, train.getShipMinZ() - 1));
            TrainBuilder.repairLoadedRails(level, ox, by, Math.max(start, train.getShipMaxZ() + 1), end);
        } else {
            TrainBuilder.repairLoadedRails(level, ox, by, start, end);
        }
    }

    /**
     * Upgrade old saves a couple of already-loaded chunks at a time. Never force-load the
     * entire 20 km route, and never repeatedly replace a player's later modifications.
     */
    private static void retrofitLoadedPowerLine(ServerLevel level, RouteSavedData route, double trainZ) {
        int budget = restorePowerChunksNear(level, route, (int) Math.floor(trainZ), 2);
        if (budget <= 0) return;
        for (ServerPlayer player : level.players()) {
            if (Math.abs(player.getX() - route.getOriginX()) > 140.0) continue;
            budget = restorePowerChunksNear(level, route, (int) Math.floor(player.getZ()), budget);
            if (budget <= 0) break;
        }
    }

    // Package-visible so the headless integration test can verify the loaded-chunk budget.
    static int restorePowerChunksNear(ServerLevel level, RouteSavedData route, int anchorZ, int budget) {
        int center = Math.floorDiv(anchorZ, 16);
        int lineX = route.getOriginX() + RouteConstants.POWER_LINE_X;
        int westChunk = Math.floorDiv(lineX - 3, 16);
        int eastChunk = Math.floorDiv(lineX + 3, 16);
        int firstZ = route.getOriginZ() + RouteConstants.POWER_LINE_START_Z;
        int finalZ = route.getOriginZ() + RouteConstants.POWER_LINE_END_Z;
        for (int i = 0; i <= 14 && budget > 0; i++) {
            int offset = i == 0 ? 0 : ((i + 1) / 2) * ((i & 1) == 1 ? 1 : -1);
            int chunkZ = center + offset;
            int z0 = chunkZ * 16;
            int z1 = z0 + 15;
            if (z1 < firstZ || z0 > finalZ || route.isPowerChunkRestored(chunkZ)) continue;
            // hasChunk only checks the holder/ticket level; its FULL future can still be
            // pending. getChunkNow avoids waiting for or loading those chunks during retrofit.
            if (level.getChunkSource().getChunkNow(westChunk, chunkZ) == null
                    || level.getChunkSource().getChunkNow(eastChunk, chunkZ) == null) continue;
            if (z0 <= finalZ && z1 >= finalZ && route.isStationBuilt(4)) {
                StationBuilder.restoreDepotPowerIntake(level, route.getOriginX(), route.getBedY(),
                        route.getOriginZ() + 20000);
            }
            SnowyPlainsChunkGenerator.placePowerLineSpan(level, route.getOriginX(), route.getBedY(),
                    route.getOriginZ(), z0, z1);
            route.markPowerChunkRestored(chunkZ);
            budget--;
        }
        return budget;
    }

    private static void buildDepotIfNeeded(ServerLevel level, RouteSavedData route) {
        if (route.isDepotBuilt()) {
            return;
        }
        List<ShelterBox> ruins = new ArrayList<>();
        if (route.isFlatWorld()) {
            StationBuilder.buildFlatStartingPad(level, route.getOriginX(), route.getBedY(), route.getOriginZ());
        } else {
            StationBuilder.buildStartingDepot(level, route.getOriginX(), route.getBedY(), route.getOriginZ(), ruins);
        }
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, route.getOriginX(), route.getBedY(), route.getOriginZ(),
                route.getOriginZ() - 32, route.getOriginZ() + 32);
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

        // 3. Distant explorable POIs (all 4 structure types)
        for (PoiSpec poi : route.getPois()) {
            if (built >= maxBuildsPerCall) return;
            if (route.isPoiBuilt(poi.id())) continue;
            int pz = poi.worldZ(oz);
            if (refZ + RouteConstants.POI_STREAM_AHEAD >= pz - poi.clearHalfZ()
                    && refZ - 130 <= pz + poi.clearHalfZ()) {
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
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        int sz = st.worldZ(route.getOriginZ());
        int spanStart = sz - st.halfLengthZ() - 18;
        int spanEnd = Math.min(route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET, sz + st.halfLengthZ() + 20);

        ensureTrackSpan(level, train, ox, by, spanStart, spanEnd, localTrackOnly);

        List<ShelterBox> ruins = new ArrayList<>();
        List<ShelterBox> warm = new ArrayList<>();
        StationBuilder.buildCampaignStation(level, ox, by, sz, st.number(), ruins, warm);
        // Station clear-air boxes overlap the west-side cables. Restore them only after the
        // buildings are complete; the Depot's intake gantry terminates the final span.
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, ox, by, route.getOriginZ(), spanStart, spanEnd);
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }
        for (ShelterBox b : warm) {
            route.addWarmShelter(b);
        }

        int railStart = sz - st.halfLengthZ() - 2;
        int railEnd = st.isFinale()
                ? Math.min(sz + st.halfLengthZ(), route.getOriginZ() + RouteConstants.BUFFER_STOP_OFFSET - 1)
                : sz + st.halfLengthZ() + 2;
        TrainBuilder.layRailsOnly(level, ox, by, railStart, railEnd);
        route.markStationBuilt(st.number());
        StationTraders.ensure(level,route,st.number());
        route.markBeaconStationChecked(st.number()); // this builder already placed its roof markers
        if (st.number() == 1) route.markStationOneWallsChecked(); // new walls do not need the legacy upgrade
        if (st.number() == 3) {
            route.markStationThreeRoadsChecked(); // already built with modelled fixtures
            route.markStationThreeLampsChecked();
        }
        SnowyRailsMod.LOGGER.info("Built Snowy Rails 0.10.0 Station {} at Z={} (flat={}, warmZones={})",
                st.number(), sz, route.isFlatWorld(), warm.size());
    }

    private static void buildPoiNow(ServerLevel level, RouteSavedData route, PoiSpec poi) {
        if (route.isPoiBuilt(poi.id())) {
            return;
        }
        // Keep the lived-in terminal and its approaches free of ALL procedural POIs.
        // IDs remain stable for old saves; suppressed entries are simply marked handled.
        if (DepotApproachLayout.ruinOverlaps(poi.sideX()-poi.depthOutwardX()-8,
                poi.sideX()+poi.depthOutwardX()+8,poi.zOffset()-poi.clearHalfZ()-8,
                poi.zOffset()+poi.clearHalfZ()+8)) {
            route.markPoiBuilt(poi.id());
            route.markBeaconPoiChecked(poi.id());
            return;
        }
        int ox = route.getOriginX();
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        int pz = poi.worldZ(route.getOriginZ());

        // Strict ZERO-structures-in-Forest guarantee (both flat custom worlds & classic vanilla worlds!)
        if (route.isFlatWorld()) {
            boolean valid = route.isLegacyPoiLayout()
                    ? RouteConstants.isLegacyPlainsAreaForPoi(level.getSeed(), poi.sideX(), poi.zOffset(),
                            poi.clearHalfZ(), poi.depthOutwardX())
                    : RouteConstants.isPlainsAreaForPoi(level.getSeed(), poi.sideX(), poi.zOffset(),
                            poi.clearHalfZ(), poi.depthOutwardX());
            if (!valid) {
                route.markPoiBuilt(poi.id());
                route.markBeaconPoiChecked(poi.id());
                return;
            }
        } else if (isClassicForestAt(level, ox + poi.sideX(), by, pz)) {
            route.markPoiBuilt(poi.id());
            route.markBeaconPoiChecked(poi.id());
            return;
        }

        List<ShelterBox> ruins = new ArrayList<>();
        List<ShelterBox> warm = new ArrayList<>();
        StationBuilder.buildRandomPoi(level, ox, by, pz, poi, route.isFlatWorld(), ruins, warm);
        if (poi.sideX() < 0 && Math.abs(poi.sideX()) <= 22) {
            SnowyPlainsChunkGenerator.placePowerLineSpan(level, ox, by, route.getOriginZ(),
                    pz - poi.clearHalfZ() - 6, pz + poi.clearHalfZ() + 6);
        }
        for (ShelterBox b : ruins) {
            route.addColdRuin(b);
        }
        for (ShelterBox b : warm) {
            route.addWarmShelter(b);
        }
        route.markPoiBuilt(poi.id());
        route.markBeaconPoiChecked(poi.id()); // new buildings receive markers during construction
    }

    private static boolean isClassicForestAt(ServerLevel level, int wx, int wy, int wz) {
        Holder<Biome> biome = level.getBiome(new BlockPos(wx, wy, wz));
        return biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE);
    }

    private static void ensureTrackSpan(ServerLevel level, TrainSavedData train, int ox, int by,
                                        int spanStart, int spanEnd, boolean localTrackOnly) {
        if (localTrackOnly || !train.hasTrain() || spanStart - train.getTrackMaxZ() > 400) {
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
        return findBlockingGate(level,frontZ,frontZ);
    }

    /** Includes a tick which crosses the approach boundary, not only its starting position. */
    public static GateSpec findBlockingGate(ServerLevel level,double frontZ,double nextFrontZ) {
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
            if (com.snowyrails.train.TrainTravelLimits.intersects(frontZ,nextFrontZ,gz-7.0,gz+5.0)) {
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
                // Leave unloaded gates pending; the loaded-only reconciler finishes on approach.
                if(!SemaphoreGateState.applyLoaded(level,ox,by,gz,shouldBeOpen))continue;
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

    /** PA coverage includes all station buildings; notify packets do not attenuate through distance. */
    public static boolean isWithinStationAnnouncement(double px,double py,double pz,int x,int y,int z) {
        return Math.abs(px-x)<=192&&Math.abs(pz-z)<=160&&Math.abs(py-y)<=100;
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
            if(isWithinStationAnnouncement(sp.getX(),sp.getY(),sp.getZ(),x,y,z))
                sp.playNotifySound(ModSounds.STATION_BELL.get(),SoundSource.BLOCKS,0.85F,0.86F);
        }
    }

    @Nullable
    public static BlockPos forceBuildStation(ServerLevel level, int stationNum) {
        StationSpec st = RouteConstants.getStation(stationNum);
        if (st == null) {
            return null;
        }
        boolean flat = SnowyPlainsChunkGenerator.isSnowyRailsWorld(level);
        TrainSavedData train = TrainSavedData.get(level);
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            if (train.hasTrain()) {
                route = ensureInitialized(level, train);
            } else {
                route.reset(0, flat ? SnowyPlainsChunkGenerator.GROUND_Y : 64, 0, level.getSeed(), flat);
            }
        }
        buildStationNow(level, route, train, st, true);
        int sz = st.worldZ(route.getOriginZ());
        int landX = switch (stationNum) {
            case 3 -> route.getOriginX() + 10;
            default -> route.getOriginX() + 7;
        };
        int landZ = switch (stationNum) {
            case 1 -> sz + 2; // Avoid the campfire at z=0 in the pre-0.12 station.
            case 3 -> sz - 25; // Right beside the North asphalt level crossing & traffic lights
            case 4 -> sz - 12; // Inside the warm covered Safe Depot near campfires & traders
            default -> sz;
        };
        // Station 1 has had multiple platform heights. Sample the actual surface
        // so a teleport does not put the player inside either a new raised platform
        // or the ground of a station built by an older version.
        int landY = stationNum == 1
                ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, landX, landZ)
                : route.getBedY() + (stationNum == 4 ? 3 : 1);
        return new BlockPos(landX, landY, landZ);
    }

    @Nullable
    public static BlockPos forceBuildPoi(ServerLevel level, int poiId) {
        boolean flat = SnowyPlainsChunkGenerator.isSnowyRailsWorld(level);
        TrainSavedData train = TrainSavedData.get(level);
        RouteSavedData route = ensureInitialized(level, train);
        if (!route.isInitialized()) {
            route.reset(0, flat ? SnowyPlainsChunkGenerator.GROUND_Y : 64, 0, level.getSeed(), flat);
        }
        List<PoiSpec> pois = route.getPois();
        if (poiId < 0 || poiId >= pois.size()) {
            return null;
        }
        PoiSpec poi = pois.get(poiId);
        if (DepotApproachLayout.ruinOverlaps(poi.sideX()-poi.depthOutwardX()-8,
                poi.sideX()+poi.depthOutwardX()+8,poi.zOffset()-poi.clearHalfZ()-8,
                poi.zOffset()+poi.clearHalfZ()+8)) return null;
        int ox = route.getOriginX();
        int by = route.isFlatWorld() ? SnowyPlainsChunkGenerator.GROUND_Y : route.getBedY();
        int pz = poi.worldZ(route.getOriginZ());
        ensureTrackSpan(level, train, ox, by, pz - 32, pz + 32, true);
        buildPoiNow(level, route, poi);
        int sign = poi.sideX() >= 0 ? 1 : -1;
        int landX = ox + poi.sideX() - sign * 5;
        int landY = route.isFlatWorld() ? by + 1 : by + 2;
        return new BlockPos(landX, landY, pz);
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
     * Returns true when inside an abandoned cold ruin (never grants free indoor warmth).
     */
    public static boolean isPlayerInColdRuin(ServerPlayer player, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        return route.isInitialized()
                && route.isInsideAnyColdRuin(player.getX(), player.getY() + 0.5, player.getZ());
    }

    /**
     * Returns true when inside an intact, warm, inhabited peaceful survivor house.
     */
    public static boolean isPlayerInWarmShelter(ServerPlayer player, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        RouteSavedData route = RouteSavedData.get(level);
        return route.isInitialized()
                && route.isInsideAnyWarmShelter(player.getX(), player.getY() + 0.5, player.getZ());
    }

    public static void resetRuntimeState() {
        lastGateWarnTick = -1000L;
    }
}
