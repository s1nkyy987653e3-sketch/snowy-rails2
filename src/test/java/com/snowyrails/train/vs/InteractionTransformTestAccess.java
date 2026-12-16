package com.snowyrails.train.vs;

import java.lang.reflect.Field;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;

/** Synthetic transform provider invoking the production reflective positionToWorld path. */
public final class InteractionTransformTestAccess implements AutoCloseable {
    public static final class Transform {
        public final Matrix4d matrix=new Matrix4d();
        public Matrix4dc getShipToWorld(){return matrix;}
    }
    public static final class Ship {
        public final Transform transform=new Transform();public boolean fail;
        public Transform getTransform(){if(fail)throw new IllegalStateException("expected transform failure");return transform;}
    }
    private static InteractionTransformTestAccess current;
    public static Object managing(Level level,BlockPos pos){
        if(current==null)return null;current.lookups++;
        return current.source.equals(pos)?current.ship:null;
    }
    private final HashMap<Field,Object> saved=new HashMap<>();
    public final BlockPos source;
    public Ship ship=new Ship();public int lookups;
    public InteractionTransformTestAccess(BlockPos source){
        this.source=source.immutable();
        if(current!=null)throw new IllegalStateException("nested transform fixture");
        try{
            replace("available",true);
            replace("getShipManagingPosMethod",InteractionTransformTestAccess.class.getMethod("managing",Level.class,BlockPos.class));
            current=this;
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private void replace(String name,Object value)throws ReflectiveOperationException{
        var field=ValkyrienSkiesBridge.class.getDeclaredField(name);field.setAccessible(true);saved.put(field,field.get(null));field.set(null,value);
    }
    @Override public void close(){
        try{for(var entry:saved.entrySet())entry.getKey().set(null,entry.getValue());current=null;}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
