package com.cubeverse.solver;

import com.cubeverse.engine.GameState;
import java.util.ArrayList;
import java.util.List;

/**
 * Collects the search tree, the event timeline and the counters. Every solver writes through this class,
 * so the UI can only show what the search actually did.
 *
 * Counters are always exact. The stored tree and event list are capped to keep memory bounded;
 * when a cap is reached the truncation flags are set and reported to the client.
 */
public final class TraceRecorder {

    private final int maxEvents;
    private final int maxNodes;
    private final List<SearchNode> nodes = new ArrayList<>();
    private final List<TraceEvent> events = new ArrayList<>();
    private boolean eventsTruncated;
    private boolean nodesTruncated;
    private int nextNodeId;

    /** States produced by legal moves (each legal child counts once). */
    long generated;
    /** States whose successors were examined. */
    long expanded;
    /** Candidates discarded by a bound or a dominance test. */
    long pruned;
    /** Duplicate or already-explored states rejected by a visited check. */
    long duplicates;
    /** Transition evaluations (one per legal child examined in a recurrence). */
    long transitions;
    long cacheHits;
    long cacheMisses;
    long backtracks;
    /** Largest number of simultaneously held frontier items: DFS stack frames (path length + 1) or BFS queue entries. */
    long peakFrontier;

    public TraceRecorder(int maxEvents, int maxNodes) {
        this.maxEvents = maxEvents;
        this.maxNodes = maxNodes;
    }

    /** Creates a node and returns its id. Solvers must call event(...) for every node they create. */
    public int newNode(int parentId, int depth, String move, GameState s, int g, Integer h) {
        int id = nextNodeId++;
        if (nodes.size() < maxNodes) {
            nodes.add(SearchNode.of(id, parentId, depth, move, s, g, h));
        } else {
            nodesTruncated = true;
        }
        return id;
    }

    public void event(EventType type, int nodeId, NodeStatus status, int g, Integer h, Integer bound, String message) {
        if (events.size() < maxEvents) {
            events.add(new TraceEvent(events.size() + 1, type, nodeId, status, g, h, bound, message));
        } else {
            eventsTruncated = true;
        }
    }

    public List<SearchNode> nodes() { return List.copyOf(nodes); }
    public List<TraceEvent> events() { return List.copyOf(events); }
    public boolean eventsTruncated() { return eventsTruncated; }
    public boolean nodesTruncated() { return nodesTruncated; }
    public int nodeCount() { return nextNodeId; }
    public long generated() { return generated; }
    public long expanded() { return expanded; }
    public long pruned() { return pruned; }
    public long duplicates() { return duplicates; }
    public long transitions() { return transitions; }
    public long cacheHits() { return cacheHits; }
    public long cacheMisses() { return cacheMisses; }
    public long backtracks() { return backtracks; }
    public long peakFrontier() { return peakFrontier; }
    public void notePeak(long size) { if (size > peakFrontier) peakFrontier = size; }
}
