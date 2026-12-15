package com.snowyrails.train;

import net.minecraft.world.item.ItemStack;

/** One main-thread fuel interaction; preserves the existing first-partial/batch cutoff policy. */
public final class TrainFuelLoading {
    private TrainFuelLoading() {}
    public record Loaded(int items, int ticks) {}
    public static Loaded load(TrainSavedData data, ItemStack stack, int value, boolean batch, boolean creative) {
        if(!data.hasTrain()||stack.isEmpty()||value<=0)return new Loaded(0,0);
        int before=data.getCoalTicks(),coal=before,consumed=0;
        int limit=batch?stack.getCount():1;
        for(int i=0;i<limit;i++) {
            int space=TrainConstants.MAX_COAL_TICKS-coal;
            if(space<=0||(consumed>0&&space<value/2))break;
            coal+=Math.min(space,value);consumed++;
        }
        if(consumed>0) {
            data.setCoalTicks(coal);
            if(!creative)stack.shrink(consumed);
        }
        return new Loaded(consumed,coal-before);
    }
}
