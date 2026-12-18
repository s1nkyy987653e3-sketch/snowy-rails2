package com.snowyrails.train.vs;

import java.util.concurrent.ConcurrentHashMap;

/** Atomic cross-thread commands; native success never extends a command's server-owned lease. */
public final class NativeDriveState {
    public static final long FRESH_NANOS=350_000_000L;
    // Twenty normal server ticks. Allows short jitter, but not indefinite traction during a stalled game thread.
    public static final long COMMAND_NANOS=1_000_000_000L;
    public record Target(long shipId, boolean moving, double railX, double railY, double targetVelZ) {}
    private record State(Target target, long publishedAt, boolean applied, long appliedAt) {}
    private final ConcurrentHashMap<String,State> states=new ConcurrentHashMap<>();
    public Target publish(String dimension,long shipId,boolean moving,double x,double y,double speed){
        return publish(dimension,shipId,moving,x,y,speed,System.nanoTime());
    }
    /** Explicit monotonic timestamp also permits boundary tests without sleeping or changing the system clock. */
    public Target publish(String dimension,long shipId,boolean moving,double x,double y,double speed,long now){
        if(shipId<0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(speed)){
            clear(dimension);return null;
        }
        var target=new Target(shipId,moving,x,y,speed);
        states.compute(dimension,(key,old)->new State(target,now,
                moving&&old!=null&&old.target.shipId==shipId&&old.applied&&leased(old,now),
                old==null?0:old.appliedAt));
        return target;
    }
    private static boolean leased(State state,long now){
        long age=now-state.publishedAt;
        return age>=0&&age<COMMAND_NANOS;
    }
    /** A previously acknowledged command survived a server pause, but its native startup window did not. */
    public boolean resumesAfterServerGap(String dimension,long shipId,long now){
        var state=states.get(dimension);
        return state!=null&&state.target.shipId==shipId&&state.target.moving&&state.applied
                &&now-state.publishedAt>=FRESH_NANOS;
    }
    public Target target(String dimension){var state=states.get(dimension);return state==null?null:state.target;}
    public boolean isCurrent(String dimension,Target target){return isCurrent(dimension,target,System.nanoTime());}
    public boolean isCurrent(String dimension,Target target,long now){
        var state=states.get(dimension);return state!=null&&state.target==target&&leased(state,now);
    }
    public void applied(String dimension,Target target,long now){
        states.computeIfPresent(dimension,(key,state)->state.target==target&&target.moving&&leased(state,now)
                ?new State(target,state.publishedAt,true,now):state);
    }
    public void failed(String dimension,Target target){
        states.computeIfPresent(dimension,(key,state)->state.target==target?new State(target,state.publishedAt,false,0):state);
    }
    public boolean active(String dimension,long shipId,long now){
        var state=states.get(dimension);
        if(state==null||!state.target.moving||state.target.shipId!=shipId||!state.applied||!leased(state,now))return false;
        long age=now-state.appliedAt;
        return age>=0&&age<FRESH_NANOS;
    }
    public void clear(String dimension){states.remove(dimension);}
    public void clear(){states.clear();}
}
