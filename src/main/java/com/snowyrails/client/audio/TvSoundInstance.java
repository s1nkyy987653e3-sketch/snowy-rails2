package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.audio.RadioOcclusion;
import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Tickable streaming sound of a dining-car TV.
 *
 * <p>Deliberately a sibling of {@link TrainRadioSoundInstance} instead of a subclass:
 * the radio is tuned for music, the TV for speech. It reuses exactly the same
 * acoustics (distance gain, block occlusion, low-pass) but swaps the source:
 * a sidecar {@code .ogg}/{@code .wav} track run through {@link TvPcmFilter}, or the
 * built-in {@code tv_static} snow when a channel has no sound file.</p>
 */
public final class TvSoundInstance extends AbstractTickableSoundInstance {
    private static final int WARMUP_TICKS = 8;

    private final BlockPos tvPos;
    private final net.minecraft.client.multiplayer.ClientLevel playbackLevel;
    @Nullable
    private final Path sidecar;
    private volatile boolean disposed;
    private int ageTicks = 0;
    private float smoothedObstruction = 0.0F;
    private volatile float targetMuffling = 0.0F;

    public TvSoundInstance(BlockPos tvPos, @Nullable Path sidecar) {
        super(sidecar != null ? ModSounds.TV_CUSTOM.get() : ModSounds.TV_STATIC.get(),
                SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.tvPos = tvPos.immutable();
        this.playbackLevel = Minecraft.getInstance().level;
        this.sidecar = sidecar;
        this.looping = true;
        this.delay = 0;
        // Same listener-centred approach as the radio: distance and occlusion are
        // computed below, so OpenAL must not apply its own falloff on top.
        this.attenuation = Attenuation.NONE;
        this.relative = true;
        this.x = this.y = this.z = 0.0;
        this.pitch = 1.0F;
        this.volume = 0.02F;
    }

    public void stopNow() {
        disposed = true;
        this.stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return !this.isStopped();
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level != playbackLevel) {
            this.stopNow();
            return;
        }
        if (!mc.level.isLoaded(tvPos)) {
            this.volume = 0.0F;
            return;
        }
        if (!(mc.level.getBlockState(tvPos).getBlock() instanceof TrainTvBlock)) {
            this.stopNow();
            return;
        }

        Vector3d sourceWorld = ValkyrienSkiesBridge.blockCenterToWorld(mc.level, tvPos);
        var cameraEntity = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
        Vec3 ear = cameraEntity.getEyePosition();
        Vector3d earWorld = ValkyrienSkiesBridge.positionToWorld(mc.level, ear.x, ear.y, ear.z);
        Vec3 fromWorld = new Vec3(sourceWorld.x, sourceWorld.y, sourceWorld.z);
        Vec3 toWorld = new Vec3(earWorld.x, earWorld.y, earWorld.z);
        double distance = fromWorld.distanceTo(toWorld);

        float obstruction = 0.0F;
        if (distance < RadioAcousticsMath.MAX_HEARING_DISTANCE) {
            Vector3d localEar = ValkyrienSkiesBridge.worldToShipForBlock(
                    mc.level, tvPos, earWorld.x, earWorld.y, earWorld.z);
            if (localEar != null) {
                Vec3 localSource = new Vec3(tvPos.getX() + 0.5, tvPos.getY() + 0.55, tvPos.getZ() + 0.5);
                obstruction += RadioOcclusion.trace(mc.level, localSource,
                        new Vec3(localEar.x, localEar.y, localEar.z), tvPos);
                obstruction += RadioOcclusion.trace(mc.level, fromWorld, toWorld, BlockPos.containing(fromWorld));
            } else {
                obstruction += RadioOcclusion.trace(mc.level, fromWorld, toWorld, tvPos);
            }
        }
        obstruction = Math.min(RadioAcousticsMath.MAX_OBSTRUCTION, obstruction);
        smoothedObstruction += (obstruction - smoothedObstruction) * 0.35F;
        targetMuffling = RadioAcousticsMath.muffling(smoothedObstruction);

        ageTicks++;
        float warmup = Math.min(1.0F, ageTicks / (float) WARMUP_TICKS);
        // TV speech sits a little behind music: 0.85 of the chosen volume.
        float gain = ClientTvManager.getVolume() * 0.85F * warmup
                * RadioAcousticsMath.distanceGain(distance)
                * RadioAcousticsMath.obstructionGain(smoothedObstruction);
        this.volume = Math.max(0.0F, Math.min(1.0F, gain));
    }

    @NotNull
    @Override
    public CompletableFuture<AudioStream> getStream(@NotNull SoundBufferLibrary soundBuffers,
                                                    @NotNull Sound sound,
                                                    boolean looping) {
        if (sidecar == null) {
            return super.getStream(soundBuffers, sound, looping)
                    .thenApply(stream -> new FilteredRadioAudioStream(
                        com.snowyrails.audio.MediaResourceGate.accept(stream, () -> !disposed), () -> targetMuffling));
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                return (AudioStream) TvSidecarAudioStream.open(sidecar);
            } catch (Exception ex) {
                SnowyRailsMod.LOGGER.warn("Failed to stream TV sound {}: {}", sidecar, ex.getMessage());
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    if (!disposed && mc.level == playbackLevel && mc.player != null) {
                        mc.player.displayClientMessage(
                                Component.translatable("message.snowyrails.tv.audio_error",
                                                sidecar.getFileName().toString())
                                        .withStyle(net.minecraft.ChatFormatting.YELLOW),
                                false
                        );
                    }
                });
                return null;
            }
        }, Util.backgroundExecutor()).thenCompose(stream -> stream != null
                ? CompletableFuture.completedFuture(stream)
                : super.getStream(soundBuffers, sound, looping))
                .thenApply(stream -> new FilteredRadioAudioStream(
                        com.snowyrails.audio.MediaResourceGate.accept(stream, () -> !disposed), () -> targetMuffling));
    }
}
