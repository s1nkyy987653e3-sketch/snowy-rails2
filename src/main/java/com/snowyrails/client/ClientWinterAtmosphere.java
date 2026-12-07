package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.audio.ClientWindSoundInstance;
import com.snowyrails.cold.CozyReason;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Outdoor winter atmosphere in the Overworld:
 * - Smooth looping howling winter wind ({@link ClientWindSoundInstance}) loud outside,
 *   drafty inside broken-window ruins, and softly muffled inside the warm train.
 * - Gentle drifting {@link ParticleTypes#SNOWFLAKE} particles strictly where {@code canSeeSky}
 *   is true — never leaking into the enclosed heated wagons.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientWinterAtmosphere {
    private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();
    @Nullable
    private static ClientWindSoundInstance windSound;

    private ClientWinterAtmosphere() {
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopWind();
    }

    private static void stopWind() {
        if (windSound != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) {
                mc.getSoundManager().stop(windSound);
            }
            windSound = null;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level.dimension() != Level.OVERWORLD) {
            stopWind();
            return;
        }
        if (mc.isPaused()) {
            return;
        }

        // Keep continuous howling winter wind loop running seamlessly in Overworld
        if (windSound == null || windSound.isStopped() || !mc.getSoundManager().isActive(windSound)) {
            windSound = new ClientWindSoundInstance();
            mc.getSoundManager().play(windSound);
        }

        if (!ClientTrainState.isSnowfallEnabled()) {
            return;
        }

        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        RandomSource rng = mc.level.random;

        // If inside the warm train, push spawn ring outside the 7-wide carriage so snow glides ONLY outside the windows!
        ClientColdState.Snapshot snap = ClientColdState.get(mc.player.getId());
        boolean insideTrain = snap != null && snap.cozyReason() == CozyReason.TRAIN_AURA;
        double minLateralX = insideTrain ? 4.4 : 0.0;
        int count = insideTrain ? 6 : 10;

        for (int i = 0; i < count; i++) {
            double ox = (rng.nextDouble() - 0.5) * 34.0;
            if (insideTrain && Math.abs(ox) < minLateralX) {
                ox = (ox >= 0.0 ? 1.0 : -1.0) * (minLateralX + rng.nextDouble() * 11.0);
            }
            double oz = (rng.nextDouble() - 0.5) * 34.0;
            double oy = 1.5 + rng.nextDouble() * 11.0;

            double px = cam.x + ox;
            double py = cam.y + oy;
            double pz = cam.z + oz;

            CURSOR.set(Math.floor(px), Math.floor(py), Math.floor(pz));
            if (!mc.level.isLoaded(CURSOR) || !mc.level.canSeeSky(CURSOR)) {
                continue;
            }
            if (!mc.level.getBlockState(CURSOR).isAir()) {
                continue;
            }

            double windX = 0.018 + (rng.nextDouble() - 0.5) * 0.02;
            double fallY = -(0.032 + rng.nextDouble() * 0.025);
            double windZ = (rng.nextDouble() - 0.5) * 0.024 - (insideTrain ? ClientTrainState.getCurrentSpeed() * 0.012 : 0.0);

            mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, windX, fallY, windZ);
        }
    }
}
