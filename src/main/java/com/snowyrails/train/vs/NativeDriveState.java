package com.snowyrails.train.vs;

import java.util.concurrent.ConcurrentHashMap;

/** Atomic cross-thread target snapshots and evidence of successful force application, not callback arrival. */
public final class NativeDriveState {
    public static final long FRESH_NANOS=350_000_000L;
    public record Target(long shipId, boolean moving, double railX, double railY, double targetVelZ) {}
    private record State(Target target, boolean applied, long appliedAt) {}
    private final ConcurrentHashMap<String,State> states=new ConcurrentHashMap<>();
    public Target publish(String dimension,long shipId,boolean moving,double x,double y,double speed){
        if(shipId<0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(speed)){
            clear(dimension);return null;
        }
        var target=new Target(shipId,moving,x,y,speed);
        states.compute(dimension,(key,old)->new State(target,
                moving&&old!=null&&old.target.shipId==shipId&&old.applied,
                old==null?0:old.appliedAt));
        return target;
    }
    public Target target(String dimension){var state=states.get(dimension);return state==null?null:state.target;}
    public boolean isCurrent(String dimension,Target target){var state=states.get(dimension);return state!=null&&state.target==target;}
    public void applied(String dimension,Target target,long now){
        states.computeIfPresent(dimension,(key,state)->state.target==target&&target.moving
                ?new State(target,true,now):state);
    }
    public void failed(String dimension,Target target){
        states.computeIfPresent(dimension,(key,state)->state.target==target?new State(target,false,0):state);
    }
    public boolean active(String dimension,long shipId,long now){
        var state=states.get(dimension);
        if(state==null||!state.target.moving||state.target.shipId!=shipId||!state.applied)return false;
        long age=now-state.appliedAt;
        return age>=0&&age<FRESH_NANOS;
    }
    public void clear(String dimension){states.remove(dimension);}
    public void clear(){states.clear();}
}
