package com.cubeverse.solver;

import java.util.List;
import java.util.Optional;

/**
 * Registry of implemented algorithms (Review 1 scope: Backtracking, Branch and Bound, BFS baseline).
 * Future reviews add a class implementing Solver and one entry here; no other code changes are needed.
 */
public final class Solvers {

    private static final List<Solver> ALL = List.of(
            new BacktrackingSolver(),
            new BranchAndBoundSolver(),
            new BfsSolver());

    private Solvers() {
    }

    public static List<Solver> all() {
        return ALL;
    }

    public static Optional<Solver> find(String id) {
        return ALL.stream().filter(s -> s.info().id().equals(id)).findFirst();
    }
}
