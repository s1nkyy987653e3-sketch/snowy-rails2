package com.snowyrails.client;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
/** Full-bright, almost transparent surface halo. Not a flame and never a heat source. */
public final class HeatMarkerParticle extends TextureSheetParticle {
    HeatMarkerParticle(ClientLevel level,double x,double y,double z,SpriteSet sprites,boolean red){
        super(level,x,y,z);xd=yd=zd=0;hasPhysics=false;lifetime=25;quadSize=red?.3F:.12F;
        rCol=1;gCol=red?.13F:.7F;bCol=red?.06F:.2F;alpha=red?.15F:.55F;pickSprite(sprites);
    }
    @Override public int getLightColor(float partial){return 15728880;}
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @Override public void tick(){super.tick();alpha*=.97F;}
}
