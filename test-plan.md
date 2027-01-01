# CUBEVERSE Phase 1 test plan

## Backend (JUnit 5, `scripts/test.bat`)

| Suite | What it proves |
|---|---|
| `CubeOrientationTest` | Roll tables are permutations and invert correctly. The engine orientation agrees with an independent 3x3 rotation-matrix model over 50 random 200-move walks. Four same-direction rolls and roll-then-reverse restore orientation. |
| `GameEngineTest` | All four directions move the cube and swap the touching face with the tile. Blue count is conserved over random walks. Off-board moves are rejected. `inverseMove` is the exact predecessor of `move` for 500 random states. State equality covers every component. Getters return copies. |
| `PuzzleLibraryTest` | Every preset has six blue squares, starts with no blue cube faces, and its stored solution reaches the solved state. |
| `PuzzleGeneratorTest` | Generated puzzles are solvable by construction. Generation is deterministic for a seed. |
| `PuzzleDefinitionTest` | Invalid puzzles are rejected: wrong blue count, duplicates, off-board cells, illegal or non-solving solutions. |
| `ScoreCalculatorTest` | Scoring rules, the projected score, and the zero floor. |
| `GameSessionTest` | Undo, restart, pause (timer and moves), edge handling, hint path and charging, completion awarded once, timer stops at completion. |
| `JsonTest` | The in-house JSON codec parses, escapes, round-trips, and rejects malformed input. |
| `ApiIntegrationTest` | Real HTTP server on an ephemeral port. A full solve of `easy-1` over HTTP, error codes 400/404/409, undo, pause, hints. |

## Frontend (Vitest, `scripts/test.bat`)

| Suite | What it proves |
|---|---|
| `rollMath.test.ts` | For every direction, the rotated cube centre lands exactly on the target cell, so the animation matches the logical move. |
| `keys.test.ts` | Arrow keys and WASD map to the same directions. Control keys map correctly. |
| `client.test.ts` | Request shape, URL encoding, error mapping, and the unreachable-backend message. |

## Build checks

- `tsc --noEmit` type check of all TypeScript sources.
- `vite build` production bundle.
- `javac -Xlint:all` backend compile with no warnings.

## Manual checks still required on Windows

- `scripts\run.bat` opens the game in the browser.
- Cube animation looks correct in Chrome or Edge (the automated tests cover the geometry, not the rendered pixels).
- Keyboard and on-screen controls roll the cube, and the HUD counts update.
