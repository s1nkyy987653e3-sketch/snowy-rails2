package com.snowyrails.registry;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

public enum ModWeaponTiers implements Tier {
    CROWBAR(2, 320, 6.0F, 2.5F, 10, () -> Ingredient.of(ModItems.SCRAP_METAL.get())),
    FIRE_AXE(3, 540, 7.5F, 6.0F, 12, () -> Ingredient.of(Items.IRON_INGOT)),
    ICE_PICK(4, 920, 8.5F, 7.5F, 15, () -> Ingredient.of(ModItems.CRYO_ALLOY.get()));

    private final int level;
    private final int uses;
    private final float speed;
    private final float attackDamageBonus;
    private final int enchantmentValue;
    private final Supplier<Ingredient> repairIngredient;

    ModWeaponTiers(int level, int uses, float speed, float attackDamageBonus,
                   int enchantmentValue, Supplier<Ingredient> repairIngredient) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantmentValue = enchantmentValue;
        this.repairIngredient = repairIngredient;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return attackDamageBonus; }
    @Override public int getLevel() { return level; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public Ingredient getRepairIngredient() { return repairIngredient.get(); }
}
