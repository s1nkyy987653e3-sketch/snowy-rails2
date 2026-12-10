package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Weather is blocked by motion-blocking roofs, including transparent glass (unlike skylight). */
public final class WeatherExposure {
    private WeatherExposure(){}
    public static boolean covered(Level level,double x,double y,double z) {
        var pos=new BlockPos(Mth.floor(x),Mth.floor(y),Mth.floor(z));
        if(!level.isLoaded(pos))return true; // never emit/drift into unknown chunks
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING,pos.getX(),pos.getZ())>pos.getY();
    }
}
