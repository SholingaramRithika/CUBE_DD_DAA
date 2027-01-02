import type { PuzzleSummary } from '../api/types';

const ORDER = ['EASY', 'MEDIUM', 'HARD', 'EXPERT'];

export default function LevelSelect({
  puzzles,
  currentId,
  onSelect,
}: {
  puzzles: PuzzleSummary[];
  currentId: string | null;
  onSelect: (id: string) => void;
}) {
  const sorted = [...puzzles].sort((a, b) => ORDER.indexOf(a.difficulty) - ORDER.indexOf(b.difficulty));
  return (
    <nav className="levels" aria-label="Level select">
      <h3>Levels</h3>
      {sorted.map((p) => (
        <button
          key={p.id}
          className={`level ${p.id === currentId ? 'active' : ''}`}
          onClick={() => onSelect(p.id)}
        >
          <span className={`badge ${p.difficulty.toLowerCase()}`}>{p.difficulty}</span>
          <span className="level-name">{p.title}</span>
          <small>{p.rows}×{p.cols} · par {p.parMoves}</small>
        </button>
      ))}
    </nav>
  );
}
