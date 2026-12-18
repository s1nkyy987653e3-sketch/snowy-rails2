package com.snowyrails.menu;

import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;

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

    @Override public ItemStack quickMoveStack(Player player,int index){
        if(!stillValid(player)||index<0||index>=slots.size())return ItemStack.EMPTY;
        // Vanilla may transfer only part of a result, yet charge for the whole offer.
        // Recheck before EACH iteration of vanilla's repeated Shift-click loop.
        if(index==2&&!fitsWholeResult(getSlot(2).getItem()))return ItemStack.EMPTY;
        return super.quickMoveStack(player,index);
    }

    private boolean fitsWholeResult(ItemStack result){
        if(result.isEmpty())return false;
        int remaining=result.getCount();
        // Same destination range as vanilla MerchantMenu: main inventory + hotbar,
        // never payment/result slots, armour, offhand, cursor or dropped entities.
        for(int i=3;i<39&&remaining>0;i++){
            var slot=getSlot(i);var existing=slot.getItem();
            if(!slot.mayPlace(result))continue;
            int limit=Math.min(result.getMaxStackSize(),slot.getMaxStackSize(result));
            if(existing.isEmpty())remaining-=Math.min(remaining,Math.max(0,limit));
            else if(ItemStack.isSameItemSameTags(existing,result))
                remaining-=Math.min(remaining,Math.max(0,limit-existing.getCount()));
        }
        return remaining==0;
    }

    @Override public void removed(Player player){
        if(removed||player!=customer)return;
        removed=true;
        // Vanilla clears merchant ownership and returns BOTH payment slots. A retired menu
        // must return its own payments without clearing a different successor customer.
        merchant.removeTradingMenu(customer,()->super.removed(player));
    }
}
