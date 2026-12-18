package com.snowyrails.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import java.lang.reflect.Method;

/** Keep local emitter drift, not a decaying copy of the train's world velocity.
 * The campaign train is rotation-locked to the straight railway. Each particle
 * follows its actual source transform, including per-frame render interpolation.
 */
public final class ShipAttachedParticles {
    private static Method factory;
    private static boolean searched,warned;
    private ShipAttachedParticles(){}
    public static void add(Level level,BlockPos source,ParticleOptions type,double x,double y,double z,double dx,double dy,double dz){
        if(!(level instanceof ClientLevel client)||ValkyrienSkiesBridge.getShipIdManagingPos(level,source)<0){
            level.addParticle(type,x,y,z,dx,dy,dz);return;
        }
        var mc=Minecraft.getInstance();
        var world=ValkyrienSkiesBridge.positionToWorld(level,x,y,z);
        var ahead=ValkyrienSkiesBridge.positionToWorld(level,x+dx,y+dy,z+dz);
        var anchor=ValkyrienSkiesBridge.blockCenterToWorld(level,source);
        if(!finite(world)||!finite(ahead)||!finite(anchor))return;
        // Avoid vanilla distance culling against remote shipyard coordinates.
        if(mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(world.x,world.y,world.z)>128*128)return;
        try{
            if(!searched){
                searched=true;
                // Name-independent binding survives Forge reobfuscation. Never alter the provider registry.
                for(var method:ParticleEngine.class.getDeclaredMethods()){
                    var p=method.getParameterTypes();
                    if(java.lang.reflect.Modifier.isPrivate(method.getModifiers())&&method.getReturnType()==Particle.class&&p.length==7&&p[0]==ParticleOptions.class
                            &&java.util.Arrays.stream(p,1,7).allMatch(t->t==double.class)){
                        method.setAccessible(true);factory=method;break;
                    }
                }
            }
            if(factory==null)throw new IllegalStateException("Particle provider factory unavailable");
            // Construct in WORLD space, so VS's constructor mixin cannot transform it twice or inherit ship velocity.
            var particle=(Particle)factory.invoke(mc.particleEngine,type,world.x,world.y,world.z,
                    ahead.x-world.x,ahead.y-world.y,ahead.z-world.z);
            if(particle!=null)mc.particleEngine.add(new Attached(client,source,particle,anchor));
        }catch(ReflectiveOperationException|RuntimeException ex){
            if(!warned){warned=true;SnowyRailsMod.LOGGER.warn("Could not attach train particles; using vanilla fallback",ex);}
            level.addParticle(type,x,y,z,dx,dy,dz);
        }
    }
    private static boolean finite(Vector3d p){return p!=null&&Double.isFinite(p.x)&&Double.isFinite(p.y)&&Double.isFinite(p.z);}
    private static Vec3 position(Particle p){var b=p.getBoundingBox();return new Vec3((b.minX+b.maxX)*.5,b.minY,(b.minZ+b.maxZ)*.5);}
    private static final class Attached extends Particle {
        private final BlockPos source;
        private final Particle delegate;
        private Vector3d anchor;
        Attached(ClientLevel level,BlockPos source,Particle delegate,Vector3d anchor){
            super(level,anchor.x,anchor.y,anchor.z);this.source=source.immutable();this.delegate=delegate;this.anchor=new Vector3d(anchor);
            hasPhysics=false;setBoundingBox(delegate.getBoundingBox());
        }
        @Override public ParticleRenderType getRenderType(){return delegate.getRenderType();}
        @Override public void tick(){
            if(!delegate.isAlive()||!level.isLoaded(source)||ValkyrienSkiesBridge.getShipIdManagingPos(level,source)<0){delegate.remove();remove();return;}
            var current=ValkyrienSkiesBridge.blockCenterToWorld(level,source);
            if(!finite(current)||current.distanceSquared(anchor)>64*64){delegate.remove();remove();return;}
            var p=position(delegate);
            // Tick AFTER advection: vanilla updates previous coordinates here, so interpolation
            // does not draw a streak between the previous train position and its current one.
            delegate.setPos(p.x+current.x-anchor.x,p.y+current.y-anchor.y,p.z+current.z-anchor.z);
            anchor=current;delegate.tick();setBoundingBox(delegate.getBoundingBox());
            if(!delegate.isAlive())remove();
        }
        @Override public void render(VertexConsumer buffer,Camera camera,float partial){
            var current=ValkyrienSkiesBridge.blockCenterToWorld(level,source);
            if(!finite(current))return;
            var delta=new Vec3(current.x-anchor.x,current.y-anchor.y,current.z-anchor.z);
            delegate.render(buffer,new OffsetCamera(camera,delta),partial);
        }
        @Override public void remove(){super.remove();if(delegate!=null)delegate.remove();}
    }
    private static final class OffsetCamera extends Camera {
        private final Camera original;private final Vec3 position;
        OffsetCamera(Camera original,Vec3 delta){this.original=original;position=original.getPosition().subtract(delta);}
        @Override public Vec3 getPosition(){return position;}
        @Override public BlockPos getBlockPosition(){return BlockPos.containing(position);}
        @Override public Quaternionf rotation(){return original.rotation();}
        @Override public float getXRot(){return original.getXRot();}
        @Override public float getYRot(){return original.getYRot();}
        @Override public net.minecraft.world.entity.Entity getEntity(){return original.getEntity();}
        @Override public boolean isInitialized(){return original.isInitialized();}
        @Override public boolean isDetached(){return original.isDetached();}
    }
}
