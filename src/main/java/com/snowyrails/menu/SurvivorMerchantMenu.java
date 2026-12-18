package com.snowyrails.menu;

import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;

/** Server-side ownership binding; retains vanilla MERCHANT type, slots, screen and refund policy. */
public final class SurvivorMerchantMenu extends MerchantMenu {
    private final SurvivorEntity merchant;
    private final Player customer;
    private boolean removed;

    public SurvivorMerchantMenu(int id,Inventory inventory,SurvivorEntity merchant){
        super(id,inventory,merchant);
        this.merchant=merchant;
        this.customer=inventory.player;
    }

    public boolean belongsTo(SurvivorEntity merchant,Player customer){
        return this.merchant==merchant&&this.customer==customer;
    }

    @Override public boolean stillValid(Player player){
        return !removed&&player==customer&&super.stillValid(player);
    }

    @Override public void removed(Player player){
        if(removed||player!=customer)return;
        removed=true;
        // Vanilla clears merchant ownership and returns BOTH payment slots. A retired menu
        // must return its own payments without clearing a different successor customer.
        merchant.removeTradingMenu(customer,()->super.removed(player));
    }
}
