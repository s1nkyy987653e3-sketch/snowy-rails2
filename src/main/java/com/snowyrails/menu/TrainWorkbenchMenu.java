package com.snowyrails.menu;

import com.snowyrails.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Menu container for the Wagon 4 Engineer's Workbench & Tailor Station.
 * Safely stays open while riding a moving Valkyrien Skies 2 train ship.
 */
public class TrainWorkbenchMenu extends AbstractContainerMenu {
    private final int initialTab;

    public TrainWorkbenchMenu(int containerId, Inventory playerInventory, int initialTab) {
        super(ModMenus.TRAIN_WORKBENCH.get(), containerId);
        this.initialTab = Math.max(0, Math.min(3, initialTab));
    }

    public static TrainWorkbenchMenu fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        int tab = buf.isReadable() ? buf.readByte() : 0;
        return new TrainWorkbenchMenu(containerId, playerInventory, tab);
    }

    public int getInitialTab() {
        return initialTab;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && !player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD)
                        .map(data -> data.isKnockedDown()).orElse(false);
    }
}
