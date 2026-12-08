package com.snowyrails.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * High-grade railway fuel item usable in both the Locomotive Firebox and vanilla furnaces.
 */
public class TrainCoalItem extends Item {
    private final int fireboxTicks;
    private final int fireboxPercentLabel;
    private final int furnaceBurnTicks;

    public TrainCoalItem(int fireboxTicks, int fireboxPercentLabel, int furnaceBurnTicks, Properties properties) {
        super(properties);
        this.fireboxTicks = fireboxTicks;
        this.fireboxPercentLabel = fireboxPercentLabel;
        this.furnaceBurnTicks = furnaceBurnTicks;
    }

    public int getFireboxTicks() {
        return fireboxTicks;
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        return furnaceBurnTicks;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.snowyrails.train_coal.firebox", fireboxPercentLabel)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.snowyrails.train_coal.hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
