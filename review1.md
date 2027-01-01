# Review 1: Backtracking, Branch and Bound, and the BFS baseline

## State representation

A state is the complete `GameState`: cube cell (row, col), orientation (`slotOfFace`, a permutation of six slots),
the colour of each physical face, and the colour of every board tile. Two states are equal only when every component is equal.
States are immutable and used directly as hash keys.

A move is one of four rolls (N, S, W, E). The move is legal only if the cube stays on the board. The result is a new state
(see `GameEngine.move`). Each roll costs 1, so the cost g of a path is its number of rolls.

## Lower bound used by Branch and Bound

`Heuristic.lowerBound(s)` returns:

- `b` = number of blue tiles on the board. One roll changes this count by at most one, and the goal is 0, so at least `b` rolls are needed.
- If the cube holds no blue face, also the Manhattan distance `d` to the nearest blue tile. Until the cube picks up its first blue
  square, the only event that can change the board is entering a blue tile, so at least `d` rolls are needed.

The bound is `max(b, d)` in the second case and `b` otherwise. Both parts are lower bounds, so the maximum is admissible.
`HeuristicTest` checks this against an independent BFS distance on solution paths and random walks.

## Backtracking

Recursive depth-first search. At each node it tries N, S, W, E in order. A state is rejected if it lies on the current path,
or if it was already explored at the same or shallower depth. A branch that reaches the depth limit or whose children all fail is
backtracked. The search stops at the first goal.

Pseudocode:

```
bt(s, depth):
    if solved(s): return true
    if depth = maxDepth: return false              (dead end: depth limit)
    for each legal roll m:
        c = m(s)
        if c on current path or explored(c) at depth <= depth+1: reject; continue
        mark explored(c) at depth+1; push c
        if bt(c, depth+1): return true
        pop c                                       (backtrack)
    return false                                    (dead end)
```

Complexity (b <= 4, depth limit d, S distinct reachable states):
time O(b^d) without the transposition table; with it, O(S * b).
Space O(d) for the recursion plus O(S) for the explored table.
The solution is not necessarily the shortest. This is a property of the method, and the Lab shows it on real runs.

## Branch and Bound

Depth-first branch and bound. Each roll costs 1. Children are visited in increasing order of f = g + h.
The incumbent is the cost of the best complete solution found so far. A child is pruned when f >= incumbent (bound pruning)
or when the same state was already reached with g no greater (dominance). The search continues after a solution is found,
so optimality is proven when the search completes within its limits.

Pseudocode:

```
bnb(s, g):
    if solved(s): if g < incumbent: incumbent = g, best = path; return
    if g = maxDepth: return
    for each legal roll m, sorted by g+1+h(m(s)):
        c = m(s); f = g+1+h(c)
        if f >= incumbent: prune (bound); continue
        if reached[c] <= g+1: prune (dominance); continue
        reached[c] = g+1; push; bnb(c, g+1); pop
```

Correctness: h never overestimates, so f is a lower bound on every solution through c. A child with f >= incumbent cannot improve it.
Complexity: worst case O(b^d) (the bound may prune nothing); the best case visits about one path when the first solution is optimal.

## BFS baseline

Level-order search with a visited set. The first goal dequeued lies at minimum depth, so the path is a shortest solution.
Used to validate the other solvers, not as a Review 1 algorithm in its own right.
Time O(|V| + |E|) over the reachable states; space O(|V|).

## Future reviews

Dynamic Programming (Review 2) and Greedy / Divide and Conquer (Review 3) are not implemented in this build. To add a solver,
implement `com.cubeverse.solver.Solver` and register it in `Solvers.all()`. The API, job manager, trace recorder and Lab
pick it up without other changes.
