package com.cubeverse.solver;

import static com.cubeverse.solver.EventType.*;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Review 1: Backtracking.
 *
 * Recursive depth-first exploration of the state space. Each node tries the four rolls in the fixed order
 * N, S, W, E. A branch is abandoned (backtracked) when it is a dead end, meaning it either hits the depth
 * limit or every child fails. A state is rejected if it lies on the current path (a cycle), or if it was
 * already explored at the same or a shallower depth (a transposition). The search stops at the first goal.
 *
 * It uses no bound and no ranking, so the solution it returns is not necessarily the shortest.
 */
public final class BacktrackingSolver implements Solver {

    static final AlgorithmInfo INFO = new AlgorithmInfo(
            "backtracking", "Backtracking", "Review 1",
            "Recursive depth-first search with path and transposition checks, a depth limit and backtracking",
            "O(L): the first moves tried lead straight to a goal, so the search follows one path of length L",
            "Not derived in closed form: depends on move order and where goals lie. Never worse than the worst case.",
            "O(n · min(D, n)), which is at most O(n²)",
            "O(n): the table of explored states plus a path of at most n−1 states",
            "Not optimal: returns the first solution found in the fixed move order N, S, W, E",
            "Depth-first search that abandons a branch as soon as it cannot reach a goal within the depth limit.",
            "O(n · min(D, n))  ⊆  O(n²)",
            "O(n)",
            "Backtracking tries one roll, then another, going deeper until it is stuck. It then undoes the last roll and tries the next option. It remembers every state it has seen, so a state is explored again only when it is reached by a shorter path. Running time grows with the number of expansions, and the table bounds how many times any one state can be expanded.",
            "Each expansion tries up to four rolls, so it creates at most four children. Each child costs constant work plus O(B) for hashing.\n\nA state is expanded again only when it is reached by a strictly shorter path, so its recorded depth falls each time. Every DFS path is simple (it never repeats a state), so its depth is at most min(D, n−1). A state can therefore be expanded at most min(D, n−1)+1 times.\n\nTotal expansions ≤ n · (min(D, n−1) + 1), so time is O(n · min(D, n)). Without the table, the search tree could have up to 4^D nodes. The table is what makes the bound depend on n instead of on 4^D.");

    @Override
    public AlgorithmInfo info() {
        return INFO;
    }

    @Override
    public SolverResult solve(PuzzleDefinition puzzle, SearchContext ctx) {
        long start = System.nanoTime();
        long heapBefore = SolverSupport.heapUsed();
        Run run = new Run(ctx);
        GameState root = puzzle.initialState();
        int rootId = ctx.recorder().newNode(-1, 0, null, root, 0, null);
        ctx.recorder().event(GENERATE, rootId, NodeStatus.ROOT, 0, null, null, "Root: the initial puzzle state");
        ctx.recorder().notePeak(1);
        run.bestDepth.put(root, 0);
        run.onPath.add(root);
        run.pathIds.add(rootId);

        boolean found = run.dfs(root, rootId, 0);
        List<Direction> path = found ? new ArrayList<>(run.moves) : null;
        List<Integer> ids = found ? new ArrayList<>(run.pathIds) : null;
        return SolverSupport.finish(INFO, puzzle, ctx, path, ids, false,
                run.bestDepth.size(), start, heapBefore);
    }

    private static final class Run {
        final SearchContext ctx;
        final TraceRecorder rec;
        final Map<GameState, Integer> bestDepth = new HashMap<>();
        final Set<GameState> onPath = new HashSet<>();
        final List<Direction> moves = new ArrayList<>();
        final List<Integer> pathIds = new ArrayList<>();

        Run(SearchContext ctx) {
            this.ctx = ctx;
            this.rec = ctx.recorder();
        }

        boolean dfs(GameState s, int id, int depth) {
            if (ctx.shouldStop()) return false;
            rec.expanded++;
            rec.event(EXPAND, id, NodeStatus.ACTIVE, depth, null, null,
                    "Expand node at depth " + depth + ": trying rolls in order N, S, W, E");

            if (GameEngine.isSolved(s)) {
                rec.event(GOAL, id, NodeStatus.GOAL, depth, null, null,
                        "Goal at depth " + depth + ": every blue square is on the cube");
                return true;
            }
            if (depth >= ctx.maxDepth()) {
                rec.event(DEAD_END, id, NodeStatus.DEAD_END, depth, null, null,
                        "Depth limit " + ctx.maxDepth() + " reached: this branch cannot be extended, so backtrack");
                return false;
            }

            for (Direction d : Direction.values()) {
                Optional<GameState> next = GameEngine.move(s, d);
                if (next.isEmpty()) continue; // edge of the board: no state is generated
                GameState child = next.get();
                rec.generated++;
                int cid = rec.newNode(id, depth + 1, d.name(), child, depth + 1, null);

                if (onPath.contains(child)) {
                    rec.duplicates++;
                    rec.event(REJECT_VISITED, cid, NodeStatus.REJECTED, depth + 1, null, null,
                            "Rejected: roll " + d + " returns to a state already on the current path");
                    continue;
                }
                Integer seen = bestDepth.get(child);
                if (seen != null && seen <= depth + 1) {
                    rec.duplicates++;
                    rec.event(REJECT_VISITED, cid, NodeStatus.REJECTED, depth + 1, null, null,
                            "Rejected: this state was already explored at depth " + seen);
                    continue;
                }

                rec.event(GENERATE, cid, NodeStatus.GENERATED, depth + 1, null, null,
                        "Generated by roll " + d + " (depth " + (depth + 1) + ")");
                bestDepth.put(child, depth + 1);
                onPath.add(child);
                moves.add(d);
                pathIds.add(cid);
                rec.notePeak(moves.size() + 1);

                if (dfs(child, cid, depth + 1)) {
                    return true;
                }

                onPath.remove(child);
                moves.remove(moves.size() - 1);
                pathIds.remove(pathIds.size() - 1);
                rec.backtracks++;
                rec.event(BACKTRACK, id, NodeStatus.ACTIVE, depth, null, null,
                        "Backtrack to node " + id + " after roll " + d + " failed");
                if (ctx.shouldStop()) return false;
            }
            rec.event(DEAD_END, id, NodeStatus.DEAD_END, depth, null, null,
                    "Dead end: no roll from this state leads to a goal within the limits");
            return false;
        }
    }
}
