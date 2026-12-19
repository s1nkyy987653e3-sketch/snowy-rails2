package com.snowyrails.block;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
public final class WarmRadiatorBlock extends TrainDecoBlock {
    public WarmRadiatorBlock(Properties p){super(ShapePreset.RADIATOR,p);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
        if(r.nextInt(8)==0)com.snowyrails.client.ShipAttachedParticles.add(l,p,com.snowyrails.registry.ModWeaponParticles.WARM_GLOW.get(),p.getX()+.5,p.getY()+.45,p.getZ()+.5,0,0,0);
    }
}
