package com.snowyrails.progression;

import com.snowyrails.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Central catalog of all Engineer's Workbench (Car 4) progression recipes:
 * - Tab 0 (ARMOR): Tier 2 (from Station 1), Tier 3 (from Station 2), Tier 4 (from Station 3)
 * - Tab 1 (WEAPONS): Crowbar, Scrap Pistol, Rifle Cartridges, Fire Axe, Hunting Rifle, Polar Ice Pick
 * - Tab 2 (SUPPLIES): Bandage, Field Medkit, Arctic Medkit, Train Coal enrichment, Coal Briquette
 */
public final class TrainRecipeRegistry {
    public enum Category {
        ARMOR(0, "gui.snowyrails.workbench.tab.armor"),
        WEAPONS(1, "gui.snowyrails.workbench.tab.weapons"),
        SUPPLIES(2, "gui.snowyrails.workbench.tab.supplies");

        private final int index;
        private final String labelKey;

        Category(int index, String labelKey) {
            this.index = index;
            this.labelKey = labelKey;
        }

        public int getIndex() { return index; }
        public String getLabelKey() { return labelKey; }
    }

    public record Cost(Supplier<? extends Item> item, int count) {
        public ItemStack asStack() {
            return new ItemStack(item.get(), count);
        }
    }

    public record TrainRecipe(
            String id,
            Category category,
            int requiredStage,
            int armorTier,      // 0 if not progression armor, else 2/3/4
            int armorSlotBit,   // 0=head, 1=chest, 2=legs, 3=feet, -1 if non-armor
            Supplier<? extends Item> output,
            int outputCount,
            String descKey,
            List<Cost> costs
    ) {
        public ItemStack createResult() {
            return new ItemStack(output.get(), outputCount);
        }

        public boolean isUnlocked(int currentStage) {
            return currentStage >= requiredStage;
        }

        public boolean canAfford(Inventory inv) {
            for (Cost c : costs) {
                if (countItem(inv, c.item().get()) < c.count()) {
                    return false;
                }
            }
            return true;
        }

        public void consumeIngredients(Inventory inv) {
            for (Cost c : costs) {
                int remaining = c.count();
                Item target = c.item().get();
                for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                    ItemStack st = inv.getItem(i);
                    if (st.is(target) && !st.isEmpty()) {
                        int take = Math.min(remaining, st.getCount());
                        st.shrink(take);
                        remaining -= take;
                    }
                }
            }
            inv.setChanged();
        }
    }

    private static List<TrainRecipe> recipes;

    private TrainRecipeRegistry() {
    }

    public static List<TrainRecipe> all() {
        if (recipes == null) {
            recipes = buildRecipes();
        }
        return recipes;
    }

    public static List<TrainRecipe> byCategory(Category category) {
        List<TrainRecipe> out = new ArrayList<>();
        for (TrainRecipe r : all()) {
            if (r.category() == category) {
                out.add(r);
            }
        }
        return out;
    }

    @Nullable
    public static TrainRecipe byId(String id) {
        for (TrainRecipe r : all()) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        return null;
    }

    public static int countItem(Inventory inv, Item target) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(target)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static Cost cost(Supplier<? extends Item> item, int count) {
        return new Cost(item, count);
    }

    private static List<TrainRecipe> buildRecipes() {
        List<TrainRecipe> list = new ArrayList<>();

        // ==================== TAB 0: ARMOR PROGRESSION ====================
        // Tier 2 (Station 1 resources -> unlocks Tier 3 & Station 2)
        list.add(new TrainRecipe("insulated_hat", Category.ARMOR, 0, 2, 0,
                ModItems.INSULATED_HAT, 1, "recipe.snowyrails.desc.tier2",
                List.of(cost(ModItems.WOLF_PELT, 2), cost(ModItems.THICK_FABRIC, 2))));
        list.add(new TrainRecipe("insulated_coat", Category.ARMOR, 0, 2, 1,
                ModItems.INSULATED_COAT, 1, "recipe.snowyrails.desc.tier2",
                List.of(cost(ModItems.WOLF_PELT, 4), cost(ModItems.THICK_FABRIC, 4), cost(ModItems.SCRAP_METAL, 2))));
        list.add(new TrainRecipe("insulated_pants", Category.ARMOR, 0, 2, 2,
                ModItems.INSULATED_PANTS, 1, "recipe.snowyrails.desc.tier2",
                List.of(cost(ModItems.WOLF_PELT, 3), cost(ModItems.THICK_FABRIC, 3), cost(ModItems.SCRAP_METAL, 1))));
        list.add(new TrainRecipe("insulated_boots", Category.ARMOR, 0, 2, 3,
                ModItems.INSULATED_BOOTS, 1, "recipe.snowyrails.desc.tier2",
                List.of(cost(ModItems.WOLF_PELT, 2), cost(ModItems.THICK_FABRIC, 2), cost(ModItems.SCRAP_METAL, 1))));

        // Tier 3 (Station 2 resources -> requires full Tier 2 -> unlocks Tier 4 & Station 3)
        list.add(new TrainRecipe("arctic_hood", Category.ARMOR, 1, 3, 0,
                ModItems.ARCTIC_HOOD, 1, "recipe.snowyrails.desc.tier3",
                List.of(cost(ModItems.THERMAL_LINING, 2), cost(ModItems.REINFORCED_CLOTH, 2), cost(ModItems.COPPER_WIRING, 1))));
        list.add(new TrainRecipe("arctic_parka", Category.ARMOR, 1, 3, 1,
                ModItems.ARCTIC_PARKA, 1, "recipe.snowyrails.desc.tier3",
                List.of(cost(ModItems.THERMAL_LINING, 4), cost(ModItems.REINFORCED_CLOTH, 4), cost(ModItems.COPPER_WIRING, 3))));
        list.add(new TrainRecipe("arctic_pants", Category.ARMOR, 1, 3, 2,
                ModItems.ARCTIC_PANTS, 1, "recipe.snowyrails.desc.tier3",
                List.of(cost(ModItems.THERMAL_LINING, 3), cost(ModItems.REINFORCED_CLOTH, 3), cost(ModItems.COPPER_WIRING, 2))));
        list.add(new TrainRecipe("arctic_boots", Category.ARMOR, 1, 3, 3,
                ModItems.ARCTIC_BOOTS, 1, "recipe.snowyrails.desc.tier3",
                List.of(cost(ModItems.THERMAL_LINING, 2), cost(ModItems.REINFORCED_CLOTH, 2), cost(ModItems.COPPER_WIRING, 1))));

        // Tier 4 (Station 3 resources -> requires full Tier 3 -> opens path to Finale / Survivors!)
        list.add(new TrainRecipe("expedition_helmet", Category.ARMOR, 2, 4, 0,
                ModItems.EXPEDITION_HELMET, 1, "recipe.snowyrails.desc.tier4",
                List.of(cost(ModItems.POLAR_MEMBRANE, 2), cost(ModItems.HEATING_COIL, 1), cost(ModItems.CRYO_ALLOY, 2))));
        list.add(new TrainRecipe("expedition_suit", Category.ARMOR, 2, 4, 1,
                ModItems.EXPEDITION_SUIT, 1, "recipe.snowyrails.desc.tier4",
                List.of(cost(ModItems.POLAR_MEMBRANE, 4), cost(ModItems.HEATING_COIL, 3), cost(ModItems.CRYO_ALLOY, 4))));
        list.add(new TrainRecipe("expedition_pants", Category.ARMOR, 2, 4, 2,
                ModItems.EXPEDITION_PANTS, 1, "recipe.snowyrails.desc.tier4",
                List.of(cost(ModItems.POLAR_MEMBRANE, 3), cost(ModItems.HEATING_COIL, 2), cost(ModItems.CRYO_ALLOY, 3))));
        list.add(new TrainRecipe("expedition_boots", Category.ARMOR, 2, 4, 3,
                ModItems.EXPEDITION_BOOTS, 1, "recipe.snowyrails.desc.tier4",
                List.of(cost(ModItems.POLAR_MEMBRANE, 2), cost(ModItems.HEATING_COIL, 1), cost(ModItems.CRYO_ALLOY, 2))));

        // ==================== TAB 1: WEAPONS & AMMO ====================
        list.add(new TrainRecipe("crowbar", Category.WEAPONS, 0, 0, -1,
                ModItems.CROWBAR, 1, "tooltip.snowyrails.weapon.crowbar",
                List.of(cost(ModItems.SCRAP_METAL, 4), cost(() -> Items.IRON_INGOT, 2))));
        list.add(new TrainRecipe("scrap_pistol", Category.WEAPONS, 0, 0, -1,
                ModItems.SCRAP_PISTOL, 1, "tooltip.snowyrails.weapon.scrap_pistol",
                List.of(cost(ModItems.SCRAP_METAL, 6), cost(() -> Items.IRON_INGOT, 3), cost(() -> Items.FLINT, 1))));
        list.add(new TrainRecipe("ammo_bullet", Category.WEAPONS, 0, 0, -1,
                ModItems.AMMO_BULLET, 8, "recipe.snowyrails.desc.ammo",
                List.of(cost(ModItems.SCRAP_METAL, 2), cost(() -> Items.GUNPOWDER, 1))));
        list.add(new TrainRecipe("fire_axe", Category.WEAPONS, 1, 0, -1,
                ModItems.FIRE_AXE, 1, "tooltip.snowyrails.weapon.fire_axe",
                List.of(cost(ModItems.SCRAP_METAL, 5), cost(() -> Items.IRON_INGOT, 4), cost(ModItems.COPPER_WIRING, 2))));
        list.add(new TrainRecipe("automatic_rifle",Category.WEAPONS,2,0,-1,
                ModItems.AUTOMATIC_RIFLE,1,"tooltip.snowyrails.weapon.automatic_rifle",
                List.of(cost(ModItems.SCRAP_METAL,12),cost(ModItems.COPPER_WIRING,4),
                        cost(ModItems.REINFORCED_CLOTH,3),cost(()->Items.IRON_INGOT,8))));
        list.add(new TrainRecipe("hunting_rifle", Category.WEAPONS, 2, 0, -1,
                ModItems.HUNTING_RIFLE, 1, "tooltip.snowyrails.weapon.hunting_rifle",
                List.of(cost(ModItems.CRYO_ALLOY, 5), cost(ModItems.COPPER_WIRING, 4), cost(ModItems.SCRAP_METAL, 6))));
        list.add(new TrainRecipe("ice_pick", Category.WEAPONS, 2, 0, -1,
                ModItems.ICE_PICK, 1, "tooltip.snowyrails.weapon.ice_pick",
                List.of(cost(ModItems.CRYO_ALLOY, 4), cost(ModItems.HEATING_COIL, 2), cost(ModItems.SCRAP_METAL, 3))));

        // ==================== TAB 2: MEDKITS & TRAIN COAL ====================
        // 0.13.0: canned warmth. One cryo alloy + one heating coil = two cans, so the recipe
        // stays usable during the yeti fight without turning into an infinite heat source.
        list.add(new TrainRecipe("energy_drink", Category.SUPPLIES, 3, 0, -1,
                ModItems.ENERGY_DRINK, 2, "recipe.snowyrails.desc.energy_drink",
                List.of(cost(ModItems.CRYO_ALLOY, 1), cost(ModItems.HEATING_COIL, 1))));
        list.add(new TrainRecipe("bandage", Category.SUPPLIES, 0, 0, -1,
                ModItems.BANDAGE, 2, "recipe.snowyrails.desc.bandage",
                List.of(cost(ModItems.THICK_FABRIC, 2))));
        list.add(new TrainRecipe("medkit", Category.SUPPLIES, 1, 0, -1,
                ModItems.MEDKIT, 1, "recipe.snowyrails.desc.medkit",
                List.of(cost(ModItems.BANDAGE, 2), cost(ModItems.REINFORCED_CLOTH, 2), cost(ModItems.THERMAL_LINING, 1))));
        list.add(new TrainRecipe("army_medkit", Category.SUPPLIES, 2, 0, -1,
                ModItems.ARMY_MEDKIT, 1, "recipe.snowyrails.desc.army_medkit",
                List.of(cost(ModItems.MEDKIT, 1), cost(ModItems.POLAR_MEMBRANE, 2), cost(ModItems.HEATING_COIL, 1))));
        list.add(new TrainRecipe("train_coal_refine", Category.SUPPLIES, 0, 0, -1,
                ModItems.TRAIN_COAL, 2, "recipe.snowyrails.desc.train_coal",
                List.of(cost(() -> Items.COAL, 5))));
        list.add(new TrainRecipe("coal_briquette", Category.SUPPLIES, 0, 0, -1,
                ModItems.COAL_BRIQUETTE, 1, "recipe.snowyrails.desc.briquette",
                List.of(cost(ModItems.TRAIN_COAL, 3))));

        return Collections.unmodifiableList(list);
    }
}
