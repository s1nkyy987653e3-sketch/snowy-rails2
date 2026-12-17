package com.snowyrails.train;

/** Actual server controller's longitudinal integration; no VS2/world simulation. */
public final class TrainMotion {
    private TrainMotion() {}
    public static boolean validSpeed(double speed){
        return Double.isFinite(speed)&&speed>=-TrainConstants.MAX_REVERSE_SPEED&&speed<=TrainConstants.MAX_FORWARD_SPEED;
    }
    public static double step(double previous,double target,boolean brake,boolean driveAvailable) {
        if(!driveAvailable||!validSpeed(previous)||!validSpeed(target))return 0;
        double result;
        if(brake)result=moveToward(previous,0,TrainConstants.BRAKE_DECEL_PER_TICK);
        else if(Math.abs(target)>.01&&Math.signum(target)==Math.signum(previous==0?target:previous))
            result=moveToward(previous,target,TrainConstants.ACCEL_PER_TICK);
        else if(Math.abs(target)>.01)
            result=moveToward(previous,target,TrainConstants.BRAKE_DECEL_PER_TICK*.75);
        else result=moveToward(previous,0,TrainConstants.COAST_DECEL_PER_TICK);
        return Math.abs(result)<.015&&(brake||target==0)?0:result;
    }
    private static double moveToward(double current,double target,double delta) {
        return Math.abs(target-current)<=delta?target:current+Math.signum(target-current)*delta;
    }
}
