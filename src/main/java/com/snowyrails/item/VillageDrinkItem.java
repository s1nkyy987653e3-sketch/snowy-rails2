package com.snowyrails.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** Ordinary village beverages: drink animation and food recovery, no energy-drink buffs. */
public final class VillageDrinkItem extends Item {
    public VillageDrinkItem(Properties properties){super(properties);}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.DRINK;}
    @Override public int getUseDuration(ItemStack stack){return 32;}
}
