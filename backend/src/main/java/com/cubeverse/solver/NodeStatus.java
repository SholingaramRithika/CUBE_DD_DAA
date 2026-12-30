package com.cubeverse.solver;

/** Status of a search-tree node at the moment an event is recorded. */
public enum NodeStatus {
    ROOT,
    GENERATED,
    ACTIVE,
    EXPANDED,
    GOAL,
    DEAD_END,
    PRUNED,
    REJECTED,
    SOLUTION
}
