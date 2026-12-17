package com.snowyrails.train;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.RadioActionC2SPacket;
import com.snowyrails.network.RadioStateS2CPacket;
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
 * Tracks active retro tube radios ("ВЭФ") across dimensions so co-op players hear
 * the same warm stations turning on, tuning, and turning off in sync.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerRadioManager {
    public static final int BUILTIN_STATION_COUNT = 3;
    private static final double MAX_INTERACT_DIST_SQ = 10.0 * 10.0;

    public record RadioEntry(byte builtinIndex, String customFile) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, RadioEntry>> ACTIVE = new ConcurrentHashMap<>();

    private ServerRadioManager() {
    }

    public static void handleAction(ServerPlayer sender, RadioActionC2SPacket msg) {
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
        if (!(state.getBlock() instanceof TrainRadioBlock)) {
            return;
        }

        // VS2-safe reach check (handles walking in world space AND sitting on shipyard seats!)
        if (!ShipInteractionReach.canReach(sender, level, pos, .35, MAX_INTERACT_DIST_SQ)) return;
        Vector3d w = ValkyrienSkiesBridge.blockCenterToWorld(level, pos);
        // Do not propagate a failed transform into sounds/network playback positions.
        if (w == null || !Double.isFinite(w.x) || !Double.isFinite(w.y) || !Double.isFinite(w.z)) return;

        if(!TrainPower.canUseDevice(level,pos)){
            ModNetwork.sendToPlayer(sender,new com.snowyrails.network.RadioStateS2CPacket(pos.immutable(),false,(byte)0,"",true));
            stopRadio(level,pos);
            if(state.getValue(TrainRadioBlock.LIT))level.setBlock(pos,state.setValue(TrainRadioBlock.LIT,false),3);
            return;
        }
        boolean playing = msg.playing();
        byte builtinIdx = (byte) Math.max(0, Math.min(BUILTIN_STATION_COUNT - 1, msg.builtinIndex()));
        String customFile = RadioActionC2SPacket.sanitizeFileName(msg.customFile());

        if (state.getValue(TrainRadioBlock.LIT) != playing) {
            level.setBlock(pos, state.setValue(TrainRadioBlock.LIT, playing), 3);
        }

        // Play a soft, cozy wooden knob click & gentle warm tube tuning sweep in world space
        level.playSound(
                null,
                w.x, w.y, w.z,
                ModSounds.RADIO_STATIC.get(),
                SoundSource.RECORDS,
                playing ? 0.42F : 0.28F,
                playing ? (0.96F + level.random.nextFloat() * 0.08F) : 0.80F
        );

        Map<BlockPos, RadioEntry> dimMap = ACTIVE.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        if (playing) {
            dimMap.put(pos, new RadioEntry(builtinIdx, customFile));
        } else {
            dimMap.remove(pos);
        }

        RadioStateS2CPacket sync = new RadioStateS2CPacket(pos, playing, builtinIdx, customFile, false);
        for (ServerPlayer other : level.players()) {
            if (!other.getUUID().equals(sender.getUUID())) {
                ModNetwork.sendToPlayer(other, sync);
            }
        }
    }

    public static void stopRadio(ServerLevel level, BlockPos pos) {
        Map<BlockPos, RadioEntry> dimMap = ACTIVE.get(level.dimension());
        if (dimMap != null && dimMap.remove(pos) != null) {
            RadioStateS2CPacket stopPkt = new RadioStateS2CPacket(pos.immutable(), false, (byte) 0, "", true);
            for (ServerPlayer sp : level.players()) {
                ModNetwork.sendToPlayer(sp, stopPkt);
            }
        }
    }

    /** Remove runtime playback owned by this train only, including unloaded shipyard sources. */
    public static void stopTrain(ServerLevel level,TrainSavedData train) {
        Map<BlockPos,RadioEntry> entries=ACTIVE.get(level.dimension());
        if(entries==null)return;
        for(BlockPos pos:new ArrayList<>(entries.keySet())){
            if(!TrainPower.aboard(train,pos))continue;
            stopRadio(level,pos);
            if(level.isLoaded(pos)){
                var state=level.getBlockState(pos);
                if(state.getBlock() instanceof TrainRadioBlock&&state.getValue(TrainRadioBlock.LIT))
                    level.setBlock(pos,state.setValue(TrainRadioBlock.LIT,false),3);
            }
        }
    }

    public static void stopAll(ServerLevel level) {
        Map<BlockPos, RadioEntry> dimMap = ACTIVE.remove(level.dimension());
        if (dimMap == null || dimMap.isEmpty()) {
            return;
        }
        List<BlockPos> positions = new ArrayList<>(dimMap.keySet());
        for (BlockPos pos : positions) {
            if (level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TrainRadioBlock && state.getValue(TrainRadioBlock.LIT)) {
                    level.setBlock(pos, state.setValue(TrainRadioBlock.LIT, false), 3);
                }
            }
            RadioStateS2CPacket stopPkt = new RadioStateS2CPacket(pos, false, (byte) 0, "", true);
            for (ServerPlayer sp : level.players()) {
                ModNetwork.sendToPlayer(sp, stopPkt);
            }
        }
    }

    /** Read-only replay gate: never loads chunks or restarts a powered-off device. */
    public static boolean canReplay(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TrainRadioBlock && state.getValue(TrainRadioBlock.LIT)
                && TrainPower.canUseDevice(level, pos);
    }

    private static void syncActiveToPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Map<BlockPos, RadioEntry> dimMap = ACTIVE.get(level.dimension());
        if (dimMap == null || dimMap.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, RadioEntry> e : dimMap.entrySet()) {
            // Runtime broadcasts are not persisted playback. Never replay stale/unloaded devices.
            if (!canReplay(level, e.getKey())) continue;
            RadioEntry entry = e.getValue();
            ModNetwork.sendToPlayer(player, new RadioStateS2CPacket(
                    e.getKey(), true, entry.builtinIndex(), entry.customFile(), true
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
                stopRadio(level,pos);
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
