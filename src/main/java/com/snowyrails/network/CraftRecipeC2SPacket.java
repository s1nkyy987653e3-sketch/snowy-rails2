package com.snowyrails.network;

import com.snowyrails.menu.TrainWorkbenchMenu;
import com.snowyrails.progression.ProgressionManager;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.progression.TrainRecipeRegistry;
import com.snowyrails.progression.WorkbenchCrafting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from TrainWorkbenchScreen when the player clicks the Craft button.
 * Performs full server-side progression and ingredient validation.
 */
public record CraftRecipeC2SPacket(int containerId, String recipeId, boolean batch) {
    public static void encode(CraftRecipeC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeUtf(msg.recipeId, 64);
        buf.writeBoolean(msg.batch);
    }

    public static CraftRecipeC2SPacket decode(FriendlyByteBuf buf) {
        return new CraftRecipeC2SPacket(buf.readVarInt(), buf.readUtf(64), buf.readBoolean());
    }

    public static void handle(CraftRecipeC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        execute(player, msg);
    }

    /** Shared server-thread transaction entry; menu must still be this player's live anchored menu. */
    public static void execute(ServerPlayer player, CraftRecipeC2SPacket msg) {
        if (player == null || msg == null || !player.isAlive() || !(player.containerMenu instanceof TrainWorkbenchMenu menu)
                || msg.containerId != menu.containerId || !menu.stillValid(player)) {
            return;
        }

        TrainRecipeRegistry.TrainRecipe recipe = TrainRecipeRegistry.byId(msg.recipeId);
        if (recipe == null) {
            return;
        }

        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }

        ProgressionSavedData prog = ProgressionSavedData.get(overworld);
        boolean creative = player.getAbilities().instabuild;
        if (!creative && !recipe.isUnlocked(prog.getStageLevel())) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.55F, 0.9F);
            return;
        }

        int maxCrafts = (msg.batch && recipe.armorTier() == 0) ? 4 : 1;
        int crafted = 0;
        WorkbenchCrafting.Result stopped = WorkbenchCrafting.Result.CRAFTED;
        for (int i = 0; i < maxCrafts; i++) {
            stopped = WorkbenchCrafting.tryCraft(player.getInventory(), recipe, creative);
            if (stopped != WorkbenchCrafting.Result.CRAFTED) break;
            ProgressionManager.onItemCrafted(player, recipe.output().get());
            crafted++;
        }

        if (crafted > 0) {
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    recipe.armorTier() > 0 ? SoundEvents.ARMOR_EQUIP_LEATHER : SoundEvents.ANVIL_USE,
                    SoundSource.BLOCKS, 0.5F, 1.15F);
            ItemStack preview = recipe.createResult();
            int totalQty = crafted * recipe.outputCount();
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.workbench.crafted",
                            preview.getHoverName(), totalQty).withStyle(ChatFormatting.GOLD),
                    true
            );
        } else {
            if (stopped == WorkbenchCrafting.Result.NO_SPACE)
                player.displayClientMessage(Component.translatable("message.snowyrails.workbench.no_space"), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
    }
}
