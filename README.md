# 🎮 CUBEVERSE
### Roll • Collect • Conquer

**A 3D Puzzle Game Powered by Design and Analysis of Algorithms**

CUBEVERSE is an interactive 3D puzzle game developed as part of a B.Tech Computer Science and Engineering Design and Analysis of Algorithms (DAA) project.

Inspired by Simon Tatham's Cube puzzle, CUBEVERSE combines puzzle-solving mechanics, algorithmic problem-solving, and interactive visualization.

The application uses a **Java backend** for game logic and algorithm execution, with a **React and React Three Fiber frontend** for the gaming experience.

---

## 🚀 Project Overview

CUBEVERSE brings together traditional puzzle mechanics and algorithm visualization in a single application.

The Review 1 build includes:

- Original 3D Cube puzzle with single-player gameplay.
- Breadth-First Search (BFS) as the baseline search algorithm.
- Backtracking algorithm.
- Branch and Bound algorithm.
- Interactive Algorithm Laboratory.
- State-space tree visualization.
- Algorithm comparison dashboard.
- Faculty Demonstration Mode.

---

## ✨ Features

### 1. 3D Cube Puzzle

- Four-direction cube movement and rolling mechanics.
- Real-time cube orientation tracking.
- Colour exchange between the cube face and the tile it touches.
- Eight validated puzzles across four difficulty levels.
- Undo, restart, pause, timer and hint functionality.
- Dynamic scoring based on moves, time and hints.
- Animated 3D cube using React Three Fiber.

### 2. Algorithm Laboratory

An interactive environment for exploring and understanding search algorithms.

**Implemented algorithms:**

| Algorithm | Purpose |
|---|---|
| BFS | Baseline search for finding a solution |
| Backtracking | Explores possible states and backtracks when necessary |
| Branch and Bound | Uses bounds to eliminate unpromising search paths |

**Features:**
- Select a puzzle and algorithm.
- Execute algorithms through the Java backend.
- Step through algorithm execution traces.
- Visualize the state-space tree.
- Zoom, pan, collapse nodes and filter tree depth.
- Replay the solution returned by the backend.

### 3. Algorithm Comparison Dashboard

An environment to examine and compare algorithm execution results, including their search behaviour and performance.

### 4. Faculty Demonstration Mode

A guided demonstration environment designed to present the project's gameplay and algorithmic concepts. It works offline.

---

## 🧩 Game Availability

| Game Mode | Availability |
|---|---|
| Cube | Available |
| Triangle | Not implemented |
| Square | Not implemented |
| Hexagon | Not implemented |
| Pentagon | Not implemented |

The current Review 1 build focuses on the original Cube puzzle. Additional geometric puzzle modes are planned for future development.

---

## 🛠️ Technology Stack

| Component | Technologies |
|---|---|
| Backend | Java 21 |
| Frontend | React 19, TypeScript |
| Build Tool | Vite |
| 3D Rendering | Three.js, React Three Fiber |
| Algorithm Implementation | BFS, Backtracking, Branch and Bound |
| Backend Communication | REST API |
| Testing | JUnit 5, Vitest |
| Version Control | Git and GitHub |

---

## 🏗️ System Architecture

CUBEVERSE follows a backend-driven architecture.

The Java backend acts as the single source of truth for game rules, state transitions, and algorithm execution. The React frontend handles user interaction, visualization, and animation.

```text
                 CUBEVERSE
                     |
          +----------+----------+
          |                     |
       FRONTEND              BACKEND
          |                     |
    React + TypeScript       Java 21
          |                     |
    React Three Fiber      Game Engine
          |                     |
    User Interaction       Puzzle Logic
          |                     |
    3D Visualization       Algorithm Solvers
                                |
                       +--------+--------+
                       |        |        |
                      BFS   Backtracking  Branch
                                        and Bound
                       |
                 Execution Trace
                       |
               Algorithm Laboratory
```

### Project Structure

```text
CUBEVERSE/
│
├── backend/
│   ├── src/
│   │   ├── main/java/com/cubeverse/
│   │   │   ├── model/
│   │   │   ├── engine/
│   │   │   ├── puzzles/
│   │   │   ├── scoring/
│   │   │   ├── session/
│   │   │   ├── solver/
│   │   │   └── api/
│   │   └── test/
│   └── lib/
│
├── frontend/
│   └── src/
│       ├── api/
│       ├── game/
│       ├── components/
│       └── __tests__/
│
├── scripts/
│   ├── run.bat
│   ├── build.bat
│   └── test.bat
│
├── docs/
│   ├── architecture/
│   └── review-documentation/
│
├── NOTICE.md
└── README.md
```

---

## ⚙️ Installation and Execution

### Prerequisites

| Requirement | Version |
|---|---|
| Java Development Kit | JDK 21 |
| Node.js | 20.19 or newer |
| npm | Included with Node.js |
| Browser | Chrome, Edge or Firefox |

WebGL must be enabled for 3D rendering.

### Run the Application on Windows

**Step 1: Clone the repository**

```bash
git clone https://github.com/SholingaramRithika/CUBE_DD_DAA.git
```

**Step 2: Navigate to the project directory**

```bash
cd CUBE_DD_DAA
```

**Step 3: Run the Windows launcher**

```text
scripts\run.bat
```

The launcher checks the required tools, builds the backend and frontend, installs frontend dependencies if necessary, and starts both servers.

**Step 4: Open the application**

The launcher automatically opens the browser after checking that both services are responding.

- Frontend: `http://127.0.0.1:5173/`
- Backend health check: `http://127.0.0.1:8080/api/health`

Keep both backend and frontend terminal windows open while playing.

### Additional Commands

Build the project:

```text
scripts\build.bat
```

Build only the backend:

```text
scripts\build.bat --backend-only
```

Run the test suites:

```text
scripts\test.bat
```

---

## 🧪 Testing and Correctness

The project documentation reports the following test coverage:

| Test Suite | Reported Tests |
|---|---:|
| Backend – JUnit | 132 |
| Frontend – Vitest | 70 |
| **Total** | **202** |

Additional correctness checks include:

- Independent rotation-matrix verification of cube orientation.
- Validation of puzzle solutions through inverse moves.
- Verification of cube animation geometry.
- Backend validation of game moves and hints.

These are the reported test counts for the documented build.

---

## 📊 DAA Concepts Implemented

The Review 1 implementation focuses on three search approaches.

**1. Breadth-First Search (BFS)**
- Explores states level by level.
- Serves as the baseline search approach.

**2. Backtracking**
- Explores candidate states recursively.
- Backtracks when a path cannot lead to a valid solution.

**3. Branch and Bound**
- Explores promising states using bounds.
- Prunes branches that cannot improve the current solution.

The Algorithm Laboratory provides execution traces and state-space tree visualization to support the study of these approaches.

**Note:** Dynamic Programming, Greedy Algorithms and Divide and Conquer are outside the scope of Review 1.

---

## 🔮 Future Enhancements

The following features are planned for subsequent development phases:

- Additional geometric puzzle modes: Triangle, Square, Hexagon and Pentagon.
- Multiplayer gameplay.
- Persistent player profiles and progress.
- Leaderboards and achievements.
- Settings and customization.
- Further algorithm support for additional puzzle geometries.

---

## 📚 Documentation

Additional technical documentation is available in the repository:

- `docs/review-documentation/review1.md` – Review 1 algorithm documentation.
- `docs/architecture/polygon-modes.md` – Polygon-mode architecture and design.
- `STATUS.md` – Current implementation status and known limitations.
- `NOTICE.md` – Attribution and licence information.

---

## 📜 Licence and Attribution

CUBEVERSE is an academic project inspired by Simon Tatham's Portable Puzzle Collection, specifically its Cube puzzle.

Refer to `NOTICE.md` for attribution and licence information.

---

<p align="center">

**CUBEVERSE — Roll. Collect. Conquer.**

*An exploration of puzzle solving through algorithms and interactive 3D visualization.*

</p>
