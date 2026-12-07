package com.snowyrails.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.audio.ClientWindSoundInstance;
import com.snowyrails.cold.CozyReason;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * A low-cost winter atmosphere: the same slow gust drives fog, wind and snow. The heated train
 * keeps its clear view and muffled wind; particles are never intentionally spawned inside it.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientWinterAtmosphere {
    private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();
    @Nullable
    private static ClientWindSoundInstance windSound;
    private static float gust = 0.35F;
    private static float prevGust = gust;
    private static float exposure = 0.0F;
    private static float prevExposure = 0.0F;

    private ClientWinterAtmosphere() { }

    /** Shared with the wind sound, so audible and visible gusts rise and fall together. */
    public static float getBlizzardGust() {
        return gust;
    }

    private static float interpolatedGust(float partial) {
        return Mth.lerp(partial, prevGust, gust);
    }

    private static float interpolatedExposure(float partial) {
        return Mth.clamp(Mth.lerp(partial, prevExposure, exposure), 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopWind();
        gust = prevGust = 0.35F;
        exposure = prevExposure = 0.0F;
    }

    private static void stopWind() {
        if (windSound != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) mc.getSoundManager().stop(windSound);
            windSound = null;
        }
    }

    private static boolean isWinterWorld(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.level.dimension() == Level.OVERWORLD;
    }

    private static boolean isTrain(ClientColdState.Snapshot snap) {
        return snap != null && snap.cozyReason() == CozyReason.TRAIN_AURA;
    }

    private static boolean canSeeSky(Minecraft mc, Vec3 pos) {
        CURSOR.set(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
        return mc.level != null && mc.level.isLoaded(CURSOR) && mc.level.canSeeSky(CURSOR);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!isWinterWorld(mc)) {
            stopWind();
            exposure = prevExposure = 0.0F;
            return;
        }
        if (mc.isPaused()) return;

        prevGust = gust;
        // Game time keeps moving even in the preset's permanent night. The two long waves
        // avoid a mechanical, rapidly repeating wind and are synchronized with the sound.
        float t = (mc.level.getGameTime() % 120000L);
        float targetGust = Mth.clamp(0.48F + 0.27F * Mth.sin(t * 0.010F)
                + 0.21F * Mth.sin(t * 0.0041F + 1.4F), 0.04F, 1.0F);
        gust = Mth.lerp(0.035F, gust, targetGust);

        if (windSound == null || windSound.isStopped() || !mc.getSoundManager().isActive(windSound)) {
            windSound = new ClientWindSoundInstance();
            mc.getSoundManager().play(windSound);
        }

        ClientColdState.Snapshot snap = ClientColdState.get(mc.player.getId());
        boolean insideTrain = isTrain(snap);
        boolean protectedInterior = insideTrain || (snap != null
                && (snap.cozyReason() == CozyReason.INDOORS || snap.cozyReason() == CozyReason.STATION_SHELTER));
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        boolean sky = canSeeSky(mc, cam);
        prevExposure = exposure;
        float targetExposure = protectedInterior ? 0.0F : (sky ? 1.0F : 0.30F);
        if (!ClientTrainState.isSnowfallEnabled()) targetExposure = 0.0F;
        exposure = Mth.lerp(0.10F, exposure, targetExposure);

        if (!ClientTrainState.isSnowfallEnabled()) return;
        RandomSource rng = mc.level.random;

        // Measure the spawn ring from the track centre, not the camera (which may be at a
        // carriage window). Leave extra space on the upwind side for drifting snowflakes.
        // A sky/air check for every particle also prevents snow in roofs and enclosed rooms.
        int flakes = insideTrain ? (ClientTrainState.hasTrain() ? 4 : 0) : 6 + Math.round(gust * 5.0F);
        for (int i = 0; i < flakes; i++) {
            double px = cam.x + (rng.nextDouble() - 0.5) * 32.0;
            if (insideTrain) {
                double centerX = ClientTrainState.getTrackOriginX() + 0.5;
                double dx = px - centerX;
                double minimum = dx < 0.0 ? 14.0 : 8.0;
                if (Math.abs(dx) < minimum) {
                    px = centerX + (dx < 0.0 ? -1.0 : 1.0) * (minimum + rng.nextDouble() * (17.0 - minimum));
                }
            }
            double oz = (rng.nextDouble() - 0.5) * 32.0;
            double py = cam.y + 1.5 + rng.nextDouble() * 10.0;
            double pz = cam.z + oz;
            CURSOR.set(Mth.floor(px), Mth.floor(py), Mth.floor(pz));
            if (!mc.level.isLoaded(CURSOR) || !mc.level.canSeeSky(CURSOR)
                    || !mc.level.getBlockState(CURSOR).isAir()) continue;
            double windX = 0.022 + gust * 0.052 + (rng.nextDouble() - 0.5) * 0.015;
            double fallY = -(0.030 + rng.nextDouble() * 0.025);
            double windZ = (rng.nextDouble() - 0.5) * 0.025
                    - (insideTrain ? ClientTrainState.getCurrentSpeed() * 0.012 : 0.0);
            mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, windX, fallY, windZ);
        }

        if (!insideTrain && sky) {
            // At most two ground-hugging spindrift particles per tick, and only near the player.
            int wisps = gust > 0.65F ? 2 : 1;
            for (int i = 0; i < wisps; i++) {
                double px = cam.x + (rng.nextDouble() - 0.5) * 18.0;
                double pz = cam.z + (rng.nextDouble() - 0.5) * 18.0;
                int x = Mth.floor(px), z = Mth.floor(pz);
                CURSOR.set(x, Mth.floor(cam.y), z);
                if (!mc.level.isLoaded(CURSOR)) continue;
                int groundY = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(groundY - cam.y) > 4.0) continue;
                CURSOR.set(x, groundY, z);
                if (!mc.level.canSeeSky(CURSOR) || !mc.level.getBlockState(CURSOR).isAir()) continue;
                mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, groundY + 0.15, pz,
                        0.07 + gust * 0.09, 0.004, (rng.nextDouble() - 0.5) * 0.025);
            }
            if (mc.player.tickCount % 4 == 0) {
                double px = cam.x + (rng.nextDouble() - 0.5) * 14.0;
                double py = cam.y + rng.nextDouble() * 4.0;
                double pz = cam.z + (rng.nextDouble() - 0.5) * 14.0;
                CURSOR.set(Mth.floor(px), Mth.floor(py), Mth.floor(pz));
                if (mc.level.isLoaded(CURSOR) && mc.level.canSeeSky(CURSOR) && mc.level.getBlockState(CURSOR).isAir()) {
                    mc.level.addParticle(ParticleTypes.WHITE_ASH, px, py, pz, 0.03 + gust * 0.04, -0.01, 0.0);
                }
            }
        }

        // A very small visible breath in the cold, never in the train or another cozy shelter.
        if (!insideTrain && snap != null && snap.activeInCold() && !snap.isCozy()
                && mc.player.tickCount % 58 == 0) {
            Vec3 eye = mc.player.getEyePosition();
            Vec3 look = mc.player.getLookAngle();
            Vec3 mouth = eye.add(look.scale(0.55)).add(0.0, -0.18, 0.0);
            CURSOR.set(Mth.floor(mouth.x), Mth.floor(mouth.y), Mth.floor(mouth.z));
            if (mc.level.isLoaded(CURSOR) && mc.level.getBlockState(CURSOR).isAir()) {
                mc.level.addParticle(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z,
                        look.x * 0.012 + gust * 0.018, 0.008, look.z * 0.012);
            }
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (!isWinterWorld(mc) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float amount = interpolatedExposure((float) event.getPartialTick())
                * (0.10F + 0.13F * interpolatedGust((float) event.getPartialTick()));
        event.setRed(Mth.lerp(amount, event.getRed(), 0.29F));
        event.setGreen(Mth.lerp(amount, event.getGreen(), 0.40F));
        event.setBlue(Mth.lerp(amount, event.getBlue(), 0.50F));
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (!isWinterWorld(mc) || event.getType() != FogType.NONE
                || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
                || mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS)) return;
        float partial = (float) event.getPartialTick();
        float amount = interpolatedExposure(partial);
        float oldFar = event.getFarPlaneDistance();
        if (amount < 0.01F || oldFar <= 12.0F) return;
        float stormFar = Mth.lerp(interpolatedGust(partial), 94.0F, 54.0F);
        float far = Mth.lerp(amount, oldFar, Math.min(oldFar, stormFar));
        // Never increase the chosen view distance, including low-render-distance settings.
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(Mth.lerp(amount, event.getNearPlaneDistance(),
                Math.min(event.getNearPlaneDistance(), far * 0.36F)));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!isWinterWorld(mc) || mc.player.isSpectator() || event.getCamera().getEntity() != mc.player) return;
        ClientColdState.Snapshot snap = ClientColdState.get(mc.player.getId());
        if (snap == null || !snap.activeInCold() || snap.isCozy() || isTrain(snap)) return;
        float partial = (float) event.getPartialTick();
        float remaining = snap.maxColdTicks() <= 0 ? 1.0F : snap.coldTimerTicks() / (float) snap.maxColdTicks();
        float chill = Mth.clamp((0.60F - remaining) / 0.60F, 0.0F, 1.0F);
        float t = ClientColdState.getAnimTime(partial);
        float burst = Mth.clamp((Mth.sin(t * 0.055F) - 0.55F) / 0.45F, 0.0F, 1.0F);
        float shake = chill * burst * 0.18F;
        event.setPitch(event.getPitch() + Mth.sin(t * 0.87F) * shake);
        event.setRoll(event.getRoll() + Mth.sin(t * 0.71F) * shake * 0.65F
                + Mth.sin(t * 0.018F) * interpolatedExposure(partial) * interpolatedGust(partial) * 0.13F);
    }

    @SubscribeEvent
    public static void onRenderSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (!isWinterWorld(mc) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        // AFTER_SKY also fires when vanilla suppresses the sky. Match those guards rather
        // than drawing glowing ribbons through blindness, darkness or boss/dimension fog.
        if (event.getCamera().getEntity() instanceof LivingEntity cameraEntity
                && (cameraEntity.hasEffect(MobEffects.BLINDNESS) || cameraEntity.hasEffect(MobEffects.DARKNESS))) return;
        Vec3 skyCamera = event.getCamera().getPosition();
        if (mc.level.effects().isFoggyAt(Mth.floor(skyCamera.x), Mth.floor(skyCamera.y))
                || mc.gui.getBossOverlay().shouldCreateWorldFog()) return;
        float night = Mth.clamp(mc.level.getStarBrightness(event.getPartialTick()) * 1.8F, 0.0F, 1.0F);
        if (night < 0.03F) return;

        // Two 28-quad ribbons, camera-centred in the sky pass. Terrain and train walls are
        // rendered afterwards and naturally occlude the aurora; windows still show it.
        Matrix4f pose = event.getPoseStack().last().pose();
        float time = (mc.level.getGameTime() % 120000L + event.getPartialTick()) * 0.004F;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int ribbon = 0; ribbon < 2; ribbon++) {
                for (int i = 0; i < 28; i++) {
                    auroraQuad(buffer, pose, ribbon, i, time, night);
                }
            }
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void auroraQuad(BufferBuilder buffer, Matrix4f pose, int ribbon, int segment, float time, float night) {
        float a0 = -1.30F + segment * (2.60F / 28.0F) + ribbon * 0.55F;
        float a1 = -1.30F + (segment + 1) * (2.60F / 28.0F) + ribbon * 0.55F;
        float radius = ribbon == 0 ? 70.0F : 64.0F;
        float y0 = 18.0F + ribbon * 6.0F + 3.5F * Mth.sin(a0 * 4.0F + time + ribbon);
        float y1 = 18.0F + ribbon * 6.0F + 3.5F * Mth.sin(a1 * 4.0F + time + ribbon);
        float height = ribbon == 0 ? 14.0F : 10.0F;
        float alpha = night * (ribbon == 0 ? 0.12F : 0.07F);
        float red = ribbon == 0 ? 0.20F : 0.28F;
        float green = ribbon == 0 ? 0.82F : 0.45F;
        float blue = ribbon == 0 ? 0.63F : 0.85F;
        float x0 = Mth.sin(a0) * radius, z0 = -Mth.cos(a0) * radius;
        float x1 = Mth.sin(a1) * radius, z1 = -Mth.cos(a1) * radius;
        buffer.vertex(pose, x0, y0, z0).color(red, green, blue, alpha).endVertex();
        buffer.vertex(pose, x1, y1, z1).color(red, green, blue, alpha).endVertex();
        buffer.vertex(pose, x1, y1 + height, z1).color(red, green, blue, 0.0F).endVertex();
        buffer.vertex(pose, x0, y0 + height, z0).color(red, green, blue, 0.0F).endVertex();
    }
}
