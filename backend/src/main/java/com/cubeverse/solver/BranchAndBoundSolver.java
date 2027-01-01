package com.cubeverse.solver;

import static com.cubeverse.solver.EventType.*;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Review 1: Branch and Bound.
 *
 * Depth-first branch and bound over move sequences. Cost is g, the number of rolls taken so far, so every
 * roll costs 1. The lower bound h is Heuristic.lowerBound, which never overestimates the remaining rolls.
 *
 * Children are ordered by f = g + h so that promising branches are explored first. A child is pruned when
 * f >= incumbent, where the incumbent is the cost of the best complete solution found so far. Pruning is
 * sound because f is a lower bound on any solution through that child. A state reached again with a cost
 * no lower than before is also pruned (dominance). Unlike Backtracking, the search keeps going after a
 * solution is found, which is why it can prove optimality when it finishes within its limits.
 */
public final class BranchAndBoundSolver implements Solver {

    static final AlgorithmInfo INFO = new AlgorithmInfo(
            "branch-and-bound", "Branch and Bound", "Review 1",
            "Depth-first branch and bound with an admissible lower bound, incumbent pruning and bound-ordered children",
            "O(L*): the first path found is optimal (length L*) and every other child is pruned by the bound",
            "Not derived in closed form: depends on how tight the lower bound is on each instance.",
            "O(n · min(D, n)), which is at most O(n²). Same as Backtracking: the bound may prune nothing.",
            "O(n): the dominance table plus a path of at most n−1 states",
            "Optimal when the search completes within its limits, because the lower bound never overestimates",
            "Explores the most promising children first and discards any branch whose optimistic estimate cannot beat the best solution so far.",
            "O(n · min(D, n))  ⊆  O(n²)  (same as Backtracking)",
            "O(n)",
            "Branch and Bound works like Backtracking, but it estimates how far each state is from the goal. It ignores any branch whose best possible finish cannot beat the best complete solution found so far. This often saves a lot of practical time. The worst case is unchanged, because the bound can prune nothing.",
            "Pruning removes a child when f = g + h is at least the incumbent, or when the same state was already reached with a g no larger. Neither rule weakens the proof: each re-expansion still needs a strictly smaller g, so expansions ≤ n · (min(D, n−1) + 1) still holds.\n\nThe lower bound h is computed once per generated child at O(B) cost. That is a constant factor and does not change the n-based bound.\n\nPruning reduces the work actually done on long searches (see Experimental performance). It is an improvement in practice, not a change to the worst case.");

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
        ctx.recorder().event(GENERATE, rootId, NodeStatus.ROOT, 0, Heuristic.lowerBound(root), null,
                "Root: initial state with bound h=" + Heuristic.lowerBound(root));
        ctx.recorder().notePeak(1);
        run.bestG.put(root, 0);
        run.pathIds.add(rootId);

        run.dfs(root, rootId, 0);
        List<Direction> path = run.bestMoves;
        List<Integer> ids = run.bestIds;
        boolean optimal = path != null && ctx.stopReason() == null;
        return SolverSupport.finish(INFO, puzzle, ctx, path, ids, optimal,
                run.bestG.size(), start, heapBefore);
    }

    private record Child(Direction move, GameState state, int id, int g, int h) {
    }

    private static final class Run {
        final SearchContext ctx;
        final TraceRecorder rec;
        final Map<GameState, Integer> bestG = new HashMap<>();
        final List<Direction> moves = new ArrayList<>();
        final List<Integer> pathIds = new ArrayList<>();
        List<Direction> bestMoves;
        List<Integer> bestIds;
        int incumbent = Integer.MAX_VALUE;

        Run(SearchContext ctx) {
            this.ctx = ctx;
            this.rec = ctx.recorder();
        }

        private Integer incumbentOrNull() {
            return incumbent == Integer.MAX_VALUE ? null : incumbent;
        }

        void dfs(GameState s, int id, int g) {
            if (ctx.shouldStop()) return;
            rec.expanded++;
            int h = Heuristic.lowerBound(s);
            rec.event(EXPAND, id, NodeStatus.ACTIVE, g, h, incumbentOrNull(),
                    "Expand: g=" + g + ", bound h=" + h + ", incumbent=" + (incumbentOrNull() == null ? "none" : incumbent));

            if (GameEngine.isSolved(s)) {
                if (g < incumbent) {
                    incumbent = g;
                    bestMoves = new ArrayList<>(moves);
                    bestIds = new ArrayList<>(pathIds);
                    rec.event(GOAL, id, NodeStatus.SOLUTION, g, 0, incumbent,
                            "New incumbent: solution with " + g + " rolls");
                } else {
                    rec.event(GOAL, id, NodeStatus.GOAL, g, 0, incumbent, "Goal reached, not better than the incumbent");
                }
                return;
            }
            if (g >= ctx.maxDepth()) {
                rec.event(DEAD_END, id, NodeStatus.DEAD_END, g, h, incumbentOrNull(),
                        "Depth limit " + ctx.maxDepth() + " reached");
                return;
            }

            List<Child> children = new ArrayList<>();
            for (Direction d : Direction.values()) {
                Optional<GameState> next = GameEngine.move(s, d);
                if (next.isEmpty()) continue;
                GameState child = next.get();
                rec.generated++;
                int cg = g + 1;
                int ch = Heuristic.lowerBound(child);
                int cid = rec.newNode(id, cg, d.name(), child, cg, ch);
                rec.event(GENERATE, cid, NodeStatus.GENERATED, cg, ch, incumbentOrNull(),
                        "Generated by roll " + d + ": f = g + h = " + (cg + ch));
                children.add(new Child(d, child, cid, cg, ch));
            }
            children.sort(Comparator.comparingInt((Child c) -> c.g() + c.h()).thenComparing(c -> c.move().ordinal()));

            for (Child c : children) {
                if (ctx.shouldStop()) return;
                int f = c.g() + c.h();
                if (f >= incumbent) {
                    rec.pruned++;
                    rec.event(PRUNE, c.id(), NodeStatus.PRUNED, c.g(), c.h(), incumbent,
                            "Pruned by bound: f = " + f + " is not below the incumbent " + incumbent);
                    continue;
                }
                Integer seen = bestG.get(c.state());
                if (seen != null && seen <= c.g()) {
                    rec.pruned++;
                    rec.event(PRUNE, c.id(), NodeStatus.PRUNED, c.g(), c.h(), incumbentOrNull(),
                            "Pruned by dominance: this state was already reached with g = " + seen);
                    continue;
                }
                bestG.put(c.state(), c.g());
                moves.add(c.move());
                pathIds.add(c.id());
                rec.notePeak(moves.size() + 1);
                dfs(c.state(), c.id(), c.g());
                moves.remove(moves.size() - 1);
                pathIds.remove(pathIds.size() - 1);
            }
            rec.backtracks++;
            rec.event(BACKTRACK, id, NodeStatus.EXPANDED, g, h, incumbentOrNull(),
                    "All children of node " + id + " processed: backtrack");
        }
    }
}
