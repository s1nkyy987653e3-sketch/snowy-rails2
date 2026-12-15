package com.snowyrails.audio;

import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** Reject a resource opened asynchronously after its playback was stopped. */
public final class MediaResourceGate {
    private MediaResourceGate() {}
    public static <T extends AutoCloseable> T accept(T resource, BooleanSupplier current) {
        if (current.getAsBoolean()) return resource;
        CancellationException cancelled = new CancellationException("Media playback already stopped");
        try { resource.close(); } catch (Exception ex) { cancelled.addSuppressed(ex); }
        throw cancelled;
    }
}
