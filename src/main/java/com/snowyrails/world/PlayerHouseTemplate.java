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
    public void restoreBlockEntities(ServerLevel level,int ox,int by,int oz) {
        for(int i=0;i<blockEntities.size();i++) {
            var entry=blockEntities.getCompound(i);var p=entry.getIntArray("pos");
            if(p.length!=3||p[0]<0||p[0]>=WIDTH||p[1]<0||p[1]>=HEIGHT||p[2]<0||p[2]>=LENGTH)throw new IllegalStateException("Invalid house block entity position");
            var pos=new BlockPos(ox+p[0],by+p[1],oz+p[2]);var be=level.getBlockEntity(pos);
            if(be==null)throw new IllegalStateException("Missing copied block entity at "+pos);
            var data=entry.getCompound("nbt").copy();
            data.putInt("x",pos.getX());data.putInt("y",pos.getY());data.putInt("z",pos.getZ());
            be.load(data);be.setChanged();
            level.sendBlockUpdated(pos,level.getBlockState(pos),level.getBlockState(pos),2);
        }
    }
}
