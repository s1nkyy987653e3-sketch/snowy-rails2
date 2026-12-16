package com.snowyrails.train;

/** Server-tick swept bounds, not a VS2 collision detector or a teleport recovery system. */
public final class TrainTravelLimits {
    private TrainTravelLimits() {}
    public static boolean intersects(double from,double to,double minimum,double maximum){
        return Double.isFinite(from)&&Double.isFinite(to)&&Double.isFinite(minimum)&&Double.isFinite(maximum)
                &&minimum<=maximum&&Math.max(from,to)>=minimum&&Math.min(from,to)<=maximum;
    }
    public static double next(double position,double speed){return position+speed/TrainConstants.TICKS_PER_SECOND;}
    public static boolean reachesForwardEnd(double front,double speed,double end){
        return speed>0&&next(front,speed)>=end-4;
    }
    public static boolean reachesRearEnd(double rear,double speed,double start){
        return speed<0&&next(rear,speed)<=start+4;
    }
}
