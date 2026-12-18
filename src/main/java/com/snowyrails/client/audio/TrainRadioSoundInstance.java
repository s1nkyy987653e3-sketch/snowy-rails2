package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.audio.RadioOcclusion;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.ChatFormatting;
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
 * Tickable streaming sound instance for the retro Soviet tube radio ("ВЭФ").
 * <ul>
 *   <li>Tracks the radio and listener in world and VS2 shipyard coordinates.</li>
 *   <li>Uses listener-centred audio, so HRTF/camera orientation cannot falsely muffle the radio.</li>
 *   <li>Fades with distance and applies real block-occlusion gain and low-pass filtering.</li>
 *   <li>Streams either a built-in station or a custom user {@code .ogg}/{@code .wav} file.</li>
 * </ul>
 */
public final class TrainRadioSoundInstance extends AbstractTickableSoundInstance {
    private static final int WARMUP_TICKS = 12;

    private final BlockPos radioPos;
    private final net.minecraft.client.multiplayer.ClientLevel playbackLevel;
    @Nullable
    private final Path customFile;
    private volatile boolean disposed;
    private int ageTicks = 0;
    private int missingBlockTicks;
    private volatile boolean completed;
    public boolean completed(){return completed;}
    public boolean disposed(){return disposed;}
    public int ageTicks(){return ageTicks;}
    private float smoothedObstruction = 0.0F;
    // Written by the client tick thread and read while streaming on the sound thread.
    private volatile float targetMuffling = 0.0F;

    public TrainRadioSoundInstance(BlockPos radioPos, SoundEvent event, @Nullable Path customFile) {
        super(event, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.radioPos = radioPos.immutable();
        this.playbackLevel = Minecraft.getInstance().level;
        this.customFile = customFile;
        this.looping = false;
        this.delay = 0;
        // A centred, listener-relative source avoids the HRTF rear-facing coloration.
        // Distance and occlusion are calculated below instead of applying OpenAL's
        // linear falloff a second time. This intentionally trades directional panning
        // for a tone/volume that does not change merely when the listener turns.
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
        ageTicks++;
        if (mc.level == null || mc.player == null || mc.level != playbackLevel) {
            this.stopNow();
            return;
        }
        if (!mc.level.isLoaded(radioPos)) {
            this.volume = 0.0F;
            return;
        }
        if (!(mc.level.getBlockState(radioPos).getBlock() instanceof TrainRadioBlock)) {
            this.volume=0.0F;
            if(++missingBlockTicks>=40)this.stopNow();
            return;
        }
        missingBlockTicks=0;

        Vector3d sourceWorld = ValkyrienSkiesBridge.blockCenterToWorld(mc.level, radioPos);
        // Use the camera entity's ears, not a third-person camera orbiting its head:
        // rotating in place must not change distance or cast a ray through a new wall.
        var cameraEntity = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
        Vec3 ear = cameraEntity.getEyePosition();
        Vector3d earWorld = ValkyrienSkiesBridge.positionToWorld(mc.level, ear.x, ear.y, ear.z);
        if(sourceWorld==null||earWorld==null||!Double.isFinite(sourceWorld.x)||!Double.isFinite(sourceWorld.y)
                ||!Double.isFinite(sourceWorld.z)||!Double.isFinite(earWorld.x)||!Double.isFinite(earWorld.y)||!Double.isFinite(earWorld.z)){
            this.volume=0.0F;return;
        }
        Vec3 fromWorld = new Vec3(sourceWorld.x, sourceWorld.y, sourceWorld.z);
        Vec3 toWorld = new Vec3(earWorld.x, earWorld.y, earWorld.z);
        double distance = fromWorld.distanceTo(toWorld);

        float obstruction = 0.0F;
        if (distance < RadioAcousticsMath.MAX_HEARING_DISTANCE) {
            Vector3d localEar = ValkyrienSkiesBridge.worldToShipForBlock(
                    mc.level, radioPos, earWorld.x, earWorld.y, earWorld.z);
            if (localEar != null) {
                // VS2 stores the train's blocks in the shipyard. World-only raycasts
                // miss those walls entirely, particularly while the train is moving.
                Vec3 localSource = new Vec3(radioPos.getX() + 0.5, radioPos.getY() + 0.35, radioPos.getZ() + 0.5);
                obstruction += RadioOcclusion.trace(mc.level, localSource,
                        new Vec3(localEar.x, localEar.y, localEar.z), radioPos);
                // Also include ordinary world blocks between the ship and the listener.
                obstruction += RadioOcclusion.trace(mc.level, fromWorld, toWorld, BlockPos.containing(fromWorld));
            } else {
                obstruction += RadioOcclusion.trace(mc.level, fromWorld, toWorld, radioPos);
            }
        }
        obstruction = Math.min(RadioAcousticsMath.MAX_OBSTRUCTION, obstruction);
        smoothedObstruction += (obstruction - smoothedObstruction) * 0.35F;
        targetMuffling = RadioAcousticsMath.muffling(smoothedObstruction);

        float warmup = Math.min(1.0F, ageTicks / (float) WARMUP_TICKS);
        float gain = ClientRadioManager.getVolume() * warmup * RadioAcousticsMath.distanceGain(distance)
                * RadioAcousticsMath.obstructionGain(smoothedObstruction);
        this.volume = Math.max(0.0F, Math.min(1.0F, gain));
    }

    @NotNull
    @Override
    public CompletableFuture<AudioStream> getStream(@NotNull SoundBufferLibrary soundBuffers,
                                                    @NotNull Sound sound,
                                                    boolean looping) {
        CompletableFuture<AudioStream> raw;
        if (customFile == null) {
            raw = super.getStream(soundBuffers, sound, looping);
        } else {
            raw = CompletableFuture.supplyAsync(() -> {
                try {
                    return (AudioStream) CustomRadioAudioStream.open(customFile, looping);
                } catch (Exception ex) {
                    SnowyRailsMod.LOGGER.warn("Failed to stream custom radio file {}: {}", customFile, ex.getMessage());
                    Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> {
                        if (!disposed && mc.level == playbackLevel && mc.player != null) {
                            mc.player.displayClientMessage(
                                    Component.translatable("message.snowyrails.radio.load_error",
                                                    customFile.getFileName().toString())
                                            .withStyle(ChatFormatting.YELLOW),
                                    false
                            );
                        }
                    });
                    return null;
                }
            }, Util.backgroundExecutor()).thenCompose(stream -> stream != null
                    ? CompletableFuture.completedFuture(stream)
                    : super.getStream(soundBuffers, sound, looping));
        }
        return raw.thenApply(stream -> new FilteredRadioAudioStream(
                        new CompletionAudioStream(com.snowyrails.audio.MediaResourceGate.accept(stream, () -> !disposed),
                                () -> completed=true), () -> targetMuffling));
    }
}
