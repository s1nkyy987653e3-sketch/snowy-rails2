package com.snowyrails.client;

import com.snowyrails.world.WeatherExposure;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** Snow can spawn outdoors then drift indoors later: check cover before AND after each move. */
public final class RoofAwareSnowParticle extends TextureSheetParticle {
    public RoofAwareSnowParticle(ClientLevel level,double x,double y,double z,double dx,double dy,double dz,SpriteSet sprites) {
        super(level,x,y,z,dx,dy,dz);
        xd=dx;yd=dy;zd=dz;
        gravity=0.005F;friction=0.99F;hasPhysics=true;
        lifetime=100+random.nextInt(80);quadSize=0.035F+random.nextFloat()*0.035F;
        setSize(0.04F,0.04F);pickSprite(sprites);
        if(WeatherExposure.covered(level,x,y,z))remove();
    }
    @Override public void tick() {
        if(WeatherExposure.covered(level,x,y,z)){remove();return;}
        super.tick();
        if(onGround||WeatherExposure.covered(level,x,y,z))remove();
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_OPAQUE;}
}
