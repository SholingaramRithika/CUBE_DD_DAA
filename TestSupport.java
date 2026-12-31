package com.cubeverse.solver;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/** Independent helpers for the solver tests. The BFS here is a separate implementation used as the reference. */
final class TestSupport {

    private TestSupport() {
    }

    static SearchContext ctx(long maxStates, long maxMillis, int maxDepth) {
        return new SearchContext(new SearchLimits(maxStates, maxMillis, maxDepth), new AtomicBoolean(false));
    }

    static SearchContext ctx() {
        return ctx(2_000_000L, 30_000L, 30);
    }

    /** Exact remaining distance from s to a solved state, or -1 if none within maxDepth. */
    static int bfsDistance(GameState s, int maxDepth) {
        if (GameEngine.isSolved(s)) return 0;
        Map<GameState, Integer> dist = new HashMap<>();
        Deque<GameState> q = new ArrayDeque<>();
        dist.put(s, 0);
        q.add(s);
        while (!q.isEmpty()) {
            GameState cur = q.poll();
            int d = dist.get(cur);
            if (d >= maxDepth) continue;
            for (Direction dir : Direction.values()) {
                Optional<GameState> next = GameEngine.move(cur, dir);
                if (next.isEmpty() || dist.containsKey(next.get())) continue;
                if (GameEngine.isSolved(next.get())) return d + 1;
                dist.put(next.get(), d + 1);
                q.add(next.get());
            }
        }
        return -1;
    }

    /** n for the depth-limited search space: number of distinct states reachable within maxDepth rolls (independent BFS). */
    static int reachableWithin(GameState start, int maxDepth) {
        Map<GameState, Integer> dist = new HashMap<>();
        Deque<GameState> q = new ArrayDeque<>();
        dist.put(start, 0);
        q.add(start);
        while (!q.isEmpty()) {
            GameState cur = q.poll();
            int d = dist.get(cur);
            if (d >= maxDepth) continue;
            for (Direction dir : Direction.values()) {
                Optional<GameState> next = GameEngine.move(cur, dir);
                if (next.isEmpty() || dist.containsKey(next.get())) continue;
                dist.put(next.get(), d + 1);
                q.add(next.get());
            }
        }
        return dist.size();
    }

    /** Replays a solution string from the start state and reports whether it reaches a solved state. */
    static boolean replaysToSolved(GameState start, String moves) {
        GameState s = start;
        for (char c : moves.toCharArray()) {
            Optional<GameState> next = GameEngine.move(s, Direction.parse(String.valueOf(c)));
            if (next.isEmpty()) return false;
            s = next.get();
        }
        return GameEngine.isSolved(s);
    }
}
