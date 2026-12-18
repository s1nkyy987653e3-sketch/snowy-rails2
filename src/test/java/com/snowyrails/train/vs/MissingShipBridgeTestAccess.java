package com.snowyrails.train.vs;

import java.lang.reflect.Field;
import java.util.HashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Synthetic server-side ship lookup; does not install or impersonate a real VS2 runtime. */
public final class MissingShipBridgeTestAccess implements AutoCloseable {
    private final HashMap<Field,Object> saved=new HashMap<>();
    private static World world;
    public static final class World {
        public Object ship;
        public boolean declineDelete,failDelete,failAfterDelete;
        public int deleteCalls;
        public boolean deleteShip(Object ship){
            deleteCalls++;
            if(failDelete)throw new IllegalStateException("expected synthetic delete failure");
            if(declineDelete)return false;
            this.ship=null;
            if(failAfterDelete)throw new IllegalStateException("expected delete exception after mutation");
            return true;
        }
        public World getLoadedShips(){return this;}
        public World getAllShips(){return this;}
        public Object getById(long id){return ship;}
    }
    public static World lookup(ServerLevel ignored){return world;}
    public static String dimension(Level ignored){return "snowyrails:missing-ship-test";}
    private void replace(String name,Object value)throws ReflectiveOperationException{
        var field=ValkyrienSkiesBridge.class.getDeclaredField(name);field.setAccessible(true);
        saved.putIfAbsent(field,field.get(null));field.set(null,value);
    }
    public final World ships=new World();
    public MissingShipBridgeTestAccess(){
        try{
            world=ships;
            replace("available",true);
            replace("getShipObjectWorldMethod",MissingShipBridgeTestAccess.class.getMethod("lookup",ServerLevel.class));
            replace("getDimensionIdMethod",MissingShipBridgeTestAccess.class.getMethod("dimension",Level.class));
            replace("getEntityPhysListenersMethod",null);
            replace("deleteShip24Method",null);replace("shipAssemblerInstance",null);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public void assembler(Object assembler,java.lang.reflect.Method method){
        try{replace("shipAssemblerInstance",assembler);replace("deleteShip24Method",method);}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public void core(Object core){
        try{replace("vsCoreInstance",core);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    @Override public void close(){
        try{
            var field=ValkyrienSkiesBridge.class.getDeclaredField("DRIVE_STATE");field.setAccessible(true);
            ((NativeDriveState)field.get(null)).clear("snowyrails:missing-ship-test");
            field=ValkyrienSkiesBridge.class.getDeclaredField("START_WINDOW");field.setAccessible(true);
            ((NativeStartWindow)field.get(null)).clear("snowyrails:missing-ship-test");
            field=ValkyrienSkiesBridge.class.getDeclaredField("LISTENER_BINDINGS");field.setAccessible(true);
            ((ListenerBindings)field.get(null)).release("snowyrails:missing-ship-test");
            for(var entry:saved.entrySet())entry.getKey().set(null,entry.getValue());world=null;
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
