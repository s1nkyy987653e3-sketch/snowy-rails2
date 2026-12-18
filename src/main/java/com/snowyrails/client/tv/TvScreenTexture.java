package com.snowyrails.client.tv;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per-TV dynamic texture that the renderer draws on the convex tube.
 * One instance per {@code BlockPos}; the pixels are uploaded only when the frame
 * actually changed, so an idle TV costs nothing.
 *
 * <p>Minecraft's {@link NativeImage} is ABGR little-endian, i.e. the int
 * {@code 0xAABBGGRR}, while all TV frames are ARGB ({@code 0xAARRGGBB}); converting
 * once here keeps the render thread free of per-pixel work.</p>
 */
public final class TvScreenTexture {
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private final ResourceLocation id;
    private DynamicTexture texture;
    private NativeImage image;
    private int lastHash = 0;
    private boolean uploadedOnce = false;
    private boolean broken = false;

    public TvScreenTexture() {
        this.id = new ResourceLocation(SnowyRailsMod.MOD_ID, "tv_screen_" + COUNTER.incrementAndGet());
    }

    public ResourceLocation id() {
        return id;
    }

    public boolean isBroken() {
        return broken;
    }

    /** Uploads the frame (ARGB) if it changed. Must be called on the render thread. */
    public void update(int[] argb, int width, int height) {
        if (argb == null || width <= 0 || height <= 0) {
            return;
        }
        int hash = java.util.Arrays.hashCode(argb);
        if (uploadedOnce && hash == lastHash) {
            return;
        }
        try {
            ensureTexture(width, height);
            if (image == null) {
                return;
            }
            if (image.getWidth() != width || image.getHeight() != height) {
                close();
                ensureTexture(width, height);
                if (image == null) {
                    return;
                }
            }
            for (int y = 0; y < height; y++) {
                int row = y * width;
                for (int x = 0; x < width; x++) {
                    int p = argb[row + x];
                    int a = (p >>> 24) & 0xFF;
                    int r = (p >>> 16) & 0xFF;
                    int g = (p >>> 8) & 0xFF;
                    int b = p & 0xFF;
                    image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                }
            }
            texture.upload();
            lastHash = hash;
            uploadedOnce = true;
        } catch (Throwable t) {
            broken = true;
            SnowyRailsMod.LOGGER.warn("TV screen texture upload failed: {}", t.toString());
            close();
        }
    }

    private void ensureTexture(int width, int height) {
        if (image != null) {
            return;
        }
        if (!RenderSystem.isOnRenderThreadOrInit()) {
            return;
        }
        image = new NativeImage(NativeImage.Format.RGBA, Math.max(1, width), Math.max(1, height), true);
        texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
    }

    public void close() {
        try {
            if (texture != null) {
                Minecraft.getInstance().getTextureManager().release(id);
            }
        } catch (Throwable ignored) {
        }
        texture = null;
        image = null;
        uploadedOnce = false;
        lastHash = 0;
    }
}
