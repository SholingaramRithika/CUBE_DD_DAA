package com.cubeverse.solver;

/**
 * Execution limits applied identically to every solver in a comparison.
 *
 * maxStates : stop after this many state generations (the unit of work that dominates cost).
 * maxMillis : wall-clock budget.
 * maxDepth  : longest move sequence the search will consider.
 */
public record SearchLimits(long maxStates, long maxMillis, int maxDepth) {

    public static final long MAX_STATES_CEILING = 2_000_000L;
    public static final long MAX_MILLIS_CEILING = 60_000L;
    public static final int MAX_DEPTH_CEILING = 40;
    public static final SearchLimits DEFAULT = new SearchLimits(200_000L, 10_000L, 30);

    public SearchLimits {
        if (maxStates < 1 || maxStates > MAX_STATES_CEILING) {
            throw new IllegalArgumentException("maxStates must be between 1 and " + MAX_STATES_CEILING);
        }
        if (maxMillis < 1 || maxMillis > MAX_MILLIS_CEILING) {
            throw new IllegalArgumentException("maxMillis must be between 1 and " + MAX_MILLIS_CEILING);
        }
        if (maxDepth < 1 || maxDepth > MAX_DEPTH_CEILING) {
            throw new IllegalArgumentException("maxDepth must be between 1 and " + MAX_DEPTH_CEILING);
        }
    }
}
