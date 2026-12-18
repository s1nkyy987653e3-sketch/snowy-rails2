package com.snowyrails.client.screen;

import com.snowyrails.client.ClientProgressionState;
import com.snowyrails.client.hud.HudTheme;
import com.snowyrails.menu.TrainWorkbenchMenu;
import com.snowyrails.network.CraftRecipeC2SPacket;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.progression.TrainRecipeRegistry;
import com.snowyrails.progression.TrainRecipeRegistry.Category;
import com.snowyrails.progression.TrainRecipeRegistry.Cost;
import com.snowyrails.progression.TrainRecipeRegistry.TrainRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Custom vintage-railway crafting & progression screen for the Wagon 4 Engineer's Workbench
 * and Tailor Station. Uses the unified Stage 3 walnut & brass HudTheme palette.
 */
public class TrainWorkbenchScreen extends AbstractContainerScreen<TrainWorkbenchMenu> {
    private static final int PANEL_W = 314;
    private static final int PANEL_H = 202;
    private static final int TAB_COUNT = 4;
    private static final int TAB_W = 71;
    private static final int TAB_H = 17;
    private static final int TAB_GAP = 4;

    private static final int LIST_W = 136;
    private static final int LIST_H = 140;
    private static final int ROW_H = 22;
    private static final int VISIBLE_ROWS = 6;

    private static final int DETAIL_X_OFF = 150;
    private static final int DETAIL_W = 156;

    private int activeTab = 0; // 0=Armor, 1=Weapons, 2=Supplies, 3=Progression
    private int selectedIndex = 0;
    private int scrollOffset = 0;
    private ItemStack hoveredTooltipStack = ItemStack.EMPTY;

    public TrainWorkbenchScreen(TrainWorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
        this.activeTab = menu.getInitialTab();
    }

    private List<TrainRecipe> currentRecipes() {
        Category cat = switch (activeTab) {
            case 1 -> Category.WEAPONS;
            case 2 -> Category.SUPPLIES;
            default -> Category.ARMOR;
        };
        return TrainRecipeRegistry.byCategory(cat);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Rendered inside renderBg with custom vintage railway layout
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.hoveredTooltipStack = ItemStack.EMPTY;
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        if (!this.hoveredTooltipStack.isEmpty()) {
            g.renderTooltip(this.font, this.hoveredTooltipStack, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int lx = this.leftPos;
        int ty = this.topPos;
        int stage = ClientProgressionState.getStageLevel();

        // Main outer walnut & brass plaque
        HudTheme.drawThemedPanel(g, lx, ty, PANEL_W, PANEL_H, 0.0F, true, 0.97F);

        // Header bar
        HudTheme.drawIcon16(g, lx + 8, ty + 5, 48, 0, 1.0F);
        g.drawString(this.font, this.title, lx + 27, ty + 9, 0xFFFFE6B0, true);

        // Current unlocked stage pill on right of header
        Component stageBadge = Component.translatable(ClientProgressionState.getStage().getTitleKey());
        int bw = this.font.width(stageBadge) + 10;
        int closeX = lx + PANEL_W - 20;
        int bx = closeX - bw - 5;
        int badgeBg = stage >= 3 ? 0xCC4A2056 : (stage == 2 ? 0xCC1B4656 : (stage == 1 ? 0xCC214A28 : 0xCC3B2816));
        int badgeCol = stage >= 3 ? 0xFFE8B4FF : (stage == 2 ? 0xFF9BE8FF : (stage == 1 ? 0xFF9BF2A2 : 0xFFFFD884));
        g.fill(bx, ty + 6, bx + bw, ty + 19, 0xFF140B06);
        g.fill(bx + 1, ty + 7, bx + bw - 1, ty + 18, badgeBg);
        g.drawString(this.font, stageBadge, bx + 5, ty + 9, badgeCol, true);

        // Close [X] button
        boolean hoverClose = inside(mouseX, mouseY, closeX, ty + 6, 13, 13);
        g.fill(closeX, ty + 6, closeX + 13, ty + 19, 0xFF140B06);
        g.fill(closeX + 1, ty + 7, closeX + 12, ty + 18, hoverClose ? 0xFFA6342E : 0xFF4A2A1A);
        g.drawCenteredString(this.font, "x", closeX + 7, ty + 8, 0xFFFFEED2);

        // Divider rule under header
        g.fill(lx + 7, ty + 23, lx + PANEL_W - 7, ty + 24, 0xAA9E7238);

        // 4 Category Tabs
        String[] tabKeys = {
                "gui.snowyrails.workbench.tab.armor",
                "gui.snowyrails.workbench.tab.weapons",
                "gui.snowyrails.workbench.tab.supplies",
                "gui.snowyrails.workbench.tab.progress"
        };
        int tabsX = lx + 9;
        int tabsY = ty + 28;
        for (int i = 0; i < TAB_COUNT; i++) {
            int tx = tabsX + i * (TAB_W + TAB_GAP);
            boolean active = (i == activeTab);
            boolean hovered = inside(mouseX, mouseY, tx, tabsY, TAB_W, TAB_H);
            int border = active ? 0xFFFFD46E : (hovered ? 0xFFC89B4C : 0xFF634321);
            int bgTop = active ? 0xFF5A391E : (hovered ? 0xFF3E2614 : 0xFF28180D);
            int bgBot = active ? 0xFF3A2210 : 0xFF1A0F08;
            g.fill(tx, tabsY, tx + TAB_W, tabsY + TAB_H, 0xFF120A05);
            g.fill(tx + 1, tabsY + 1, tx + TAB_W - 1, tabsY + TAB_H - (active ? 0 : 1), border);
            g.fillGradient(tx + 2, tabsY + 2, tx + TAB_W - 2, tabsY + TAB_H - (active ? 0 : 2), bgTop, bgBot);

            Component label = Component.translatable(tabKeys[i]);
            int col = active ? 0xFFFFE59A : (hovered ? 0xFFF2DCB4 : 0xFFC4AA84);
            drawFittedCentered(g, label, tx + TAB_W / 2, tabsY + 5, TAB_W - 6, col);
        }

        int contentY = ty + 49;
        if (activeTab == 3) {
            renderProgressionTab(g, lx + 9, contentY, PANEL_W - 18, LIST_H + 4, stage);
        } else {
            renderCraftingTab(g, lx + 9, contentY, mouseX, mouseY, stage);
        }
    }

    private void renderCraftingTab(GuiGraphics g, int x, int y, int mouseX, int mouseY, int stage) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Inventory inv = mc.player.getInventory();
        boolean creative = mc.player.getAbilities().instabuild;

        List<TrainRecipe> list = currentRecipes();
        if (list.isEmpty()) return;
        selectedIndex = Mth.clamp(selectedIndex, 0, list.size() - 1);
        int maxScroll = Math.max(0, list.size() - VISIBLE_ROWS);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

        // === Left Recipe List ===
        g.fill(x, y, x + LIST_W, y + LIST_H, 0xFF120A05);
        g.fill(x + 1, y + 1, x + LIST_W - 1, y + LIST_H - 1, 0xFF4A311A);
        g.fill(x + 2, y + 2, x + LIST_W - 2, y + LIST_H - 2, 0xE61B110A);

        int rowW = maxScroll > 0 ? LIST_W - 10 : LIST_W - 6;
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scrollOffset + i;
            if (idx >= list.size()) break;
            TrainRecipe r = list.get(idx);
            int rx = x + 3;
            int ry = y + 4 + i * ROW_H;
            boolean selected = (idx == selectedIndex);
            boolean hovered = inside(mouseX, mouseY, rx, ry, rowW, ROW_H - 2);
            boolean unlocked = creative || r.isUnlocked(stage);
            boolean affordable = unlocked && (creative || r.canAfford(inv));
            boolean ownedProg = r.armorTier() > 0 && ClientProgressionState.hasArmorPiece(r.armorTier(), r.armorSlotBit());

            int rowBg = selected ? 0xFF4B2F18 : (hovered ? 0xFF332012 : (unlocked ? 0xFF22150C : 0xFF1A1210));
            int rowBorder = selected ? 0xFFFFD268 : (affordable ? 0xFF5FA85E : 0xFF3A2514);
            g.fill(rx, ry, rx + rowW, ry + ROW_H - 2, rowBorder);
            g.fill(rx + 1, ry + 1, rx + rowW - 1, ry + ROW_H - 3, rowBg);

            ItemStack icon = r.createResult();
            g.renderItem(icon, rx + 2, ry + 2);
            if (!unlocked) {
                // Dark lock tint over icon
                g.fill(rx + 2, ry + 2, rx + 18, ry + 18, 0x88100A0A);
            }

            // Status glyph on right side of row
            String statusText;
            int statusCol;
            if (!unlocked) {
                statusText = "T" + (r.requiredStage() + 1);
                statusCol = 0xFFE06860;
            } else if (ownedProg) {
                statusText = "OK";
                statusCol = 0xFF7BE882;
            } else if (affordable) {
                statusText = "+";
                statusCol = 0xFF8EF28A;
            } else {
                statusText = r.outputCount() > 1 ? "x" + r.outputCount() : "";
                statusCol = 0xFFB8A280;
            }
            int stW = statusText.isEmpty() ? 0 : this.font.width(statusText) + 4;
            if (!statusText.isEmpty()) {
                g.drawString(this.font, statusText, rx + rowW - stW + 1, ry + 6, statusCol, true);
            }

            // Recipe name (cleanly fitted so long Russian armor names never overflow!)
            int nameMaxW = rowW - 24 - stW;
            int nameCol = !unlocked ? 0xFF8C7A72 : (selected ? 0xFFFFF0C8 : 0xFFE8D4B0);
            drawFittedLeft(g, icon.getHoverName(), rx + 21, ry + 6, nameMaxW, nameCol);
        }

        // Scrollbar track when list exceeds 6 rows
        if (maxScroll > 0) {
            int sbX = x + LIST_W - 6;
            int sbY = y + 4;
            int sbH = LIST_H - 8;
            g.fill(sbX, sbY, sbX + 3, sbY + sbH, 0xFF140C06);
            int thumbH = Math.max(18, sbH * VISIBLE_ROWS / list.size());
            int thumbY = sbY + (sbH - thumbH) * scrollOffset / maxScroll;
            g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xFFD8A64E);
        }

        // === Right Details & Craft Panel ===
        int dx = this.leftPos + DETAIL_X_OFF;
        int dy = y;
        g.fill(dx, dy, dx + DETAIL_W, dy + LIST_H, 0xFF120A05);
        g.fill(dx + 1, dy + 1, dx + DETAIL_W - 1, dy + LIST_H - 1, 0xFF5D3E20);
        g.fillGradient(dx + 2, dy + 2, dx + DETAIL_W - 2, dy + LIST_H - 2, 0xFF28190E, 0xFF1B1009);

        TrainRecipe sel = list.get(selectedIndex);
        ItemStack resultStack = sel.createResult();
        boolean unlocked = creative || sel.isUnlocked(stage);
        boolean affordable = creative || sel.canAfford(inv);

        // Preview icon box (2x scaled!)
        int iconBoxX = dx + 8;
        int iconBoxY = dy + 8;
        g.fill(iconBoxX, iconBoxY, iconBoxX + 36, iconBoxY + 36, unlocked ? 0xFFC69442 : 0xFF6B3632);
        g.fill(iconBoxX + 1, iconBoxY + 1, iconBoxX + 35, iconBoxY + 35, 0xFF160E08);
        g.pose().pushPose();
        g.pose().translate(iconBoxX + 2.0F, iconBoxY + 2.0F, 0.0F);
        g.pose().scale(2.0F, 2.0F, 1.0F);
        g.renderItem(resultStack, 0, 0);
        g.pose().popPose();
        if (sel.outputCount() > 1) {
            g.drawString(this.font, "x" + sel.outputCount(), iconBoxX + 22, iconBoxY + 26, 0xFFFFE590, true);
        }
        if (inside(mouseX, mouseY, iconBoxX, iconBoxY, 36, 36)) {
            this.hoveredTooltipStack = resultStack;
        }

        // Title & unlock status beside preview icon
        int titleX = iconBoxX + 41;
        int titleMaxW = DETAIL_W - 55;
        List<FormattedCharSequence> titleLines = this.font.split(resultStack.getHoverName(), titleMaxW);
        int lineY = dy + 9;
        for (int i = 0; i < Math.min(2, titleLines.size()); i++) {
            g.drawString(this.font, titleLines.get(i), titleX, lineY, 0xFFFFEFC8, true);
            lineY += 9;
        }

        Component reqComp;
        int reqCol;
        if (!unlocked) {
            reqComp = Component.translatable("gui.snowyrails.workbench.locked_tier", sel.requiredStage() + 1);
            reqCol = 0xFFFF7A72;
        } else if (sel.armorTier() > 0 && ClientProgressionState.hasArmorPiece(sel.armorTier(), sel.armorSlotBit())) {
            reqComp = Component.translatable("gui.snowyrails.workbench.counted");
            reqCol = 0xFF7BE882;
        } else if (sel.armorTier() > 0) {
            reqComp = Component.translatable("gui.snowyrails.workbench.tier_progress",
                    sel.armorTier(), ClientProgressionState.getTierCount(sel.armorTier()));
            reqCol = 0xFFFFCF6E;
        } else {
            reqComp = Component.translatable("gui.snowyrails.workbench.available");
            reqCol = 0xFF9BE69C;
        }
        drawFittedLeft(g, reqComp, titleX, dy + 32, titleMaxW, reqCol);

        // Brief recipe note
        Component desc = Component.translatable(sel.descKey());
        List<FormattedCharSequence> dLines = this.font.split(desc, DETAIL_W - 16);
        g.pose().pushPose();
        g.pose().scale(0.84F, 0.84F, 1.0F);
        int dlY = Math.round((dy + 47) / 0.84F);
        for (int i = 0; i < Math.min(1, dLines.size()); i++) {
            g.drawString(this.font, dLines.get(i), Math.round((dx + 8) / 0.84F), dlY, 0xFFD4BEA0, false);
        }
        g.pose().popPose();

        // Divider + Ingredients header
        g.fill(dx + 7, dy + 57, dx + DETAIL_W - 7, dy + 58, 0x888C6432);
        g.drawString(this.font, Component.translatable("gui.snowyrails.workbench.materials"), dx + 8, dy + 61, 0xFFE6C27C, true);

        int iy = dy + 72;
        for (Cost cost : sel.costs()) {
            ItemStack st = cost.asStack();
            int have = TrainRecipeRegistry.countItem(inv, cost.item().get());
            boolean enough = creative || have >= cost.count();

            g.fill(dx + 8, iy, dx + DETAIL_W - 8, iy + 13, 0x66120B06);
            g.pose().pushPose();
            g.pose().translate(dx + 9.0F, iy + 0.5F, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.renderItem(st, 0, 0);
            g.pose().popPose();

            if (inside(mouseX, mouseY, dx + 8, iy, DETAIL_W - 16, 13)) {
                this.hoveredTooltipStack = st;
            }

            String qty = creative ? ("x" + cost.count()) : (have + "/" + cost.count());
            int qtyW = this.font.width(qty);
            g.drawString(this.font, qty, dx + DETAIL_W - 11 - qtyW, iy + 3, enough ? 0xFF84EC88 : 0xFFFF726A, true);
            drawFittedLeft(g, st.getHoverName(), dx + 24, iy + 3, DETAIL_W - 40 - qtyW, 0xFFECDAC0);
            iy += 14;
        }

        // Craft button
        int btnX = dx + 10;
        int btnY = dy + LIST_H - 24;
        int btnW = DETAIL_W - 20;
        int btnH = 19;
        boolean hasSpace = !affordable || com.snowyrails.progression.WorkbenchCrafting.preview(inv, sel, creative)
                != com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE;
        boolean canCraft = unlocked && affordable && hasSpace;
        boolean btnHover = inside(mouseX, mouseY, btnX, btnY, btnW, btnH);

        int btnBorder = canCraft ? (btnHover ? 0xFFFFE48A : 0xFF9EDB86) : 0xFF4D3A2D;
        int btnTop = canCraft ? (btnHover ? 0xFF3E7A38 : 0xFF2D5E2A) : 0xFF2B201A;
        int btnBot = canCraft ? (btnHover ? 0xFF285224 : 0xFF1D3F1C) : 0xFF1C1410;
        g.fill(btnX, btnY, btnX + btnW, btnY + btnH, 0xFF0E0804);
        g.fill(btnX + 1, btnY + 1, btnX + btnW - 1, btnY + btnH - 1, btnBorder);
        g.fillGradient(btnX + 2, btnY + 2, btnX + btnW - 2, btnY + btnH - 2, btnTop, btnBot);

        Component btnLabel;
        if (!unlocked) {
            btnLabel = Component.translatable("gui.snowyrails.workbench.btn_locked");
        } else if (!affordable) {
            btnLabel = Component.translatable("gui.snowyrails.workbench.btn_missing");
        } else if (!hasSpace) {
            btnLabel = Component.translatable("gui.snowyrails.workbench.btn_no_space");
        } else if (Screen.hasShiftDown() && sel.armorTier() == 0) {
            btnLabel = Component.translatable("gui.snowyrails.workbench.btn_craft_batch");
        } else {
            btnLabel = Component.translatable("gui.snowyrails.workbench.btn_craft");
        }
        drawFittedCentered(g, btnLabel, btnX + btnW / 2, btnY + 6, btnW - 8,
                canCraft ? 0xFFFFF8DC : 0xFFA69080);
    }

    private void renderProgressionTab(GuiGraphics g, int x, int y, int w, int h, int stage) {
        int cardH = 31;
        int gap = 5;

        drawStageCard(g, x, y, w, cardH,
                Component.translatable("gui.snowyrails.prog.st1.title"),
                Component.translatable("gui.snowyrails.prog.st1.sub"),
                true, stage >= 1,
                ClientProgressionState.getTierCount(2), 4,
                "gui.snowyrails.prog.tier2_bar");

        drawStageCard(g, x, y + (cardH + gap), w, cardH,
                Component.translatable("gui.snowyrails.prog.st2.title"),
                Component.translatable("gui.snowyrails.prog.st2.sub"),
                stage >= 1, stage >= 2,
                ClientProgressionState.getTierCount(3), 4,
                "gui.snowyrails.prog.tier3_bar");

        drawStageCard(g, x, y + (cardH + gap) * 2, w, cardH,
                Component.translatable("gui.snowyrails.prog.st3.title"),
                Component.translatable("gui.snowyrails.prog.st3.sub"),
                stage >= 2, stage >= 3,
                ClientProgressionState.getTierCount(4), 4,
                "gui.snowyrails.prog.tier4_bar");

        drawStageCard(g, x, y + (cardH + gap) * 3, w, cardH,
                Component.translatable("gui.snowyrails.prog.finale.title"),
                Component.translatable(stage >= 3
                        ? "gui.snowyrails.prog.finale.open"
                        : "gui.snowyrails.prog.finale.locked"),
                stage >= 3, stage >= 3,
                stage >= 3 ? 1 : 0, 1,
                stage >= 3 ? "gui.snowyrails.prog.done" : "gui.snowyrails.prog.closed");
    }

    private void drawStageCard(GuiGraphics g, int x, int y, int w, int h,
                               Component title, Component subtitle,
                               boolean unlocked, boolean completed,
                               int cur, int max, String barKey) {
        int border = completed ? 0xFF72D478 : (unlocked ? 0xFFE2AE4B : 0xFF4A372B);
        int bgTop = completed ? 0xFF1F3822 : (unlocked ? 0xFF332112 : 0xFF1C1410);
        int bgBot = completed ? 0xFF132415 : (unlocked ? 0xFF21140B : 0xFF130D0A);
        g.fill(x, y, x + w, y + h, 0xFF0E0804);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, border);
        g.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, bgTop, bgBot);

        int titleCol = completed ? 0xFF9BF5A2 : (unlocked ? 0xFFFFDF8E : 0xFF8C7A70);
        drawFittedLeft(g, title, x + 8, y + 5, w - 102, titleCol);

        int subCol = unlocked ? 0xFFDCC8AA : 0xFF75655C;
        g.pose().pushPose();
        g.pose().scale(0.82F, 0.82F, 1.0F);
        g.drawString(this.font, subtitle, Math.round((x + 8) / 0.82F), Math.round((y + 17) / 0.82F), subCol, false);
        g.pose().popPose();

        // Right progress pill & bar
        int barW = 84;
        int barX = x + w - barW - 8;
        Component barLabel = max > 1
                ? Component.translatable(barKey, cur, max)
                : Component.translatable(barKey);
        drawFittedCentered(g, barLabel, barX + barW / 2, y + 6, barW,
                completed ? 0xFF92F29A : (unlocked ? 0xFFFFE49E : 0xFF9A7A72));

        float frac = max > 0 ? Mth.clamp(cur / (float) max, 0.0F, 1.0F) : 0.0F;
        int fillTop = completed ? 0xFF74E87A : 0xFFFFC95C;
        int fillBot = completed ? 0xFF3A9442 : 0xFFC97222;
        HudTheme.drawGaugeBar(g, barX, y + 18, barW, 6, frac, fillTop, fillBot, 0xFF0E0804, 0xFF140C07, 0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int lx = this.leftPos;
        int ty = this.topPos;

        // Close button
        if (inside(mouseX, mouseY, lx + PANEL_W - 20, ty + 6, 13, 13)) {
            playClick();
            this.onClose();
            return true;
        }

        // Tabs
        int tabsX = lx + 9;
        int tabsY = ty + 28;
        for (int i = 0; i < TAB_COUNT; i++) {
            int tx = tabsX + i * (TAB_W + TAB_GAP);
            if (inside(mouseX, mouseY, tx, tabsY, TAB_W, TAB_H)) {
                if (activeTab != i) {
                    activeTab = i;
                    selectedIndex = 0;
                    scrollOffset = 0;
                    playClick();
                }
                return true;
            }
        }

        if (activeTab == 3) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        List<TrainRecipe> list = currentRecipes();
        int contentY = ty + 49;
        int listX = lx + 9;
        int maxScroll = Math.max(0, list.size() - VISIBLE_ROWS);
        int rowW = maxScroll > 0 ? LIST_W - 10 : LIST_W - 6;

        // Recipe list clicks
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scrollOffset + i;
            if (idx >= list.size()) break;
            int ry = contentY + 4 + i * ROW_H;
            if (inside(mouseX, mouseY, listX + 3, ry, rowW, ROW_H - 2)) {
                selectedIndex = idx;
                playClick();
                return true;
            }
        }

        // Craft button click
        int dx = lx + DETAIL_X_OFF;
        int btnX = dx + 10;
        int btnY = contentY + LIST_H - 24;
        if (!list.isEmpty() && inside(mouseX, mouseY, btnX, btnY, DETAIL_W - 20, 19)) {
            TrainRecipe sel = list.get(Mth.clamp(selectedIndex, 0, list.size() - 1));
            var player=Minecraft.getInstance().player;
            if(player==null)return true;
            boolean creative=player.getAbilities().instabuild;
            if((!creative&&!sel.isUnlocked(ClientProgressionState.getStageLevel()))
                    ||com.snowyrails.progression.WorkbenchCrafting.preview(player.getInventory(),sel,creative)
                    !=com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED)return true;
            ModNetwork.sendToServer(new CraftRecipeC2SPacket(menu.containerId, sel.id(), Screen.hasShiftDown()));
            playClick();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (activeTab != 3) {
            List<TrainRecipe> list = currentRecipes();
            int maxScroll = Math.max(0, list.size() - VISIBLE_ROWS);
            if (maxScroll > 0) {
                int step = delta > 0 ? -1 : 1;
                scrollOffset = Mth.clamp(scrollOffset + step, 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void drawFittedLeft(GuiGraphics g, Component text, int x, int y, int maxW, int color) {
        int raw = this.font.width(text);
        if (raw <= maxW || raw <= 0) {
            g.drawString(this.font, text, x, y, color, true);
            return;
        }
        float scale = Math.max(0.55F, maxW / (float) raw);
        g.pose().pushPose();
        g.pose().translate(x, y + (1.0F - scale) * 4.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(this.font, text, 0, 0, color, true);
        g.pose().popPose();
    }

    private void drawFittedCentered(GuiGraphics g, Component text, int cx, int y, int maxW, int color) {
        int raw = this.font.width(text);
        if (raw <= maxW || raw <= 0) {
            g.drawString(this.font, text, cx - raw / 2, y, color, true);
            return;
        }
        float scale = Math.max(0.55F, maxW / (float) raw);
        int scaledW = Math.round(raw * scale);
        g.pose().pushPose();
        g.pose().translate(cx - scaledW / 2.0F, y + (1.0F - scale) * 4.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(this.font, text, 0, 0, color, true);
        g.pose().popPose();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
