package com.cubeverse.solver;

import com.cubeverse.engine.GameState;
import java.util.List;

/**
 * Result of one solver execution. Everything here comes from the search itself.
 *
 * memoryEstimateBytes is a modelled figure: stored states multiplied by an assumed per-state cost.
 * heapDeltaBytes is a measured JVM heap difference, which is noisy because the garbage collector runs
 * independently, so it is reported only as a secondary indication.
 */
public record SolverResult(
        String algorithmId,
        String algorithmName,
        Status status,
        String solutionMoves,
        int solutionLength,
        boolean provenOptimal,
        String stopReason,
        long generated,
        long expanded,
        long visited,
        long pruned,
        long duplicates,
        long transitions,
        long cacheHits,
        long cacheMisses,
        long backtracks,
        long peakFrontier,
        long executionNanos,
        long memoryEstimateBytes,
        long heapDeltaBytes,
        List<TraceEvent> events,
        boolean eventsTruncated,
        List<SearchNode> nodes,
        boolean nodesTruncated,
        List<Integer> solutionNodeIds,
        List<GameState> solutionStates) {

    public enum Status { SOLVED, NO_SOLUTION_WITHIN_DEPTH, LIMIT_REACHED, CANCELLED }
}
