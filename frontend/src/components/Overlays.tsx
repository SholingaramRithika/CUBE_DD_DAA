import type { SessionView } from '../api/types';
import { formatTime } from './Hud';

export function VictoryOverlay({ view, onReplay, onNext }: { view: SessionView; onReplay: () => void; onNext: () => void }) {
  return (
    <div className="overlay" role="dialog" aria-label="Puzzle complete">
      <div className="card victory">
        <h2>Cube complete!</h2>
        <p className="big">{view.score.total} <span>points</span></p>
        <ul className="score-lines">
          {view.score.lines.map((l) => (
            <li key={l.label}><span>{l.label}</span><b>{l.points >= 0 ? '+' : ''}{l.points}</b></li>
          ))}
        </ul>
        <p>{view.moves} moves in {formatTime(view.elapsedMillis)} · {view.hintsUsed} hints</p>
        <div className="action-row">
          <button onClick={onReplay}>Replay</button>
          <button className="primary" onClick={onNext}>Next puzzle</button>
        </div>
      </div>
    </div>
  );
}

export function PauseOverlay({ onResume }: { onResume: () => void }) {
  return (
    <div className="overlay" role="dialog" aria-label="Paused">
      <div className="card">
        <h2>Paused</h2>
        <p>The timer is stopped and moves are locked.</p>
        <button className="primary" onClick={onResume}>Resume</button>
      </div>
    </div>
  );
}

export function HowToPlay({ onClose }: { onClose: () => void }) {
  return (
    <div className="overlay" role="dialog" aria-label="How to play">
      <div className="card wide">
        <h2>How to play</h2>
        <p>The cube rolls one square at a time across the grid. Each roll makes the touching cube face and the tile it lands on swap colours.</p>
        <p>A white face that lands on a blue tile picks the blue up. A blue face that lands on a white tile puts it down again.</p>
        <p>Goal: get all six blue squares onto the cube at the same time. The board is solved once no blue tiles remain.</p>
        <p>Controls: arrow keys or W A S D to roll · U or Ctrl+Z undo · R restart · H hint · P pause.</p>
        <p className="muted">Rules follow the Cube puzzle in Simon Tatham's Portable Puzzle Collection (MIT licence). See NOTICE.md.</p>
        <button className="primary" onClick={onClose}>Got it</button>
      </div>
    </div>
  );
}
