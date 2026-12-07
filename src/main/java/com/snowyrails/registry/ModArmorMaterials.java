package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/**
 * Four winter clothing tiers.
 * Naked player base cold protection is 10s (see ColdConstants.BASE_COLD_SECONDS).
 * Full set durations:
 * - Tier 1 (Starter):    10 + (4 + 7 + 5 + 4)     = 30s  (0:30)
 * - Tier 2 (Insulated):  10 + (10 + 18 + 12 + 10) = 60s  (1:00)
 * - Tier 3 (Arctic):     10 + (28 + 50 + 34 + 28) = 150s (2:30)
 * - Tier 4 (Expedition): 10 + (58 + 104 + 70 + 58)= 300s (5:00)
 */
public enum ModArmorMaterials implements ArmorMaterial {
    STARTER(
            1,
            "starter",
            8,
            1, 2, 2, 1,
            4, 7, 5, 4,
            10,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0F,
            0.0F,
            () -> Ingredient.of(Items.LEATHER)
    ),
    INSULATED(
            2,
            "insulated",
            16,
            2, 5, 4, 2,
            10, 18, 12, 10,
            12,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0F,
            0.0F,
            () -> Ingredient.of(Items.LEATHER)
    ),
    ARCTIC(
            3,
            "arctic",
            26,
            3, 6, 5, 3,
            28, 50, 34, 28,
            14,
            SoundEvents.ARMOR_EQUIP_IRON,
            1.0F,
            0.05F,
            () -> Ingredient.of(Items.IRON_INGOT)
    ),
    EXPEDITION(
            4,
            "expedition",
            38,
            3, 8, 6, 3,
            58, 104, 70, 58,
            18,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            2.5F,
            0.1F,
            () -> Ingredient.of(Items.DIAMOND)
    );

    private final int tier;
    private final String name;
    private final int durabilityMultiplier;
    private final int helmetDefense;
    private final int chestDefense;
    private final int legsDefense;
    private final int bootsDefense;
    private final int helmetColdSeconds;
    private final int chestColdSeconds;
    private final int legsColdSeconds;
    private final int bootsColdSeconds;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    ModArmorMaterials(
            int tier,
            String name,
            int durabilityMultiplier,
            int helmetDefense,
            int chestDefense,
            int legsDefense,
            int bootsDefense,
            int helmetColdSeconds,
            int chestColdSeconds,
            int legsColdSeconds,
            int bootsColdSeconds,
            int enchantmentValue,
            SoundEvent equipSound,
            float toughness,
            float knockbackResistance,
            Supplier<Ingredient> repairIngredient
    ) {
        this.tier = tier;
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.helmetDefense = helmetDefense;
        this.chestDefense = chestDefense;
        this.legsDefense = legsDefense;
        this.bootsDefense = bootsDefense;
        this.helmetColdSeconds = helmetColdSeconds;
        this.chestColdSeconds = chestColdSeconds;
        this.legsColdSeconds = legsColdSeconds;
        this.bootsColdSeconds = bootsColdSeconds;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    public int getTier() {
        return tier;
    }

    public int getColdBonusSeconds(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmetColdSeconds;
            case CHESTPLATE -> chestColdSeconds;
            case LEGGINGS -> legsColdSeconds;
            case BOOTS -> bootsColdSeconds;
        };
    }

    public int getTotalBonusSeconds() {
        return helmetColdSeconds + chestColdSeconds + legsColdSeconds + bootsColdSeconds;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmetDefense;
            case CHESTPLATE -> chestDefense;
            case LEGGINGS -> legsDefense;
            case BOOTS -> bootsDefense;
        };
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient.get();
    }

    @Override
    public String getName() {
        return SnowyRailsMod.MOD_ID + ":" + name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
