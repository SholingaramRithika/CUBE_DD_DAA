package com.cubeverse.solver;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Helpers shared by the solvers: path reconstruction, result assembly and memory accounting. */
final class SolverSupport {

    /** Assumed bytes per stored state (GameState object plus its arrays). Used only for the modelled estimate. */
    static final long BYTES_PER_STORED_STATE = 220L;

    /** Predecessor record used to rebuild a path from a parent map. */
    record Link(GameState previous, Direction move) {
    }

    private SolverSupport() {
    }

    static long heapUsed() {
        Runtime r = Runtime.getRuntime();
        return r.totalMemory() - r.freeMemory();
    }

    /** Walks parent links back from the goal and returns the moves in forward order. */
    static List<Direction> pathTo(Map<GameState, Link> parent, GameState goal) {
        List<Direction> moves = new ArrayList<>();
        GameState cur = goal;
        Link link = parent.get(cur);
        while (link != null) {
            moves.add(link.move());
            cur = link.previous();
            link = parent.get(cur);
        }
        Collections.reverse(moves);
        return moves;
    }

    static SolverResult finish(AlgorithmInfo info, PuzzleDefinition puzzle, SearchContext ctx,
                               List<Direction> path, List<Integer> pathIds, boolean provenOptimal,
                               long storedStates, long startNanos, long heapBefore) {
        TraceRecorder rec = ctx.recorder();
        long elapsed = System.nanoTime() - startNanos;
        long heapDelta = heapUsed() - heapBefore;

        String stop = ctx.stopReason();
        if (stop != null) {
            rec.event(EventType.STOP, -1, NodeStatus.ROOT, 0, null, null,
                    "Search stopped: " + stop);
        }

        SolverResult.Status status;
        if (path != null) {
            status = SolverResult.Status.SOLVED;
        } else if (SearchContext.CANCELLED.equals(stop)) {
            status = SolverResult.Status.CANCELLED;
        } else if (stop != null) {
            status = SolverResult.Status.LIMIT_REACHED;
        } else {
            status = SolverResult.Status.NO_SOLUTION_WITHIN_DEPTH;
        }

        List<GameState> states = new ArrayList<>();
        String moves = "";
        if (path != null) {
            GameState s = puzzle.initialState();
            states.add(s);
            StringBuilder sb = new StringBuilder();
            for (Direction d : path) {
                s = GameEngine.move(s, d).orElseThrow();
                states.add(s);
                sb.append(d.letter);
            }
            moves = sb.toString();
        }

        return new SolverResult(
                info.id(), info.name(), status, moves,
                path == null ? -1 : path.size(),
                path != null && provenOptimal,
                stop,
                rec.generated(), rec.expanded(), storedStates, rec.pruned(), rec.duplicates(),
                rec.transitions(), rec.cacheHits(), rec.cacheMisses(), rec.backtracks(), rec.peakFrontier(),
                elapsed,
                storedStates * BYTES_PER_STORED_STATE,
                heapDelta,
                rec.events(), rec.eventsTruncated(),
                rec.nodes(), rec.nodesTruncated(),
                pathIds == null ? List.of() : List.copyOf(pathIds),
                states);
    }
}
