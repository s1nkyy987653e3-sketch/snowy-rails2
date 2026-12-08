package com.snowyrails.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Station scavenging resource item displaying its source station and target armor tier.
 */
public class StationResourceItem extends Item {
    private final int stationTier;
    private final String descKey;

    public StationResourceItem(int stationTier, String descKey, Properties properties) {
        super(properties);
        this.stationTier = stationTier;
        this.descKey = descKey;
    }

    public int getStationTier() {
        return stationTier;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ChatFormatting badgeColor = switch (stationTier) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.AQUA;
            case 3 -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.YELLOW;
        };
        tooltip.add(Component.translatable("tooltip.snowyrails.station_source", stationTier).withStyle(badgeColor));
        tooltip.add(Component.translatable(descKey).withStyle(ChatFormatting.GRAY));
    }
}
