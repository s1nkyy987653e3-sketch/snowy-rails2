package com.snowyrails.world;

import java.io.IOException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Lossless, bundled copy of the player's WorldEdit export. No WorldEdit runtime dependency. */
public final class PlayerHouseTemplate {
    public static final int WIDTH=35,HEIGHT=29,LENGTH=37,GROUND_LAYER=2;
    private final BlockState[] palette;
    private final int[] blocks;
    private final ListTag blockEntities;
    private PlayerHouseTemplate(CompoundTag tag) {
        if(tag.getInt("Width")!=WIDTH||tag.getInt("Height")!=HEIGHT||tag.getInt("Length")!=LENGTH||tag.getInt("GroundLayer")!=GROUND_LAYER)
            throw new IllegalStateException("Invalid player house dimensions");
        var list=tag.getList("Palette",Tag.TAG_COMPOUND);palette=new BlockState[list.size()];
        for(int i=0;i<palette.length;i++) {
            var p=list.getCompound(i);var id=new ResourceLocation(p.getString("Name"));
            if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalStateException("Missing house block: "+id);
            var state=BuiltInRegistries.BLOCK.get(id).defaultBlockState();var props=p.getCompound("Properties");
            for(String name:props.getAllKeys()) {
                var property=state.getBlock().getStateDefinition().getProperty(name);
                if(property==null)throw new IllegalStateException("Unknown house block property: "+id+"/"+name);
                state=with(state,property,props.getString(name));
            }
            palette[i]=state;
        }
        blocks=tag.getIntArray("Blocks");
        if(blocks.length!=WIDTH*HEIGHT*LENGTH)throw new IllegalStateException("Truncated house template");
        for(int index:blocks)if(index<0||index>=palette.length)throw new IllegalStateException("Invalid house palette index");
        blockEntities=tag.getList("BlockEntities",Tag.TAG_COMPOUND).copy();
    }
    private static <T extends Comparable<T>> BlockState with(BlockState state,Property<T> property,String value) {
        return state.setValue(property,property.getValue(value).orElseThrow(()->new IllegalStateException("Invalid house property value "+value)));
    }
    public static PlayerHouseTemplate load(ServerLevel level) {
        // Small resource, read once per build pulse; no world-bound static cache or dependency on user's filesystem.
        try(var stream=level.getServer().getResourceManager().getResource(new ResourceLocation("snowyrails","house/player_house.nbt")).orElseThrow().open()) {
            return new PlayerHouseTemplate(NbtIo.readCompressed(stream));
        } catch(IOException e){throw new IllegalStateException("Cannot read bundled player house",e);}
    }
    public BlockState state(int x,int y,int z) {
        if(y==-1)return Blocks.STONE_BRICKS.defaultBlockState(); // supporting course below exported foundation
        if(x<0||x>=WIDTH||y<0||y>=HEIGHT||z<0||z>=LENGTH)throw new IllegalArgumentException("House coordinate outside export");
        return palette[blocks[x+z*WIDTH+y*WIDTH*LENGTH]];
    }
    // Five complete rectangular rug footprints in the player's export. Floor Y is one
    // below the thin carpet. Include furniture holes, not merely visible carpet cells.
    public static final int[][] CARPET_AREAS={
            {2,7,13,23,32,0},{2,23,30,23,32,0},
            {2,15,21,25,32,1},{2,9,16,17,19,1},{8,11,15,17,20,1}};
    public static final int[][] EXTRA_TREE_GIFTS={
            {25,3,27},{25,3,28},{25,3,29},{26,3,27},{26,3,29},{27,3,27},
            {27,3,28},{27,3,29},{28,3,27},{28,3,29},{25,3,30},{26,3,30}};
    public BlockState treeGift(int x,int y,int z) {
        if(y==3&&x>=23&&x<=29&&z>=25&&z<=31
                &&state(x,y,z).is(com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get("rug_red").get())
                &&state(x,y+1,z).is(com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get("fir_bough").get())) {
            String color=new String[]{"red","green","gold"}[Math.floorMod(x+z,3)];
            String size=(x+z)%2==0?"small":"medium";
            return com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get("gift_"+color+"_"+size).get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,net.minecraft.core.Direction.from2DDataValue((x+z)%4));
        }
        return null;
    }
    public BlockState placementState(int x,int y,int z) {
        var remodel=HouseFestiveRefresh.overlay(this,x,y,z);if(remodel!=null)return remodel;
        var gift=treeGift(x,y,z);if(gift!=null)return gift;
        var light=MansionLighting.replacement(state(x,y,z));if(light!=null)return light;
        for(var area:CARPET_AREAS)if(y==area[0]&&x>=area[1]&&x<=area[2]&&z>=area[3]&&z<=area[4]) {
            String name="rug_"+(area[5]==0?"red":"green");
            var thin=com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get(name).get();
            var facing=net.minecraft.core.Direction.NORTH;int closest=Integer.MAX_VALUE;
            for(int u=area[1];u<=area[2];u++)for(int v=area[3];v<=area[4];v++) {
                int distance=Math.abs(x-u)+Math.abs(z-v);var above=state(u,y+1,v);
                if(distance<closest&&above.is(thin)) {
                    closest=distance;facing=above.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                }
            }
            return com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get(name+"_block").get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,facing);
        }
        return state(x,y,z);
    }
    /** Non-destructive one-time existing-house upgrade: only original floor + unchanged above. */
    public boolean applyCarpetBackingIfLoaded(ServerLevel level,int ox,int by,int oz) {
        for(var area:CARPET_AREAS)for(int x=area[1];x<=area[2];x++)for(int z=area[3];z<=area[4];z++)
            if(!level.hasChunkAt(new BlockPos(ox+x,by+area[0],oz+z)))return false;
        for(var area:CARPET_AREAS)for(int x=area[1];x<=area[2];x++)for(int z=area[3];z<=area[4];z++) {
            int y=area[0];var pos=new BlockPos(ox+x,by+y,oz+z);
            if(level.getBlockEntity(pos)==null&&level.getBlockState(pos).equals(state(x,y,z))
                    &&level.getBlockState(pos.above()).equals(state(x,y+1,z)))
                level.setBlock(pos,placementState(x,y,z),2|16);
        }
        return true;
    }
    /** Add only missing authored-tree presents; do not replace player edits or containers. */
    public boolean applyTreeGiftsIfLoaded(ServerLevel level,int ox,int by,int oz) {
        for(var p:EXTRA_TREE_GIFTS)if(!level.hasChunkAt(new BlockPos(ox+p[0],by+p[1],oz+p[2])))return false;
        for(var p:EXTRA_TREE_GIFTS) {
            var pos=new BlockPos(ox+p[0],by+p[1],oz+p[2]);
            if(level.getBlockEntity(pos)==null&&level.getBlockState(pos).equals(state(p[0],p[1],p[2]))
                    &&level.getBlockState(pos.below()).equals(placementState(p[0],p[1]-1,p[2]))
                    &&level.getBlockState(pos.above()).is(com.snowyrails.registry.ModBlocks.HOUSE_DETAILS.get("fir_bough").get()))
                level.setBlock(pos,treeGift(p[0],p[1],p[2]),2|16);
        }
        return true;
    }
    public void restoreBlockEntities(ServerLevel level,int ox,int by,int oz) {
        for(int i=0;i<blockEntities.size();i++) {
            var entry=blockEntities.getCompound(i);var p=entry.getIntArray("pos");
            if(p.length!=3||p[0]<0||p[0]>=WIDTH||p[1]<0||p[1]>=HEIGHT||p[2]<0||p[2]>=LENGTH)throw new IllegalStateException("Invalid house block entity position");
            var pos=new BlockPos(ox+p[0],by+p[1],oz+p[2]);var be=level.getBlockEntity(pos);
            if(be==null&&entry.getCompound("nbt").getString("id").equals("minecraft:campfire"))continue;
            if(be==null)throw new IllegalStateException("Missing copied block entity at "+pos);
            var data=entry.getCompound("nbt").copy();
            data.putInt("x",pos.getX());data.putInt("y",pos.getY());data.putInt("z",pos.getZ());
            be.load(data);be.setChanged();
            level.sendBlockUpdated(pos,level.getBlockState(pos),level.getBlockState(pos),2);
        }
    }
}
