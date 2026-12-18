package com.snowyrails.progression;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Plans one craft on copies, including freed ingredient slots, then commits on server thread. */
public final class WorkbenchCrafting {
    public enum Result { CRAFTED, MISSING_INGREDIENTS, NO_SPACE }
    private record Plan(Result result,List<ItemStack> items){}
    private WorkbenchCrafting(){}
    public static Result preview(Inventory inventory,TrainRecipeRegistry.TrainRecipe recipe,boolean creative){
        return plan(inventory,recipe,creative).result();
    }
    public static Result tryCraft(Inventory inventory,TrainRecipeRegistry.TrainRecipe recipe,boolean creative){
        var plan=plan(inventory,recipe,creative);
        if(plan.result()!=Result.CRAFTED)return plan.result();
        for(int i=0;i<plan.items().size();i++)if(!ItemStack.matches(inventory.getItem(i),plan.items().get(i)))
            inventory.setItem(i,plan.items().get(i));
        inventory.setChanged();return Result.CRAFTED;
    }
    private static Plan plan(Inventory inventory,TrainRecipeRegistry.TrainRecipe recipe,boolean creative){
        var items=new ArrayList<ItemStack>(inventory.getContainerSize());
        for(int i=0;i<inventory.getContainerSize();i++)items.add(inventory.getItem(i).copy());
        if(!creative)for(var cost:recipe.costs()){
            if(cost.count()<=0)return new Plan(Result.MISSING_INGREDIENTS,List.of());
            int remaining=cost.count();
            for(var stack:items)if(remaining>0&&stack.is(cost.item().get())){
                int take=Math.min(remaining,stack.getCount());stack.shrink(take);remaining-=take;
            }
            if(remaining>0)return new Plan(Result.MISSING_INGREDIENTS,List.of());
        }
        var result=recipe.createResult();
        if(result.isEmpty())return new Plan(Result.MISSING_INGREDIENTS,List.of());
        // Results go only to main inventory/hotbar, never equipment/offhand.
        for(int i=0;i<inventory.items.size()&&!result.isEmpty();i++){
            var slot=items.get(i);
            if(!slot.isEmpty()&&ItemStack.isSameItemSameTags(slot,result)){
                int add=Math.min(result.getCount(),Math.max(0,Math.min(slot.getMaxStackSize(),inventory.getMaxStackSize())-slot.getCount()));
                slot.grow(add);result.shrink(add);
            }
        }
        for(int i=0;i<inventory.items.size()&&!result.isEmpty();i++)if(items.get(i).isEmpty()){
            int add=Math.min(result.getCount(),Math.min(result.getMaxStackSize(),inventory.getMaxStackSize()));
            items.set(i,result.split(add));
        }
        return result.isEmpty()?new Plan(Result.CRAFTED,items):new Plan(Result.NO_SPACE,List.of());
    }
}
