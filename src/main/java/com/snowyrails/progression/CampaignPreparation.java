package com.snowyrails.progression;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Read-only next-suit shopping list from actual recipes, team credit and this player's inventory. */
public final class CampaignPreparation {
    private CampaignPreparation() {}
    public record Material(Item item, int required, int held) {
        public int missing() { return Math.max(0, required - held); }
    }
    public record Plan(int tier, int creditedMask, int carriedMask, List<Material> materials) {
        public static final Plan EMPTY = new Plan(0, 0, 0, List.of());
        public Plan { materials = List.copyOf(materials); }
        public boolean affordable() { return materials.stream().allMatch(m -> m.missing() == 0); }
        /** Next action, not craft authorization: carried armor must still earn server team credit. */
        public String actionKey() {
            if (tier == 0) return "guide.snowyrails.preparation.finale";
            if ((creditedMask & ProgressionSavedData.FULL_SET_MASK) == ProgressionSavedData.FULL_SET_MASK)
                return "guide.snowyrails.preparation.sync";
            if (((creditedMask | carriedMask) & ProgressionSavedData.FULL_SET_MASK) == ProgressionSavedData.FULL_SET_MASK)
                return "guide.snowyrails.preparation.equip_only";
            return "guide.snowyrails.preparation." + (affordable() ? "ready" : "gather");
        }
    }
    public static Plan plan(int stage, int creditedMask, Inventory inventory) {
        if (stage < 0 || stage >= 3 || inventory == null) return Plan.EMPTY;
        int tier = stage + 2, credit = creditedMask & ProgressionSavedData.FULL_SET_MASK, carried = 0;
        var costs = new LinkedHashMap<Item, Integer>();
        for (var recipe : TrainRecipeRegistry.all()) {
            if (recipe.armorTier() != tier) continue;
            int bit = 1 << recipe.armorSlotBit();
            if ((credit & bit) != 0) continue;
            // Found/shared armor must still be equipped for server credit, not crafted again.
            if (TrainRecipeRegistry.countItem(inventory, recipe.output().get()) > 0) { carried |= bit; continue; }
            for (var cost : recipe.costs()) costs.merge(cost.item().get(), cost.count(), Integer::sum);
        }
        var materials = new ArrayList<Material>();
        costs.forEach((item, count) -> materials.add(new Material(item, count, TrainRecipeRegistry.countItem(inventory, item))));
        return new Plan(tier, credit, carried, materials);
    }
}
