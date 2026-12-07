package com.snowyrails.progression;

/**
 * Linear shared co-op progression stages across the Snowy Rails campaign:
 * 0: Start (Station 1 open, Tier 2 armor craftable)
 * 1: Full Tier 2 set acquired -> Station 2 & Tier 3 crafting unlocked
 * 2: Full Tier 3 set acquired -> Station 3 & Tier 4 crafting unlocked
 * 3: Full Tier 4 set acquired -> Path to Finale / Survivors unlocked (Yeti boss in Stage 7)
 */
public enum ProgressionStage {
    STATION_1(0, "progression.snowyrails.stage.0", "progression.snowyrails.goal.0"),
    STATION_2(1, "progression.snowyrails.stage.1", "progression.snowyrails.goal.1"),
    STATION_3(2, "progression.snowyrails.stage.2", "progression.snowyrails.goal.2"),
    FINALE(3, "progression.snowyrails.stage.3", "progression.snowyrails.goal.3");

    private final int level;
    private final String titleKey;
    private final String goalKey;

    ProgressionStage(int level, String titleKey, String goalKey) {
        this.level = level;
        this.titleKey = titleKey;
        this.goalKey = goalKey;
    }

    public int getLevel() {
        return level;
    }

    public String getTitleKey() {
        return titleKey;
    }

    public String getGoalKey() {
        return goalKey;
    }

    public boolean isStationUnlocked(int stationNumber) {
        return switch (stationNumber) {
            case 1 -> true;
            case 2 -> level >= 1;
            case 3 -> level >= 2;
            case 4 -> level >= 3; // Finale / Survivors
            default -> false;
        };
    }

    public boolean isFinaleUnlocked() {
        return level >= 3;
    }

    public static ProgressionStage byLevel(int level) {
        for (ProgressionStage s : values()) {
            if (s.level == level) {
                return s;
            }
        }
        return level >= 3 ? FINALE : STATION_1;
    }
}
