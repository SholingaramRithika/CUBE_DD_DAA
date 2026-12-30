package com.cubeverse.solver;

/**
 * One recorded step of a search. step is 1-based and strictly increasing.
 * bound is the bound or incumbent used at this step, where the algorithm has one; otherwise null.
 */
public record TraceEvent(int step, EventType type, int nodeId, NodeStatus status,
                         int g, Integer h, Integer bound, String message) {
}
