package com.snowyrails.audio;

/** Monotonic tickets for asynchronous media work; close permanently invalidates all tickets. */
public final class MediaGeneration {
    private long generation;
    private boolean closed;
    public synchronized long next() {
        if (closed) return -1;
        return ++generation;
    }
    public synchronized boolean isCurrent(long ticket) {
        return !closed && ticket > 0 && ticket == generation;
    }
    public synchronized void close() {
        closed = true;
        generation++;
    }
}
