# CUBEVERSE — Review 1 build (multi-geometry, Phase 1 and 2)

> **Status (honest):** this build contains the original 3D Cube game, the Review 1 algorithms (Backtracking, Branch and
> Bound, BFS baseline) with the Algorithm Laboratory, the comparison dashboard, the Faculty Demonstration Mode, the
> landing page, and a **playable Triangle mode (Gem Hunt)** with five Beginner levels.
> **Not yet built:** Square, Hexagon and Pentagon modes; Triangle levels 6–20; Backtracking and Branch and Bound on
> polygon states; multiplayer; persistence, leaderboard, achievements; Settings.
> **Not verified in this build:** a visual check in a browser, a Windows launcher run, and comparison of the Cube rules
> against Simon Tatham's source (`cube.c` could not be fetched). See `STATUS.md`.
> Dynamic Programming and Greedy / Divide and Conquer are out of scope for this review and are not included.

# (Phase 1 description)

ROLL • COLLECT • CONQUER

CUBEVERSE is a playable version of the Cube puzzle from Simon Tatham's Portable Puzzle Collection, built as a
BTech CSE Design and Analysis of Algorithms (DAA) project. Phase 1 delivers the game itself: correct Cube rules,
a Java backend that is the single source of truth, a React + React Three Fiber interface, tests and a Windows launcher.
The DAA solvers (Backtracking, Branch and Bound, BFS baseline) are included in this build; see the Review 1 status above.

## What works in Phase 1

- Cube mechanics: four-direction rolling, real orientation tracking, colour exchange with the touching tile,
  and victory when the board has no blue squares left.
- Single-player: eight validated puzzles (Easy, Medium, Hard, Expert; 4×4 and 5×5), moves, timer, undo, restart,
  pause, hints (follow the stored reference solution), and a score backed by the Java scoring rules.
- Animated 3D cube (React Three Fiber). Each roll animates around the correct edge, then shows the logical state.
- Controls: arrow keys, WASD, and on-screen buttons.
- Tests: 132 JUnit tests (backend) and 70 Vitest tests (frontend), including an independent rotation-matrix check of the cube orientation.

Not in Phase 1 (planned): DAA solvers and Algorithm Laboratory, multiplayer, persistence and leaderboard, profile and settings,
achievements, and the faculty demonstration mode. The UI does not show these features, so there are no dead buttons.

## Requirements (Windows)

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 | Needs `javac` on PATH, not only a JRE. |
| Node.js | 20.19 or newer (22 LTS recommended) | Includes npm. |
| Browser | Chrome, Edge or Firefox | WebGL must be enabled. |

## Shapes and levels

After START GAME the **Shapes** screen offers:

- **Cube**: the original 3D roll puzzle (eight validated puzzles, four difficulty bands).
- **Triangle (Gem Hunt)**: a designed variant on a triangular board. Collect every gem, then finish on the violet
  triangle entering through the violet side. Triangles may be revisited. Choose a difficulty tier, then a level.
  Levels 1–5 (Beginner) are available. Levels 6–20 are not built yet and are shown as unavailable.

Gem Hunt is not a Simon Tatham puzzle. Its rules, topology, generation method and measured difficulty are described in
`docs/architecture/polygon-modes.md`. Every move and hint is validated by the Java backend. The frontend only draws the
board.

## Views

- **Shapes**: choose a shape, a difficulty tier and a level.
- **Cube**: the 3D Cube game (single player).
- **Algorithm Lab**: choose a puzzle and an algorithm, run it on the backend, then step through its trace, inspect the
  state-space tree (zoom, pan, collapse, depth filter), and replay the returned solution.
- **Faculty Demo**: a guided walkthrough that runs entirely offline.

Algorithm documentation: `docs/review-documentation/review1.md`. Polygon architecture: `docs/architecture/polygon-modes.md`.

No Maven, Gradle, Docker, database or internet access is needed to run the game after the first `npm install`.

## Run it

1. Extract the ZIP to any folder (for example `Downloads\CUBEVERSE`). Spaces in the path are fine.
2. Double-click `scripts\run.bat`.
3. The launcher checks Java and Node, builds the project, installs frontend packages if needed, and starts the backend
   and frontend in separate command windows. It waits until both `http://127.0.0.1:8080/api/health` and
   `http://127.0.0.1:5173/` respond before opening the game in your browser.
4. Keep the **CUBEVERSE Backend** and **CUBEVERSE Frontend** windows open while you play. Close them to stop the servers.
5. If startup fails, the launcher window stays open with the error. Run `scripts\run_debug.bat` and share its full output for diagnosis.

Other scripts (double-click or run from a terminal):

- `scripts\build.bat` compiles the backend and builds the frontend. `build.bat --backend-only` skips the frontend.
- `scripts\test.bat` runs the JUnit suite and the Vitest suite.

## How to play

The cube sits on the grid. Each roll moves it one square. The face that touches the new square swaps colour with
that square: a white face that lands on a blue square picks the blue up, and a blue face that lands on a white square
puts it down. Collect all six blue squares onto the cube to complete the puzzle. Fewer moves and less time earn more points.

| Key | Action |
|---|---|
| Arrows / W A S D | Roll |
| U or Ctrl+Z | Undo |
| R | Restart |
| H | Hint (follows the reference solution; available only while the cube is on that path) |
| P | Pause / resume |

## Scoring (configurable in `ScoringRules`)

| Rule | Points |
|---|---:|
| Complete a puzzle | +100 |
| Complete with no hints | +50 |
| Within par moves | +30 |
| Advanced puzzle (Hard, Expert) | +50 |
| Within target time | +40 |
| Each hint | −15 |

The score is calculated by the backend. The live score shows what the run would earn if completed now.
Completion is awarded once per run.

## Architecture

```
CUBEVERSE/
├── backend/                 Java 21, no external libraries
│   ├── src/main/java/com/cubeverse/
│   │   ├── model/           Direction, Slot, CubeOrientation (roll tables)
│   │   ├── engine/          GameState (immutable), GameEngine (pure rules)
│   │   ├── puzzles/         PuzzleDefinition, PuzzleLibrary, PuzzleGenerator, Difficulty
│   │   ├── scoring/         ScoringRules, ScoreCalculator, ScoreBreakdown
│   │   ├── session/         GameSession (undo, timer, hints), SessionManager
│   │   └── api/             CubeverseServer (HTTP), Json, GameJson
│   ├── src/test/java/       JUnit 5 tests
│   └── lib/                 JUnit console launcher (EPL-2.0)
├── frontend/                React 19, TypeScript, Vite, React Three Fiber
│   └── src/
│       ├── api/             REST client and response types
│       ├── game/            Roll geometry, keyboard mapping
│       ├── components/      Scene3D, Controls, Hud, Overlays, LevelSelect
│       └── __tests__/       Vitest suites
├── scripts/                 run.bat, build.bat, test.bat
├── docs/                    Architecture and test plan
├── NOTICE.md                Attribution and licences
└── README.md
```

Rules live only in the backend. The frontend sends a direction and draws the state it receives. The 3D scene reads the
backend's `slotBlue` array, so no orientation maths is duplicated in JavaScript.

## Correctness approach

- **Cube orientation.** The roll tables are checked by `CubeOrientationTest`. That test tracks the cube as 3x3 rotation
  matrices, a model independent of the tables, and compares every face after 50 random 200-move walks.
- **Puzzles are solvable by construction.** `PuzzleGenerator` walks backwards from the solved state using exact inverse moves.
  `PuzzleDefinition` replays every stored solution at construction time, so an unsolvable preset cannot be loaded.
- **Animation matches logic.** `rollMath.test.ts` checks that the rotated cube centre lands on the target cell for every direction.

## API (Phase 1)

| Method | Path | Body / query | Returns |
|---|---|---|---|
| GET | `/api/health` | | status |
| GET | `/api/puzzles` | | puzzle list |
| POST | `/api/game/new` | `{puzzleId}` | session |
| GET | `/api/game/state` | `?sessionId=` | session |
| POST | `/api/game/move` | `{sessionId, direction}` | `{moved, reason, state}` |
| POST | `/api/game/undo` | `{sessionId}` | session |
| POST | `/api/game/restart` | `{sessionId}` | session |
| POST | `/api/game/hint` | `{sessionId}` | `{direction, hintsUsed, state}` |
| POST | `/api/game/pause` | `{sessionId, paused}` | session |

Errors return `{error, message}`. Codes: `BAD_REQUEST` (400); `SESSION_NOT_FOUND` / `PUZZLE_NOT_FOUND` (404);
`PAUSED`, `COMPLETED`, `NOTHING_TO_UNDO`, `NO_HINT` (409). The backend listens on 127.0.0.1 only.

## Troubleshooting

- **"javac not found"**: you have a JRE, or Java is not on PATH. Install a JDK 21.
- **"Node.js 20.19 or newer is required"**: upgrade Node.js.
- **Port 8080 or 5173 already in use**: close the other program, or run the backend with a different port argument
  (`java -cp build\classes com.cubeverse.Main 8090`) and update `frontend/vite.config.ts`.
- **"Cannot reach the CUBEVERSE backend"** in the page: the backend window has closed or crashed. Read its output.
- **Blank 3D area**: update your graphics driver, or enable hardware acceleration in your browser.

## Licence and attribution

The game's rules follow Simon Tatham's Cube puzzle (manual, MIT licence). See `NOTICE.md`.
