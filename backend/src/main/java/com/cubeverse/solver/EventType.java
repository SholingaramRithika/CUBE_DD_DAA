package com.cubeverse.solver;

public enum EventType {
    GENERATE,
    SELECT,
    EXPAND,
    GOAL,
    DEAD_END,
    BACKTRACK,
    PRUNE,
    BOUND_UPDATE,
    REJECT_VISITED,
    CACHE_HIT,
    CACHE_MISS,
    MEMO_STORE,
    STOP
}
