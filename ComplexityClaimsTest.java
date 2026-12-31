package com.cubeverse.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import org.junit.jupiter.api.Test;

/**
 * Verifies, on real executions, the facts the complexity analysis relies on.
 *
 * Definitions used throughout:
 *   n = number of distinct states reachable from the start within the depth limit D (the search graph's vertices).
 *   D = the maxDepth search limit (not the grid size).
 *
 * For each puzzle, D is chosen as (optimal length - 1). The search then has no solution within D and runs to
 * exhaustion, so visited equals n exactly and the claims about exhaustive runs can be tested precisely.
 */
class ComplexityClaimsTest {

    /** Depth one below the true optimum, so no solution exists within it and the search is exhaustive. */
    private static int exhaustiveDepth(PuzzleDefinition p) {
        SolverResult opt = new BfsSolver().solve(p, TestSupport.ctx(2_000_000L, 60_000L, 40));
        assertEquals(SolverResult.Status.SOLVED, opt.status(), "reference optimum needed for " + p.id());
        return opt.solutionLength() - 1;
    }

    private static final String[] PUZZLES = {"medium-1", "medium-2"};

    @Test
    void visitedEqualsTheIndependentlyCountedSearchSpace() {
        for (String id : PUZZLES) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            int d = exhaustiveDepth(p);
            int n = TestSupport.reachableWithin(p.initialState(), d);
            for (var solver : Solvers.all()) {
                SolverResult r = solver.solve(p, TestSupport.ctx(2_000_000L, 60_000L, d));
                assertEquals(SolverResult.Status.NO_SOLUTION_WITHIN_DEPTH, r.status(), solver.info().id() + " on " + id);
                assertEquals(n, r.visited(), solver.info().id() + " must visit every state within depth " + d + " on " + id);
            }
        }
    }

    @Test
    void reachableCountIsBoundedByTheFourWayBranchingSum() {
        // Level k holds at most 4^k states, so n <= 1 + 4 + ... + 4^D = (4^(D+1) - 1) / 3.
        PuzzleDefinition p = PuzzleLibrary.find("medium-1").orElseThrow();
        for (int d = 1; d <= 8; d++) {
            long bound = (pow4(d + 1) - 1) / 3;
            assertTrue(TestSupport.reachableWithin(p.initialState(), d) <= bound, "depth " + d);
        }
    }

    private static long pow4(int e) {
        long v = 1;
        for (int i = 0; i < e; i++) v *= 4;
        return v;
    }

    @Test
    void branchingFactorIsAtMostFour() {
        for (String id : PUZZLES) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            SolverResult bfs = new BfsSolver().solve(p, TestSupport.ctx(2_000_000L, 60_000L, exhaustiveDepth(p)));
            assertTrue(bfs.generated() <= 4L * bfs.visited(), "each state has at most four outgoing rolls on " + id);
        }
    }

    @Test
    void bfsDequeuesEachVisitedStateExactlyOnceWhenExhaustive() {
        for (String id : PUZZLES) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            SolverResult r = new BfsSolver().solve(p, TestSupport.ctx(2_000_000L, 60_000L, exhaustiveDepth(p)));
            assertEquals(r.visited(), r.expanded(), "BFS dequeues every visited state once and never re-expands it on " + id);
        }
    }

    @Test
    void depthFirstExpansionsStayWithinTheRepeatBound() {
        // A state is re-expanded only when reached by a strictly shorter path. Those depths lie in
        // [0, min(D, n-1)], because a DFS path never repeats a state. So expansions <= n * (min(D, n-1) + 1).
        for (String id : PUZZLES) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            int d = exhaustiveDepth(p);
            for (var solver : new Solver[]{new BacktrackingSolver(), new BranchAndBoundSolver()}) {
                SolverResult r = solver.solve(p, TestSupport.ctx(2_000_000L, 60_000L, d));
                long n = r.visited();
                long bound = n * (Math.min(d, n - 1) + 1);
                assertTrue(r.expanded() <= bound,
                        solver.info().id() + " on " + id + ": expanded " + r.expanded() + " > bound " + bound);
                assertTrue(r.generated() <= 4L * r.expanded(), solver.info().id() + " generates at most 4 children per expansion");
            }
        }
    }

    @Test
    void depthFirstPathsAreSimpleSoDepthIsAtMostNMinusOne() {
        // Backtracking records a GENERATE event only for children it accepts, so the depth on those events
        // is a stack depth. Any stack holds distinct states, so depth <= n - 1.
        PuzzleDefinition p = PuzzleLibrary.find("easy-2").orElseThrow();
        SolverResult r = new BacktrackingSolver().solve(p, TestSupport.ctx(2_000_000L, 60_000L, 7));
        assertTrue(!r.eventsTruncated());
        int maxAccepted = r.events().stream()
                .filter(e -> e.type() == EventType.GENERATE)
                .mapToInt(TraceEvent::g).max().orElse(0);
        assertTrue(maxAccepted <= r.visited() - 1,
                "accepted depth " + maxAccepted + " exceeds n-1 = " + (r.visited() - 1));
    }

    @Test
    void boundPrunesOnALongSearch() {
        // The bound removes work on a puzzle whose first path is not yet optimal. Pruning is not a worst-case change.
        PuzzleDefinition p = PuzzleLibrary.find("hard-1").orElseThrow();
        SolverResult r = new BranchAndBoundSolver().solve(p, TestSupport.ctx(2_000_000L, 20_000L, 30));
        long n = r.visited();
        assertEquals(SolverResult.Status.SOLVED, r.status());
        assertTrue(r.expanded() <= n * (Math.min(30, n - 1) + 1));
        assertTrue(r.pruned() > 0, "the bound must prune on a puzzle with a long search");
    }

    @Test
    void peakFrontierMatchesTheSpaceAnalysis() {
        // DFS: the stack holds one frame per depth on the path, so its peak is at most min(D, n-1) + 1.
        // BFS: the peak queue length is at most n, since every queued state is a distinct visited state.
        for (String id : PUZZLES) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            int d = exhaustiveDepth(p);
            for (var solver : new Solver[]{new BacktrackingSolver(), new BranchAndBoundSolver()}) {
                SolverResult r = solver.solve(p, TestSupport.ctx(2_000_000L, 60_000L, d));
                long n = r.visited();
                assertTrue(r.peakFrontier() >= 1 && r.peakFrontier() <= Math.min(d, n - 1) + 1,
                        solver.info().id() + " on " + id + ": peak " + r.peakFrontier());
            }
            SolverResult bfs = new BfsSolver().solve(p, TestSupport.ctx(2_000_000L, 60_000L, d));
            assertTrue(bfs.peakFrontier() >= 1 && bfs.peakFrontier() <= bfs.visited(),
                    "BFS queue peak " + bfs.peakFrontier() + " on " + id);
        }
    }

    @Test
    void searchTreeNodeCountIsGeneratedChildrenPlusRoot() {
        // Each generated child creates exactly one tree node, so N = generated + 1. This is the tree size used in the
        // time analysis, and it is what the trace stores (up to its cap).
        PuzzleDefinition p = PuzzleLibrary.find("medium-1").orElseThrow();
        int d = exhaustiveDepth(p);
        for (var solver : Solvers.all()) {
            SolverResult r = solver.solve(p, TestSupport.ctx(2_000_000L, 60_000L, d));
            if (r.nodesTruncated()) continue;
            assertEquals(r.generated() + 1, r.nodes().size(), solver.info().id() + " tree size N = generated + 1");
        }
    }

    @Test
    void everyAlgorithmHasAFacultyAnalysisEntry() {
        for (var solver : Solvers.all()) {
            var d = ComplexityCatalog.forAlgorithm(solver.info().id());
            assertTrue(d != null, solver.info().id() + " has no complexity catalogue entry");
            assertTrue(!d.timeSteps().isEmpty() && !d.spaceSteps().isEmpty() && !d.optimizations().isEmpty(),
                    solver.info().id() + " must explain its time, space and optimisations");
            // The detailed formula must restate the summary bound in n (the leading term), not a different one.
            String leadingTerm = solver.info().timeFormula().split("  ")[0];
            assertTrue(d.timeFormula().startsWith(leadingTerm),
                    solver.info().id() + ": detailed time formula '" + d.timeFormula()
                            + "' does not start with summary term '" + leadingTerm + "'");
        }
    }
}
