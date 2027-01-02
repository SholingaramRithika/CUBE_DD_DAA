package com.cubeverse.solver;

/**
 * Static description of an algorithm, including its complexity analysis. These texts are served by the API
 * and displayed in the Algorithm Laboratory, so they are reviewed against the implementation.
 *
 * Notation used in every complexity field:
 *   n = number of distinct states reachable from the start state within the depth limit D
 *       (the vertices of the depth-limited search graph). n is not the grid size.
 *   D = the maxDepth search limit.
 *   L = length of the first solution found (Backtracking) or of the optimal solution (Branch and Bound, BFS).
 *   |E| = number of legal roll transitions between those states; each state has at most four, so |E| <= 4n.
 *   B = number of board cells. One state hash, copy or comparison costs O(B). B is fixed for a given puzzle,
 *       so it is a constant factor and is not part of the n-based formulas.
 *
 * timeFormula and spaceFormula are the exact forms used in the analysis. worstCase repeats them in words.
 */
public record AlgorithmInfo(String id, String name, String review, String paradigm,
                            String bestCase, String averageCase, String worstCase,
                            String spaceCase, String optimality, String summary,
                            String timeFormula, String spaceFormula, String beginner, String analysis) {
}
