package com.snowyrails.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Unified vintage-railway visual theme and drawing helpers that smoothly interpolate
 * between warm cozy cabin tones (coldBlend = 0) and frozen glacier-steel tones (coldBlend = 1).
 */
public final class HudTheme {
    public static final ResourceLocation HUD_ICONS =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/gui/hud_icons.png");
    public static final ResourceLocation FROST_VIGNETTE =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/gui/frost_vignette.png");
    public static final ResourceLocation FROST_VIGNETTE_HEAVY =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/gui/frost_vignette_heavy.png");
    public static final ResourceLocation WARM_VIGNETTE =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/gui/warm_vignette.png");

    public static final int ATLAS_SIZE = 64;

    private HudTheme() {
    }

    public static int lerpColor(int argbA, int argbB, float t) {
        float c = Mth.clamp(t, 0.0F, 1.0F);
        int aA = (argbA >>> 24) & 0xFF;
        int rA = (argbA >>> 16) & 0xFF;
        int gA = (argbA >>> 8) & 0xFF;
        int bA = argbA & 0xFF;

        int aB = (argbB >>> 24) & 0xFF;
        int rB = (argbB >>> 16) & 0xFF;
        int gB = (argbB >>> 8) & 0xFF;
        int bB = argbB & 0xFF;

        int a = Math.round(aA + (aB - aA) * c);
        int r = Math.round(rA + (rB - rA) * c);
        int g = Math.round(gA + (gB - gA) * c);
        int b = Math.round(bA + (bB - bA) * c);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int argb, float alphaScale) {
        int baseA = (argb >>> 24) & 0xFF;
        int outA = Mth.clamp(Math.round(baseA * alphaScale), 0, 255);
        return (outA << 24) | (argb & 0x00FFFFFF);
    }

    public static int panelBgTop(float cold) {
        return lerpColor(0xDE2F1E14, 0xDE0E2032, cold);
    }

    public static int panelBgBottom(float cold) {
        return lerpColor(0xEB1C110B, 0xEB091522, cold);
    }

    public static int borderOuter(float cold) {
        return lerpColor(0xFF160C07, 0xFF07131F, cold);
    }

    public static int borderFrame(float cold) {
        return lerpColor(0xFFD69E47, 0xFF7EC8EE, cold);
    }

    public static int borderShadow(float cold) {
        return lerpColor(0xFF7F531D, 0xFF32668B, cold);
    }

    public static int borderHighlight(float cold) {
        return lerpColor(0xFFFBE09C, 0xFFE5F8FF, cold);
    }

    public static int rivetColor(float cold) {
        return lerpColor(0xFFF3C66E, 0xFFC7EEFF, cold);
    }

    public static int slotBg(float cold) {
        return lerpColor(0xB821140D, 0xB80A1928, cold);
    }

    public static int slotBorder(float cold) {
        return lerpColor(0x997D5529, 0x993D759B, cold);
    }

    public static int selectedFrame(float cold) {
        return lerpColor(0xFFFFD46E, 0xFFF0FBFF, cold);
    }

    public static int selectedGlow(float cold) {
        return lerpColor(0x4EFFA533, 0x4E68D2FF, cold);
    }

    public static int barTrack(float cold) {
        return lerpColor(0xD9160D08, 0xD906101B, cold);
    }

    public static int textPrimary(float cold) {
        return lerpColor(0xFFFFF4DE, 0xFFECF9FF, cold);
    }

    public static int textMuted(float cold) {
        return lerpColor(0xFFDFBE8C, 0xFF9ACBE6, cold);
    }

    public static int textAccent(float cold) {
        return lerpColor(0xFFFFCA62, 0xFF88DBFF, cold);
    }

    /**
     * Draws a beveled vintage-railway framed panel (walnut + brass when cozy, glacier-steel + ice when cold).
     */
    public static void drawThemedPanel(GuiGraphics gg, int x, int y, int w, int h, float cold, boolean rivets) {
        drawThemedPanel(gg, x, y, w, h, cold, rivets, 1.0F);
    }

    public static void drawThemedPanel(GuiGraphics gg, int x, int y, int w, int h, float cold, boolean rivets, float alpha) {
        if (w <= 2 || h <= 2 || alpha <= 0.02F) {
            return;
        }
        int drop = withAlpha(0x55000000, alpha);
        int outer = withAlpha(borderOuter(cold), alpha);
        int frame = withAlpha(borderFrame(cold), alpha);
        int shadow = withAlpha(borderShadow(cold), alpha);
        int hi = withAlpha(borderHighlight(cold), alpha);
        int bgTop = withAlpha(panelBgTop(cold), alpha);
        int bgBot = withAlpha(panelBgBottom(cold), alpha);

        // Soft drop shadow
        gg.fill(x + 1, y + 2, x + w + 1, y + h + 2, drop);

        // Outer dark crisp outline (notched 1px corners for a refined plaque look)
        gg.fill(x + 1, y, x + w - 1, y + h, outer);
        gg.fill(x, y + 1, x + w, y + h - 1, outer);

        // Metallic frame band (brass when warm, ice-steel when cold)
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, frame);
        // Bottom/right bevel shadow
        gg.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, shadow);
        gg.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, shadow);
        // Top highlight glint
        gg.fill(x + 2, y + 1, x + w - 2, y + 2, hi);

        // Inner vertical gradient background
        gg.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, bgTop, bgBot);

        // Inner hairline rim
        int innerGlow = withAlpha(lerpColor(0x38FFBE66, 0x389CE2FF, cold), alpha);
        gg.fill(x + 2, y + 2, x + w - 2, y + 3, innerGlow);

        // Decorative corner rivets
        if (rivets && w >= 14 && h >= 14) {
            int rCol = withAlpha(rivetColor(cold), alpha);
            int rShade = withAlpha(outer, alpha);
            drawRivet(gg, x + 3, y + 3, rCol, rShade);
            drawRivet(gg, x + w - 4, y + 3, rCol, rShade);
            drawRivet(gg, x + 3, y + h - 4, rCol, rShade);
            drawRivet(gg, x + w - 4, y + h - 4, rCol, rShade);
        }
    }

    private static void drawRivet(GuiGraphics gg, int rx, int ry, int bright, int shade) {
        gg.fill(rx, ry, rx + 1, ry + 1, bright);
        gg.fill(rx, ry + 1, rx + 1, ry + 2, shade);
    }

    /**
     * Tiles crisp pixel-art rime snow along the top rim and hanging icicles along the bottom rim.
     */
    public static void drawFrostTrim(GuiGraphics gg, int x, int y, int w, int h, float frostAmount, boolean withIcicles, int seedOffset) {
        float amount = Mth.clamp(frostAmount, 0.0F, 1.0F);
        if (amount <= 0.04F || w <= 4) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.setColor(1.0F, 1.0F, 1.0F, amount * 0.95F);

        // Top snow/rime crust (atlas y=56..64, bottom-aligned)
        int drawn = 0;
        int startX = x + 2;
        int span = w - 4;
        int uStart = Math.floorMod(seedOffset, ATLAS_SIZE);
        while (drawn < span) {
            int u = (uStart + drawn) % ATLAS_SIZE;
            int chunk = Math.min(span - drawn, ATLAS_SIZE - u);
            gg.blit(HUD_ICONS, startX + drawn, y - 5, u, 56, chunk, 8, ATLAS_SIZE, ATLAS_SIZE);
            drawn += chunk;
        }

        // Hanging icicles below bottom border (atlas y=44..56, grows down with frostAmount!)
        if (withIcicles) {
            int icicleH = Math.max(2, Math.round(11.0F * Mth.clamp((amount - 0.12F) / 0.88F, 0.0F, 1.0F)));
            if (icicleH > 0 && amount > 0.12F) {
                gg.setColor(1.0F, 1.0F, 1.0F, Mth.clamp((amount - 0.1F) * 1.1F, 0.0F, 0.95F));
                drawn = 0;
                int iuStart = Math.floorMod(seedOffset * 3 + 11, ATLAS_SIZE);
                while (drawn < span) {
                    int u = (iuStart + drawn) % ATLAS_SIZE;
                    int chunk = Math.min(span - drawn, ATLAS_SIZE - u);
                    gg.blit(HUD_ICONS, startX + drawn, y + h - 2, u, 44, chunk, icicleH, ATLAS_SIZE, ATLAS_SIZE);
                    drawn += chunk;
                }
            }
        }

        gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /**
     * Draws a crisp framed vertical-gradient gauge bar with optional tick notches and specular sheen.
     */
    public static void drawGaugeBar(
            GuiGraphics gg,
            int x,
            int y,
            int w,
            int h,
            float fraction,
            int fillTop,
            int fillBottom,
            int borderColor,
            int trackColor,
            int tickDivisions
    ) {
        float frac = Mth.clamp(fraction, 0.0F, 1.0F);
        gg.fill(x - 1, y - 1, x + w + 1, y + h + 1, borderColor);
        gg.fill(x, y, x + w, y + h, trackColor);

        int fillW = Math.round(w * frac);
        if (fillW > 0) {
            gg.fillGradient(x, y, x + fillW, y + h, fillTop, fillBottom);
            // Crisp top specular strip
            if (h >= 3) {
                gg.fill(x, y, x + fillW, y + 1, 0x48FFFFFF);
            }
            // Bright leading-edge pip when partially filled
            if (fillW < w && fillW >= 2) {
                gg.fill(x + fillW - 1, y, x + fillW, y + h, 0x80FFFFFF);
            }
        }

        // Subtle vintage gauge divider notches
        if (tickDivisions > 1 && h >= 4) {
            for (int i = 1; i < tickDivisions; i++) {
                int tx = x + (w * i) / tickDivisions;
                gg.fill(tx, y + h - 2, tx + 1, y + h, 0x55000000);
            }
        }
    }

    public static void drawIcon16(GuiGraphics gg, int x, int y, int u, int v, float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        gg.blit(HUD_ICONS, x, y, u, v, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    public static void drawIcon9(GuiGraphics gg, int x, int y, int u, int v, float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        gg.blit(HUD_ICONS, x, y, u, v, 9, 9, ATLAS_SIZE, ATLAS_SIZE);
        gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
