package com.snowyrails.client;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.registry.ModWeaponParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/** Soft original sprites; flash lasts two ticks, dust/smoke fade without firework stars. */
public final class WeaponParticle extends TextureSheetParticle {
    private final boolean flash;
    private WeaponParticle(ClientLevel l,double x,double y,double z,double dx,double dy,double dz,SpriteSet sprites,int kind){
        super(l,x,y,z,dx,dy,dz);flash=kind==0;lifetime=flash?2:kind==1?12:7;
        quadSize=flash?.10F:kind==1?.055F:.035F;hasPhysics=false;
        xd=dx;yd=dy+(kind==1?.008:0);zd=dz;friction=.88F;pickSprite(sprites);
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @Override public int getLightColor(float p){return flash?15728880:super.getLightColor(p);}
    @Override public void tick(){super.tick();alpha=Math.max(0,1-age/(float)lifetime);if(!flash)quadSize*=1.045F;}
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterParticleProvidersEvent e){
            e.registerSpriteSet(ModWeaponParticles.WARM_GLOW.get(),s->(t,l,x,y,z,dx,dy,dz)->new HeatMarkerParticle(l,x,y,z,s,true));
            e.registerSpriteSet(ModWeaponParticles.CAMP_MARKER.get(),s->(t,l,x,y,z,dx,dy,dz)->new HeatMarkerParticle(l,x,y,z,s,false));
            e.registerSpriteSet(ModWeaponParticles.FLASH.get(),s->(t,l,x,y,z,dx,dy,dz)->new WeaponParticle(l,x,y,z,dx,dy,dz,s,0));
            e.registerSpriteSet(ModWeaponParticles.POWDER.get(),s->(t,l,x,y,z,dx,dy,dz)->new WeaponParticle(l,x,y,z,dx,dy,dz,s,1));
            e.registerSpriteSet(ModWeaponParticles.DUST.get(),s->(t,l,x,y,z,dx,dy,dz)->new WeaponParticle(l,x,y,z,dx,dy,dz,s,2));
        }
    }
}
