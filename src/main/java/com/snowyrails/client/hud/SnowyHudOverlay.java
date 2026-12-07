package com.snowyrails.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.ClientColdState;
import com.snowyrails.client.ClientProgressionState;
import com.snowyrails.client.ClientTrainState;
import com.snowyrails.client.ClientWinterAtmosphere;
import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.item.WinterArmorItem;
import com.snowyrails.world.RouteConstants;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Custom unified Snowy Rails HUD:
 * - Warm cozy walnut/brass railway styling + gentle hearth glow indoors, by heat, or inside the train.
 * - Frost-encrusted glacier-steel styling, snow caps, hanging icicles, creeping ice screen edges,
 *   and a clear countdown timer when outdoors on the frost.
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SnowyHudOverlay {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private SnowyHudOverlay() {
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        // 1. Atmospheric screen-edge frost / warm hearth glow rendered behind HUD & crosshair
        event.registerBelow(
                VanillaGuiOverlay.HOTBAR.id(),
                "atmosphere_vignette",
                SnowyHudOverlay::renderAtmosphere
        );
        // 2. Unified custom hotbar + survival vitals (sets leftHeight/rightHeight before item name / mount health)
        event.registerAbove(
                VanillaGuiOverlay.HOTBAR.id(),
                "hotbar_and_vitals",
                SnowyHudOverlay::renderHotbarAndVitals
        );
        // 3. Top-center thermal gauge + center co-op revive panel (aware of active boss bar count)
        event.registerAbove(
                VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id(),
                "thermal_and_revive",
                SnowyHudOverlay::renderThermalAndRevive
        );
    }

    private static void renderAtmosphere(ForgeGui gui, GuiGraphics gg, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.options.hideGui) {
            return;
        }

        ClientColdState.Snapshot self = ClientColdState.get(player.getId());
        if (self == null || !self.activeInCold()) {
            return;
        }

        float cold = ClientColdState.getColdBlend(partialTick);
        float time = ClientColdState.getAnimTime(partialTick);
        float warm = 1.0F - cold;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        // Subtle warm breathing hearth vignette while cozy
        if (warm > 0.02F) {
            float breath = 0.88F + 0.12F * Mth.sin(time * 0.065F);
            float reasonBoost = (self.cozyReason() == CozyReason.HEAT_SOURCE || self.cozyReason() == CozyReason.TRAIN_AURA)
                    ? 0.34F
                    : 0.24F;
            float warmAlpha = warm * reasonBoost * breath;
            float thaw = ClientColdState.getThawFlash();
            warmAlpha = Math.min(0.62F, warmAlpha + thaw * 0.28F);

            gg.setColor(1.0F, 0.96F, 0.88F, warmAlpha);
            gg.blit(HudTheme.WARM_VIGNETTE, 0, 0, width, height, 0.0F, 0.0F, 192, 192, 192, 192);
        }

        // Crystalline creeping ice vignette while outside on frost
        if (cold > 0.02F) {
            // A very light steel-blue edge wash links the freezing HUD to the outdoor fog,
            // while leaving the crosshair and the warm train interior unobscured.
            gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            int washAlpha = Math.round(cold * (8.0F + 20.0F * ClientWinterAtmosphere.getBlizzardGust()));
            int wash = (washAlpha << 24) | 0x31526B;
            int washBand = Math.max(12, height / 5);
            gg.fillGradient(0, 0, width, washBand, wash, 0x0031526B);
            gg.fillGradient(0, height - washBand, width, height, 0x0031526B, wash);

            float dispTicks = ClientColdState.getDisplayColdTicks(partialTick);
            float maxTicks = Math.max(1.0F, self.maxColdTicks());
            float remainingRatio = Mth.clamp(dispTicks / maxTicks, 0.0F, 1.0F);
            float freezeProgress = 1.0F - remainingRatio;

            float shimmer = 0.94F + 0.06F * Mth.sin(time * 0.09F);
            float baseFrostAlpha = cold * Mth.lerp(freezeProgress, 0.42F, 0.88F) * shimmer;
            gg.setColor(0.96F, 0.99F, 1.0F, baseFrostAlpha);
            gg.blit(HudTheme.FROST_VIGNETTE, 0, 0, width, height, 0.0F, 0.0F, 256, 256, 256, 256);

            // Secondary jagged frost layer creeps inward as remaining time drops below 65%
            float heavyFactor = Mth.clamp((freezeProgress - 0.35F) / 0.65F, 0.0F, 1.0F);
            if (self.knockedDown()) {
                heavyFactor = 1.0F;
            }
            if (heavyFactor > 0.01F) {
                float criticalPulse = (dispTicks <= 100.0F && !self.knockedDown())
                        ? (0.85F + 0.15F * Mth.sin(time * 0.42F))
                        : 1.0F;
                float heavyAlpha = cold * heavyFactor * 0.82F * criticalPulse;
                gg.setColor(0.92F, 0.98F, 1.0F, heavyAlpha);
                gg.blit(HudTheme.FROST_VIGNETTE_HEAVY, 0, 0, width, height, 0.0F, 0.0F, 256, 256, 256, 256);
            }

            // Very subtle icy-blue danger pulse along border edges during final 5 seconds
            if (dispTicks <= 100.0F && !self.knockedDown()) {
                float urgency = 1.0F - Mth.clamp(dispTicks / 100.0F, 0.0F, 1.0F);
                float pulse = 0.5F + 0.5F * Mth.sin(time * 0.48F);
                int edgeAlpha = Math.round(cold * urgency * pulse * 62.0F);
                if (edgeAlpha > 2) {
                    int col = (edgeAlpha << 24) | 0x3BA6E8;
                    int band = Math.max(8, height / 14);
                    gg.fillGradient(0, 0, width, band, col, 0x003BA6E8);
                    gg.fillGradient(0, height - band, width, height, 0x003BA6E8, col);
                }
            }
        }

        gg.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void renderHotbarAndVitals(ForgeGui gui, GuiGraphics gg, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.options.hideGui) {
            return;
        }

        float cold = ClientColdState.getColdBlend(partialTick);
        float time = ClientColdState.getAnimTime(partialTick);
        int cx = width / 2;

        renderHotbar(mc, gg, player, partialTick, cx, height, cold, time);

        if (mc.gameMode != null && mc.gameMode.canHurtPlayer()) {
            renderSurvivalVitals(mc, gui, gg, player, partialTick, cx, height, cold, time);
        }
    }

    private static void renderHotbar(
            Minecraft mc,
            GuiGraphics gg,
            LocalPlayer player,
            float partialTick,
            int cx,
            int height,
            float cold,
            float time
    ) {
        int barW = 186;
        int barH = 24;
        int barX = cx - barW / 2;
        int barY = height - barH - 2;

        HudTheme.drawThemedPanel(gg, barX, barY, barW, barH, cold, true);

        // Snow crust along the top rim of the hotbar when cold (kept thin so vitals above stay clear)
        if (cold > 0.08F) {
            HudTheme.drawFrostTrim(gg, barX, barY, barW, barH, cold * 0.85F, false, 7);
        }

        int selectedSlot = player.getInventory().selected;
        int slotBg = HudTheme.slotBg(cold);
        int slotBorder = HudTheme.slotBorder(cold);

        // Draw 9 recessed slots
        for (int i = 0; i < 9; i++) {
            int sx = barX + 3 + i * 20;
            int sy = barY + 2;
            gg.fill(sx, sy, sx + 20, sy + 20, slotBorder);
            gg.fill(sx + 1, sy + 1, sx + 19, sy + 19, slotBg);
        }

        // Draw animated highlighted frame for the selected slot
        int selX = barX + 2 + selectedSlot * 20;
        int selY = barY + 1;
        float glowPulse = 0.82F + 0.18F * Mth.sin(time * 0.15F);
        int selFrame = HudTheme.selectedFrame(cold);
        int selGlow = HudTheme.withAlpha(HudTheme.selectedGlow(cold), glowPulse);
        gg.fill(selX, selY, selX + 22, selY + 22, selGlow);
        // Crisp 1px bright border around selected slot
        gg.fill(selX, selY, selX + 22, selY + 1, selFrame);
        gg.fill(selX, selY + 21, selX + 22, selY + 22, selFrame);
        gg.fill(selX, selY, selX + 1, selY + 22, selFrame);
        gg.fill(selX + 21, selY, selX + 22, selY + 22, selFrame);
        // Corner accent notches
        int cornerCol = HudTheme.borderHighlight(cold);
        gg.fill(selX - 1, selY - 1, selX + 2, selY, cornerCol);
        gg.fill(selX + 20, selY - 1, selX + 23, selY, cornerCol);

        // Offhand slot (respecting main arm left/right)
        ItemStack offhand = player.getOffhandItem();
        HumanoidArm offArm = player.getMainArm().getOpposite();
        if (!offhand.isEmpty()) {
            int ox = (offArm == HumanoidArm.LEFT) ? (barX - 28) : (barX + barW + 4);
            int oy = barY;
            HudTheme.drawThemedPanel(gg, ox, oy, 24, 24, cold, false);
            if (cold > 0.12F) {
                HudTheme.drawFrostTrim(gg, ox, oy, 24, 24, cold * 0.8F, false, 23);
            }
            gg.fill(ox + 3, oy + 3, ox + 21, oy + 21, slotBg);
            renderHotbarItem(mc, gg, player, ox + 4, oy + 4, partialTick, offhand, 10);
        }

        // Render all 9 hotbar item stacks
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            int ix = barX + 5 + i * 20;
            int iy = barY + 4;
            renderHotbarItem(mc, gg, player, ix, iy, partialTick, stack, i + 1);
        }

        // Attack cooldown mini indicator when configured to HOTBAR mode
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float strength = player.getAttackStrengthScale(0.0F);
            if (strength < 1.0F) {
                int ax = (player.getMainArm() == HumanoidArm.RIGHT) ? (barX + barW + 6) : (barX - 12);
                int ay = barY + 4;
                int ah = 16;
                gg.fill(ax - 1, ay - 1, ax + 5, ay + ah + 1, HudTheme.borderOuter(cold));
                gg.fill(ax, ay, ax + 4, ay + ah, HudTheme.barTrack(cold));
                int filled = Math.round(ah * strength);
                gg.fill(ax, ay + ah - filled, ax + 4, ay + ah, HudTheme.selectedFrame(cold));
            }
        }
    }

    private static void renderHotbarItem(
            Minecraft mc,
            GuiGraphics gg,
            Player player,
            int x,
            int y,
            float partialTick,
            ItemStack stack,
            int seed
    ) {
        if (stack.isEmpty()) {
            return;
        }
        float pop = stack.getPopTime() - partialTick;
        if (pop > 0.0F) {
            float scale = 1.0F + pop / 5.0F;
            gg.pose().pushPose();
            gg.pose().translate(x + 8.0F, y + 12.0F, 0.0F);
            gg.pose().scale(1.0F / scale, (scale + 1.0F) / 2.0F, 1.0F);
            gg.pose().translate(-(x + 8.0F), -(y + 12.0F), 0.0F);
            gg.renderItem(player, stack, x, y, seed);
            gg.pose().popPose();
        } else {
            gg.renderItem(player, stack, x, y, seed);
        }
        gg.renderItemDecorations(mc.font, stack, x, y);
    }

    private static void renderSurvivalVitals(
            Minecraft mc,
            ForgeGui gui,
            GuiGraphics gg,
            LocalPlayer player,
            float partialTick,
            int cx,
            int height,
            float cold,
            float time
    ) {
        Font font = mc.font;
        int hotbarTop = height - 26;

        // 1. Sleek XP Progress Strip spanning directly above the hotbar
        int xpW = 180;
        int xpX = cx - xpW / 2;
        int xpY = hotbarTop - 6;
        int xpTop = HudTheme.lerpColor(0xFF96E05C, 0xFF66E2C8, cold);
        int xpBot = HudTheme.lerpColor(0xFF4D942A, 0xFF2B8C82, cold);
        HudTheme.drawGaugeBar(
                gg, xpX, xpY, xpW, 3,
                player.experienceProgress,
                xpTop, xpBot,
                HudTheme.borderOuter(cold),
                HudTheme.barTrack(cold),
                9
        );

        // 2. Health Bar (left) and Hunger Bar (right)
        int vitalW = 81;
        int vitalH = 12;
        int vitalY = xpY - vitalH - 3;
        int leftX = cx - 93;
        int rightX = cx + 12;

        // --- Health ---
        float hp = player.getHealth();
        float maxHp = Math.max(1.0F, player.getMaxHealth());
        float abs = player.getAbsorptionAmount();
        float hpFrac = Mth.clamp(hp / maxHp, 0.0F, 1.0F);

        int hpTop;
        int hpBot;
        int heartU = 0;
        if (player.hasEffect(MobEffects.WITHER)) {
            hpTop = 0xFF5A4A54;
            hpBot = 0xFF281E24;
        } else if (player.hasEffect(MobEffects.POISON)) {
            hpTop = 0xFF8EC838;
            hpBot = 0xFF4C7A1B;
        } else if (player.isFullyFrozen() || (cold > 0.7F && isLowCold(player, partialTick))) {
            hpTop = 0xFF7CD4FF;
            hpBot = 0xFF2E7EB4;
            heartU = 10;
        } else {
            hpTop = HudTheme.lerpColor(0xFFE95252, 0xFFD9647A, cold);
            hpBot = HudTheme.lerpColor(0xFF9E1F28, 0xFF7E263D, cold);
        }
        if (abs > 0.0F) {
            heartU = 20;
        }

        // Subtle pulse on critical HP
        if (hp <= 6.0F) {
            float p = 0.5F + 0.5F * Mth.sin(time * 0.45F);
            hpTop = HudTheme.lerpColor(hpTop, 0xFFFF9696, p * 0.45F);
        }

        HudTheme.drawThemedPanel(gg, leftX, vitalY, vitalW, vitalH, cold, false);
        HudTheme.drawGaugeBar(
                gg, leftX + 13, vitalY + 3, vitalW - 16, vitalH - 6,
                hpFrac, hpTop, hpBot,
                HudTheme.borderOuter(cold), HudTheme.barTrack(cold), 4
        );
        if (abs > 0.0F) {
            float absFrac = Mth.clamp(abs / maxHp, 0.0F, 1.0F);
            int absW = Math.max(2, Math.round((vitalW - 16) * absFrac));
            gg.fill(leftX + 13, vitalY + 3, leftX + 13 + absW, vitalY + 5, 0xFFF7CE46);
        }
        HudTheme.drawIcon9(gg, leftX + 3, vitalY + 2, heartU, 32, 1.0F);

        String hpLabel = abs > 0.0F
                ? (Mth.ceil(hp) + "+" + Mth.ceil(abs))
                : (Mth.ceil(hp) + "/" + Mth.ceil(maxHp));
        drawScaledCenteredShadowText(gg, font, hpLabel, leftX + 13 + (vitalW - 16) / 2.0F, vitalY + 3.5F, 0.75F, 0xFFFFF6F0);

        // --- Hunger ---
        int food = player.getFoodData().getFoodLevel();
        float sat = player.getFoodData().getSaturationLevel();
        float foodFrac = Mth.clamp(food / 20.0F, 0.0F, 1.0F);

        int foodTop;
        int foodBot;
        if (player.hasEffect(MobEffects.HUNGER)) {
            foodTop = 0xFF9DB844;
            foodBot = 0xFF5A6E20;
        } else {
            foodTop = HudTheme.lerpColor(0xFFF0A842, 0xFFD0A96A, cold);
            foodBot = HudTheme.lerpColor(0xFF9E5B1A, 0xFF7B5B2E, cold);
        }

        HudTheme.drawThemedPanel(gg, rightX, vitalY, vitalW, vitalH, cold, false);
        HudTheme.drawGaugeBar(
                gg, rightX + 3, vitalY + 3, vitalW - 16, vitalH - 6,
                foodFrac, foodTop, foodBot,
                HudTheme.borderOuter(cold), HudTheme.barTrack(cold), 4
        );
        if (sat > 0.0F) {
            float satFrac = Mth.clamp(sat / 20.0F, 0.0F, 1.0F);
            int satW = Math.round((vitalW - 16) * satFrac);
            if (satW > 0) {
                gg.fill(rightX + 3, vitalY + 3, rightX + 3 + satW, vitalY + 4, 0xCCFFE98A);
            }
        }
        HudTheme.drawIcon9(gg, rightX + vitalW - 12, vitalY + 2, 30, 32, 1.0F);
        drawScaledCenteredShadowText(gg, font, food + "/20", rightX + 3 + (vitalW - 16) / 2.0F, vitalY + 3.5F, 0.75F, 0xFFFFF4E0);

        // --- Center XP Level Gem (between Health and Hunger) ---
        int lvl = player.experienceLevel;
        if (lvl > 0) {
            String lvlStr = String.valueOf(lvl);
            int badgeW = Math.max(16, font.width(lvlStr) + 6);
            int badgeX = cx - badgeW / 2;
            int badgeY = vitalY + 1;
            HudTheme.drawThemedPanel(gg, badgeX, badgeY, badgeW, 11, cold, false);
            int lvlColor = HudTheme.lerpColor(0xFFBDF57A, 0xFF90FFE8, cold);
            gg.drawCenteredString(font, lvlStr, cx, badgeY + 2, lvlColor);
        }

        // 3. Compact Secondary Row above Health/Hunger: Armor + Winter Tier (left), Air supply (right)
        int topRowY = vitalY - 12;
        boolean drewSecondary = false;

        int armorVal = player.getArmorValue();
        ArmorTierSummary tierSummary = inspectWinterArmor(player);
        if (armorVal > 0 || tierSummary.totalBonusSeconds() > 0) {
            Component tierText = tierSummary.fullSetTier() > 0
                    ? Component.translatable("hud.snowyrails.tier_badge", tierSummary.fullSetTier())
                    : (tierSummary.totalBonusSeconds() > 0
                            ? Component.translatable("hud.snowyrails.mixed_bonus", tierSummary.totalBonusSeconds())
                            : null);

            String armorStr = String.valueOf(armorVal);
            int pillW = 15 + font.width(armorStr) + (tierText != null ? (6 + Math.round(font.width(tierText) * 0.85F)) : 2);
            pillW = Math.min(vitalW + 10, pillW);
            HudTheme.drawThemedPanel(gg, leftX, topRowY, pillW, 11, cold, false, 0.92F);
            HudTheme.drawIcon9(gg, leftX + 2, topRowY + 1, 40, 32, 1.0F);
            gg.drawString(font, armorStr, leftX + 12, topRowY + 2, HudTheme.textPrimary(cold), true);

            if (tierText != null) {
                int tierColor = switch (tierSummary.fullSetTier()) {
                    case 1 -> 0xFFD4C6B2;
                    case 2 -> 0xFF8CD6FF;
                    case 3 -> 0xFFFFC258;
                    case 4 -> 0xFFE2B8FF;
                    default -> 0xFFAEE2FF;
                };
                int tx = leftX + 15 + font.width(armorStr);
                gg.fill(tx - 2, topRowY + 3, tx - 1, topRowY + 8, HudTheme.borderShadow(cold));
                drawScaledLeftShadowText(gg, font, tierText, tx + 1, topRowY + 2.5F, 0.85F, tierColor);
            }
            drewSecondary = true;
        }

        int maxAir = player.getMaxAirSupply();
        int air = player.getAirSupply();
        if (air < maxAir) {
            float airFrac = Mth.clamp(air / (float) Math.max(1, maxAir), 0.0F, 1.0F);
            HudTheme.drawThemedPanel(gg, rightX, topRowY, vitalW, 11, cold, false, 0.95F);
            HudTheme.drawGaugeBar(
                    gg, rightX + 3, topRowY + 3, vitalW - 15, 5,
                    airFrac, 0xFF9EE6FF, 0xFF2B88C8,
                    HudTheme.borderOuter(cold), HudTheme.barTrack(cold), 5
            );
            HudTheme.drawIcon9(gg, rightX + vitalW - 11, topRowY + 1, 50, 32, 1.0F);
            drewSecondary = true;
        }

        // Inform ForgeGui of our occupied bottom height so item highlight names & mount health never overlap
        int occupiedHeight = drewSecondary ? 60 : 50;
        gui.leftHeight = Math.max(gui.leftHeight, occupiedHeight);
        gui.rightHeight = Math.max(gui.rightHeight, occupiedHeight);
    }

    private static void renderThermalAndRevive(ForgeGui gui, GuiGraphics gg, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.options.hideGui) {
            return;
        }

        ClientColdState.Snapshot self = ClientColdState.get(player.getId());
        float cold = ClientColdState.getColdBlend(partialTick);
        float time = ClientColdState.getAnimTime(partialTick);
        int cx = width / 2;

        // Top-center Thermal Gauge (hidden in Creative/non-Overworld or when KnockdownOverlay covers screen)
        if (self != null && self.activeInCold() && !self.knockedDown()) {
            renderThermalGauge(mc.font, gg, self, partialTick, cx, cold, time);
        }

        // Top-right vintage-brass Route & Station distance badge (Overworld while train/route exists)
        if (mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                && ClientTrainState.hasTrain() && ClientTrainState.isRouteInitialized()
                && (self == null || !self.knockedDown())) {
            int effectOffset = player.getActiveEffects().isEmpty() ? 0 : 28;
            renderRouteWidget(mc.font, gg, player, width, 9 + effectOffset, cold, time);
        }

        // Center-bottom Co-op Revive Badge when hovering / reviving a knocked-down teammate
        if (self == null || !self.knockedDown()) {
            int hoveredId = ClientColdState.getHoveredDownedPlayerId();
            if (hoveredId != -1 && mc.level != null) {
                Entity targetEntity = mc.level.getEntity(hoveredId);
                ClientColdState.Snapshot targetSnap = ClientColdState.get(hoveredId);
                if (targetEntity instanceof Player target && targetSnap != null && targetSnap.knockedDown()) {
                    renderCoopRevivePanel(mc.font, gg, target, targetSnap, cx, height / 2 + 28, cold, time);
                }
            }
        }
    }

    private static void renderRouteWidget(
            Font font,
            GuiGraphics gg,
            LocalPlayer player,
            int screenW,
            int panelY,
            float cold,
            float time
    ) {
        int originZ = ClientTrainState.getRouteOriginZ();
        double refZ = ClientTrainState.getTrainWorldZ();
        // When exploring far from the train on foot, compute distance from player's own position
        if (Math.abs(player.getZ() - refZ) > 55.0) {
            refZ = player.getZ();
        }

        RouteConstants.StationSpec docked = null;
        RouteConstants.StationSpec nextStation = null;
        for (RouteConstants.StationSpec st : RouteConstants.STATIONS) {
            int sz = st.worldZ(originZ);
            if (Math.abs(refZ - sz) <= RouteConstants.STATION_AT_DIST) {
                docked = st;
                break;
            }
            if (sz > refZ) {
                nextStation = st;
                break;
            }
        }
        if (docked == null && nextStation == null) {
            docked = RouteConstants.STATIONS.get(RouteConstants.STATIONS.size() - 1);
        }

        int stage = ClientProgressionState.getStageLevel();
        RouteConstants.StationSpec target = docked != null ? docked : nextStation;
        Component topLine;
        int topCol;
        if (docked != null) {
            topLine = Component.translatable(
                    "hud.snowyrails.route.docked",
                    Component.translatable(docked.shortNameKey())
            );
            topCol = 0xFFFFDC7A;
        } else {
            int dist = Math.max(1, (int) Math.round(nextStation.worldZ(originZ) - refZ));
            topLine = Component.translatable(
                    "hud.snowyrails.route.next",
                    Component.translatable(nextStation.shortNameKey()),
                    dist
            );
            topCol = cold > 0.5F ? 0xFFE3F4FF : 0xFFFFE5A3;
        }

        // Check if next station ahead (when docked or en route) is behind a locked semaphore gate
        RouteConstants.GateSpec lockedGate = null;
        if (nextStation != null && stage < nextStation.requiredStage()) {
            lockedGate = RouteConstants.getGateForTargetStation(nextStation.number());
        } else if (docked != null && docked.number() < 4) {
            RouteConstants.GateSpec aheadGate = RouteConstants.getGateForTargetStation(docked.number() + 1);
            if (aheadGate != null && stage < aheadGate.requiredStage()) {
                lockedGate = aheadGate;
            }
        }

        int coalPct = Mth.clamp(Math.round(ClientTrainState.getCoalTicks() * 100.0F / Math.max(1, ClientTrainState.getMaxCoalTicks())), 0, 100);
        int kmh = Math.round(Math.abs(ClientTrainState.getCurrentSpeed()) * 3.6F);

        Component subLine;
        int subCol;
        if (lockedGate != null) {
            int owned = ClientProgressionState.getTierCount(lockedGate.requiredArmorTier());
            subLine = Component.translatable(
                    "hud.snowyrails.route.gate_req",
                    lockedGate.requiredArmorTier(),
                    owned,
                    coalPct
            );
            subCol = 0xFFFFB86B;
        } else if (target.isFinale() && docked != null) {
            subLine = Component.translatable("hud.snowyrails.route.finale_ready");
            subCol = 0xFFB8F5C8;
        } else {
            subLine = Component.translatable("hud.snowyrails.route.telemetry", kmh, coalPct);
            subCol = cold > 0.5F ? 0xFFBBDDF2 : 0xFFE8CFA8;
        }

        float topScale = 0.86F;
        float subScale = 0.76F;
        int textW = Math.max(
                Math.round(font.width(topLine) * topScale),
                Math.round(font.width(subLine) * subScale)
        );
        int panelW = Mth.clamp(28 + textW + 8, 122, 186);
        int panelH = 26;
        int panelX = screenW - panelW - 8;

        // Avoid overlapping top-center thermal plaque on narrow windows
        if (panelX < screenW / 2 + 104) {
            return;
        }

        HudTheme.drawThemedPanel(gg, panelX, panelY, panelW, panelH, cold, true);
        if (cold > 0.12F) {
            HudTheme.drawFrostTrim(gg, panelX, panelY, panelW, panelH, cold * 0.65F, false, 19);
        }

        // Locomotive icon (48, 0) when en route, warm Cabin icon (32, 0) when docked at station
        int iconU = docked != null ? 32 : 48;
        HudTheme.drawIcon16(gg, panelX + 5, panelY + 5, iconU, 0, 0.96F);

        int tx = panelX + 24;
        int availW = panelW - 30;
        float effTopScale = Math.min(topScale, availW / (float) Math.max(1, font.width(topLine)));
        float effSubScale = Math.min(subScale, availW / (float) Math.max(1, font.width(subLine)));
        drawScaledLeftShadowText(gg, font, topLine, tx, panelY + 5.0F, effTopScale, topCol);
        drawScaledLeftShadowText(gg, font, subLine, tx, panelY + 14.5F, effSubScale, subCol);

        // Tiny glowing route progress strip along bottom edge (0 -> Camp Nadezhda)
        float routeFrac = Mth.clamp((float) ((refZ - originZ) / (double) RouteConstants.BUFFER_STOP_OFFSET), 0.0F, 1.0F);
        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.08F);
        int stripCol = lockedGate != null
                ? HudTheme.lerpColor(0xFFD97A2B, 0xFFFFB25E, pulse)
                : (cold > 0.5F ? 0xFF7FD6FF : 0xFFFFD068);
        int barX = panelX + 4;
        int barW = panelW - 8;
        int barY = panelY + panelH - 3;
        gg.fill(barX, barY, barX + barW, barY + 1, 0x66120B06);
        int filled = Math.max(1, Math.round(barW * routeFrac));
        gg.fill(barX, barY, barX + filled, barY + 1, stripCol);
    }

    private static void renderThermalGauge(
            Font font,
            GuiGraphics gg,
            ClientColdState.Snapshot self,
            float partialTick,
            int cx,
            float cold,
            float time
    ) {
        int bossOffset = ClientColdState.getBossBarCount() * 20;
        int panelY = 9 + bossOffset;

        boolean isWarmingUp = self.isCozy() && self.coldTimerTicks() < self.maxColdTicks();

        // Smoothly morph plaque size between compact cozy plate and prominent frosted timer plate
        float cozyW = isWarmingUp ? 192.0F : 166.0F;
        int panelW = Math.round(Mth.lerp(cold, cozyW, 198.0F));
        int panelH = Math.round(Mth.lerp(cold, 28.0F, 39.0F));
        int panelX = cx - panelW / 2;

        float dispTicks = ClientColdState.getDisplayColdTicks(partialTick);
        float maxTicks = Math.max(1.0F, self.maxColdTicks());
        float frac = Mth.clamp(dispTicks / maxTicks, 0.0F, 1.0F);
        boolean critical = !self.isCozy() && dispTicks <= 100.0F;
        boolean warning = !self.isCozy() && dispTicks <= 200.0F && !critical;

        // Main themed vintage-railway plate
        HudTheme.drawThemedPanel(gg, panelX, panelY, panelW, panelH, cold, true);

        // Brief warm golden flash inside plate on thaw (cold -> cozy)
        float thaw = ClientColdState.getThawFlash();
        if (thaw > 0.02F) {
            int flashCol = HudTheme.withAlpha(0x66FFD26E, thaw);
            gg.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2, flashCol);
        }

        // Red danger rim pulse on final 5 seconds
        if (critical && cold > 0.4F) {
            float p = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 0.5F));
            int dangerBorder = HudTheme.withAlpha(0xFFFF4D4D, p * cold);
            gg.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 2, dangerBorder);
            gg.fill(panelX + 1, panelY + panelH - 2, panelX + panelW - 1, panelY + panelH - 1, dangerBorder);
        }

        // Frost rime snow cap & hanging icicles grow on the plate when outside!
        if (cold > 0.05F) {
            HudTheme.drawFrostTrim(gg, panelX, panelY, panelW, panelH, cold, true, 3);
        }

        String maxStr = ColdConstants.formatDuration(self.maxColdTicks() / ColdConstants.TICKS_PER_SECOND);

        if (cold < 0.5F) {
            // === WARM COZY LAYOUT ===
            float contentAlpha = Mth.clamp(1.0F - cold * 1.9F, 0.0F, 1.0F);
            int alphaByte = Math.round(contentAlpha * 255.0F);

            // Context icon: Cabin (indoors / heated station refuge), Campfire (heat source), Locomotive (train), Lantern (default)
            int iconU = 0;
            int iconV = 0;
            if (self.cozyReason() == CozyReason.INDOORS || self.cozyReason() == CozyReason.STATION_SHELTER) {
                iconU = 32;
                iconV = 0;
            } else if (self.cozyReason() == CozyReason.HEAT_SOURCE) {
                iconU = 0;
                iconV = 16;
            } else if (self.cozyReason() == CozyReason.TRAIN_AURA) {
                iconU = 48;
                iconV = 0;
            }
            HudTheme.drawIcon16(gg, panelX + 6, panelY + 5, iconU, iconV, contentAlpha);

            if (alphaByte >= 10) {
                Component title = Component.translatable(isWarmingUp ? "hud.snowyrails.warming" : "hud.snowyrails.cozy");
                Component reason = Component.translatable(self.cozyReason().getTranslationKey());
                int titleCol = (alphaByte << 24) | (isWarmingUp ? 0xFFBC5A : 0xFFD26A);
                int subCol = (alphaByte << 24) | 0xF5E1BE;

                int textX = panelX + 26;
                gg.drawString(font, title, textX, panelY + 6, titleCol, true);
                int reasonX = textX + font.width(title) + 4;

                // Right timer pill: shows live ascending cur/max while refilling, or max when full
                String pillStr = isWarmingUp
                        ? ColdConstants.formatTicksAsTimer(Math.round(dispTicks)) + "/" + maxStr
                        : maxStr;
                int pillTextW = font.width(pillStr);
                int pillX = panelX + panelW - pillTextW - 10;

                // Ensure subtle reason text never collides with the right timer pill
                Component reasonComp = Component.literal("• ").append(reason);
                int availReasonW = Math.max(0, pillX - reasonX - 4);
                if (availReasonW >= 18) {
                    int rawW = font.width(reasonComp);
                    float rScale = rawW > 0 ? Math.min(0.82F, availReasonW / (float) rawW) : 0.82F;
                    drawScaledLeftShadowText(gg, font, reasonComp, reasonX, panelY + 7.0F, rScale, subCol);
                }

                gg.fill(pillX, panelY + 5, pillX + pillTextW + 4, panelY + 15, HudTheme.withAlpha(0x88160C06, contentAlpha));
                int pillCol = isWarmingUp ? 0xFFE294 : 0xFFF2D6;
                gg.drawString(font, pillStr, pillX + 2, panelY + 6, (alphaByte << 24) | pillCol, true);
            }

            // Warm hearth glow progress bar (smoothly rises second-by-second while warming!)
            float shimmer = 0.5F + 0.5F * Mth.sin(time * (isWarmingUp ? 0.16F : 0.09F));
            int barTop = HudTheme.lerpColor(0xFFFFC95C, 0xFFFFE088, shimmer);
            int barBot = HudTheme.lerpColor(0xFFD97324, 0xFFEA882E, shimmer);
            HudTheme.drawGaugeBar(
                    gg, panelX + 26, panelY + panelH - 8, panelW - 33, 4,
                    frac,
                    HudTheme.withAlpha(barTop, contentAlpha),
                    HudTheme.withAlpha(barBot, contentAlpha),
                    HudTheme.withAlpha(HudTheme.borderOuter(cold), contentAlpha),
                    HudTheme.withAlpha(HudTheme.barTrack(cold), contentAlpha),
                    0
            );
        } else {
            // === FREEZING FROST LAYOUT ===
            float contentAlpha = Mth.clamp((cold - 0.5F) * 2.0F, 0.0F, 1.0F);
            int alphaByte = Math.round(contentAlpha * 255.0F);

            // Crystalline snowflake icon
            HudTheme.drawIcon16(gg, panelX + 7, panelY + 7, 16, 0, contentAlpha);

            if (alphaByte >= 10) {
                Component header = critical
                        ? Component.translatable("hud.snowyrails.critical")
                        : Component.translatable("hud.snowyrails.freezing");
                int headerRgb = critical
                        ? ((Mth.sin(time * 0.5F) > 0.0F) ? 0xFF6B6B : 0xFFFFB2B2)
                        : (warning ? 0xFFE07A : 0x9BE3FF);
                gg.drawString(font, header, panelX + 27, panelY + 6, (alphaByte << 24) | (headerRgb & 0xFFFFFF), true);

                Component capText = Component.translatable("hud.snowyrails.max_time", maxStr);
                drawScaledLeftShadowText(gg, font, capText, panelX + 27, panelY + 16.5F, 0.80F, (alphaByte << 24) | 0x8BBAD6);

                // Prominent countdown timer on right side (switches to 0.1s precision during final 5 seconds!)
                String timerStr;
                if (dispTicks <= 100.0F) {
                    timerStr = String.format("%.1f", dispTicks / (float) ColdConstants.TICKS_PER_SECOND)
                            + Component.translatable("hud.snowyrails.seconds_short").getString();
                } else {
                    timerStr = ColdConstants.formatTicksAsTimer(Math.round(dispTicks));
                }
                int timerRgb = critical
                        ? 0xFF5C5C
                        : (warning ? 0xFFE378 : 0xF0FAFF);
                float timerScale = critical
                        ? (1.30F + 0.08F * (0.5F + 0.5F * Mth.sin(time * 0.55F)))
                        : 1.25F;
                float timerW = font.width(timerStr) * timerScale;
                float timerX = panelX + panelW - 8 - timerW;
                float timerY = panelY + 8.0F;
                gg.pose().pushPose();
                gg.pose().translate(timerX, timerY, 0.0F);
                gg.pose().scale(timerScale, timerScale, 1.0F);
                gg.drawString(font, timerStr, 0, 0, (alphaByte << 24) | timerRgb, true);
                gg.pose().popPose();
            }

            // Segmented frosted thermometer bar
            int fillTop;
            int fillBot;
            if (critical) {
                float p = 0.5F + 0.5F * Mth.sin(time * 0.5F);
                fillTop = HudTheme.lerpColor(0xFFFF5E5E, 0xFFFF9898, p);
                fillBot = 0xFFB01E28;
            } else if (warning) {
                fillTop = 0xFFFFD86B;
                fillBot = 0xFFC87D20;
            } else {
                fillTop = HudTheme.lerpColor(0xFF70C4F4, 0xFFB8ECFF, frac);
                fillBot = HudTheme.lerpColor(0xFF216296, 0xFF3E94CE, frac);
            }

            HudTheme.drawGaugeBar(
                    gg,
                    panelX + 8, panelY + panelH - 11, panelW - 16, 6,
                    frac,
                    HudTheme.withAlpha(fillTop, contentAlpha),
                    HudTheme.withAlpha(fillBot, contentAlpha),
                    HudTheme.withAlpha(HudTheme.borderOuter(1.0F), contentAlpha),
                    HudTheme.withAlpha(HudTheme.barTrack(1.0F), contentAlpha),
                    4
            );
        }
    }

    private static void renderCoopRevivePanel(
            Font font,
            GuiGraphics gg,
            Player target,
            ClientColdState.Snapshot targetSnap,
            int cx,
            int y,
            float cold,
            float time
    ) {
        boolean reviving = ClientColdState.isHoldingRevive() || targetSnap.reviveProgressTicks() > 0;
        int w = 196;
        int h = 34;
        int x = cx - w / 2;

        HudTheme.drawThemedPanel(gg, x, y, w, h, cold, true, 0.96F);
        if (cold > 0.2F) {
            HudTheme.drawFrostTrim(gg, x, y, w, h, cold * 0.7F, false, 19);
        }

        // Subtle emerald glow highlight while holding RMB
        if (reviving) {
            float p = 0.5F + 0.5F * Mth.sin(time * 0.35F);
            int borderGlow = HudTheme.withAlpha(0xFF5CF08B, 0.55F + 0.35F * p);
            gg.fill(x + 1, y + 1, x + w - 1, y + 2, borderGlow);
            gg.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, borderGlow);
        }

        HudTheme.drawIcon16(gg, x + 7, y + 6, 16, 16, 1.0F);

        String secsLeft = String.format("%.1f", targetSnap.knockdownTicksLeft() / (double) ColdConstants.TICKS_PER_SECOND)
                + Component.translatable("hud.snowyrails.seconds_short").getString();
        Component label = reviving
                ? Component.translatable("hud.snowyrails.revive_progress",
                        target.getDisplayName(), Math.round(targetSnap.reviveFraction() * 100.0F))
                : Component.translatable("hud.snowyrails.revive_hold", target.getDisplayName());

        int secsW = font.width(secsLeft);
        int availLabelW = Math.max(40, (w - 34) - secsW - 6);
        float labelScale = Math.min(0.88F, availLabelW / (float) Math.max(1, font.width(label)));
        int labelCol = reviving ? 0xFF8CFFAD : 0xFFFFD87A;
        drawScaledLeftShadowText(gg, font, label, x + 27, y + 7.5F, labelScale, labelCol);

        int secsCol = targetSnap.knockdownTicksLeft() <= 40 ? 0xFFFF6464 : 0xFFE8F6FF;
        gg.drawString(font, secsLeft, x + w - secsW - 7, y + 7, secsCol, true);

        // Progress bar: green revive progress when holding, icy countdown bar when hovering
        float barFrac = reviving ? targetSnap.reviveFraction() : targetSnap.knockdownFractionRemaining();
        int topCol = reviving ? 0xFF6EF598 : (targetSnap.knockdownTicksLeft() <= 40 ? 0xFFFF6666 : 0xFF7DD2FA);
        int botCol = reviving ? 0xFF249E4B : (targetSnap.knockdownTicksLeft() <= 40 ? 0xFFB2242C : 0xFF2E7EB4);
        HudTheme.drawGaugeBar(
                gg, x + 27, y + h - 10, w - 34, 5,
                barFrac, topCol, botCol,
                HudTheme.borderOuter(cold), HudTheme.barTrack(cold), 4
        );
    }

    private static boolean isLowCold(LocalPlayer player, float partialTick) {
        ClientColdState.Snapshot self = ClientColdState.get(player.getId());
        return self != null && self.activeInCold() && !self.isCozy()
                && ClientColdState.getDisplayColdTicks(partialTick) <= 200.0F;
    }

    private static void drawScaledCenteredShadowText(
            GuiGraphics gg, Font font, String text, float centerX, float y, float scale, int color
    ) {
        int textW = font.width(text);
        gg.pose().pushPose();
        gg.pose().translate(centerX - (textW * scale) / 2.0F, y, 0.0F);
        gg.pose().scale(scale, scale, 1.0F);
        gg.drawString(font, text, 0, 0, color, true);
        gg.pose().popPose();
    }

    private static void drawScaledLeftShadowText(
            GuiGraphics gg, Font font, Component text, float x, float y, float scale, int color
    ) {
        if (((color >>> 24) & 0xFF) < 8) {
            return;
        }
        gg.pose().pushPose();
        gg.pose().translate(x, y, 0.0F);
        gg.pose().scale(scale, scale, 1.0F);
        gg.drawString(font, text, 0, 0, color, true);
        gg.pose().popPose();
    }

    private record ArmorTierSummary(int fullSetTier, int totalBonusSeconds) {
    }

    private static ArmorTierSummary inspectWinterArmor(Player player) {
        int bonus = 0;
        int uniformTier = -1;
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof WinterArmorItem winter) {
                bonus += winter.getColdBonusSeconds();
                count++;
                if (uniformTier == -1) {
                    uniformTier = winter.getTier();
                } else if (uniformTier != winter.getTier()) {
                    uniformTier = 0;
                }
            }
        }
        int fullTier = (count == 4 && uniformTier > 0) ? uniformTier : 0;
        return new ArmorTierSummary(fullTier, bonus);
    }
}
