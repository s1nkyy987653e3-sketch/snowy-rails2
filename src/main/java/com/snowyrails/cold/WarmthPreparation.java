package com.snowyrails.cold;

/** Read-only excursion facts, not a route survival prediction or a new cold simulation. */
public final class WarmthPreparation {
    private WarmthPreparation() {}
    public enum State { INACTIVE, DOWN, COLD, WARMING, FULL }
    public record Plan(int currentTicks, int maxTicks, int recoveryTicks, State state,
                       CozyReason reason, int coolingTicks) {
        public boolean coolingMayEndBeforeFull() {
            return (reason==CozyReason.MANSION_COOLING||reason==CozyReason.TRAIN_COOLING)
                    && coolingTicks<recoveryTicks;
        }
    }
    public static Plan plan(int current, int max, boolean active, boolean down, CozyReason reason, int cooling) {
        max=Math.max(1,max);current=Math.max(0,Math.min(current,max));
        reason=reason==null?CozyReason.NONE:reason;
        int needed=(int)(((long)max-current+ColdConstants.COZY_WARMUP_TICKS_PER_TICK-1)
                /ColdConstants.COZY_WARMUP_TICKS_PER_TICK);
        State state=!active?State.INACTIVE:down?State.DOWN:reason==CozyReason.NONE?State.COLD
                :current==max?State.FULL:State.WARMING;
        boolean residual=reason==CozyReason.MANSION_COOLING||reason==CozyReason.TRAIN_COOLING;
        return new Plan(current,max,needed,state,reason,residual?Math.max(0,Math.min(cooling,60*20)):0);
    }
}
