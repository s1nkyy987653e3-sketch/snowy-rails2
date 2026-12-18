package com.snowyrails.train;

/** Read-only interpretation of existing telemetry, NOT physical motion or engine-key confirmation. */
public final class DepartureReadiness {
    private DepartureReadiness() {}
    public enum Action { WAITING, NO_TRAIN, PHYSICS_UNCONFIRMED, REFUEL, RELEASE_BRAKE, SELECT_THROTTLE, CHECK_KEY }
    public record Plan(Action action, int coalTicks, int maxCoalTicks, int throttle, boolean brake, float commandedSpeed) {}
    public static Plan plan(boolean received, boolean train, boolean physics, int coal, int maximum,
                            int throttle, boolean brake, float speed) {
        maximum=Math.max(1,maximum);coal=Math.max(0,Math.min(coal,maximum));
        throttle=Math.max(TrainConstants.MIN_THROTTLE,Math.min(throttle,TrainConstants.MAX_THROTTLE));
        speed=Float.isFinite(speed)?speed:0;
        Action action=!received?Action.WAITING:!train?Action.NO_TRAIN:!physics?Action.PHYSICS_UNCONFIRMED
                :coal==0?Action.REFUEL:brake?Action.RELEASE_BRAKE:throttle==0?Action.SELECT_THROTTLE:Action.CHECK_KEY;
        return new Plan(action,coal,maximum,throttle,brake,speed);
    }
}
