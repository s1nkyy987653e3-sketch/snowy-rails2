package com.snowyrails.train.vs;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Runs the real listener-registration/proxy path against a synthetic VS listener registry. */
public final class ListenerBridgeTestAccess implements AutoCloseable {
    public interface Listener {
        void physTick(Object physics);
        String getDimension();
        void setDimension(String dimension);
    }
    public static final class Registry {
        public final ConcurrentHashMap<String,ConcurrentHashMap<Integer,Object>> listeners=new ConcurrentHashMap<>();
        public ConcurrentHashMap<String,ConcurrentHashMap<Integer,Object>> getEntityPhysListeners(){return listeners;}
    }
    public static String dimension(Level level){return "snowyrails:listener-lifecycle-test";}
    private final HashMap<Field,Object> saved=new HashMap<>();
    public final Registry registry=new Registry();
    public final String dimension=dimension(null);
    public final NativeDriveState state;
    public ListenerBridgeTestAccess(){
        try{
            replace("available",true);replace("listenerFailureWarned",false);
            replace("vsModInstance",registry);replace("entityPhysListenerInterface",Listener.class);
            replace("getDimensionIdMethod",ListenerBridgeTestAccess.class.getMethod("dimension",Level.class));
            replace("getEntityPhysListenersMethod",Registry.class.getMethod("getEntityPhysListeners"));
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);state=(NativeDriveState)field.get(null);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private void replace(String name,Object value)throws ReflectiveOperationException{
        var field=ValkyrienSkiesBridge.class.getDeclaredField(name);field.setAccessible(true);
        saved.put(field,field.get(null));field.set(null,value);
    }
    public Listener install(ServerLevel level){
        ValkyrienSkiesBridge.ensurePhysListenerRegistered(level);
        return (Listener)registry.listeners.get(dimension).values().iterator().next();
    }
    public void availability(boolean value){
        try{var field=ValkyrienSkiesBridge.class.getDeclaredField("available");field.setAccessible(true);field.setBoolean(null,value);}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public void unload(ServerLevel level){ValkyrienSkiesBridge.releaseLevel(level);}
    @Override public void close(){
        try{
            var field=ValkyrienSkiesBridge.class.getDeclaredField("LISTENER_BINDINGS");field.setAccessible(true);
            ((ListenerBindings)field.get(null)).release(dimension);
            state.clear(dimension);state.clear(dimension+":foreign");
            for(var entry:saved.entrySet())entry.getKey().set(null,entry.getValue());
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
