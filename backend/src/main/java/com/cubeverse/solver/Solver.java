package com.cubeverse.solver;

import com.cubeverse.puzzles.PuzzleDefinition;

/** Common contract for every algorithm. All solvers run through the same budget and trace machinery. */
public interface Solver {

    AlgorithmInfo info();

    SolverResult solve(PuzzleDefinition puzzle, SearchContext ctx);
}
