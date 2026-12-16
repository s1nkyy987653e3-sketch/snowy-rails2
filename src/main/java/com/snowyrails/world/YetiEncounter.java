package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.TrainFireboxBlock;
import com.snowyrails.entity.YetiBossEntity;
import com.snowyrails.entity.YetiSnowball;
import com.snowyrails.train.TrainBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The yeti roadblock between stations 3 and 4.
 *
 * <p>Layout (all offsets are relative to the saved route origin):
 * <ul>
 *   <li>{@link #DRIFT_OFFSET} — a 9 × 6 × 4 wall of wind-packed snow that physically covers both
 *       rails, so the locomotive cannot pass. It is rebuilt whenever it is found partly missing
 *       and only while the guardian is alive, so damage from the fight never opens the line.</li>
 *   <li>{@link #LAIR_OFFSET} — a shallow scooped lair in the snow bank beside the line, where the
 *       yeti waits. It is far enough from the track that the train glides past it without a fight
 *       only after the drift is cleared.</li>
 * </ul>
 *
 * <p>The loaded wall is cleared with an avalanche burst when the guardian dies, the boss bar is
 * dismissed and every player within earshot receives an explicit "the line is open" message.</p>
 */
public final class YetiEncounter {

    /** Route-relative Z of the snow wall: 800 blocks past station 3, 4,200 before station 4. */
    public static final int DRIFT_OFFSET = 15800;
    /** Route-relative Z of the lair (just north of the wall, on the west bank). */
    public static final int LAIR_OFFSET = 15774;
    public static final int LAIR_SIDE_X = -18;

    public static final int DRIFT_HALF_WIDTH = 4;
    public static final int DRIFT_HEIGHT = 6;
    public static final int DRIFT_DEPTH = 4;

    private static final String ENTITY_TAG = "SnowyRailsYetiGuardian";

    private YetiEncounter() {
    }

    public static int driftWorldZ(int originZ) {
        return originZ + DRIFT_OFFSET;
    }

    public static int lairWorldZ(int originZ) {
        return originZ + LAIR_OFFSET;
    }

    public static BlockPos lairCentre(int originX, int bedY, int originZ) {
        return new BlockPos(originX + LAIR_SIDE_X, bedY + 1, lairWorldZ(originZ));
    }

    // ------------------------------------------------------------------ world state
    public static boolean isDefeated(RouteSavedData route) {
        return route.isYetiDefeated();
    }

    /** Builds the drift, the lair and (if missing) the guardian. Safe to call every tick pulse. */
    public static void ensureEncounter(ServerLevel level, RouteSavedData route) {
        if (!route.isInitialized() || route.isYetiDefeated()) {
            if (route.isYetiDefeated()) {
                removeLeftoverDrifts(level, route);
            }
            return;
        }
        // Build only when the chunks around the encounter are loaded: this must never force-load
        // 15 km of world from the depot.
        BlockPos centre = new BlockPos(route.getOriginX(), route.getBedY(), driftWorldZ(route.getOriginZ()));
        if (!level.isLoaded(centre) || !level.getChunkSource().hasChunk(centre.getX() >> 4, centre.getZ() >> 4)) {
            return;
        }
        YetiBossEntity guardian = findGuardian(level, route);
        boolean needDrift = isDriftMissing(level, route);
        if (needDrift) {
            buildDrift(level, route, guardian == null);
        }
        if (guardian == null) {
            if(YetiGuardianLedger.get(level).id(route)!=null)return;
            // Peaceful still has no boss; wait rather than spawn/discard a new guardian every pulse.
            if(level.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return;
            buildLairIfMissing(level, route);
            // Spawning without an entity-ticking chunk would create a boss that cannot be found
            // again (getEntitiesOfClass skips non-ticking chunks) and would respawn forever.
            BlockPos lair = lairCentre(route.getOriginX(), route.getBedY(), route.getOriginZ());
            if (!level.isPositionEntityTicking(lair)) {
                return;
            }
            YetiBossEntity spawned = spawnGuardian(level, route);
            if (spawned != null) {
                spawned.setRouteGuardian(true);
                spawned.getPersistentData().putBoolean(ENTITY_TAG, true);
            }
        }
    }

    /** Look for the persistent guardian even before its chunk has been visited. */
    public static YetiBossEntity findGuardian(ServerLevel level, RouteSavedData route) {
        if (lastSpawned != null
                && (!lastSpawned.isAlive() || lastSpawned.level() != level || lastSpawned.isRemoved()
                    ||lastSpawned.distanceToSqr(route.getOriginX(),route.getBedY(),driftWorldZ(route.getOriginZ()))>256*256)) {
            lastSpawned = null;
        }
        if (lastSpawned != null) {
            return lastSpawned;
        }
        var savedId=YetiGuardianLedger.get(level).id(route);
        if(savedId!=null&&level.getEntity(savedId) instanceof YetiBossEntity saved&&!saved.isRemoved()) {
            lastSpawned=saved;return saved;
        }
        BlockPos lair = lairCentre(route.getOriginX(), route.getBedY(), route.getOriginZ());
        AABB box = new AABB(lair).inflate(48.0, 24.0, 48.0);
        List<YetiBossEntity> found = level.getEntitiesOfClass(YetiBossEntity.class, box,
                yeti -> yeti.isAlive() && yeti.getPersistentData().getBoolean(ENTITY_TAG));
        lastSpawned = found.isEmpty() ? null : found.get(0);
        if(lastSpawned!=null)YetiGuardianLedger.get(level).record(route,lastSpawned.getUUID());
        return lastSpawned;
    }

    /** The guardian instance this encounter created, so a spawn tick cannot create a second one. */
    private static YetiBossEntity lastSpawned;

    @org.jetbrains.annotations.Nullable
    private static YetiBossEntity spawnGuardian(ServerLevel level, RouteSavedData route) {
        BlockPos lair = lairCentre(route.getOriginX(), route.getBedY(), route.getOriginZ());
        YetiBossEntity yeti = YetiBossEntity.spawn(level, new Vec3(lair.getX() + 0.5, lair.getY(), lair.getZ() + 0.5),
                180.0F, true);
        if (yeti == null) {
            return null;
        }
        yeti.getPersistentData().putBoolean(ENTITY_TAG, true);
        yeti.setRouteGuardian(true);
        lastSpawned = yeti;
        YetiGuardianLedger.get(level).record(route,yeti.getUUID());
        yeti.getPersistentData().putBoolean("AmbushInitialized",true);
        yeti.getPersistentData().putBoolean("LairWaiting",true);
        yeti.setNoAi(true);
        clearLairBody(level,lair);
        // The roar is what tells the players why the train stopped.
        level.playSound(null, lair.getX(), lair.getY() + 3.0, lair.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(lair.getX(), lair.getY(), lair.getZ()) < 160.0 * 160.0) {
                player.displayClientMessage(Component.translatable("message.snowyrails.yeti.awakening")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
            }
        }
        SnowyRailsMod.LOGGER.info("Yeti guardian awakened in its lair at {}", lair);
        return yeti;
    }

    // ------------------------------------------------------------------ the drift
    public static boolean isDriftMissing(ServerLevel level, RouteSavedData route) {
        int wz = driftWorldZ(route.getOriginZ());
        int ox = route.getOriginX();
        int by = route.getBedY();
        // Check the solid clearance blocks above both rails; leave the rails themselves intact.
        for (int dz = 0; dz < DRIFT_DEPTH; dz++) {
            for (int dx = -2; dx <= 2; dx += 4) {
                BlockPos p = new BlockPos(ox + dx, by + 2, wz + dz);
                if (!level.isLoaded(p)) {
                    return false;
                }
                BlockState state = level.getBlockState(p);
                if (!state.is(com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Places the drift. {@code playIntro} adds the one-time crack/thud when the players arrive. */
    public static void buildDrift(ServerLevel level, RouteSavedData route, boolean playIntro) {
        int ox = route.getOriginX();
        int by = route.getBedY();
        int wz = driftWorldZ(route.getOriginZ());
        BlockState core = com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get().defaultBlockState();
        for (int dz = 0; dz < DRIFT_DEPTH; dz++) {
            // Ragged front face: the wall leans over the line like a snow cornice.
            int height = DRIFT_HEIGHT - (dz == DRIFT_DEPTH - 1 ? 1 : 0);
            for (int dx = -DRIFT_HALF_WIDTH; dx <= DRIFT_HALF_WIDTH; dx++) {
                int edge = Math.abs(dx);
                for (int dy = 0; dy < height; dy++) {
                    if (dy == height - 1 && edge > DRIFT_HALF_WIDTH - 2) {
                        continue; // broken crest at the edges
                    }
                    BlockPos pos = new BlockPos(ox + dx, by + 1 + dy, wz + dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(pos);
                    // Keep every existing rail and its shape/power/water state. The solid wall
                    // above the rail is sufficient; burying the rail itself used to delete track.
                    if (existing.getBlock() instanceof BaseRailBlock || level.getBlockEntity(pos)!=null) continue;
                    if (!existing.isAir() && !existing.canBeReplaced()
                            && !existing.is(Blocks.SNOW)) {
                        continue;
                    }
                    int shape = Math.floorMod(dx * 7 + dy * 3 + dz * 5, 3);
                    int thickness = Math.abs(dx) <= 2 ? 2 : edge <= 3 ? 1 : 0;
                    level.setBlock(pos, core.setValue(com.snowyrails.block.YetiSnowDriftBlock.SHAPE, shape)
                            .setValue(com.snowyrails.block.YetiSnowDriftBlock.THICKNESS, thickness),
                            net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }
            // Side wings bury the rails' ballast so the drift reads as a natural avalanche.
            for (int dx : new int[]{-DRIFT_HALF_WIDTH - 1, DRIFT_HALF_WIDTH + 1}) {
                for (int dy = 0; dy < 3; dy++) {
                    BlockPos pos = new BlockPos(ox + dx, by + 1 + dy, wz + dz);
                    if (level.isLoaded(pos) && level.isEmptyBlock(pos)) {
                        level.setBlock(pos, Blocks.SNOW_BLOCK.defaultBlockState(),
                                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Snow apron in front of and behind the wall, so the track visually disappears under it.
        for (int dz = -3; dz <= DRIFT_DEPTH + 2; dz++) {
            for (int dx = -6; dx <= 6; dx++) {
                BlockPos pos = new BlockPos(ox + dx, by + 1, wz + dz);
                if (!level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()) {
                    continue;
                }
                if (Math.abs(dz) <= 1 || dz >= DRIFT_DEPTH) {
                    level.setBlock(pos, Blocks.SNOW.defaultBlockState()
                                    .setValue(SnowLayerBlock.LAYERS, 1 + Math.floorMod(dx + dz, 4)),
                            net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }
        }
        if (playIntro) {
            level.playSound(null, ox + 0.5, by + 3.0, wz + 0.5,
                    SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        }
    }

    /**
     * Called on every guardian death. Clears the loaded wall, marks the route as defeated
     * and unlocks the line towards the final depot.
     */
    public static void onGuardianDefeated(ServerLevel level, RouteSavedData route, YetiBossEntity yeti) {
        if(route.isYetiDefeated())return;
        route.markYetiDefeated();
        yeti.getPersistentData().putBoolean("EncounterDeathHandled",true);
        // Remove loaded duplicates left by older versions as well.
        for(var other:level.getEntitiesOfClass(YetiBossEntity.class,yeti.getBoundingBox().inflate(256),
                e->e!=yeti&&(e.isRouteGuardian()||e.getPersistentData().getBoolean(ENTITY_TAG)))) {
            other.getBossEvent().removeAllPlayers();other.discard();
        }
        // The boss bar is part of the fight: dismiss it before the celebration so the HUD
        // returns to the route widget immediately.
        yeti.getBossEvent().removeAllPlayers();
        removeLeftoverDrifts(level, route);
        int ox = route.getOriginX();
        int by = route.getBedY();
        int wz = driftWorldZ(route.getOriginZ());
        // A coalesced burst of the whole avalanche at the player's feet.
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, ox + 0.5, by + 3, wz + 1.5,
                220, 7.0, 3.5, 7.0, 0.18);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, ox + 0.5, by + 2, wz + 1.5,
                80, 5.0, 1.5, 5.0, 0.12);
        level.playSound(null, ox + 0.5, by + 2.0, wz + 1.0,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.4F, 0.45F);
        level.playSound(null, ox + 0.5, by + 2.0, wz + 1.0,
                SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 2.6F, 0.5F);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.translatable("message.snowyrails.yeti.defeated")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            player.displayClientMessage(Component.translatable("message.snowyrails.yeti.line_open")
                    .withStyle(ChatFormatting.GREEN), false);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.15F);
        }
        SnowyRailsMod.LOGGER.info("Yeti guardian {} defeated; snow drift at z={} cleared",
                yeti.getUUID(), wz);
    }

    /** Include rail connection/slope probes and vanilla neighbour callbacks before any writes. */
    private static boolean cleanupChunksLoaded(ServerLevel level,int ox,int wz) {
        for(int cx=Math.floorDiv(ox-7,16);cx<=Math.floorDiv(ox+7,16);cx++)
            for(int cz=Math.floorDiv(wz-3,16);cz<=Math.floorDiv(wz+DRIFT_DEPTH+2,16);cz++)
                if(level.getChunkSource().getChunkNow(cx,cz)==null)return false;
        return true;
    }

    /** Loaded-only cleanup, including rails buried by old versions; never rebuild the trackbed. */
    public static void removeLeftoverDrifts(ServerLevel level, RouteSavedData route) {
        int ox = route.getOriginX();
        int by = route.getBedY();
        int wz = driftWorldZ(route.getOriginZ());
        if(!cleanupChunksLoaded(level,ox,wz))return;
        for (int dz = -1; dz <= DRIFT_DEPTH; dz++) {
            for (int dx = -DRIFT_HALF_WIDTH - 1; dx <= DRIFT_HALF_WIDTH + 1; dx++) {
                for (int dy = 0; dy < DRIFT_HEIGHT + 1; dy++) {
                    BlockPos pos = new BlockPos(ox + dx, by + 1 + dy, wz + dz);
                    if (!level.getBlockState(pos).is(com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get())
                            ||level.getBlockEntity(pos)!=null)continue;
                    BlockState replacement=Blocks.AIR.defaultBlockState();
                    // A legacy avalanche occupied the eight canonical rail cells. Restore only
                    // while removing our own drift, on the authored bed, not arbitrary player air.
                    if(dy==0&&Math.abs(dx)==2&&dz>=0&&dz<DRIFT_DEPTH) {
                        var bed=level.getBlockState(pos.below());
                        if(bed.is(Blocks.GRAVEL)||bed.is(Blocks.DARK_OAK_PLANKS))
                            replacement=Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.NORTH_SOUTH);
                    }
                    level.setBlock(pos,replacement,net.minecraft.world.level.block.Block.UPDATE_CLIENTS
                            |net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    // ------------------------------------------------------------------ train blocking
    /** True while the avalanche still hides the line: the locomotive must not push through. */
    public static boolean isTrackBlocked(ServerLevel level, RouteSavedData route, double frontZ) {
        return isTrackBlocked(level,route,frontZ,frontZ);
    }

    public static boolean isTrackBlocked(ServerLevel level,RouteSavedData route,double frontZ,double nextFrontZ) {
        if (!route.isInitialized() || route.isYetiDefeated()) {
            return false;
        }
        int wz = driftWorldZ(route.getOriginZ());
        // The wall is four deep; trains stop well in front of it so the engine never clips in.
        if (!com.snowyrails.train.TrainTravelLimits.intersects(frontZ,nextFrontZ,wz-18.0,wz+DRIFT_DEPTH+2.0)) {
            return false;
        }
        // Only a wall that actually exists blocks the line: on a fresh save the yeti is built
        // lazily, and the train must not stop in an empty field before the encounter exists.
        BlockPos rail = new BlockPos(route.getOriginX() - 2, route.getBedY() + 2, wz);
        if (!level.isLoaded(rail)) {
            return true;
        }
        return isDriftMissing(level, route) || level.getBlockState(rail)
                .is(com.snowyrails.registry.ModBlocks.YETI_SNOW_DRIFT.get());
    }

    public static void warnTrainBlocked(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 100L >= 20L) {
            return;
        }
        Component msg = Component.translatable("message.snowyrails.yeti.train_blocked")
                .withStyle(ChatFormatting.RED);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(msg, true);
        }
    }

    // ------------------------------------------------------------------ lair
    private static void buildLairIfMissing(ServerLevel level, RouteSavedData route) {
        BlockPos centre = lairCentre(route.getOriginX(), route.getBedY(), route.getOriginZ());
        if (!level.isLoaded(centre)) {
            return;
        }
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        // A hollowed snow bowl, open to the track, with an ice rim and a couple of frozen ribs.
        // It is carved out of open snow only: terrain, buildings and anything a player put down
        // are left exactly as they are (older worlds get the lair bolted onto the existing land).
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int dist = Math.abs(dx) + Math.abs(dz);
                BlockPos floor = centre.offset(dx, -1, dz);
                if (level.isLoaded(floor) && level.isEmptyBlock(floor)) {
                    level.setBlock(floor, snow, 2);
                }
                if (dist >= 4 && dist <= 6 && (dx + dz) % 2 == 0) {
                    for (int dy = 0; dy < 3; dy++) {
                        BlockPos wall = centre.offset(dx, dy, dz);
                        if (level.isLoaded(wall) && level.getBlockState(wall).canBeReplaced()) {
                            level.setBlock(wall, dy == 2 && Math.abs(dx) > 2 ? Blocks.ICE.defaultBlockState() : snow, 2);
                        }
                    }
                }
            }
        }
        // Clear the head-room a four-block creature needs, but only muffle loose snow: a valid
        // structure or a hand-placed block stays.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = 0; dy < 5; dy++) {
                    BlockPos air = centre.offset(dx, dy, dz);
                    if (!level.isLoaded(air)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(air);
                    if ((state.is(Blocks.SNOW)||state.is(Blocks.SNOW_BLOCK)||state.is(Blocks.POWDER_SNOW)||state.canBeReplaced()) && level.getBlockEntity(air) == null) {
                        level.setBlock(air, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        // A dead electric heater from the abandoned track gang: the visual anchor of the lair and
        // the in-world hint for the energy-drink recipe.
        BlockPos heater = centre.offset(3, 0, -5);
        if (level.isLoaded(heater) && level.getBlockState(heater).canBeReplaced()) {
            level.setBlock(heater, com.snowyrails.registry.ModBlocks.ELECTRIC_SPARK.get().defaultBlockState()
                    .setValue(com.snowyrails.block.ElectricSparkBlock.FACING, Direction.SOUTH), 2);
        }
        // Frozen carcasses: a warning that something huge lives here.
        for (int i = 0; i < 3; i++) {
            BlockPos bone = centre.offset(-4 + i * 4, 0, -4);
            if (level.isLoaded(bone) && level.getBlockState(bone).canBeReplaced()) {
                level.setBlock(bone, Blocks.BONE_BLOCK.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z), 2);
            }
        }
        directionHint(level, centre);
    }

    private static boolean lairMaterial(BlockState state) {
        return state.is(Blocks.SNOW)||state.is(Blocks.SNOW_BLOCK)||state.is(Blocks.POWDER_SNOW)
                ||state.is(Blocks.ICE)||state.is(Blocks.PACKED_ICE);
    }
    private static void clearLairBody(ServerLevel level,BlockPos centre) {
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<=4;y++) {
            var pos=centre.offset(x,y,z);
            if(level.hasChunkAt(pos)&&lairMaterial(level.getBlockState(pos))&&level.getBlockEntity(pos)==null)
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
        }
    }
    private static void updateLairAmbush(ServerLevel level,RouteSavedData route,YetiBossEntity yeti) {
        BlockPos home=lairCentre(route.getOriginX(),route.getBedY(),route.getOriginZ());
        if(!yeti.getPersistentData().getBoolean("AmbushInitialized")) {
            yeti.getPersistentData().putBoolean("AmbushInitialized",true);
            if(yeti.getTarget()==null&&yeti.distanceToSqr(home.getX(),home.getY(),home.getZ())<8*8) {
                yeti.getPersistentData().putBoolean("LairWaiting",true);yeti.setNoAi(true);
            }
        }
        if(!yeti.getPersistentData().getBoolean("LairWaiting"))return;
        clearLairBody(level,home);
        ServerPlayer target=level.players().stream().filter(p->!p.isCreative()&&!p.isSpectator()&&p.isAlive()
                &&p.distanceToSqr(home.getX(),home.getY(),home.getZ())<32*32
                &&level.canSeeSky(p.blockPosition().above())
                &&!p.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD)
                    .map(com.snowyrails.cold.PlayerColdData::isKnockedDown).orElse(false))
                .min(java.util.Comparator.comparingDouble(yeti::distanceToSqr)).orElse(null);
        if(target==null)return;
        Vec3 direction=target.position().subtract(yeti.position()).multiply(1,0,1).normalize();
        // Cut a body-wide breach, only inside the lair's original 11x11 footprint.
        for(int step=0;step<=7;step++) {
            BlockPos at=BlockPos.containing(yeti.position().add(direction.scale(step)));
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<=4;y++) {
                BlockPos pos=at.offset(x,y,z);
                if(Math.abs(pos.getX()-home.getX())>6||Math.abs(pos.getZ()-home.getZ())>6
                        ||!level.hasChunkAt(pos)||level.getBlockEntity(pos)!=null)continue;
                if(lairMaterial(level.getBlockState(pos)))level.destroyBlock(pos,false,yeti);
            }
        }
        yeti.getPersistentData().putBoolean("LairWaiting",false);yeti.setNoAi(false);
        yeti.setTarget(target);yeti.beginLairRush(target);
    }

    /** A few claw marks and tracks point from the lair towards the drift. */
    private static void directionHint(ServerLevel level, BlockPos centre) {
        for (int i = 0; i < 6; i++) {
            BlockPos p = centre.offset(2 + i, -1, 5 + i * 2);
            if (level.isLoaded(p) && level.getBlockState(p).isSolid()) {
                level.setBlock(p, Blocks.PACKED_ICE.defaultBlockState(), 2);
            }
        }
    }

    // ------------------------------------------------------------------ combat hooks
    /** Called every route tick: keeps the encounter present without force-loading anything. */
    public static void tick(ServerLevel level, RouteSavedData route) {
        if (route.isYetiDefeated()) {
            removeLeftoverDrifts(level,route);
            var home=lairCentre(route.getOriginX(),route.getBedY(),route.getOriginZ());
            for(var old:level.getEntitiesOfClass(YetiBossEntity.class,new AABB(home).inflate(256),
                    e->e.isRouteGuardian()||e.getPersistentData().getBoolean(ENTITY_TAG))) {
                old.getBossEvent().removeAllPlayers();old.discard();
            }
            return;
        }
        BlockPos centre = new BlockPos(route.getOriginX(), route.getBedY(), driftWorldZ(route.getOriginZ()));
        if (!level.isLoaded(centre)) {
            return;
        }
        YetiBossEntity guardian = findGuardian(level, route);
        if (guardian != null && guardian.isAlive()) {
            updateLairAmbush(level,route,guardian);
            // The avalanche is repaired from the outside, so knocking holes in it never opens the line.
            if (isDriftMissing(level, route) && level.getGameTime() % 40L == 0L) {
                buildDrift(level, route, false);
            }
            if (guardian.isDeadOrDying()) {
                return;
            }
            // Keep the boss near its lair if it is pulled far away by the train.
            if (guardian.distanceToSqr(centre.getX(), centre.getY(), centre.getZ()) > 220.0 * 220.0) {
                guardian.setTarget(null);
                guardian.getNavigation().stop();
            }
        }
    }

    /** Permanent removal is not a chunk unload. Release only this exact route guardian's record. */
    public static void handleRemoval(ServerLevel level,YetiBossEntity yeti,Entity.RemovalReason reason) {
        if(reason!=Entity.RemovalReason.DISCARDED&&reason!=Entity.RemovalReason.KILLED)return;
        var route=RouteSavedData.get(level);
        if(!route.isInitialized()||route.isYetiDefeated())return;
        if(YetiGuardianLedger.get(level).forgetDestroyed(route,yeti.getUUID())&&lastSpawned==yeti)lastSpawned=null;
    }

    /** Server-side hook used by the route manager when the yeti dies. */
    public static void handleDeath(ServerLevel level, YetiBossEntity yeti) {
        if(yeti.level()!=level||!yeti.hasAcceptedDeath())return;
        RouteSavedData route = RouteSavedData.get(level);
        if (!route.isInitialized()) {
            return;
        }
        if(yeti.getPersistentData().getBoolean("EncounterDeathHandled"))return;
        if (yeti.isRouteGuardian()||yeti.getPersistentData().getBoolean(ENTITY_TAG)
                ||yeti.getUUID().equals(YetiGuardianLedger.get(level).id(route))) {
            onGuardianDefeated(level, route, yeti);
        }
        // Even a manually spawned yeti drops a boulder's load of snow, but only the guardian opens the line.
        for (Entity entity : level.getEntities(yeti, yeti.getBoundingBox().inflate(24.0))) {
            if (entity instanceof YetiSnowball ball) {
                ball.discard();
            }
        }
    }

    /** Refuelled-with-yeti-coal helper used by the success message. */
    public static boolean isFireboxNearby(ServerLevel level, Vec3 pos, double radius) {
        BlockPos origin = BlockPos.containing(pos);
        int r = Mth.ceil(radius);
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-r, -r, -r),
                origin.offset(r, r, r))) {
            if (level.getBlockState(p).getBlock() instanceof TrainFireboxBlock && level.isLoaded(p)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ test hooks
    /** Package-visible: put the encounter back exactly as a fresh save would build it. */
    static void resetForTests(ServerLevel level, RouteSavedData route) {
        removeLeftoverDrifts(level, route);
        YetiBossEntity guardian = findGuardian(level, route);
        if (guardian != null) {
            guardian.discard();
        }
        for (YetiSnowball ball : level.getEntitiesOfClass(YetiSnowball.class,
                new AABB(new BlockPos(route.getOriginX(), route.getBedY(),
                        driftWorldZ(route.getOriginZ()))).inflate(64.0))) {
            ball.discard();
        }
        TrainBuilder.layRailsOnly(level, route.getOriginX(), route.getBedY(),
                driftWorldZ(route.getOriginZ()) - 2, driftWorldZ(route.getOriginZ()) + 6);
        buildDrift(level, route, false);
    }

    /** Test hook: create (or reuse) the guardian and hand the instance back directly. */
    public static YetiBossEntity findGuardianForTests(ServerLevel level, RouteSavedData route) {
        YetiBossEntity existing = findGuardian(level, route);
        if (existing != null) {
            return existing;
        }
        return spawnGuardian(level, route);
    }

    /** Test hook: forget and remove the guardian. */
    static void discardGuardianForTests(ServerLevel level, RouteSavedData route) {
        YetiBossEntity guardian = findGuardian(level, route);
        if (guardian != null) {
            guardian.discard();
        }
        lastSpawned = null;
    }
}
