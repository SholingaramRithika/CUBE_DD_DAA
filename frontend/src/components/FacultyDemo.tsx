import { useState } from 'react';
import type { AlgorithmInfo, SearchLimitsInput } from '../api/types';
import ComparisonDashboard from './ComparisonDashboard';

export type Tab = 'play' | 'lab' | 'faculty';

interface Props {
  algorithms: AlgorithmInfo[];
  onNavigate: (tab: Tab, puzzleId?: string, algorithm?: string, autoRun?: boolean) => void;
}

const LIMITS: SearchLimitsInput = { maxStates: 200000, maxMillis: 10000, maxDepth: 30 };

/** Guided walkthrough for the demonstration. Every action opens the real game or real solver runs. */
export default function FacultyDemo({ algorithms, onNavigate }: Props) {
  const [showCompare, setShowCompare] = useState(false);
  return (
    <div className="faculty">
      <section className="panel">
        <h2>Faculty Demonstration</h2>
        <p>
          This walkthrough runs entirely on your computer. No internet connection is needed. Each button below opens a
          live part of the application.
        </p>
        <ol className="steps">
          <li>
            <b>Play the simple puzzle by hand.</b> Roll the cube with the arrow keys or WASD. Each roll swaps the touching
            face with the tile it lands on. Collect all six blue squares.
            <div className="action-row">
              <button className="primary" onClick={() => onNavigate('play', 'easy-1')}>Open the simple puzzle</button>
            </div>
          </li>
          <li>
            <b>Watch Branch and Bound on a moderate puzzle.</b> The Lab runs the solver on the backend. Step through the
            recorded events, inspect nodes in the state-space tree, and see where branches are pruned.
            <div className="action-row">
              <button onClick={() => onNavigate('lab', 'medium-1', 'branch-and-bound', true)}>Run Branch and Bound on medium-1</button>
              <button onClick={() => onNavigate('lab', 'medium-1', 'backtracking', true)}>Run Backtracking on medium-1</button>
            </div>
          </li>
          <li>
            <b>Compare the three Review 1 algorithms.</b> The same puzzle and the same limits for Backtracking, Branch and
            Bound, and BFS. Measured numbers and theoretical complexity are shown separately.
            <div className="action-row">
              <button onClick={() => setShowCompare(true)}>Compare on hard-1</button>
            </div>
          </li>
        </ol>
        <p className="small muted">
          Algorithms available in this build: {algorithms.map((a) => a.name).join(', ') || 'loading…'}. Dynamic Programming and
          Greedy are planned for later reviews and are not part of this build.
        </p>
      </section>
      {showCompare && (
        <ComparisonDashboard puzzleId="hard-1" limits={LIMITS} algorithms={algorithms} />
      )}
    </div>
  );
}
