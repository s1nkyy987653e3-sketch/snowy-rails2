package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** One-time authored-house supplies. Never overwrite contents or refill looted furniture. */
public final class MansionSupplies {
    private MansionSupplies() {}
    public static final ResourceLocation LOOT=new ResourceLocation(SnowyRailsMod.MOD_ID,"chests/mansion_supplies");
    public static boolean populate(ServerLevel l,RouteSavedData r) {
        int ox=r.getOriginX()+StartingMansion.MIN_X,by=r.getBedY()-2,oz=r.getOriginZ()+StartingMansion.MIN_Z;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)if(!l.hasChunkAt(new BlockPos(ox+x,by,oz+z)))return false;
        var t=PlayerHouseTemplate.load(l);
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var original=t.state(x,y,z);
            boolean storage=java.util.stream.Stream.of("cabinet","wardrobe","fridge").anyMatch(k->original.is(ModBlocks.MANSION_FIXTURES.get(k).get()));
            if(!storage)continue;
            var p=new BlockPos(ox+x,by+y,oz+z);
            if(!l.getBlockState(p).equals(original)||!(l.getBlockEntity(p) instanceof RandomizableContainerBlockEntity box))continue;
            if(box.getPersistentData().getBoolean("MansionSuppliesV1"))continue;
            box.getPersistentData().putBoolean("MansionSuppliesV1",true);
            // saveWithoutMetadata checks pending loot without rolling/overwriting another table.
            if(!box.saveWithoutMetadata().contains("LootTable")&&box.isEmpty())box.setLootTable(LOOT,l.getSeed()^p.asLong());
            box.setChanged();
        }
        return true;
    }
}
