package com.snowyrails.client.audio;

import com.snowyrails.SnowyRailsMod;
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
 *   <li>Follows the radio's live world position every tick (including on a moving Valkyrien Skies 2 train).</li>
 *   <li>Performs a gentle 0.6s vacuum-tube warm-up fade-in.</li>
 *   <li>Applies smooth cozy distance attenuation measured from the main camera (works seated &amp; walking).</li>
 *   <li>Streams either a built-in original radio station or a custom user {@code .ogg}/{@code .wav} file.</li>
 * </ul>
 */
public final class TrainRadioSoundInstance extends AbstractTickableSoundInstance {
    private static final int WARMUP_TICKS = 12;
    private static final double FULL_VOL_DIST = 9.0;
    private static final double MAX_HEAR_DIST = 29.0;

    private final BlockPos radioPos;
    @Nullable
    private final Path customFile;
    private int ageTicks = 0;

    public TrainRadioSoundInstance(BlockPos radioPos, SoundEvent event, @Nullable Path customFile) {
        super(event, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.radioPos = radioPos.immutable();
        this.customFile = customFile;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.LINEAR;
        this.relative = false;
        this.pitch = 1.0F;
        this.volume = 0.02F;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Vector3d w = ValkyrienSkiesBridge.blockCenterToWorld(mc.level, this.radioPos);
            this.x = w.x;
            this.y = w.y;
            this.z = w.z;
        } else {
            this.x = radioPos.getX() + 0.5;
            this.y = radioPos.getY() + 0.35;
            this.z = radioPos.getZ() + 0.5;
        }
    }

    public void stopNow() {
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
        if (mc.level == null || mc.player == null) {
            this.stop();
            return;
        }
        if (mc.level.isLoaded(radioPos) && !(mc.level.getBlockState(radioPos).getBlock() instanceof TrainRadioBlock)) {
            this.stop();
            return;
        }

        // Smoothly follow the moving train in live world coordinates
        Vector3d worldPos = ValkyrienSkiesBridge.blockCenterToWorld(mc.level, radioPos);
        this.x = worldPos.x;
        this.y = worldPos.y;
        this.z = worldPos.z;

        // Warm 0.6s vacuum-tube fade-in
        ageTicks++;
        float warmup = Math.min(1.0F, ageTicks / (float) WARMUP_TICKS);

        // Smooth cozy volume curve measured from the player's true world-space camera
        // (so sitting on the shipyard sofa beside the sleeping cat stays accurate!)
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double dist = Math.sqrt(cam.distanceToSqr(this.x, this.y, this.z));
        float distFactor;
        if (dist <= FULL_VOL_DIST) {
            distFactor = 1.0F;
        } else if (dist >= MAX_HEAR_DIST) {
            distFactor = 0.0F;
        } else {
            double t = (dist - FULL_VOL_DIST) / (MAX_HEAR_DIST - FULL_VOL_DIST);
            distFactor = (float) (0.5 * (1.0 + Math.cos(Math.PI * t)));
        }

        this.volume = Math.max(0.0F, Math.min(1.0F, ClientRadioManager.getVolume() * warmup * distFactor));
    }

    @NotNull
    @Override
    public CompletableFuture<AudioStream> getStream(@NotNull SoundBufferLibrary soundBuffers,
                                                    @NotNull Sound sound,
                                                    boolean looping) {
        if (customFile == null) {
            return super.getStream(soundBuffers, sound, looping);
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                return (AudioStream) CustomRadioAudioStream.open(customFile, looping);
            } catch (Exception ex) {
                SnowyRailsMod.LOGGER.warn("Failed to stream custom radio file {}: {}", customFile, ex.getMessage());
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    if (mc.player != null) {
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
        }, Util.backgroundExecutor()).thenCompose(stream -> {
            if (stream != null) {
                return CompletableFuture.completedFuture(stream);
            }
            return super.getStream(soundBuffers, sound, looping);
        });
    }
}
