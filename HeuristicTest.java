package com.cubeverse.solver;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Branch and Bound is only correct if the bound never overestimates.
 * Checked against an exact BFS distance on states along the solutions and on random walks from them.
 */
class HeuristicTest {

    @Test
    void lowerBoundNeverExceedsTrueRemainingDistanceOnSolutionPaths() {
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            if (p.parMoves() > 12) continue;
            var path = p.solutionStates();
            for (GameState s : path) {
                int truth = TestSupport.bfsDistance(s, 30);
                assertTrue(Heuristic.lowerBound(s) <= truth,
                        p.id() + ": bound " + Heuristic.lowerBound(s) + " exceeds true distance " + truth);
            }
        }
    }

    @Test
    void lowerBoundNeverExceedsTrueDistanceOnRandomWalks() {
        Random rnd = new Random(2026);
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            if (p.parMoves() > 9) continue;
            GameState s = p.initialState();
            for (int step = 0; step < 60; step++) {
                Direction d = Direction.values()[rnd.nextInt(4)];
                var next = GameEngine.move(s, d);
                if (next.isEmpty()) continue;
                s = next.get();
                if (GameEngine.isSolved(s)) break;
                int truth = TestSupport.bfsDistance(s, 14);
                if (truth < 0) continue; // beyond the search horizon: nothing to compare against
                assertTrue(Heuristic.lowerBound(s) <= truth,
                        p.id() + " random walk step " + step + ": bound " + Heuristic.lowerBound(s) + " > " + truth);
            }
        }
    }

    @Test
    void boundIsZeroExactlyWhenSolved() {
        PuzzleDefinition p = PuzzleLibrary.find("easy-1").orElseThrow();
        assertTrue(Heuristic.lowerBound(p.initialState()) > 0);
        assertTrue(Heuristic.lowerBound(p.solutionStates().get(p.parMoves())) == 0);
    }
}
