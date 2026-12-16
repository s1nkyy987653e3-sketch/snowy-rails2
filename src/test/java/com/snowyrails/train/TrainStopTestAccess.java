package com.snowyrails.train;

import net.minecraft.server.level.ServerLevel;

/** Test-only entrance to the actual stopped-speed branch's hold primitive; does not simulate a world tick. */
public final class TrainStopTestAccess {
    private TrainStopTestAccess(){}
    public static void hold(ServerLevel level,TrainSavedData data){
        try{
            var method=TrainManager.class.getDeclaredMethod("holdStoppedShip",ServerLevel.class,TrainSavedData.class);
            method.setAccessible(true);method.invoke(null,level,data);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
