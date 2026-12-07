package com.snowyrails.train;

import net.minecraft.server.level.ServerLevel;

/** Test-only access to the same streamed-track path with custom-preset mode enabled. */
public final class TrackStreamingTestAccess {
    private TrackStreamingTestAccess() { }

    public static void layCustomWorldTrack(ServerLevel level, int bedY, int startZ, int endZ) {
        TrainBuilder.layTrackSegment(level, 0, bedY, startZ, endZ, true, true);
    }
}
