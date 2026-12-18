package com.snowyrails.item;

import com.snowyrails.cold.PlayerActionState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Revalidate custom delayed consumables before applying any benefit or cost. */
public final class ConsumableUse {
    private ConsumableUse() {}
    public static boolean canStart(Player player, Level level, ItemStack stack, Item item) {
        return player!=null&&level!=null&&stack!=null&&item!=null&&player.level()==level&&player.isAlive()&&!player.isRemoved()&&!player.isSpectator()
                &&!stack.isEmpty()&&stack.is(item)&&!player.getCooldowns().isOnCooldown(item)
                &&!PlayerActionState.isIncapacitated(player);
    }
    public static boolean canFinish(Player player, Level level, ItemStack stack, Item item) {
        return canStart(player,level,stack,item)&&player.isUsingItem()&&player.getUseItem()==stack
                &&player.getItemInHand(player.getUsedItemHand())==stack;
    }
}
