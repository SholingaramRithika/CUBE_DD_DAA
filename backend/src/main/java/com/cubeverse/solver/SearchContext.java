package com.cubeverse.solver;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Per-run budget and cancellation. Solvers call shouldStop() once per expansion.
 * The first reason that fires is kept, so the result reports the true cause.
 */
public final class SearchContext {

    public static final String CANCELLED = "CANCELLED";
    public static final String TIME_LIMIT = "TIME_LIMIT";
    public static final String STATE_LIMIT = "STATE_LIMIT";

    private final SearchLimits limits;
    private final long deadlineNanos;
    private final AtomicBoolean cancelFlag;
    private final TraceRecorder recorder;
    private volatile String stopReason;

    public SearchContext(SearchLimits limits, AtomicBoolean cancelFlag) {
        this.limits = limits;
        this.deadlineNanos = System.nanoTime() + limits.maxMillis() * 1_000_000L;
        this.cancelFlag = cancelFlag;
        this.recorder = new TraceRecorder(20_000, 5_000);
    }

    public boolean shouldStop() {
        if (stopReason != null) return true;
        if (cancelFlag != null && cancelFlag.get()) {
            stopReason = CANCELLED;
        } else if (System.nanoTime() > deadlineNanos) {
            stopReason = TIME_LIMIT;
        } else if (recorder.generated > limits.maxStates()) {
            stopReason = STATE_LIMIT;
        }
        return stopReason != null;
    }

    public String stopReason() { return stopReason; }
    public SearchLimits limits() { return limits; }
    public int maxDepth() { return limits.maxDepth(); }
    public TraceRecorder recorder() { return recorder; }
}
