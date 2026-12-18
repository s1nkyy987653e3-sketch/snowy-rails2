package com.snowyrails.train;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.RadioActionC2SPacket;
import com.snowyrails.network.TvActionC2SPacket;
import com.snowyrails.network.TvStateS2CPacket;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side registry of the dining-car televisions that are currently broadcasting.
 * Mirrors {@link ServerRadioManager}: the {@code LIT} block state and the channel file
 * name are shared with every player in the dimension so co-op crews watch the same
 * channel, and a TV that is broken or unloaded stops playing for everyone.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerTvManager {
    private static final double MAX_INTERACT_DIST_SQ = 10.0 * 10.0;

    public record TvEntry(String channelFile) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, TvEntry>> ACTIVE = new ConcurrentHashMap<>();

    private ServerTvManager() {
    }

    public static void handleAction(ServerPlayer sender, TvActionC2SPacket msg) {
        if (sender == null || !sender.isAlive() || sender.isSpectator()) {
            return;
        }
        if (com.snowyrails.cold.PlayerActionState.isIncapacitated(sender)) return;

        ServerLevel level = sender.serverLevel();
        BlockPos pos = msg.pos().immutable();
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof TrainTvBlock)) {
            return;
        }

        // VS2-safe reach check: the TV sits in the shipyard while the player may stand
        // in live world space (or on a seat that is itself a shipyard entity).
        if (!ShipInteractionReach.canReach(sender, level, pos, .55, MAX_INTERACT_DIST_SQ)) return;
        Vector3d w = ValkyrienSkiesBridge.blockCenterToWorld(level, pos);
        // Do not propagate a failed transform into sounds/network playback positions.
        if (w == null || !Double.isFinite(w.x) || !Double.isFinite(w.y) || !Double.isFinite(w.z)) return;

        if(!TrainPower.canUseDevice(level,pos)){
            ModNetwork.sendToPlayer(sender,new com.snowyrails.network.TvStateS2CPacket(pos.immutable(),false,"",true));
            stopTv(level,pos);
            if(state.getValue(TrainTvBlock.LIT))level.setBlock(pos,state.setValue(TrainTvBlock.LIT,false),3);
            return;
        }
        boolean playing = msg.playing() && !msg.powerOff();
        String channelFile = playing ? RadioActionC2SPacket.sanitizeFileName(msg.channelFile()) : "";

        if (state.getValue(TrainTvBlock.LIT) != playing) {
            level.setBlock(pos, state.setValue(TrainTvBlock.LIT, playing), 3);
        }

        // The soft wooden "clack" of the 1970s power switch is heard where the TV hangs.
        level.playSound(
                null,
                w.x, w.y, w.z,
                playing ? ModSounds.TV_SWITCH_ON.get() : ModSounds.TV_SWITCH_OFF.get(),
                SoundSource.RECORDS,
                playing ? 0.45F : 0.36F,
                playing ? (0.98F + level.random.nextFloat() * 0.06F) : 0.92F
        );

        Map<BlockPos, TvEntry> dimMap = ACTIVE.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        if (playing) {
            dimMap.put(pos, new TvEntry(channelFile));
        } else {
            dimMap.remove(pos);
        }

        TvStateS2CPacket sync = new TvStateS2CPacket(pos, playing, channelFile, false);
        for (ServerPlayer other : level.players()) {
            if (!other.getUUID().equals(sender.getUUID())) {
                ModNetwork.sendToPlayer(other, sync);
            }
        }
    }

    /** Called when the block is broken: the channel stops for everyone. */
    public static void stopTv(ServerLevel level, BlockPos pos) {
        Map<BlockPos, TvEntry> dimMap = ACTIVE.get(level.dimension());
        if (dimMap != null && dimMap.remove(pos) != null) {
            TvStateS2CPacket stopPkt = new TvStateS2CPacket(pos.immutable(), false, "", true);
            for (ServerPlayer sp : level.players()) {
                ModNetwork.sendToPlayer(sp, stopPkt);
            }
        }
    }

    /** Remove runtime playback owned by this train only, including unloaded shipyard sources. */
    public static void stopTrain(ServerLevel level,TrainSavedData train) {
        Map<BlockPos,TvEntry> entries=ACTIVE.get(level.dimension());
        if(entries==null)return;
        for(BlockPos pos:new ArrayList<>(entries.keySet())){
            if(!TrainPower.aboard(train,pos))continue;
            stopTv(level,pos);
            if(level.isLoaded(pos)){
                var state=level.getBlockState(pos);
                if(state.getBlock() instanceof TrainTvBlock&&state.getValue(TrainTvBlock.LIT))
                    level.setBlock(pos,state.setValue(TrainTvBlock.LIT,false),3);
            }
        }
    }

    public static void stopAll(ServerLevel level) {
        Map<BlockPos, TvEntry> dimMap = ACTIVE.remove(level.dimension());
        if (dimMap == null || dimMap.isEmpty()) {
            return;
        }
        List<BlockPos> positions = new ArrayList<>(dimMap.keySet());
        for (BlockPos pos : positions) {
            if (level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TrainTvBlock && state.getValue(TrainTvBlock.LIT)) {
                    level.setBlock(pos, state.setValue(TrainTvBlock.LIT, false), 3);
                }
            }
            TvStateS2CPacket stopPkt = new TvStateS2CPacket(pos, false, "", true);
            for (ServerPlayer sp : level.players()) {
                ModNetwork.sendToPlayer(sp, stopPkt);
            }
        }
    }

    /** Read-only replay gate: never loads chunks or restarts a powered-off device. */
    public static boolean canReplay(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TrainTvBlock && state.getValue(TrainTvBlock.LIT)
                && TrainPower.canUseDevice(level, pos);
    }

    private static void syncActiveToPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Map<BlockPos, TvEntry> dimMap = ACTIVE.get(level.dimension());
        if (dimMap == null || dimMap.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, TvEntry> e : dimMap.entrySet()) {
            // Runtime broadcasts are not persisted playback. Never replay stale/unloaded devices.
            if (!canReplay(level, e.getKey())) continue;
            ModNetwork.sendToPlayer(player, new TvStateS2CPacket(
                    e.getKey(), true, e.getValue().channelFile(), true
            ));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncActiveToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncActiveToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncActiveToPlayer(player);
        }
    }

    /** Chunk unload does not call block onRemove. Retire playback without querying/loading blocks. */
    @SubscribeEvent
    public static void onChunkUnload(net.minecraftforge.event.level.ChunkEvent.Unload event) {
        if(!(event.getLevel() instanceof ServerLevel level))return;
        var entries=ACTIVE.get(level.dimension());
        if(entries==null||entries.isEmpty())return;
        var chunk=event.getChunk().getPos();
        for(BlockPos pos:List.copyOf(entries.keySet())){
            if(Math.floorDiv(pos.getX(),16)==chunk.x&&Math.floorDiv(pos.getZ(),16)==chunk.z)
                stopTv(level,pos);
        }
    }

    /** Final safety net between integrated-server worlds; never persist or replay runtime playback. */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ACTIVE.remove(level.dimension());
        }
    }
}
