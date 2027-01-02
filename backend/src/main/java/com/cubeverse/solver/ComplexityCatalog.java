package com.cubeverse.solver;

import java.util.List;
import java.util.Map;

/**
 * Detailed, faculty-facing complexity analysis for each algorithm. Served by the API and displayed in the Lab.
 *
 * Notation (used consistently in every text here):
 *   n = number of distinct states reachable from the start within the depth limit D (vertices of the search graph).
 *   N = number of search-tree nodes the algorithm actually creates (one per generated child, including rejected ones).
 *       N is the tree size, not the number of distinct states. Without a visited table, N can grow like 4^D.
 *   b = branching factor. Every CUBEVERSE state has at most b = 4 legal rolls.
 *   d = maximum search depth, which is the D limit of the run.
 *   B = number of board cells. Copying, hashing or comparing one state costs O(B); B is fixed per puzzle.
 *
 * Each claim here is checked by ComplexityClaimsTest against real executions of the Java solvers.
 */
public final class ComplexityCatalog {

    public record Detail(
            String notation,
            String timeFormula,
            List<String> timeSteps,
            String bestCase,
            String averageCase,
            String worstCase,
            String spaceFormula,
            List<String> spaceSteps,
            String example,
            List<String> optimizations) {
    }

    private static final String NOTATION =
            "n = distinct reachable states within the depth limit D. N = search-tree nodes created (N ≥ n in general). "
            + "b = branching factor (at most 4). d = search depth limit D. B = board cells (a constant for one puzzle).";

    private static final Map<String, Detail> DETAILS = Map.of(
        "backtracking", new Detail(
            NOTATION,
            "O(n · min(D, n))  ⊆  O(n²)      in tree terms: O(N), with N ≤ 4 · n · (min(D, n) + 1)",
            List.of(
                "1. Each expansion tries the four rolls N, S, W, E. Each roll builds one child state in O(B).",
                "2. Each child is checked against the current path set (cycle check) and the explored table (transposition check). Each check is one hash lookup, O(B).",
                "3. A state is expanded again only when it is reached by a strictly shorter path, so its recorded depth falls each time.",
                "4. Every DFS path is simple (no state repeats), so every depth lies in 0 … min(D, n−1). A state is therefore expanded at most min(D, n−1)+1 times.",
                "5. Total expansions ≤ n · (min(D, n−1) + 1). Generated children ≤ 4 × expansions. Total work O(n · min(D, n) · B), which is O(n · min(D, n)) for fixed B.",
                "6. Without the explored table the tree could have up to (4^(d+1) − 1)/3 = O(b^d) nodes. That exponential term is the one the table removes."),
            "Best case O(L): the first moves tried reach a goal, so the search follows one path of length L and stops.",
            "Not given in closed form: it depends on move order and on where the goals lie. It is never worse than the worst case.",
            "O(n · min(D, n)), at most O(n²). Measured runs were far below this bound (see Experimental performance).",
            "O(n)",
            List.of(
                "1. Recursion stack: one frame per depth on the current path, at most min(D, n−1)+1 frames, each O(1) → O(min(D, n)).",
                "2. Current search path: the list of rolls and node ids for the path, at most min(D, n) entries → O(min(D, n)).",
                "3. Path set (cycle check): one state per frame on the path, each O(B) → O(B · min(D, n)).",
                "4. Explored table (transposition check): one entry per distinct visited state, each O(B) → O(B · n). This term dominates.",
                "5. Total auxiliary space O(B · n + min(D, n)) = O(n) for fixed B.",
                "6. The execution trace is extra instrumentation, not part of the algorithm. It is capped at 20,000 events and 5,000 nodes."),
            "Start state S. Roll A and B are both one move away, and C is reachable from both A and B. DFS goes S → A → C. C is expanded at depth 2 and has no successor to explore. It backtracks to S and tries B. Rolling B → C would give depth 2 again. C is already in the explored table at depth 2, so the child is rejected. The search generated 4 children and expanded 3 states.",
            List.of(
                "Cycle check: a child already on the current path is rejected (no infinite loops).",
                "Explored table: a state already explored at the same or a shallower depth is rejected, so it is not re-searched.",
                "Depth limit D: branches deeper than D are cut.",
                "Limits: search stops at the state, time or depth budget and reports LIMIT_REACHED honestly.")),
        "branch-and-bound", new Detail(
            NOTATION,
            "O(n · min(D, n))  ⊆  O(n²)  (same as Backtracking). In tree terms: O(N).",
            List.of(
                "1. g = number of rolls taken so far (unit cost per roll). h = Heuristic.lowerBound, which never overestimates the remaining rolls. It is computed for each child at O(B) cost.",
                "2. f = g + h is a lower bound on the total length of any solution through that child.",
                "3. A child with f ≥ incumbent cannot beat the best solution found so far, so it is pruned. A child reached again with g no smaller than before is pruned (dominance).",
                "4. Each state is expanded only when reached with a strictly smaller g. As in Backtracking, that gives at most min(D, n−1)+1 expansions per state.",
                "5. Total expansions ≤ n · (min(D, n−1) + 1), so time is O(n · min(D, n) · B) in the worst case. Pruning removes work from this count but does not lower the bound: the bound may prune nothing.",
                "6. The tree in terms of N is still exponential in the worst case, N ≤ (4^(d+1) − 1)/3 = O(b^d)."),
            "Best case O(L*): the first path found is already optimal (length L*) and every other child is pruned at once.",
            "Not given in closed form: depends on how tight the lower bound is on each puzzle. Tighter bounds prune more.",
            "O(n · min(D, n)), at most O(n²). Same worst case as Backtracking, even though pruning can make practice much faster.",
            "O(n)",
            List.of(
                "1. Search stack: one frame per depth on the current path, at most min(D, n−1)+1 frames → O(min(D, n)).",
                "2. Current path: the rolls and node ids so far, at most min(D, n) entries → O(min(D, n)).",
                "3. Dominance table: the best g seen for each distinct state, one entry per state, each O(B) → O(B · n). This term dominates.",
                "4. Incumbent: a copy of the best complete path found, at most min(D, n) entries → O(min(D, n)). It is replaced, never accumulated.",
                "5. Total auxiliary space O(B · n + min(D, n)) = O(n) for fixed B.",
                "6. The execution trace is stored separately and is capped (20,000 events, 5,000 nodes). It is not part of the algorithm's space."),
            "Start state S, with an incumbent of length 3 already found. A node reached with g = 2 and h = 2 has f = 4. Since 4 ≥ 3, no completion through it can be shorter than the incumbent, so it is pruned with the reason 'f = 4 is not below the incumbent 3'. The search does not expand it, and the subtree below it is never generated.",
            List.of(
                "Admissible bound: h = max(blue tiles left, Manhattan distance to the nearest blue tile when the cube holds no blue face). Each roll changes the blue count by at most one, and the first pickup needs the cube to reach a blue tile. Neither part overestimates.",
                "Children sorted by f = g + h, so promising branches are explored first and the incumbent improves early.",
                "Bound pruning (f ≥ incumbent) and dominance pruning (state already reached with g no larger).",
                "Optimality is claimed only when the search finishes within its limits, because the bound is admissible.")),
        "bfs", new Detail(
            NOTATION,
            "O(n + |E|) with |E| ≤ 4n, so O(n). Each state costs O(B) to hash and copy, giving O(B · n) in bit operations.",
            List.of(
                "1. Each distinct state is added to the visited map and the queue exactly once. A hash lookup at generation time rejects any state already seen.",
                "2. Each state is dequeued and expanded at most once, so expansions ≤ n.",
                "3. Each expansion examines at most four legal rolls, so the transitions examined |E| ≤ 4n.",
                "4. Total work is O(n + |E|). Because |E| ≤ 4n, this is O(n).",
                "5. Compared with the DFS methods, BFS never re-expands a state, so its expansion count is exactly the number of visited states when the search runs to completion."),
            "Best case: the goal is at distance k, so only states at distance below k are expanded, which is O(n_{<k}) with n_{<k} ≤ n.",
            "Not given in closed form: depends on the shape of the reachable graph and on the solution distance.",
            "O(n): O(|V| + |E|) with |E| ≤ 4n. This is the same order as the DFS methods' best case, and BFS never repeats work.",
            "O(n)",
            List.of(
                "1. Visited map (state → node id and parent link): one entry per distinct state, each O(B) → O(B · n).",
                "2. Queue: holds states waiting to be expanded. Its peak is at most n → O(B · n) in the worst case.",
                "3. Parent links are stored in the visited map, not separately, so they add no extra term.",
                "4. Total auxiliary space O(B · n) = O(n) for fixed B. The peak queue length is measured and reported."),
            "Start state S. Level 1 holds A and B. Level 2 holds C, reached from A. BFS dequeues S and enqueues A and B (queue peak 2). It dequeues A and enqueues C. C is new, so it is enqueued. B's roll to C is rejected because C is already visited. Four states are visited, four are expanded in order, and the goal at level 2 is found on dequeue.",
            List.of(
                "Visited check at generation time: states are never enqueued twice, so the queue never holds duplicates.",
                "Early exit: the search stops at the first goal dequeued, which is a shortest solution.",
                "Depth limit D: states at depth D are not expanded.",
                "Parent links reconstruct the solution path without storing full paths per state."))
    );

    private ComplexityCatalog() {
    }

    /** Returns the analysis for an algorithm id, or null if none is registered. */
    public static Detail forAlgorithm(String id) {
        return DETAILS.get(id);
    }
}
