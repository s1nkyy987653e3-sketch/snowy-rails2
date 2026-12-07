package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.ColdConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renders the darkened blackout screen and 5-second countdown when a player is knocked down by cold.
 * (The full stylized warm/frosted HUD is implemented separately in Stage 3.)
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

    private static void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        float alpha = ClientColdState.getKnockdownDarkenAlpha();
        if (alpha <= 0.01F) {
            return;
        }

        int a = Math.min(235, Math.max(0, Math.round(alpha * 255.0F)));
        int edgeA = Math.min(250, Math.round(Math.min(1.0F, alpha + 0.12F) * 255.0F));
        int centerColor = (a << 24) | 0x050912;
        int edgeColor = (edgeA << 24) | 0x020409;

        guiGraphics.fill(0, 0, width, height, centerColor);
        int vignetteH = Math.max(24, height / 5);
        guiGraphics.fillGradient(0, 0, width, vignetteH, edgeColor, 0x00020409);
        guiGraphics.fillGradient(0, height - vignetteH, width, height, 0x00020409, edgeColor);

        ClientColdState.Snapshot snap = ClientColdState.get(player.getId());
        if (snap == null || !snap.knockedDown()) {
            return;
        }

        Font font = mc.font;
        int cx = width / 2;
        int cy = height / 2;

        Component title = Component.translatable("overlay.snowyrails.knockdown.title");
        guiGraphics.drawCenteredString(font, title, cx, cy - 30, 0xFF8CD6FF);

        String secsLeft = String.format("%.1f", snap.knockdownTicksLeft() / (double) ColdConstants.TICKS_PER_SECOND);
        Component timer = Component.translatable("overlay.snowyrails.knockdown.timer", secsLeft);
        int timerColor = snap.knockdownTicksLeft() <= 40 ? 0xFFFF5555 : 0xFFE6F4FF;
        guiGraphics.drawCenteredString(font, timer, cx, cy - 12, timerColor);

        // Countdown bar (5s -> 0s)
        int barW = 140;
        int barH = 6;
        int barX = cx - barW / 2;
        int barY = cy + 6;
        guiGraphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xCC1B2B3A);
        int fillW = Math.round(barW * snap.knockdownFractionRemaining());
        int fillColor = snap.knockdownTicksLeft() <= 40 ? 0xFFE04848 : 0xFF66B8E8;
        guiGraphics.fill(barX, barY, barX + fillW, barY + barH, fillColor);

        if (snap.reviveProgressTicks() > 0) {
            int pct = Math.round(snap.reviveFraction() * 100.0F);
            Component reviving = Component.translatable("overlay.snowyrails.knockdown.being_revived", pct);
            guiGraphics.drawCenteredString(font, reviving, cx, cy + 20, 0xFF66FF88);

            int rBarY = cy + 34;
            guiGraphics.fill(barX - 1, rBarY - 1, barX + barW + 1, rBarY + barH + 1, 0xCC12301C);
            int rFillW = Math.round(barW * snap.reviveFraction());
            guiGraphics.fill(barX, rBarY, barX + rFillW, rBarY + barH, 0xFF4BE076);
        } else {
            Component hint = Component.translatable("overlay.snowyrails.knockdown.hint");
            guiGraphics.drawCenteredString(font, hint, cx, cy + 20, 0xFFB0C4D8);
        }
    }
}
