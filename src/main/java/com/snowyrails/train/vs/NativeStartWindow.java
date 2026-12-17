package com.snowyrails.train.vs;

import java.util.concurrent.ConcurrentHashMap;

/** One bounded opportunity for an asynchronous native callback per stop/start, never a health acknowledgement. */
public final class NativeStartWindow {
    public static final long WAIT_NANOS=150_000_000L;
    private record Attempt(long ship,long started){}
    private final ConcurrentHashMap<String,Attempt> attempts=new ConcurrentHashMap<>();
    public boolean waiting(String dimension,long ship,long now){
        var attempt=attempts.compute(dimension,(key,old)->old==null||old.ship!=ship?new Attempt(ship,now):old);
        long elapsed=now-attempt.started;
        return elapsed>=0&&elapsed<WAIT_NANOS;
    }
    public void clear(String dimension){attempts.remove(dimension);}
    public void clear(){attempts.clear();}
}
