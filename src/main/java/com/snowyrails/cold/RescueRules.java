package com.snowyrails.cold;

import com.snowyrails.train.ShipInteractionReach;
import net.minecraft.world.phys.Vec3;

/** Pure guards shared by heartbeat acquisition and ongoing rescue validation. */
public final class RescueRules {
    private RescueRules() {}

    public static boolean recentInput(long now, long lastInput) {
        // Game time is nonnegative. Reject future timestamps and subtraction overflow.
        return lastInput >= 0 && now >= lastInput
                && now - lastInput <= ColdConstants.REVIVE_INPUT_TIMEOUT_TICKS;
    }

    public static boolean withinReach(Vec3 rescuer, Vec3 downed) {
        return ShipInteractionReach.within(rescuer, downed,
                ColdConstants.REVIVE_REACH_BLOCKS * ColdConstants.REVIVE_REACH_BLOCKS);
    }
}
