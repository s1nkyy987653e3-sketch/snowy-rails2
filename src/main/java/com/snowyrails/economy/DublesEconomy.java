package com.snowyrails.economy;

import com.snowyrails.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Physical notes, fixed prices and lossless exchange. No client-side wallet or free money recipe. */
public final class DublesEconomy {
    private DublesEconomy() { }
    public static int value(ItemStack stack) {
        if(stack.is(ModItems.DUBLES_100.get()))return 100*stack.getCount();
        if(stack.is(ModItems.DUBLES_500.get()))return 500*stack.getCount();
        if(stack.is(ModItems.DUBLES_1000.get()))return 1000*stack.getCount();
        if(stack.is(ModItems.DUBLES_5000.get()))return 5000*stack.getCount();
        return 0;
    }
    private static void offer(MerchantOffers list,Item input,int count,Item output,int amount) {
        list.add(new MerchantOffer(new ItemStack(input,count),new ItemStack(output,amount),64,0,0.0F));
    }
    private static void exchange(MerchantOffers list,Item small,int amount,Item large) {
        offer(list,small,amount,large,1);offer(list,large,1,small,amount);
    }
    /** Append only missing drinks; preserve existing prices, uses and restock state. */
    public static void addVillageDrinks(MerchantOffers list) {
        for(var entry:ModItems.VILLAGE_DRINKS.entrySet()) {
            Item item=entry.getValue().get();
            if(list.stream().noneMatch(offer->offer.getResult().is(item)))
                offer(list,ModItems.DUBLES_100.get(),1,item,2);
        }
    }
    public static MerchantOffers offers() {
        MerchantOffers list=new MerchantOffers();
        Item hundred=ModItems.DUBLES_100.get(),five=ModItems.DUBLES_500.get(),thousand=ModItems.DUBLES_1000.get(),large=ModItems.DUBLES_5000.get();
        offer(list,hundred,1,Items.BREAD,3);
        offer(list,hundred,2,Items.COOKED_BEEF,3);
        offer(list,hundred,1,ModItems.BANDAGE.get(),2);
        offer(list,five,1,ModItems.TRAIN_COAL.get(),4);
        offer(list,five,1,ModItems.MEDKIT.get(),1);
        offer(list,five,1,ModItems.AMMO_BULLET.get(),12);
        offer(list,ModItems.SCRAP_METAL.get(),2,hundred,1);
        offer(list,Items.IRON_INGOT,1,hundred,1);
        offer(list,Items.GOLD_INGOT,1,five,1);
        offer(list,Items.EMERALD,1,thousand,1);
        offer(list,Items.DIAMOND,1,large,1);
        exchange(list,hundred,5,five);exchange(list,five,2,thousand);exchange(list,thousand,5,large);
        return list;
    }
}
