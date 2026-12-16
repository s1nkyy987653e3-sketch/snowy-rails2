package com.snowyrails.train.vs;

import java.lang.reflect.Field;
import java.util.HashMap;

/** Test-only: executes the actual reflective callback, using explicitly synthetic API objects. */
public final class PhysicsBridgeTestAccess implements AutoCloseable {
    private final HashMap<Field,Object> saved=new HashMap<>();
    public final NativeDriveState state;
    public final String dimension="snowyrails:test-"+java.util.UUID.randomUUID();
    public PhysicsBridgeTestAccess(){
        try{
            for(var field:ValkyrienSkiesBridge.class.getDeclaredFields())if(field.getName().startsWith("phys")){
                field.setAccessible(true);saved.put(field,field.get(null));
                if(field.getType()==boolean.class)field.setBoolean(null,field.getName().equals("physErrorLogged"));
                else if(field.getType()==int.class)field.setInt(null,1);
                else field.set(null,null);
            }
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);state=(NativeDriveState)field.get(null);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public void tick(Object level){
        try{
            var method=ValkyrienSkiesBridge.class.getDeclaredMethod("onPhysicsTick",String.class,Object.class);
            method.setAccessible(true);method.invoke(null,dimension,level);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public boolean active(long id){return state.active(dimension,id,System.nanoTime());}
    @Override public void close(){
        state.clear(dimension);
        try{for(var entry:saved.entrySet())entry.getKey().set(null,entry.getValue());}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
