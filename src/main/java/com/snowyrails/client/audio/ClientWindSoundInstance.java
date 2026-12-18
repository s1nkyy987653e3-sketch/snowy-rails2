package com.snowyrails.client.audio;

import com.snowyrails.client.ClientColdState;
import com.snowyrails.client.ClientTrainState;
import com.snowyrails.client.ClientWinterAtmosphere;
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

        float gust = ClientWinterAtmosphere.getBlizzardGust();
        float gustMod = 0.70F + 0.55F * gust;

        ClientColdState.Snapshot snap = ClientColdState.get(player.getId());
        boolean insideTrain = snap != null && (snap.cozyReason() == CozyReason.TRAIN_AURA || snap.cozyReason() == CozyReason.TRAIN_COOLING);
        boolean sealedIndoors = snap != null && (snap.cozyReason() == CozyReason.INDOORS
                || snap.cozyReason() == CozyReason.STATION_SHELTER);

        BlockPos headPos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean seesSky = mc.level.isLoaded(headPos) && mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,headPos.getX(),headPos.getZ())<=headPos.getY();

        float targetVol;
        float targetPitch = 0.93F + 0.09F * gust;

        if (insideTrain) {
            // Enclosed train remains acoustically sheltered even when its fire cools.
            targetVol = 0.0F;
            targetPitch = 0.84F;
        } else if (sealedIndoors) {
            targetVol = 0.0F;
            targetPitch = 0.88F;
        } else if (seesSky) {
            // Full howling winter wind outdoors (slightly stronger if riding open rear balcony at speed!)
            float spdBoost = Math.min(0.14F, Math.abs(ClientTrainState.getCurrentSpeed()) * 0.009F);
            boolean nearTrain = ClientTrainState.hasTrain()
                    && Math.abs(player.getX() - ClientTrainState.getTrackOriginX()) < 12.0
                    && Math.abs(player.getZ() - ClientTrainState.getTrainWorldZ()) < 34.0;
            targetVol = (0.44F + (nearTrain ? spdBoost : 0.0F)) * gustMod;
            targetPitch = 0.94F + 0.08F * gust + (nearTrain ? spdBoost * 0.45F : 0.0F);
        } else {
            // A solid roof suppresses the outdoor howl independently of heat sources.
            targetVol = 0.0F;
            targetPitch = 0.88F + 0.05F * gust;
        }

        if (!ClientTrainState.isSnowfallEnabled()) {
            targetVol *= 0.55F;
        }

        currentVol = Mth.lerp(0.06F, currentVol, targetVol);
        this.volume = currentVol < 0.001F ? 0.0F : currentVol;
        this.pitch = Mth.lerp(0.05F, this.pitch, targetPitch);
    }
}
