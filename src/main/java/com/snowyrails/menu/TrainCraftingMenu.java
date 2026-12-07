package com.snowyrails.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;

/**
 * CraftingMenu subclass that stays reliably open when used on a moving Valkyrien Skies 2 ship
 * (where the BlockPos lives in shipyard coordinates).
 */
public class TrainCraftingMenu extends CraftingMenu {
    public TrainCraftingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(containerId, playerInventory, access);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved();
    }
}
