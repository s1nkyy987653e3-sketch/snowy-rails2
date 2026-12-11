package com.snowyrails.cold;

public enum CozyReason {
    NONE((byte) 0, "none"),
    INDOORS((byte) 1, "indoors"),
    HEAT_SOURCE((byte) 2, "heat_source"),
    TRAIN_AURA((byte) 3, "train_aura"),
    STATION_SHELTER((byte) 4, "station"),
    MANSION_COOLING((byte) 5, "mansion_cooling"),
    TRAIN_COOLING((byte)6,"train_cooling");

    private final byte id;
    private final String translationSuffix;

    CozyReason(byte id, String translationSuffix) {
        this.id = id;
        this.translationSuffix = translationSuffix;
    }

    public byte getId() {
        return id;
    }

    public String getTranslationKey() {
        return "status.snowyrails.cozy_reason." + translationSuffix;
    }

    public static CozyReason byId(byte id) {
        for (CozyReason reason : values()) {
            if (reason.id == id) {
                return reason;
            }
        }
        return NONE;
    }
}
