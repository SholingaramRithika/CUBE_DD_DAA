# 🎲 CUBEVERSE
### Roll • Collect • Conquer

**CUBEVERSE** is an interactive 3D polygon-based puzzle game that combines game mechanics with algorithmic problem-solving. It demonstrates how graph traversal and search algorithms can be applied to solve puzzles through an engaging visual environment.

## ✨ Features

- **Interactive 3D Gameplay:** Explore and solve puzzles using intuitive keyboard and on-screen controls.
- **Multiple Difficulty Levels:** Choose different levels of challenge.
- **Algorithm Laboratory:** Execute and visualize different search algorithms with step-by-step execution traces.
- **Human vs Computer:** Compete against a computer opponent that solves the same puzzle using search algorithms.
- **State-Space Visualization:** Explore visited states, transitions and solution paths.
- **Performance Analysis:** Examine algorithm execution statistics and compare their efficiency.
- **Game Controls:** Includes movement, undo, restart, pause and replay functionality.
- **Faculty Demo Mode:** A guided environment for demonstrating gameplay and algorithm execution.

## 🧠 Algorithms

CUBEVERSE demonstrates three fundamental search techniques:

| Algorithm | Approach |
|---|---|
| Breadth-First Search (BFS) | Explores states level by level using a queue. |
| Backtracking | Explores possible paths recursively and backtracks when necessary. |
| Branch and Bound | Uses cost estimates and pruning to reduce unnecessary exploration. |

The algorithms are compared based on their search behaviour, execution statistics, time complexity and space complexity.

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, TypeScript, Vite |
| 3D Rendering | Three.js, React Three Fiber |
| Backend | Java 21 |
| API Communication | REST API, JSON |
| Frontend Testing | Vitest |
| Backend Testing | JUnit 5 |
| Version Control | Git, GitHub |

## 🏗️ Project Structure

```text
CUBEVERSE/
├── frontend/
│   └── src/
│       ├── app/
│       ├── components/
│       ├── game/
│       ├── versus/
│       ├── styles/
│       └── __tests__/
│
├── backend/
│   └── src/
│       ├── main/
│       └── test/
│
├── docs/
├── scripts/
├── README.md
├── STATUS.md
└── NOTICE.md
```

## ⚙️ Setup and Execution

### Prerequisites

- Java Development Kit (JDK) 21
- Node.js and npm
- Modern web browser with WebGL support

### Run the Application

On Windows, execute the following launcher from the project root:

```bash
scripts/run.bat
```

The launcher builds and starts the required application services.

## 🧪 Testing

The project includes automated frontend and backend tests to validate:

- Game logic and state transitions.
- Cube movement and rotation calculations.
- Search algorithm correctness.
- Winner determination.
- Keyboard interaction.
- Frontend component behaviour.
- Backend API and game functionality.

## 📊 Algorithm Analysis

The implementation focuses on:

- State-space representation and graph traversal.
- Search strategy comparison.
- Pruning and optimization techniques.
- Time and space complexity analysis.
- Execution trace and performance evaluation.

## 🚀 Future Enhancements

- Additional search and optimization algorithms.
- Online multiplayer functionality.
- Player profiles and leaderboards.
- Additional puzzle modes and challenges.
- Enhanced algorithm visualization and analytics.

## 📄 Attribution

CUBEVERSE follows the puzzle mechanics of Simon Tatham's Cube. Refer to `NOTICE.md` for relevant attribution and licensing information.
