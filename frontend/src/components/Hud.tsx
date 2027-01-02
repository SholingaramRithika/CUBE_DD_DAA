import type { SessionView } from '../api/types';

function formatTime(ms: number): string {
  const total = Math.floor(ms / 1000);
  const m = Math.floor(total / 60);
  const s = total % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export default function Hud({ view, timeMs }: { view: SessionView; timeMs: number }) {
  const total = view.puzzle.blueSquares;
  const collected = total - view.blueRemaining;
  const pct = total === 0 ? 0 : Math.round((collected / total) * 100);
  return (
    <div className="hud">
      <div className="stat"><span>Moves</span><strong>{view.moves}</strong><small>par {view.puzzle.parMoves}</small></div>
      <div className="stat"><span>Time</span><strong>{formatTime(timeMs)}</strong><small>target {formatTime(view.puzzle.targetSeconds * 1000)}</small></div>
      <div className="stat"><span>Score</span><strong>{view.score.total}</strong><small>{view.score.completed ? 'final' : 'if completed now'}</small></div>
      <div className="stat"><span>Hints</span><strong>{view.hintsUsed}</strong><small>−15 each</small></div>
      <div className="progress" aria-label={`${collected} of ${total} blue squares collected`}>
        <div className="progress-bar" style={{ width: `${pct}%` }} />
        <span>{collected} / {total} blue squares on cube</span>
      </div>
    </div>
  );
}

export { formatTime };
