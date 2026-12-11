package com.snowyrails.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.hud.HudTheme;
import com.snowyrails.cold.ColdConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renders the darkened frost-rimmed blackout screen and 5-second countdown when knocked down by cold,
 * styled to match the unified Snowy Rails HUD theme.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KnockdownOverlay {
    private static final IGuiOverlay OVERLAY = KnockdownOverlay::render;

    private KnockdownOverlay() {
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("knockdown_blackout", OVERLAY);
    }

    private static void render(ForgeGui gui, GuiGraphics gg, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        float alpha = ClientColdState.getKnockdownDarkenAlpha();
        if (alpha <= 0.01F) {
            return;
        }

        int a = Math.min(232, Math.max(0, Math.round(alpha * 255.0F)));
        int edgeA = Math.min(220, Math.round(Math.min(1.0F, alpha + 0.08F) * 255.0F));
        int centerColor = (a << 24) | 0x050A14;
        int edgeColor = (edgeA << 24) | 0x02040A;

        gg.fill(0, 0, width, height, centerColor);
        int vignetteH = Math.max(24, height / 4);
        gg.fillGradient(0, 0, width, vignetteH, edgeColor, 0x0002040A);
        gg.fillGradient(0, height - vignetteH, width, height, 0x0002040A, edgeColor);

        // Frozen crystalline rim framing the blackout screen
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.setColor(0.85F, 0.96F, 1.0F, Math.min(0.28F, alpha * 0.40F));
        gg.blit(HudTheme.FROST_VIGNETTE_HEAVY, 0, 0, width, height, 0.0F, 0.0F, 256, 256, 256, 256);
        gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();

        ClientColdState.Snapshot snap = ClientColdState.get(player.getId());
        if (snap == null || !snap.knockedDown()) {
            return;
        }

        // Preserve blackout/frost effects, but hide countdown text with the HUD.
        if (ClientHudToggle.isHidden()) return;

        Font font = mc.font;
        float time = ClientColdState.getAnimTime(partialTick);
        int cx = width / 2;
        int cy = height / 2;

        boolean beingRevived = snap.reviveProgressTicks() > 0;
        int panelW = 248;
        int panelH = beingRevived ? 92 : 76;
        int panelX = cx - panelW / 2;
        int panelY = cy - panelH / 2;

        HudTheme.drawThemedPanel(gg, panelX, panelY, panelW, panelH, 1.0F, true, 0.96F);
        HudTheme.drawFrostTrim(gg, panelX, panelY, panelW, panelH, 1.0F, true, 13);

        HudTheme.drawIcon16(gg, cx - 8, panelY + 8, 16, 0, 1.0F);

        Component title = Component.translatable("overlay.snowyrails.knockdown.title");
        gg.drawCenteredString(font, title, cx, panelY + 27, 0xFF9BE3FF);

        String secsLeft = String.format("%.1f", snap.knockdownTicksLeft() / (double) ColdConstants.TICKS_PER_SECOND);
        Component timer = Component.translatable("overlay.snowyrails.knockdown.timer", secsLeft);
        boolean critical = snap.knockdownTicksLeft() <= 40;
        int timerColor = critical
                ? ((Mth.sin(time * 0.55F) > 0.0F) ? 0xFFFF5555 : 0xFFFFA8A8)
                : 0xFFEBF7FF;
        gg.drawCenteredString(font, timer, cx, panelY + 40, timerColor);

        int barW = panelW - 36;
        int barX = cx - barW / 2;
        int barY = panelY + 53;
        HudTheme.drawGaugeBar(
                gg, barX, barY, barW, 6,
                snap.knockdownFractionRemaining(),
                critical ? 0xFFFF6666 : 0xFF8CD9FF,
                critical ? 0xFFA81D26 : 0xFF2872A8,
                HudTheme.borderOuter(1.0F),
                HudTheme.barTrack(1.0F),
                5
        );

        if (beingRevived) {
            int pct = Math.round(snap.reviveFraction() * 100.0F);
            Component reviving = Component.translatable("overlay.snowyrails.knockdown.being_revived", pct);
            gg.drawCenteredString(font, reviving, cx, panelY + 65, 0xFF7DFF9F);

            HudTheme.drawGaugeBar(
                    gg, barX, panelY + 78, barW, 6,
                    snap.reviveFraction(),
                    0xFF6EF598, 0xFF249E4B,
                    HudTheme.borderOuter(1.0F),
                    HudTheme.barTrack(1.0F),
                    4
            );
        } else {
            Component hint = Component.translatable("overlay.snowyrails.knockdown.hint");
            int hintW = font.width(hint);
            float scale = hintW > (panelW - 18) ? ((panelW - 18.0F) / hintW) : 0.86F;
            gg.pose().pushPose();
            gg.pose().translate(cx - (hintW * scale) / 2.0F, panelY + 63.0F, 0.0F);
            gg.pose().scale(scale, scale, 1.0F);
            gg.drawString(font, hint, 0, 0, 0xFFB8CFE2, true);
            gg.pose().popPose();
        }
    }
}
