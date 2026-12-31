package com.cubeverse.solver;

import com.cubeverse.engine.GameState;

/**
 * Lower bound on the number of rolls still needed to solve a state.
 *
 * Bound 1 (always valid): one roll changes the number of blue tiles on the board by at most one,
 * so at least boardBlueCount rolls are needed.
 *
 * Bound 2 (valid while the cube holds no blue face): the cube can only change the board's blue tiles
 * by entering a blue tile while holding a blue face, or by picking one up. With no blue face held,
 * the first change must be a pickup, so the cube must first travel to a blue tile. Each roll moves
 * the cube by one Manhattan step, so at least the Manhattan distance to the nearest blue tile is needed.
 *
 * The bound is the larger of the two. Both are lower bounds, so their maximum is admissible.
 * HeuristicTest checks admissibility against BFS on real states.
 */
public final class Heuristic {

    private Heuristic() {
    }

    public static int lowerBound(GameState s) {
        int blue = s.boardBlueCount();
        if (blue == 0) {
            return 0;
        }
        if (s.cubeBlueCount() > 0) {
            return blue;
        }
        return Math.max(blue, manhattanToNearestBlue(s));
    }

    public static int manhattanToNearestBlue(GameState s) {
        int best = Integer.MAX_VALUE;
        for (int r = 0; r < s.rows(); r++) {
            for (int c = 0; c < s.cols(); c++) {
                if (s.boardBlueAt(r, c)) {
                    best = Math.min(best, Math.abs(r - s.cubeRow()) + Math.abs(c - s.cubeCol()));
                }
            }
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }
}
