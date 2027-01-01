package com.cubeverse.solver;

import static com.cubeverse.solver.EventType.*;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Baseline: breadth-first search over the state graph.
 *
 * Expands states in order of depth, with a visited set, so the first goal dequeued is at minimum depth.
 * Because every roll has unit cost, this shortest path is optimal. BFS is used as the reference for
 * validating the other solvers, and not as a Review 1 algorithm in its own right.
 */
public final class BfsSolver implements Solver {

    static final AlgorithmInfo INFO = new AlgorithmInfo(
            "bfs", "Breadth-First Search (baseline)", "Baseline",
            "Level-order search with a visited set over the state graph; optimal for unit-cost moves",
            "O(n_k): every state within the solution distance k is expanded before the goal is dequeued, where n_k ≤ n",
            "Not derived in closed form: depends on the shape of the reachable graph and the goal distance.",
            "O(n): |E| ≤ 4n, so O(|V| + |E|) = O(n)",
            "O(n): the visited map, the queue and the parent links each hold at most n states",
            "Optimal: the first goal dequeued lies at minimum depth",
            "Explores every state at distance k before any state at distance k+1, so the first goal found is a shortest solution.",
            "O(n + |E|)  with  |E| ≤ 4n,  so  O(n)",
            "O(n)",
            "BFS explores in rings: first every state one roll away, then every state two rolls away, and so on. A visited list makes sure each state is processed once. Each state has at most four neighbours, so the total work is at most a constant times the number of states.",
            "Each distinct state is added to the visited map and the queue exactly once, because a hash lookup rejects any state already seen. Each state is therefore dequeued and expanded at most once.\n\nEach expansion examines at most four legal rolls, so the transitions examined number at most 4n. The total work is O(n + |E|), which is O(n). Each state operation costs O(B) for hashing and copying; for a fixed board this is a constant factor.\n\nBFS stops at the first goal it dequeues, so its real cost can be far below the worst case.");

    @Override
    public AlgorithmInfo info() {
        return INFO;
    }

    private record Entry(GameState state, int depth, int id) {
    }

    @Override
    public SolverResult solve(PuzzleDefinition puzzle, SearchContext ctx) {
        long start = System.nanoTime();
        long heapBefore = SolverSupport.heapUsed();
        TraceRecorder rec = ctx.recorder();

        GameState root = puzzle.initialState();
        int rootId = rec.newNode(-1, 0, null, root, 0, null);
        rec.event(GENERATE, rootId, NodeStatus.ROOT, 0, null, null, "Root: initial state enqueued");

        Map<GameState, SolverSupport.Link> parent = new HashMap<>();
        Map<GameState, Integer> ids = new HashMap<>();
        parent.put(root, null);
        ids.put(root, rootId);

        Deque<Entry> queue = new ArrayDeque<>();
        queue.add(new Entry(root, 0, rootId));
        rec.notePeak(queue.size());
        GameState goal = null;

        while (!queue.isEmpty()) {
            if (ctx.shouldStop()) break;
            Entry e = queue.poll();
            rec.expanded++;
            rec.event(EXPAND, e.id(), NodeStatus.ACTIVE, e.depth(), null, null,
                    "Dequeue node " + e.id() + " at depth " + e.depth());

            if (GameEngine.isSolved(e.state())) {
                goal = e.state();
                rec.event(GOAL, e.id(), NodeStatus.GOAL, e.depth(), null, null,
                        "Goal at depth " + e.depth() + ": the first goal dequeued is a shortest solution");
                break;
            }
            if (e.depth() >= ctx.maxDepth()) {
                rec.event(DEAD_END, e.id(), NodeStatus.DEAD_END, e.depth(), null, null,
                        "Depth limit " + ctx.maxDepth() + " reached: not expanded further");
                continue;
            }

            for (Direction d : Direction.values()) {
                Optional<GameState> next = GameEngine.move(e.state(), d);
                if (next.isEmpty()) continue;
                GameState child = next.get();
                rec.generated++;
                int cid = rec.newNode(e.id(), e.depth() + 1, d.name(), child, e.depth() + 1, null);
                if (ids.containsKey(child)) {
                    rec.duplicates++;
                    rec.event(REJECT_VISITED, cid, NodeStatus.REJECTED, e.depth() + 1, null, null,
                            "Rejected: state already visited at a depth no greater than " + (e.depth() + 1));
                    continue;
                }
                ids.put(child, cid);
                parent.put(child, new SolverSupport.Link(e.state(), d));
                queue.add(new Entry(child, e.depth() + 1, cid));
                rec.notePeak(queue.size());
                rec.event(GENERATE, cid, NodeStatus.GENERATED, e.depth() + 1, null, null,
                        "Generated by roll " + d + " and enqueued");
            }
        }

        List<Direction> path = null;
        List<Integer> pathIds = null;
        if (goal != null) {
            path = SolverSupport.pathTo(parent, goal);
            pathIds = new ArrayList<>();
            GameState cur = goal;
            while (cur != null) {
                pathIds.add(0, ids.get(cur));
                SolverSupport.Link link = parent.get(cur);
                cur = link == null ? null : link.previous();
            }
        }
        // The goal is found at minimum depth, so the result is optimal whenever a goal exists.
        return SolverSupport.finish(INFO, puzzle, ctx, path, pathIds, path != null,
                ids.size(), start, heapBefore);
    }
}
