package com.snowyrails.train;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.FlickeringLampBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.entity.TrainCatEntity;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.SyncTrainDataS2CPacket;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteManager;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3d;

/**
 * Server-side controller for the 4-wagon Snowy Rails train:
 * - Throttle/brake acceleration & coal consumption
 * - Valkyrien Skies 2 smooth physics driving along the straight railway track
 * - Cozy "inside train" warmth aura across all 4 wagons
 * - Sleeping black cat sofa tethering
 * - Smokestack steam puffs, locomotive chug ambiance, and automatic test-track extension
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrainManager {
    private static int tickCounter = 0;
    private static Object stoppedShip;
    private static ServerLevel stoppedLevel;
    private static long stoppedShipId=-1L;
    private static long lastDriveFailureWarning;

    // Gentle, cozy railway power-line dips (brief soft dim from light 15 -> 11, never dark or spooky)
    private static final boolean[][] FLICKER_PATTERNS = {
            {false, false, true},
            {false, false, false, true},
            {false, true, true, false, true},
            {false, false, true, true}
    };
    private static final int[] lampCooldown = new int[TrainConstants.FLICKER_LAMPS.length];
    private static final int[] lampPatternIdx = new int[TrainConstants.FLICKER_LAMPS.length];
    private static final int[] lampStepIdx = new int[TrainConstants.FLICKER_LAMPS.length];
    private static int globalLampSoundCooldown = 140;
    private static boolean lampsInitialized = false;
    private static int railClackCooldown = 0;
    private static int railRollCooldown = 0;
    private static int railChugCooldown = 0;



    private TrainManager() {
    }

    /** Volatile schedules only; never touch TrainSavedData, route milestones or player builds. */
    public static void resetRuntimeState() {
        tickCounter=0;forgetStoppedShip();lastDriveFailureWarning=0;
        java.util.Arrays.fill(lampCooldown,0);
        java.util.Arrays.fill(lampPatternIdx,0);
        java.util.Arrays.fill(lampStepIdx,0);
        lampsInitialized=false;
        globalLampSoundCooldown=140;
        railClackCooldown=railRollCooldown=railChugCooldown=0;

        RouteManager.resetRuntimeState();
    }
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        resetRuntimeState();
        ValkyrienSkiesBridge.resetRuntimeState();
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        resetRuntimeState();
        ValkyrienSkiesBridge.resetRuntimeState();
        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld != null) {
            RouteManager.bootstrapFlatWorldIfNeeded(overworld);
            if(SnowyPlainsChunkGenerator.isSnowyRailsWorld(overworld)){
                var route=RouteManager.ensureInitialized(overworld,TrainSavedData.get(overworld));
                com.snowyrails.world.StartingMansion.prepareArrival(overworld,route);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            ValkyrienSkiesBridge.clearPhysTarget(level);
            ValkyrienSkiesBridge.releaseLevel(level);
            resetRuntimeState();
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
                RouteManager.bootstrapFlatWorldIfNeeded(overworld);
                TrainSavedData data = TrainSavedData.get(overworld);
                var houseRoute=RouteManager.ensureInitialized(overworld, data);
                // House creation is world state, not gated by player age/arrival marker.
                boolean houseReady=houseRoute.isInitialized()
                        &&com.snowyrails.world.StartingMansion.prepareArrival(overworld,houseRoute);
                // Persist under Forge's player-persistent compound: reconnects/deaths never reset travel.
                var persistent=player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
                if(houseReady&&SnowyPlainsChunkGenerator.isSnowyRailsWorld(overworld)&&!persistent.getBoolean("SnowyHouseArrivalV2")
                        &&!player.getPersistentData().getBoolean("SnowyHouseArrivalV2")) {
                    var route=RouteSavedData.get(overworld);
                    // Existing travellers remain where they saved; only first-time players arrive here.
                    if(!player.getTags().contains("snowyrails_seen")&&player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME))<100)
                        player.teleportTo(overworld,route.getOriginX()+com.snowyrails.world.StartingMansion.SPAWN_X+0.5,route.getBedY()+1.1,route.getOriginZ()+com.snowyrails.world.StartingMansion.SPAWN_Z+0.5,90F,0F);
                    persistent.putBoolean("SnowyHouseArrivalV2",true);
                    player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,persistent);
                }
                ModNetwork.sendToPlayer(player, SyncTrainDataS2CPacket.from(overworld, data));
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }

        tickCounter++;
        // Do this even without a train: old preset saves and explicit /weather changes
        // must not silently leave the winter world in clear weather.
        if (tickCounter % 20 == 0) {
            RouteManager.maintainWinterWeather(level);
        }

        // Guard against any player staying frozen with stale VS2 drag info referencing a deleted/absent ship
        if (tickCounter % 20 == 0 && ValkyrienSkiesBridge.isAvailable()) {
            for (ServerPlayer sp : level.players()) {
                long dragged = ValkyrienSkiesBridge.getDraggedShipId(sp);
                if (dragged >= 0L && ValkyrienSkiesBridge.getShipById(level, dragged) == null) {
                    ValkyrienSkiesBridge.clearEntityDragState(sp);
                    level.getChunkSource().move(sp);
                }
            }
        }

        TrainSavedData data = TrainSavedData.get(level);
        if (!data.hasTrain()) {
            ValkyrienSkiesBridge.clearPhysTarget(level);
            forgetStoppedShip();
            return;
        }

        if(data.isEngineOn()&&!data.hasCoal())TrainPower.setEngine(level,data,false);
        // Fuel already pauses without overworld players. Pause travel/streaming too, not free empty-server trips.
        if(level.players().isEmpty()) {
            parkUnattended(level,data);
            return;
        }
        if(tickCounter%20==0)TrainPower.sync(level,data);
        boolean dirtyForSync = false;

        boolean vsReady = data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable();
        if(data.isVsAssembled()&&!vsReady){
            // A saved ship without its runtime is not a static train. As with a missing
            // lookup, do not burn fuel or stream the route while travel is impossible.
            syncParkedSpeed(level,data);
            ValkyrienSkiesBridge.clearPhysTarget(level);
            forgetStoppedShip();
            return;
        }
        if (vsReady) {
            ValkyrienSkiesBridge.ensurePhysListenerRegistered(level);
            if(!finitePosition(ValkyrienSkiesBridge.getShipWorldPosition(level,data.getShipId()))) {
                // Loading/deleted ship: no synthetic journey progress or coal consumed while drive is impossible.
                syncParkedSpeed(level,data);
                ValkyrienSkiesBridge.clearPhysTarget(level);
                holdStoppedShip(level,data);
                return;
            }
        }

        if(!vsReady){ValkyrienSkiesBridge.clearPhysTarget(level);forgetStoppedShip();}

        // 1. Compute target speed and consume coal CONTINUOUSLY (even while stopped / parked!)
        int throttle = data.getThrottleLevel();
        boolean brake = data.isBrakeEngaged();
        boolean hasCoal = data.hasCoal();
        boolean underSteam = data.isEngineRunning() && !brake && throttle != 0;

        double targetSpeed = (underSteam && hasCoal)
                ? TrainConstants.targetSpeedForThrottle(throttle)
                : 0.0;

        if (data.isEngineRunning() && hasCoal && !level.players().isEmpty()) {
            int prevCoal = data.getCoalTicks();
            int burn = underSteam
                    ? TrainConstants.coalBurnForTick(throttle, tickCounter)
                    : TrainConstants.idleCoalBurnForTick(tickCounter);
            if (burn > 0) {
                int nextCoal = Math.max(0, prevCoal - burn);
                data.setCoalTicks(nextCoal);

                // Crossing itself is the debounce: no global flags shared by replacement trains.
                if (prevCoal > TrainConstants.LOW_FUEL_WARN_15_TICKS
                        && nextCoal <= TrainConstants.LOW_FUEL_WARN_15_TICKS) {
                    notifyNearbyPlayers(level, data,
                            Component.translatable("message.snowyrails.train.low_fuel_15").withStyle(ChatFormatting.GOLD));
                    dirtyForSync = true;
                }
                if (prevCoal > TrainConstants.LOW_FUEL_WARN_5_TICKS
                        && nextCoal <= TrainConstants.LOW_FUEL_WARN_5_TICKS) {
                    notifyNearbyPlayers(level, data,
                            Component.translatable("message.snowyrails.train.low_fuel_5").withStyle(ChatFormatting.RED));
                    playCabSound(level, data, SoundEvents.FIRE_EXTINGUISH, 0.45F, 1.15F);
                    dirtyForSync = true;
                }

                if (nextCoal == 0 && !data.isOutOfCoalNotified()) {
                    TrainPower.setEngine(level,data,false);
                    data.setOutOfCoalNotified(true);
                    notifyNearbyPlayers(level, data,
                            Component.translatable("message.snowyrails.train.out_of_coal").withStyle(ChatFormatting.RED));
                    playCabSound(level, data, SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.7F);
                    syncFireboxLitState(level, data, false);
                    dirtyForSync = true;
                }
            }
        }

        if(!data.isEngineRunning()){targetSpeed=0;throttle=0;brake=data.isBrakeEngaged();}

        // 2. Smooth speed integration (acceleration / coasting / braking)
        double prevSpeed = data.getCurrentSpeed();
        double speed = TrainMotion.step(prevSpeed,targetSpeed,brake,vsReady);

        // Clamp against track ends, locked progression semaphore gates & buffer-stop (plus lazy winter route streaming)
        double currentTrainZ = data.getLastShipWorldZ();
        if(vsReady)TrainChunkAhead.tick(level,data.getRailCenterX(),currentTrainZ,speed);
        if (vsReady) {
            Vector3d shipPos = ValkyrienSkiesBridge.getShipWorldPosition(level, data.getShipId());
            if (shipPos != null && Double.isFinite(shipPos.x) && Double.isFinite(shipPos.y) && Double.isFinite(shipPos.z)) {
                currentTrainZ = shipPos.z;
                data.setLastShipWorldZ(shipPos.z);

                double frontZ = shipPos.z + 30.0;
                double rearZ = shipPos.z - 29.0;

                RouteSavedData route = RouteManager.ensureInitialized(level, data);
                int maxRouteTrackZ = route.isInitialized()
                        ? route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET
                        : Integer.MAX_VALUE;

                // Continuous forward railway generation ahead of the train (even while coasting/stopped!)
                double extendAnchorZ = frontZ;
                for (ServerPlayer sp : level.players()) {
                    if (Math.abs(sp.getX() - data.getTrackOriginX()) < 140.0
                            && sp.getZ() > extendAnchorZ
                            && sp.getZ() <= data.getTrackMaxZ() + 260.0) {
                        extendAnchorZ = sp.getZ();
                    }
                }
                if (data.isAutoExtendTrack()
                        && extendAnchorZ + TrainConstants.TRACK_EXTEND_THRESHOLD > data.getTrackMaxZ()
                        && data.getTrackMaxZ() < maxRouteTrackZ) {
                    int newStart = data.getTrackMaxZ() + 1;
                    int newEnd = Math.min(maxRouteTrackZ, data.getTrackMaxZ() + TrainConstants.TRACK_EXTEND_CHUNK);
                    if (newEnd >= newStart) {
                        TrainBuilder.layTrackSegment(level, data.getTrackOriginX(), data.getTrackBedY(), newStart, newEnd, true);
                        data.setTrackMaxZ(newEnd);
                    }
                }

                // Enforce progression-gated semaphore barriers (gently brakes train right in front of closed red gate!)
                if (speed > 0.0) {
                    RouteConstants.GateSpec blocking = RouteManager.findBlockingGate(level, frontZ,TrainTravelLimits.next(frontZ,speed));
                    if (blocking != null) {
                        speed = 0.0;
                        data.setThrottleLevel(0);
                        data.setBrakeEngaged(true);
                        syncCabControlBlocks(level, data);
                        RouteManager.warnGateLocked(level, blocking);
                        dirtyForSync = true;
                    }
                }

                // The yeti's avalanche covers the line between stations 3 and 4 until it dies.
                if (speed > 0.0) {
                    RouteSavedData routeData = RouteSavedData.get(level);
                    if (com.snowyrails.world.YetiEncounter.isTrackBlocked(level, routeData, frontZ,TrainTravelLimits.next(frontZ,speed))) {
                        speed = 0.0;
                        data.setThrottleLevel(0);
                        data.setBrakeEngaged(true);
                        syncCabControlBlocks(level, data);
                        com.snowyrails.world.YetiEncounter.warnTrainBlocked(level);
                        dirtyForSync = true;
                    }
                }

                double bufferStopZ = RouteManager.getBufferStopWorldZ(level);
                double speedBeforeEndCheck=speed;
                if (speed > 0.0 && (TrainTravelLimits.reachesForwardEnd(frontZ,speed,data.getTrackMaxZ()) || TrainTravelLimits.reachesForwardEnd(frontZ,speed,bufferStopZ))) {
                    speed = 0.0;
                    data.setThrottleLevel(0);
                    data.setBrakeEngaged(true);
                    syncCabControlBlocks(level, data);
                    notifyNearbyPlayers(level, data,
                            Component.translatable(TrainTravelLimits.reachesForwardEnd(frontZ,speedBeforeEndCheck,bufferStopZ)
                                    ? "message.snowyrails.train.buffer_stop"
                                    : "message.snowyrails.train.track_end").withStyle(ChatFormatting.GOLD));
                    dirtyForSync = true;
                } else if (TrainTravelLimits.reachesRearEnd(rearZ,speed,data.getTrackMinZ())) {
                    speed = 0.0;
                    data.setThrottleLevel(0);
                    data.setBrakeEngaged(true);
                    syncCabControlBlocks(level, data);
                    notifyNearbyPlayers(level, data,
                            Component.translatable("message.snowyrails.train.track_end").withStyle(ChatFormatting.YELLOW));
                    dirtyForSync = true;
                }
            }
        } else if (data.isAutoExtendTrack() && (tickCounter % 10) == 0) {
            // Static-train fallback (no VS2): still extend continuous railway ahead of players exploring on foot!
            RouteSavedData route = RouteManager.ensureInitialized(level, data);
            int maxRouteTrackZ = route.isInitialized()
                    ? route.getOriginZ() + RouteConstants.MAX_TRACK_OFFSET
                    : Integer.MAX_VALUE;
            double extendAnchorZ = currentTrainZ + 30.0;
            for (ServerPlayer sp : level.players()) {
                if (Math.abs(sp.getX() - data.getTrackOriginX()) < 140.0
                        && sp.getZ() > extendAnchorZ
                        && sp.getZ() <= data.getTrackMaxZ() + 260.0) {
                    extendAnchorZ = sp.getZ();
                }
            }
            if (extendAnchorZ + TrainConstants.TRACK_EXTEND_THRESHOLD > data.getTrackMaxZ()
                    && data.getTrackMaxZ() < maxRouteTrackZ) {
                int newStart = data.getTrackMaxZ() + 1;
                int newEnd = Math.min(maxRouteTrackZ, data.getTrackMaxZ() + TrainConstants.TRACK_EXTEND_CHUNK);
                if (newEnd >= newStart) {
                    TrainBuilder.layTrackSegment(level, data.getTrackOriginX(), data.getTrackBedY(), newStart, newEnd, true);
                    data.setTrackMaxZ(newEnd);
                }
            }
        }
        RouteManager.tickRoute(level, data, currentTrainZ, tickCounter);

        if (Math.abs(speed) < 0.015 && (brake || targetSpeed == 0.0)) {
            speed = 0.0;
        }
        if (Math.abs(speed - prevSpeed) > 0.001) {
            data.setCurrentSpeed(speed);
            dirtyForSync = true;
        }

        // 3. Drive Valkyrien Skies 2 physics ship
        if (vsReady) {
            boolean moving = Math.abs(speed) > 0.01;
            if (moving) {
                if(!driveMovingShip(level,data,speed)){
                    long now=System.nanoTime();
                    if(lastDriveFailureWarning==0||now-lastDriveFailureWarning>=5_000_000_000L){
                        lastDriveFailureWarning=now;
                        SnowyRailsMod.LOGGER.warn("Train drive rejected; parking without changing controls: ship={}, requestedSpeed={}, throttle={}, brake={}, engine={}, nativeActive={}",
                                data.getShipId(),speed,data.getThrottleLevel(),data.isBrakeEngaged(),data.isEngineRunning(),
                                ValkyrienSkiesBridge.isNativePhysTickActive(level,data.getShipId()));
                    }
                    speed=0;
                    syncParkedSpeed(level,data);
                    ValkyrienSkiesBridge.clearPhysTarget(level);
                    holdStoppedShip(level,data);
                    dirtyForSync=true;
                }
            } else {
                ValkyrienSkiesBridge.updatePhysTarget(
                        level, data.getShipId(), false,
                        data.getRailCenterX(), data.getRailCenterY(), 0.0
                );
                if (Math.abs(prevSpeed) > 0.01) {
                    // Cleanly snap alignment & freeze static upon full stop
                    Vector3d curPos = ValkyrienSkiesBridge.getShipWorldPosition(level, data.getShipId());
                    double stopZ = finitePosition(curPos) ? curPos.z : data.getLastShipWorldZ();
                    ValkyrienSkiesBridge.teleportShip(
                            level, data.getShipId(),
                            data.getRailCenterX(), data.getRailCenterY(), stopZ,
                            0.0, 0.0, 0.0
                    );
                }
                holdStoppedShip(level,data);
            }
        }

        // 4. Keep sleeping black cat snugly positioned on the Wagon 2 sofa (even at full speed!)
        tetherSleepingCat(level, data);

        // 5. Smokestack steam puffs & gentle rhythmic chug audio
        if (data.isEngineRunning() && tickCounter % (Math.abs(speed) > 1.0 ? 2 : 6) == 0) {
            Vector3d stack = localToWorld(level, data,
                    TrainConstants.SMOKESTACK_X + 0.5,
                    TrainConstants.SMOKESTACK_Y + 0.85,
                    TrainConstants.SMOKESTACK_Z + 0.5);
            level.sendParticles(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    stack.x, stack.y, stack.z,
                    Math.abs(speed) > 4.0 ? 2 : 1,
                    0.12, 0.08, 0.12,
                    0.025
            );
        }
        // 5b. Full-train moving audio: softer muffled rail-clack inside all 4 wagons,
        //     distinctly louder & metallic in the 3 gangways between wagons & on the open rear balcony!
        tickTrainMovementAudio(level, data, speed);

        // 6. Keep firebox LIT state matched with coal level
        if (tickCounter % 20 == 0) {
            syncFireboxLitState(level, data, data.isEngineRunning());
        }

        // 6b. Authentic synchronized Soviet ceiling bulb flickering with electrical buzz/spark audio
        if(data.isEngineRunning())tickFlickeringLamps(level, data, speed);

        // 7. Broadcast live telemetry to clients (smooth rotating 3D gauge needles)
        if (dirtyForSync || (Math.abs(speed) > 0.01 && tickCounter % 2 == 0) || tickCounter % 20 == 0) {
            broadcastTrainState(level, data);
        }
    }

    private static void tickTrainMovementAudio(ServerLevel level, TrainSavedData data, double speed) {
        double absSpeed = Math.abs(speed);
        if (absSpeed < 0.35) {
            railClackCooldown = 0;
            railRollCooldown = 0;
            return;
        }

        // Normalized speed ratio 0..1 across 0..14 m/s
        float speedFrac = (float) Math.min(1.0, absSpeed / TrainConstants.MAX_FORWARD_SPEED);
        float clackPitch = 0.84F + speedFrac * 0.32F + (level.random.nextFloat() - 0.5F) * 0.04F;
        float rollPitch = 0.80F + speedFrac * 0.35F;

        boolean fireClack = false;
        if (railClackCooldown <= 0) {
            fireClack = true;
            // Hypnotic slow "ту-дук... ту-дук..." when cruising slowly; brisk rhythm at full steam
            railClackCooldown = Math.max(12, (int) Math.round(29.0 - speedFrac * 17.0));
        } else {
            railClackCooldown--;
        }

        boolean fireRoll = false;
        if (railRollCooldown <= 0) {
            fireRoll = true;
            // Smooth overlapping low steel-on-rail wheelbed (1.35s cosine-faded clip re-triggered every 0.9s)
            railRollCooldown = 18;
        } else {
            railRollCooldown--;
        }

        boolean fireChug = false;
        if (railChugCooldown <= 0) {
            fireChug = data.isEngineRunning();
            // Warm soft rhythmic steam locomotive "чух-чух" breathing along with throttle & wheel rhythm
            railChugCooldown = Math.max(13, (int) Math.round(31.0 - speedFrac * 18.0));
        } else {
            railChugCooldown--;
        }

        if (!fireClack && !fireRoll && !fireChug) {
            return;
        }

        // Gentle volume ramp during startup so starting from 0 m/s never pops in abruptly
        float ramp = Math.min(1.0F, (float) ((absSpeed - 0.25) / 2.2));
        float gainScale = 0.50F + 0.50F * speedFrac;
        float chugPitch = 0.86F + speedFrac * 0.26F + (level.random.nextFloat() - 0.5F) * 0.03F;
        boolean underSteam = !data.isBrakeEngaged() && data.getThrottleLevel() != 0 && data.hasCoal();
        float chugSteamFactor = underSteam ? 1.0F : 0.42F;

        for (ServerPlayer sp : level.players()) {
            Vector3d local = worldToLocal(level, data, sp.getX(), sp.getY() + 0.9, sp.getZ());
            if (local == null) {
                continue;
            }
            double lx = local.x;
            double ly = local.y;
            double lz = local.z;

            // Quick reject players far from the entire 58-block train
            if (Math.abs(lx - 0.5) > 36.0 || Math.abs(ly - 2.5) > 26.0 || lz < -64.0 || lz > 64.0) {
                continue;
            }

            boolean inGangway = TrainConstants.isLocalPosInGangway(lx, ly, lz);
            boolean onBalcony = TrainConstants.isLocalPosOnRearBalcony(lx, ly, lz);
            boolean insideWagon = TrainConstants.isLocalPosInsideWagons(lx, ly, lz) && !inGangway;

            double sx = sp.getX();
            double sy = sp.getY() - 0.6;
            double sz = sp.getZ();

            if (inGangway) {
                // Between wagons (accordion tambour): crisp resonant rail clack + warm steam chug
                if (fireClack) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CLACK_LOUD.get(),
                            sx, sy, sz, 0.58F * ramp * gainScale, clackPitch);
                }
                if (fireRoll) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_ROLL_LOUD.get(),
                            sx, sy, sz, 0.40F * ramp * gainScale, rollPitch);
                }
                if (fireChug) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CHUG.get(),
                            sx, sy, sz, 0.34F * chugSteamFactor * ramp * gainScale, chugPitch);
                }
            } else if (onBalcony) {
                // Open snowy rear balcony: slightly quieter than inside so howling winter wind breathes outside
                if (fireClack) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CLACK_LOUD.get(),
                            sx, sy, sz, 0.32F * ramp * gainScale, clackPitch);
                }
                if (fireRoll) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_ROLL_LOUD.get(),
                            sx, sy, sz, 0.24F * ramp * gainScale, rollPitch);
                }
                if (fireChug) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CHUG.get(),
                            sx, sy, sz, 0.20F * chugSteamFactor * ramp * gainScale, chugPitch * 0.95F);
                }
            } else if (insideWagon) {
                // Inside all 4 cozy wagons: warm pleasant background, slightly LOUDER than outside & never harsh!
                double distDoor = TrainConstants.distanceToNearestGangwayZ(lz);
                float doorBoost = distDoor < 2.2 ? (float) (1.0 - distDoor / 2.2) : 0.0F;
                float cabFactor = lz >= 17.0 ? 1.12F : (lz >= -12.0 && lz <= -1.0 ? 0.92F : 1.0F);
                float clackVol = (0.44F * cabFactor + doorBoost * 0.14F) * ramp * gainScale;
                float rollVol = (0.31F * cabFactor + doorBoost * 0.08F) * ramp * gainScale;
                float chugVol = (0.32F * (lz >= 17.0 ? 1.22F : 0.95F)) * chugSteamFactor * ramp * gainScale;

                if (fireClack) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CLACK_MUFFLED.get(),
                            sx, sy, sz, clackVol, clackPitch * 0.96F);
                    if (doorBoost > 0.30F) {
                        sendPersonalSound(level, sp, ModSounds.TRAIN_CLACK_LOUD.get(),
                                sx, sy, sz, doorBoost * 0.14F * ramp * gainScale, clackPitch);
                    }
                }
                if (fireRoll) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_ROLL_MUFFLED.get(),
                            sx, sy, sz, rollVol, rollPitch);
                }
                if (fireChug) {
                    sendPersonalSound(level, sp, ModSounds.TRAIN_CHUG.get(),
                            sx, sy, sz, chugVol, chugPitch * 0.96F);
                }
            } else {
                // Standing outside next to the passing train: slightly softer than inside wagons + smooth falloff
                double nearX = Math.max(-3.0, Math.min(3.5, lx));
                double nearZ = Math.max(-28.0, Math.min(30.0, lz));
                double dx = lx - nearX;
                double dy = ly - 1.5;
                double dz = lz - nearZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist <= 32.0) {
                    Vector3d nearW = localToWorld(level, data, nearX, 1.2, nearZ);
                    float falloff = (float) Math.max(0.0, 1.0 - dist / 32.0);
                    if (fireClack) {
                        sendPersonalSound(level, sp, ModSounds.TRAIN_CLACK_LOUD.get(),
                                nearW.x, nearW.y, nearW.z, 0.30F * falloff * ramp * gainScale, clackPitch);
                    }
                    if (fireRoll) {
                        sendPersonalSound(level, sp, ModSounds.TRAIN_ROLL_LOUD.get(),
                                nearW.x, nearW.y, nearW.z, 0.21F * falloff * ramp * gainScale, rollPitch);
                    }
                    if (fireChug) {
                        sendPersonalSound(level, sp, ModSounds.TRAIN_CHUG.get(),
                                nearW.x, nearW.y, nearW.z, 0.22F * chugSteamFactor * falloff * ramp * gainScale, chugPitch);
                    }
                }
            }
        }
    }

    private static void sendPersonalSound(ServerLevel level, ServerPlayer player, SoundEvent sound,
                                          double x, double y, double z, float volume, float pitch) {
        if (volume <= 0.01F) {
            return;
        }
        player.connection.send(new ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.BLOCKS,
                x, y, z,
                volume, pitch,
                level.random.nextLong()
        ));
    }

    private static void tickFlickeringLamps(ServerLevel level, TrainSavedData data, double speed) {
        if (!lampsInitialized) {
            for (int i = 0; i < TrainConstants.FLICKER_LAMPS.length; i++) {
                boolean gangway = TrainConstants.FLICKER_LAMPS[i][3] == 1;
                // Calm, well-spaced initial timers (~12-45s) so lamps feel cozy and occasional
                lampCooldown[i] = (gangway ? 220 : 420) + ((i * 113) % 480);
                lampPatternIdx[i] = -1;
                lampStepIdx[i] = 0;
            }
            globalLampSoundCooldown = 160;
            lampsInitialized = true;
        }

        if (globalLampSoundCooldown > 0) {
            globalLampSoundCooldown--;
        }

        // Skip block updates if no player is anywhere near the train
        Vector3d mid = localToWorld(level, data, 0.5, 3.0, 2.0);
        boolean anyNearby = false;
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(mid.x, mid.y, mid.z) <= 56.0 * 56.0) {
                anyNearby = true;
                break;
            }
        }
        if (!anyNearby) {
            return;
        }

        boolean stressed = Math.abs(speed) > 9.5 || data.getCoalTicks() < TrainConstants.TRAIN_COAL_TICKS;

        for (int i = 0; i < TrainConstants.FLICKER_LAMPS.length; i++) {
            int[] cfg = TrainConstants.FLICKER_LAMPS[i];
            int lx = cfg[0], ly = cfg[1], lz = cfg[2];
            boolean gangway = cfg[3] == 1;

            if (lampPatternIdx[i] >= 0) {
                boolean[] pat = FLICKER_PATTERNS[lampPatternIdx[i]];
                int step = lampStepIdx[i]++;
                boolean wantLit = step >= pat.length || pat[step];

                BlockPos shipPos = data.localToShipBlock(lx, ly, lz);
                if (level.isLoaded(shipPos)) {
                    BlockState state = level.getBlockState(shipPos);
                    if (state.getBlock() instanceof FlickeringLampBlock && state.getValue(FlickeringLampBlock.ENABLED)) {
                        boolean wasLit = state.getValue(FlickeringLampBlock.LIT);
                        if (wasLit != wantLit) {
                            level.setBlock(shipPos, state.setValue(FlickeringLampBlock.LIT, wantLit), 3);
                        }
                    } else {
                        lampPatternIdx[i] = -1;
                        lampCooldown[i] = 640;
                        continue;
                    }
                }

                if (step >= pat.length) {
                    lampPatternIdx[i] = -1;
                    // Calm, cozy cadence: ~38-75s in gangways, ~60-120s inside warm wagons
                    int minCd = gangway ? 760 : 1200;
                    int span = gangway ? 740 : 1200;
                    if (stressed) {
                        minCd = (int) (minCd * 0.82);
                        span = (int) (span * 0.82);
                    }
                    lampCooldown[i] = minCd + level.random.nextInt(span);
                }
            } else {
                lampCooldown[i]--;
                if (lampCooldown[i] <= 0) {
                    // Enforce global train gap so at most ONE gentle bulb dip happens every ~28-48 seconds
                    if (globalLampSoundCooldown > 0) {
                        lampCooldown[i] = 60 + level.random.nextInt(120);
                        continue;
                    }
                    BlockPos shipPos = data.localToShipBlock(lx, ly, lz);
                    if (level.isLoaded(shipPos)) {
                        BlockState state = level.getBlockState(shipPos);
                        if (state.getBlock() instanceof FlickeringLampBlock && state.getValue(FlickeringLampBlock.ENABLED)) {
                            lampPatternIdx[i] = level.random.nextInt(FLICKER_PATTERNS.length);
                            lampStepIdx[i] = 0;
                            globalLampSoundCooldown = (stressed ? 420 : 560) + level.random.nextInt(400);
                            Vector3d w = localToWorld(level, data, lx + 0.5, ly + 0.80, lz + 0.5);
                            float vol = gangway ? 0.20F : 0.14F;
                            float pitch = 0.92F + level.random.nextFloat() * 0.16F;
                            level.playSound(null, w.x, w.y, w.z,
                                    ModSounds.LAMP_FLICKER.get(), SoundSource.BLOCKS, vol, pitch);
                        } else {
                            lampCooldown[i] = 480;
                        }
                    } else {
                        lampCooldown[i] = 200;
                    }
                }
            }
        }
    }

    private static void tetherSleepingCat(ServerLevel level, TrainSavedData data) {
        Vector3d sofa = localToWorldIfResolved(
                level, data,
                TrainConstants.CAT_LOCAL_X,
                TrainConstants.CAT_LOCAL_Y,
                TrainConstants.CAT_LOCAL_Z
        );

        if(sofa==null)return; // Never tether a world entity to a raw shipyard fallback.
        Entity existing = data.getCatUuid() != null ? level.getEntity(data.getCatUuid()) : null;
        if (existing instanceof TrainCatEntity cat && cat.isAlive()&&cat.isBoundToTrain()) {
            double dx = cat.getX() - sofa.x;
            double dy = cat.getY() - sofa.y;
            double dz = cat.getZ() - sofa.z;
            if (dx * dx + dy * dy + dz * dz > 0.0025) {
                cat.setPos(sofa.x, sofa.y, sofa.z);
                cat.setDeltaMovement(0.0, 0.0, 0.0);
                cat.hasImpulse = false;
            }
            cat.setYRot(90.0F);
            cat.setYBodyRot(90.0F);
            cat.setYHeadRot(90.0F);
            cat.setXRot(0.0F);
        } else if (data.getCatUuid()==null&&tickCounter % 100 == 0 && level.isLoaded(BlockPos.containing(sofa.x, sofa.y, sofa.z))) {
            // A known UUID may be in an unloaded entity chunk: missing lookup is not proof of death.
            // Re-spawn sofa cat only if a player is close enough for entities to be loaded
            boolean anyNearby = level.players().stream()
                    .anyMatch(p -> p.distanceToSqr(sofa.x, sofa.y, sofa.z) <= 48.0 * 48.0);
            if (anyNearby) {
                TrainBuilder.spawnSleepingCat(level, data);
            }
        }
    }

    /**
     * CozyZoneRegistry predicate registered in SnowyRailsMod.onCommonSetup.
     * Grants infinite warmth (CozyReason.TRAIN_AURA) inside all 4 train wagons & enclosed gangways.
     */
    public static boolean isPlayerInsideTrain(ServerPlayer player, ServerLevel level) {
        if (player==null||player.serverLevel()!=level||player.isRemoved()||level.dimension() != Level.OVERWORLD) {
            return false;
        }
        TrainSavedData data = TrainSavedData.get(level);
        if (!data.hasTrain()) {
            return false;
        }

        Vector3d local = worldToLocal(level, data, player.getX(), player.getY() + 0.9, player.getZ());
        return local != null && TrainConstants.isLocalPosInsideWagons(local.x, local.y, local.z);
    }

    @org.jetbrains.annotations.Nullable
    public static Vector3d worldToLocal(ServerLevel level,TrainSavedData data,double wx,double wy,double wz){
        if(!data.hasTrain()||!Double.isFinite(wx)||!Double.isFinite(wy)||!Double.isFinite(wz))return null;
        Vector3d point=new Vector3d(wx,wy,wz);
        if(data.isVsAssembled()){
            if(!ValkyrienSkiesBridge.isAvailable())return null;
            if(ValkyrienSkiesBridge.isPosInShipyard(level,wx,wy,wz)){
                // Mounted players may already be in ship coordinates, but a missing saved ship
                // is not a static wagon or proof of a valid warm interior.
                if(ValkyrienSkiesBridge.getShipById(level,data.getShipId())==null)return null;
            }else{
                point=ValkyrienSkiesBridge.worldToShip(level,data.getShipId(),wx,wy,wz);
                if(!finitePosition(point))return null;
            }
        }
        return point.sub(data.getShipOriginX(),data.getShipOriginY(),data.getShipOriginZ());
    }

    /** Strict world-entity placement: an unresolved saved ship is never a static-coordinate fallback. */
    @org.jetbrains.annotations.Nullable
    public static Vector3d localToWorldIfResolved(ServerLevel level,TrainSavedData data,double lx,double ly,double lz){
        if(!data.hasTrain())return null;
        double x=data.getShipOriginX()+lx,y=data.getShipOriginY()+ly,z=data.getShipOriginZ()+lz;
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return null;
        if(!data.isVsAssembled())return new Vector3d(x,y,z);
        if(!ValkyrienSkiesBridge.isAvailable())return null;
        var world=ValkyrienSkiesBridge.shipToWorld(level,data.getShipId(),x,y,z);
        return finitePosition(world)?world:null;
    }

    public static Vector3d localToWorld(ServerLevel level, TrainSavedData data, double lx, double ly, double lz) {
        double sx = data.getShipOriginX() + lx;
        double sy = data.getShipOriginY() + ly;
        double sz = data.getShipOriginZ() + lz;
        if (data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable()) {
            Vector3d world = ValkyrienSkiesBridge.shipToWorld(level, data.getShipId(), sx, sy, sz);
            if (world != null) {
                return world;
            }
        }
        return new Vector3d(sx, sy, sz);
    }

    public static int adjustThrottle(ServerLevel level, int delta) {
        TrainSavedData data = TrainSavedData.get(level);
        int next = Math.max(TrainConstants.MIN_THROTTLE,
                Math.min(TrainConstants.MAX_THROTTLE, data.getThrottleLevel() + delta));
        data.setThrottleLevel(next);
        syncCabControlBlocks(level, data);
        broadcastTrainState(level, data);
        return next;
    }

    public static boolean toggleBrake(ServerLevel level) {
        TrainSavedData data = TrainSavedData.get(level);
        boolean next = !data.isBrakeEngaged();
        data.setBrakeEngaged(next);
        syncCabControlBlocks(level, data);
        broadcastTrainState(level, data);
        return next;
    }

    /**
     * Adds coal fuel ticks to the train firebox. Returns how many ticks were actually accepted.
     */
    public static int addCoalFuel(ServerLevel level, int amountTicks) {
        TrainSavedData data = TrainSavedData.get(level);
        if(!data.hasTrain()||amountTicks<=0)return 0;
        int before = data.getCoalTicks();
        int space = TrainConstants.MAX_COAL_TICKS - before;
        int added = Math.min(space, Math.max(0, amountTicks));
        if (added > 0) {
            int after = before + added;
            data.setCoalTicks(after);
            syncFuelState(level,data);
        }
        return added;
    }

    /** Publish once after an entire fuel interaction, not once for every item in its batch. */
    public static void syncFuelState(ServerLevel level, TrainSavedData data) {
        syncFireboxLitState(level,data,data.isEngineRunning());
        broadcastTrainState(level,data);
    }

    public static void syncCabControlBlocks(ServerLevel level, TrainSavedData data) {
        if (!data.hasTrain()) {
            return;
        }
        BlockPos throttlePos = data.localToShipBlock(TrainConstants.THROTTLE_X, TrainConstants.THROTTLE_Y, TrainConstants.THROTTLE_Z);
        if (level.isLoaded(throttlePos)) {
            BlockState ts = level.getBlockState(throttlePos);
            if (ts.getBlock() instanceof ThrottleLeverBlock) {
                int step = TrainConstants.throttleToBlockStep(data.getThrottleLevel());
                if (ts.getValue(ThrottleLeverBlock.STEP) != step) {
                    level.setBlock(throttlePos, ts.setValue(ThrottleLeverBlock.STEP, step), 3);
                }
            }
        }
        BlockPos brakePos = data.localToShipBlock(TrainConstants.BRAKE_X, TrainConstants.BRAKE_Y, TrainConstants.BRAKE_Z);
        if (level.isLoaded(brakePos)) {
            BlockState bs = level.getBlockState(brakePos);
            if (bs.getBlock() instanceof BrakeLeverBlock) {
                boolean engaged = data.isBrakeEngaged();
                if (bs.getValue(BrakeLeverBlock.ENGAGED) != engaged) {
                    level.setBlock(brakePos, bs.setValue(BrakeLeverBlock.ENGAGED, engaged), 3);
                }
            }
        }
    }

    public static void syncFireboxLitState(ServerLevel level, TrainSavedData data, boolean lit) {
        lit=lit&&data.isEngineRunning();
        if (!data.hasTrain()) {
            return;
        }
        BlockPos pos = data.localToShipBlock(TrainConstants.FIREBOX_X, TrainConstants.FIREBOX_Y, TrainConstants.FIREBOX_Z);
        if (level.isLoaded(pos)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof TrainFireboxBlock && state.getValue(TrainFireboxBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(TrainFireboxBlock.LIT, lit), 3);
            }
        }
    }

    public static void broadcastTrainState(ServerLevel level, TrainSavedData data) {
        if (level.dimension() != Level.OVERWORLD) return;
        SyncTrainDataS2CPacket pkt = SyncTrainDataS2CPacket.from(level, data);
        // The route and snowfall setting belong to the Overworld, but players can be in
        // another dimension when an admin changes them. Keep their client state current
        // so returning to the Overworld cannot revive stale weather or train coordinates.
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            ModNetwork.sendToPlayer(player, pkt);
        }
    }

    private static void notifyNearbyPlayers(ServerLevel level, TrainSavedData data, Component msg) {
        Vector3d cab = localToWorld(level, data, TrainConstants.CAB_TP_X, TrainConstants.CAB_TP_Y, TrainConstants.CAB_TP_Z);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(cab.x, cab.y, cab.z) <= 180.0 * 180.0) {
                p.displayClientMessage(msg, true);
            }
        }
    }

    private static void playCabSound(ServerLevel level, TrainSavedData data, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        Vector3d cab = localToWorld(level, data, TrainConstants.CAB_TP_X, TrainConstants.CAB_TP_Y, TrainConstants.CAB_TP_Z);
        level.playSound(null, cab.x, cab.y, cab.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Shared by the live tick and test-only access: acknowledge fallback progress only after a successful API call. */
    private static boolean driveMovingShip(ServerLevel level,TrainSavedData data,double speed){
        forgetStoppedShip();
        if(!Double.isFinite(speed)||Math.abs(speed)<=.01)return false;
        if(!ValkyrienSkiesBridge.setShipStatic(level,data.getShipId(),false))return false;
        ValkyrienSkiesBridge.updatePhysTarget(level,data.getShipId(),true,data.getRailCenterX(),data.getRailCenterY(),speed);
        Vector3d curPos=ValkyrienSkiesBridge.getShipWorldPosition(level,data.getShipId());
        if(!finitePosition(curPos))return false;
        if(!ValkyrienSkiesBridge.isNativePhysTickActive(level,data.getShipId())){
            // The physics callback is asynchronous. Do not erase its first command in this
            // same server tick just because native health has not arrived and teleport fails.
            if(ValkyrienSkiesBridge.awaitingNativeStart(level,data.getShipId()))return true;
            double nextZ=TrainTravelLimits.next(curPos.z,speed);
            if(!ValkyrienSkiesBridge.teleportShip(level,data.getShipId(),data.getRailCenterX(),data.getRailCenterY(),nextZ,0,0,speed))return false;
            data.setLastShipWorldZ(nextZ);
        }else if(Math.abs(curPos.x-data.getRailCenterX())>1.5||Math.abs(curPos.y-data.getRailCenterY())>1.5){
            if(!ValkyrienSkiesBridge.teleportShip(level,data.getShipId(),data.getRailCenterX(),data.getRailCenterY(),curPos.z,0,0,speed))return false;
        }
        return true;
    }

    private static boolean finitePosition(Vector3d pos) {
        return pos!=null&&Double.isFinite(pos.x)&&Double.isFinite(pos.y)&&Double.isFinite(pos.z);
    }

    private static void syncParkedSpeed(ServerLevel level,TrainSavedData data) {
        boolean changed=data.getCurrentSpeed()!=0;
        if(changed)data.setCurrentSpeed(0);
        // Early-return paths must not leave clients (including another dimension) showing the old moving gauge.
        if(changed||tickCounter%20==0)broadcastTrainState(level,data);
    }

    private static void forgetStoppedShip() {
        stoppedShip=null;stoppedLevel=null;stoppedShipId=-1L;
    }

    private static void holdStoppedShip(ServerLevel level,TrainSavedData data) {
        Object ship=ValkyrienSkiesBridge.getShipById(level,data.getShipId());
        if(ship==null){forgetStoppedShip();return;}
        // Object identity matters: the same saved id can be unloaded and re-created between ticks.
        if(ship!=stoppedShip||level!=stoppedLevel||data.getShipId()!=stoppedShipId||tickCounter%40==0){
            if(ValkyrienSkiesBridge.setShipStatic(level,data.getShipId(),true)){
                stoppedShip=ship;stoppedLevel=level;stoppedShipId=data.getShipId();
            }else forgetStoppedShip(); // Retry immediately after a late load/transient reflection failure.
        }
    }

    private static void parkUnattended(ServerLevel level,TrainSavedData data) {
        syncParkedSpeed(level,data);
        ValkyrienSkiesBridge.clearPhysTarget(level);
        if(data.isVsAssembled()&&ValkyrienSkiesBridge.isAvailable())holdStoppedShip(level,data);
        else forgetStoppedShip();
    }
}
