# Architecture (Phase 1)

- **Java backend (authoritative).** `engine` holds the immutable `GameState` and pure rules in `GameEngine`.
  `model` holds directions, slots and the orientation tables. `puzzles` holds validated puzzle definitions, the library
  and the backward generator. `scoring` holds the configurable scoring rules. `session` holds one play-through: undo
  history, counters, timer, hints and score. `api` holds the HTTP server, a small JSON codec and the view mapping.
- **React frontend (presentation only).** Calls the REST API through Vite's `/api` proxy. Renders the 3D cube with
  React Three Fiber from the backend's `slotBlue` array, so no orientation maths is duplicated in JavaScript.
  Animates each roll from the previous pose before showing the new state.

## Rule decisions

1. Rolling swaps the touching face with the tile it lands on (manual, chapter 4).
2. Solved when the board has no blue tiles left. Blue count is conserved, so the cube then holds all six.
3. The cube starts with no blue faces. Presets have six blue tiles.
4. Undo uses a history stack, because the roll is not self-inverse (see `GameEngineTest`).

## Algorithm layer (Review 1)

`solver` holds the `Solver` interface, the `SearchLimits` budget, the `SearchContext` (budget and cancellation),
the `TraceRecorder` (nodes, events, counters) and the three Review 1 solvers. `SolverJobs` runs them on background threads.
`api/SolverJson` exposes the recorded results. The frontend derives the tree and statuses from those recorded events only.

## Not yet implemented

Multiplayer (local and online), human versus AI, SQLite persistence, leaderboard and profiles, achievements and challenges.
