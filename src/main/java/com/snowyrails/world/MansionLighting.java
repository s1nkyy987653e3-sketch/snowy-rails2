package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Scoped to the authored plot. Never walks/rebuilds the route or other stations. */
public final class MansionLighting {
    private MansionLighting() {}
    public static BlockState replacement(BlockState old) {
        String kind=old.is(Blocks.SEA_LANTERN)?"panel":old.is(Blocks.LANTERN)?"pendant":old.is(Blocks.CAMPFIRE)?"hearth":null;
        if(kind==null)return null;
        var state=ModBlocks.MANSION_LIGHTS.get(kind).get().defaultBlockState();
        if(old.hasProperty(HorizontalDirectionalBlock.FACING))state=state.setValue(HorizontalDirectionalBlock.FACING,old.getValue(HorizontalDirectionalBlock.FACING));
        if(old.hasProperty(BlockStateProperties.LIT))state=state.setValue(BlockStateProperties.LIT,old.getValue(BlockStateProperties.LIT));
        return state;
    }
    public static boolean controlled(BlockState s) {
        if(!s.hasProperty(BlockStateProperties.LIT))return false;
        return ModBlocks.MANSION_LIGHTS.values().stream().anyMatch(b->s.is(b.get()))
                ||s.is(ModBlocks.HOUSE_DETAILS.get("garland").get())||s.is(ModBlocks.HOUSE_DETAILS.get("fir_bough").get())
                ||s.is(ModBlocks.MANSION_FIXTURES.get("floor_lamp").get())||s.is(ModBlocks.MANSION_FIXTURES.get("table_lamp").get())
                ||s.is(ModBlocks.MANSION_FIXTURES.get("star").get())||s.is(ModBlocks.REFERENCE_DETAILS.get("wall_light").get());
    }
    /** Conservative conversion only at exact authored vanilla light positions. */
    public static boolean migrate(ServerLevel l,RouteSavedData r) {
        int ox=r.getOriginX()+StartingMansion.MIN_X,by=r.getBedY()-2,oz=r.getOriginZ()+StartingMansion.MIN_Z;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)if(!l.hasChunkAt(new BlockPos(ox+x,by,oz+z)))return false;
        var template=PlayerHouseTemplate.load(l);
        for(int y=0;y<29;y++)for(int z=0;z<37;z++)for(int x=0;x<35;x++) {
            var old=template.state(x,y,z);var target=replacement(old);if(target==null)continue;
            var p=new BlockPos(ox+x,by+y,oz+z);var actual=l.getBlockState(p);
            if(!actual.is(old.getBlock()))continue;
            // Never delete player cooking items in one of the old campfires.
            if(l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity fire
                    &&fire.getItems().stream().anyMatch(item->!item.isEmpty()))continue;
            // Allow a manually extinguished campfire, but preserve all other authored properties.
            if(actual.hasProperty(BlockStateProperties.LIT))old=old.setValue(BlockStateProperties.LIT,actual.getValue(BlockStateProperties.LIT));
            if(!actual.equals(old))continue;
            if(actual.hasProperty(BlockStateProperties.LIT))target=target.setValue(BlockStateProperties.LIT,actual.getValue(BlockStateProperties.LIT));
            if(l.getBlockEntity(p)!=null)l.removeBlockEntity(p);
            l.setBlock(p,target,3);
        }
        return true;
    }
    public static int apply(ServerLevel l,RouteSavedData r,boolean on) {
        int count=0;
        for(int x=StartingMansion.MIN_X;x<=StartingMansion.MAX_X;x++)for(int z=-18;z<=18;z++)for(int y=-2;y<=26;y++) {
            var p=new BlockPos(r.getOriginX()+x,r.getBedY()+y,r.getOriginZ()+z);var s=l.getBlockState(p);
            if(controlled(s)) {
                if(s.getValue(BlockStateProperties.LIT)!=on){l.setBlock(p,s.setValue(BlockStateProperties.LIT,on),3);count++;}
            } else if(s.is(Blocks.CAMPFIRE)) {
                // A preserved cooking campfire is still switched, without losing its inventory.
                if(s.getValue(BlockStateProperties.LIT)!=on){l.setBlock(p,s.setValue(BlockStateProperties.LIT,on),3);count++;}
            }
        }
        return count;
    }
}
