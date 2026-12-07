package com.snowyrails.client.audio;

import com.snowyrails.client.ClientColdState;
import com.snowyrails.client.ClientTrainState;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Smooth looping howling winter wind sound played outdoors in the Overworld.
 * Crossfades gracefully between loud open winter gusts outside, hollow drafty wind
 * inside broken-window abandoned panel buildings, and a barely audible cozy whisper
 * behind the insulated double windows of the heated train wagons.
 */
public class ClientWindSoundInstance extends AbstractTickableSoundInstance {
    private float currentVol = 0.01F;
    private float gustPhase = 0.0F;

    public ClientWindSoundInstance() {
        super(ModSounds.WINTER_WIND.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 1.0F;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
        this.x = 0.0;
        this.y = 0.0;
        this.z = 0.0;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.isAlive() || mc.level.dimension() != Level.OVERWORLD) {
            this.stop();
            return;
        }

        gustPhase += 0.012F;
        float gustMod = 0.88F + 0.14F * Mth.sin(gustPhase) + 0.06F * Mth.sin(gustPhase * 2.7F + 1.1F);

        ClientColdState.Snapshot snap = ClientColdState.get(player.getId());
        boolean insideTrain = snap != null && snap.cozyReason() == CozyReason.TRAIN_AURA;
        boolean sealedIndoors = snap != null && snap.cozyReason() == CozyReason.INDOORS;

        BlockPos headPos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean seesSky = mc.level.isLoaded(headPos) && mc.level.canSeeSky(headPos);

        float targetVol;
        float targetPitch = 0.96F + 0.06F * Mth.sin(gustPhase * 0.65F);

        if (insideTrain) {
            // Very soft cozy distant wind whisper behind warm train windows
            targetVol = 0.042F * gustMod;
            targetPitch = 0.84F;
        } else if (sealedIndoors) {
            targetVol = 0.09F * gustMod;
            targetPitch = 0.88F;
        } else if (seesSky) {
            // Full howling winter wind outdoors (slightly stronger if riding open rear balcony at speed!)
            float spdBoost = Math.min(0.14F, Math.abs(ClientTrainState.getCurrentSpeed()) * 0.009F);
            boolean nearTrain = ClientTrainState.hasTrain()
                    && Math.abs(player.getZ() - ClientTrainState.getTrainWorldZ()) < 34.0;
            targetVol = (0.44F + (nearTrain ? spdBoost : 0.0F)) * gustMod;
            targetPitch = 0.98F + (nearTrain ? spdBoost * 0.45F : 0.0F) + 0.05F * Mth.sin(gustPhase * 0.7F);
        } else {
            // Inside abandoned dark Khrushchyovka with broken windows: hollow drafty wind!
            targetVol = 0.24F * gustMod;
            targetPitch = 0.90F + 0.04F * Mth.sin(gustPhase * 0.55F);
        }

        if (!ClientTrainState.isSnowfallEnabled()) {
            targetVol *= 0.55F;
        }

        currentVol = Mth.lerp(0.06F, currentVol, targetVol);
        this.volume = Math.max(0.002F, currentVol);
        this.pitch = Mth.lerp(0.05F, this.pitch, targetPitch);
    }
}
