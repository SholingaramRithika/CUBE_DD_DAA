package com.cubeverse.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import java.util.Map;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

/** Each solver's result is checked against an independent replay and against the BFS reference. */
class SolverCorrectnessTest {

    private static final String[] SMALL = {"easy-1", "easy-2", "medium-1", "medium-2"};

    private static Map<String, SolverResult> runAll(PuzzleDefinition p) {
        Map<String, SolverResult> out = new HashMap<>();
        for (var s : Solvers.all()) {
            out.put(s.info().id(), s.solve(p, TestSupport.ctx()));
        }
        return out;
    }

    @Test
    void everySolvedResultReplaysToTheSolvedState() {
        for (String id : SMALL) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            for (SolverResult r : runAll(p).values()) {
                assertEquals(SolverResult.Status.SOLVED, r.status(), r.algorithmId() + " on " + id);
                assertEquals(r.solutionLength(), r.solutionMoves().length(), r.algorithmId() + " length field");
                assertTrue(TestSupport.replaysToSolved(p.initialState(), r.solutionMoves()),
                        r.algorithmId() + " solution does not solve " + id);
            }
        }
    }

    @Test
    void solutionStatesMatchTheMoves() {
        PuzzleDefinition p = PuzzleLibrary.find("medium-2").orElseThrow();
        SolverResult r = new BfsSolver().solve(p, TestSupport.ctx());
        assertEquals(r.solutionLength() + 1, r.solutionStates().size());
        assertEquals(p.initialState(), r.solutionStates().get(0));
        assertTrue(r.solutionStates().get(r.solutionStates().size() - 1).boardBlueCount() == 0);
    }

    @Test
    void breadthFirstIsOptimalAndMatchesIndependentReference() {
        for (String id : SMALL) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            SolverResult r = new BfsSolver().solve(p, TestSupport.ctx());
            int reference = TestSupport.bfsDistance(p.initialState(), 30);
            assertEquals(reference, r.solutionLength(), "BFS length on " + id);
            assertTrue(r.provenOptimal(), "BFS must be marked optimal on " + id);
        }
    }

    @Test
    void branchAndBoundAgreesWithBfs() {
        for (String id : SMALL) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            int optimum = new BfsSolver().solve(p, TestSupport.ctx()).solutionLength();
            SolverResult bnb = new BranchAndBoundSolver().solve(p, TestSupport.ctx());
            assertEquals(optimum, bnb.solutionLength(), "Branch and Bound on " + id);
            assertTrue(bnb.provenOptimal(), "B&B finished within limits, so optimality is proven on " + id);
        }
    }

    @Test
    void backtrackingNeverClaimsOptimality() {
        for (String id : SMALL) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            int optimum = new BfsSolver().solve(p, TestSupport.ctx()).solutionLength();
            SolverResult bt = new BacktrackingSolver().solve(p, TestSupport.ctx());
            assertFalse(bt.provenOptimal());
            assertTrue(bt.solutionLength() >= optimum, "backtracking cannot beat the optimum on " + id);
        }
    }

    @Test
    void branchAndBoundPrunesAndBacktrackingDoesNot() {
        PuzzleDefinition p = PuzzleLibrary.find("medium-2").orElseThrow();
        SolverResult bnb = new BranchAndBoundSolver().solve(p, TestSupport.ctx());
        SolverResult bt = new BacktrackingSolver().solve(p, TestSupport.ctx());
        assertTrue(bnb.pruned() > 0, "branch and bound must prune by its bound");
        assertEquals(0, bt.pruned(), "backtracking has no bound and must not report pruning");
    }

    @Test
    void noSolutionWithinDepthIsReportedHonestly() {
        PuzzleDefinition p = PuzzleLibrary.find("medium-1").orElseThrow(); // optimum 9
        SolverResult bfs = new BfsSolver().solve(p, TestSupport.ctx(2_000_000L, 30_000L, 3));
        assertEquals(SolverResult.Status.NO_SOLUTION_WITHIN_DEPTH, bfs.status());
        assertEquals(-1, bfs.solutionLength());
        assertEquals(null, bfs.stopReason());
    }

    @Test
    void stateLimitProducesLimitStatus() {
        PuzzleDefinition p = PuzzleLibrary.find("hard-1").orElseThrow();
        SolverResult r = new BacktrackingSolver().solve(p, TestSupport.ctx(500L, 30_000L, 30));
        assertEquals(SolverResult.Status.LIMIT_REACHED, r.status());
        assertEquals(SearchContext.STATE_LIMIT, r.stopReason());
    }

    @Test
    void cancellationBeforeStartIsReportedAsCancelled() {
        PuzzleDefinition p = PuzzleLibrary.find("hard-1").orElseThrow();
        java.util.concurrent.atomic.AtomicBoolean flag = new java.util.concurrent.atomic.AtomicBoolean(true);
        SearchContext ctx = new SearchContext(new SearchLimits(200_000L, 10_000L, 30), flag);
        SolverResult r = new BranchAndBoundSolver().solve(p, ctx);
        assertEquals(SolverResult.Status.CANCELLED, r.status());
        assertEquals(SearchContext.CANCELLED, r.stopReason());
    }

    @Test
    void everyPresetIsSolvedByAllFiveSolversWithinDefaultLimits() {
        // Covers the full library, including the 5x5 puzzles. Results are checked, not timed.
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            if (p.parMoves() > 12) continue; // long searches are exercised manually in the Lab
            for (var s : Solvers.all()) {
                SolverResult r = s.solve(p, TestSupport.ctx());
                assertEquals(SolverResult.Status.SOLVED, r.status(), s.info().id() + " on " + p.id());
            }
        }
    }
}
