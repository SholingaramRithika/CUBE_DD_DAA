# CUBEVERSE Review 1 build: status (honest)

## Implemented and tested
- Playable 3D Cube game (Play view): four-direction rolling, orientation tracking, colour exchange, undo, restart, pause, hints, score.
- Algorithms (Java): Backtracking (DFS with cycle and transposition checks), Branch and Bound (f = g + h, incumbent and dominance
  pruning, admissible bound), BFS baseline. Each records genuine trace events and counters.
- Algorithm Laboratory: run on the backend, step/play/reset/speed, trace table, interactive state-space tree, node inspection, solution replay.
- Complexity Analysis, one tab per algorithm: time formula and steps, best/average/worst cases, space formula and steps,
  illustrative example, practical optimisations. Shared notation (n, N, b, d, B). Measured panel with checks against the analysis.
  Formulas and text come from ComplexityCatalog / AlgorithmInfo in Java and are verified by ComplexityClaimsTest.
- Comparison dashboard and Faculty Demonstration Mode (offline).

## Not implemented in this build
- Landing page (the app opens on the game/lab shell).
- Multiplayer: local, online, human versus AI.
- SQLite persistence, profiles, leaderboard, XP, achievements, challenges.
- Settings page and Achievements/Progress page.

## Not verified
- The layout and the 3D rendering were not inspected in a real browser in this environment.
- The Windows .bat launchers were checked by mirroring their steps in shell, not by running them on Windows.
- Memory figures are modelled (visited states × 220 bytes). Heap delta is noisy and shown only as a secondary value.
- Cube rules follow the official Cube manual. cube.c could not be fetched here.

## Out of scope
Dynamic Programming (Review 2), Greedy and Divide and Conquer (Review 3).
