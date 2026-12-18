package com.snowyrails.train;

public final class TrainConstants {
    public static final int TICKS_PER_SECOND = 20;

    // Throttle steps: -1 = Reverse, 0 = Stop, 1 = Slow, 2 = Cruise, 3 = Fast, 4 = Full Steam
    public static final int MIN_THROTTLE = -1;
    public static final int MAX_THROTTLE = 4;

    // Target speeds in blocks/second (m/s). 14.0 m/s = 50.4 km/h.
    public static final double[] THROTTLE_SPEEDS = {
            -4.0, // -1 (reverse)
            0.0,  //  0 (stop)
            3.5,  //  1 (slow ~13 km/h)
            7.0,  //  2 (cruise ~25 km/h)
            10.5, //  3 (fast ~38 km/h)
            14.0  //  4 (full steam ~50 km/h)
    };

    public static final double MAX_FORWARD_SPEED = 14.0;
    public static final double MAX_REVERSE_SPEED = 4.0;
    public static final double ACCEL_PER_TICK = 0.08;       // 1.6 m/s^2
    public static final double COAST_DECEL_PER_TICK = 0.04; // 0.8 m/s^2
    public static final double BRAKE_DECEL_PER_TICK = 0.22; // 4.4 m/s^2

    // Coal fuel economy (1 vanilla coal = 1200 ticks = 5%; train coal = 15%; briquette = 50%)
    public static final int COAL_ITEM_TICKS = 1200;
    public static final int COAL_BLOCK_TICKS = COAL_ITEM_TICKS * 9;
    public static final int TRAIN_COAL_TICKS = 3600;       // 3x vanilla coal (15% of firebox)
    public static final int COAL_BRIQUETTE_TICKS = 12000;  // 10x vanilla coal (50% of firebox)
    public static final int MAX_COAL_UNITS = 20;
    public static final int MAX_COAL_TICKS = MAX_COAL_UNITS * COAL_ITEM_TICKS; // 24000 ticks
    public static final int STARTER_COAL_TICKS = 12 * COAL_ITEM_TICKS;         // 60% loaded on spawn for 5000m legs

    // Blueprint local bounds relative to (originX, baseY, originZ)
    public static final int LOCAL_MIN_X = -3;
    public static final int LOCAL_MAX_X = 3;
    public static final int LOCAL_MIN_Y = 0;
    public static final int LOCAL_MAX_Y = 7;
    public static final int LOCAL_MIN_Z = -27;
    public static final int LOCAL_MAX_Z = 30;

    // Key local feature offsets relative to (LOCAL_MIN_X, LOCAL_MIN_Y, LOCAL_MIN_Z)
    public static final int ORIGIN_OFFSET_X = -LOCAL_MIN_X; // 3
    public static final int ORIGIN_OFFSET_Y = -LOCAL_MIN_Y; // 0
    public static final int ORIGIN_OFFSET_Z = -LOCAL_MIN_Z; // 27

    // Control block positions relative to (originX, baseY, originZ)
    public static final int FIREBOX_X = 0, FIREBOX_Y = 2, FIREBOX_Z = 24;
    public static final int THROTTLE_X = 1, THROTTLE_Y = 2, THROTTLE_Z = 24;
    public static final int BRAKE_X = -1, BRAKE_Y = 2, BRAKE_Z = 24;
    public static final int SPEEDOMETER_X = 1, SPEEDOMETER_Y = 3, SPEEDOMETER_Z = 24;
    public static final int COAL_GAUGE_X = -1, COAL_GAUGE_Y = 3, COAL_GAUGE_Z = 24;
    public static final int SMOKESTACK_X = 0, SMOKESTACK_Y = 7, SMOKESTACK_Z = 28;

    // Sleeping black cat seat position (Wagon 2 plush sofa cushion at z=6) relative to (originX, baseY, originZ)
    public static final double CAT_LOCAL_X = 2.40;
    public static final double CAT_LOCAL_Y = 2.475;
    public static final double CAT_LOCAL_Z = 6.45;

    // Engineer teleport spot inside Cab (Wagon 1) relative to (originX, baseY, originZ)
    public static final double CAB_TP_X = 0.5;
    public static final double CAB_TP_Y = 2.05;
    public static final double CAB_TP_Z = 21.5;

    /**
     * Local coordinates {x, y, z, gangwayFlag (1 = colder tambour, flickers slightly more often)}
     * of every overhead flickering Soviet railway lamp inside the 4-car train.
     */
    public static final int[][] FLICKER_LAMPS = {
            { 0, 4, 24, 0}, // Wagon 1 Cab (over firebox console)
            {-1, 4, 20, 0}, // Wagon 1 Cab west
            { 1, 4, 20, 0}, // Wagon 1 Cab east
            { 0, 4, 15, 1}, // Gangway 1-2 (tambour)
            { 0, 4, 11, 0}, // Wagon 2 Kitchen front
            { 0, 4,  6, 0}, // Wagon 2 Kitchen lounge (above sofa & sleeping cat)
            { 0, 4,  0, 1}, // Gangway 2-3 (tambour)
            { 0, 4, -5, 0}, // Wagon 3 Bedroom (sleeping berths & wall carpets)
            { 0, 4,-10, 0}, // Wagon 3 Bedroom wardrobe end
            { 0, 4,-14, 1}, // Gangway 3-4 (tambour)
            { 0, 4,-18, 0}, // Wagon 4 Workshop front
            { 0, 4,-22, 0}, // Wagon 4 Workshop rear
    };

    // Default track lengths for continuous ahead-of-train railway generation
    public static final int INITIAL_TRACK_BACK = 48;
    public static final int INITIAL_TRACK_AHEAD = 380;
    public static final int TRACK_EXTEND_THRESHOLD = 192;
    public static final int TRACK_EXTEND_CHUNK = 64;

    private TrainConstants() {
    }

    public static double targetSpeedForThrottle(int throttle) {
        int idx = Math.max(0, Math.min(THROTTLE_SPEEDS.length - 1, throttle - MIN_THROTTLE));
        return THROTTLE_SPEEDS[idx];
    }

    public static int coalBurnPerTick(int throttle) {
        return switch (Math.abs(throttle)) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 3;
            case 4 -> 4;
            default -> 0;
        };
    }

    /**
     * Slow continuous boiler idle fuel drain while the train is stopped / parked:
     * {@code 0.25} coal ticks per game tick ({@code 1%} every 48 seconds; full firebox lasts 80 min parked).
     * Creates constant gentle tension during optional excursions to distant buildings.
     */
    public static int idleCoalBurnForTick(int tickCounter) {
        return (Math.floorMod(tickCounter, 4) == 0) ? 1 : 0;
    }

    /**
     * Moving fuel burn rates strictly above the idle boiler rate ({@code 0.25/tick}):
     * T1 = {@code 0.40/t}, T2 = {@code 0.60/t}, T3 = {@code 0.85/t}, T4 = {@code 1.15/t}.
     * At T4 (14.0 m/s), a 5,000 m station leg burns ~34% of a full firebox.
     */
    public static int coalBurnForTick(int throttle, int tickCounter) {
        int step = Math.abs(throttle);
        int p20 = Math.floorMod(tickCounter, 20);
        int p5 = p20 % 5;
        return switch (step) {
            case 1 -> (p5 == 0 || p5 == 2) ? 1 : 0;                           // 8/20  = 0.40/tick
            case 2 -> (p5 != 1 && p5 != 3) ? 1 : 0;                           // 12/20 = 0.60/tick
            case 3 -> (p20 != 3 && p20 != 10 && p20 != 16) ? 1 : 0;           // 17/20 = 0.85/tick
            case 4 -> (p20 == 0 || p20 == 7 || p20 == 14) ? 2 : 1;            // 23/20 = 1.15/tick
            default -> idleCoalBurnForTick(tickCounter);                      // 5/20  = 0.25/tick
        };
    }

    public static final int LOW_FUEL_WARN_15_TICKS = (MAX_COAL_TICKS * 15) / 100; // 3600 ticks (15%)
    public static final int LOW_FUEL_WARN_5_TICKS = (MAX_COAL_TICKS * 5) / 100;   // 1200 ticks (5%)

    public static double metersPerSecToKmh(double speed) {
        return Math.abs(speed) * 3.6;
    }

    public static int throttleToBlockStep(int throttle) {
        return Math.max(0, Math.min(5, throttle - MIN_THROTTLE));
    }

    /**
     * Checks whether a local position relative to the train's blueprint origin (originX, baseY, originZ)
     * lies inside the enclosed heated interior of any of the 4 wagons (or their enclosed gangways).
     */
    public static boolean isLocalPosInsideWagons(double lx, double ly, double lz) {
        if(!Double.isFinite(lx)||!Double.isFinite(ly)||!Double.isFinite(lz))return false;
        // Above floor top (dy=1.9) and beneath ceiling (dy=5.15); allow slight lower tolerance while crouching/standing
        if (ly < 1.5 || ly > 5.25) {
            return false;
        }
        // Outside total enclosed length (rear balcony is z=-27..-26, boiler nose is z=+26..+30)
        if (lz < -24.85 || lz > 25.15) {
            return false;
        }

        // Narrower horizontal check at the 3 enclosed accordion gangway bridges
        boolean inGangway = isLocalZInGangway(lz);
        double halfWidth = inGangway ? 1.85 : 2.85;
        return Math.abs(lx - 0.5) <= halfWidth;
    }

    /**
     * Returns true when local Z falls inside one of the 3 inter-car accordion gangway tambours.
     */
    public static boolean isLocalZInGangway(double lz) {
        return (lz > -14.85 && lz < -12.15)
                || (lz > -0.85 && lz < 1.85)
                || (lz > 14.15 && lz < 16.85);
    }

    /**
     * Returns true when local coordinates lie inside one of the 3 enclosed gangways between wagons.
     */
    public static boolean isLocalPosInGangway(double lx, double ly, double lz) {
        return ly >= 1.3 && ly <= 5.4 && isLocalZInGangway(lz) && Math.abs(lx - 0.5) <= 2.25;
    }

    /**
     * Returns true when local coordinates lie on the open snowy rear observation balcony (Wagon 4).
     */
    public static boolean isLocalPosOnRearBalcony(double lx, double ly, double lz) {
        return ly >= 1.2 && ly <= 5.6 && lz >= -27.5 && lz <= -24.85 && Math.abs(lx - 0.5) <= 3.3;
    }

    /**
     * Distance along Z to the nearest inter-car gangway tambour edge (0 when inside a gangway).
     */
    public static double distanceToNearestGangwayZ(double lz) {
        double d1 = intervalDist(lz, -14.85, -12.15);
        double d2 = intervalDist(lz, -0.85, 1.85);
        double d3 = intervalDist(lz, 14.15, 16.85);
        return Math.min(d1, Math.min(d2, d3));
    }

    private static double intervalDist(double v, double lo, double hi) {
        if (v < lo) return lo - v;
        if (v > hi) return v - hi;
        return 0.0;
    }
}
