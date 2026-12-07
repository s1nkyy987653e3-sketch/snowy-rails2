package com.snowyrails.item;

import com.snowyrails.cold.ColdConstants;
import com.snowyrails.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WinterArmorItem extends ArmorItem {
    private final ModArmorMaterials winterMaterial;
    private final int coldBonusSeconds;

    public WinterArmorItem(ModArmorMaterials material, Type type, Properties properties) {
        super(material, type, properties);
        this.winterMaterial = material;
        this.coldBonusSeconds = material.getColdBonusSeconds(type);
    }

    public int getTier() {
        return winterMaterial.getTier();
    }

    public int getColdBonusSeconds() {
        return coldBonusSeconds;
    }

    public int getFullSetColdSeconds() {
        return ColdConstants.BASE_COLD_SECONDS + winterMaterial.getTotalBonusSeconds();
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return this.type == Type.BOOTS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        ChatFormatting tierColor = switch (winterMaterial.getTier()) {
            case 1 -> ChatFormatting.GRAY;
            case 2 -> ChatFormatting.AQUA;
            case 3 -> ChatFormatting.GOLD;
            default -> ChatFormatting.LIGHT_PURPLE;
        };

        tooltip.add(Component.translatable("tooltip.snowyrails.armor_tier", winterMaterial.getTier())
                .withStyle(tierColor));
        tooltip.add(Component.translatable("tooltip.snowyrails.cold_bonus", coldBonusSeconds)
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.snowyrails.full_set_cold",
                        ColdConstants.formatDuration(getFullSetColdSeconds()))
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
