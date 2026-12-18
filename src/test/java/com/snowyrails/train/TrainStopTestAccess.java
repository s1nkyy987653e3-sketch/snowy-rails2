package com.snowyrails.train;

import net.minecraft.server.level.ServerLevel;

/** Test-only entrance to the actual stopped-speed branch's hold primitive; does not simulate a world tick. */
public final class TrainStopTestAccess {
    private TrainStopTestAccess(){}
    public static boolean drive(ServerLevel level,TrainSavedData data,double speed){
        try{
            var method=TrainManager.class.getDeclaredMethod("driveMovingShip",ServerLevel.class,TrainSavedData.class,double.class);
            method.setAccessible(true);return (boolean)method.invoke(null,level,data,speed);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public static void hold(ServerLevel level,TrainSavedData data){
        try{
            var method=TrainManager.class.getDeclaredMethod("holdStoppedShip",ServerLevel.class,TrainSavedData.class);
            method.setAccessible(true);method.invoke(null,level,data);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
