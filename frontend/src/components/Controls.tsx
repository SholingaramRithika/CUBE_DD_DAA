import type { Dir } from '../api/types';

interface ControlsProps {
  legal: Dir[];
  disabled: boolean;
  paused: boolean;
  canUndo: boolean;
  hintDir: Dir | null;
  onMove: (dir: Dir) => void;
  onUndo: () => void;
  onRestart: () => void;
  onPause: () => void;
  onHint: () => void;
}

const ARROWS: Record<Dir, string> = { NORTH: '▲', SOUTH: '▼', WEST: '◀', EAST: '▶' };
const LABEL: Record<Dir, string> = { NORTH: 'Up', SOUTH: 'Down', WEST: 'Left', EAST: 'Right' };

export default function Controls(props: ControlsProps) {
  const { legal, disabled, paused, canUndo, hintDir } = props;
  return (
    <div className="controls">
      <div className="dpad" role="group" aria-label="Roll the cube">
        <span />
        {dirButton('NORTH')}
        <span />
        {dirButton('WEST')}
        <span className="dpad-centre">⬡</span>
        {dirButton('EAST')}
        <span />
        {dirButton('SOUTH')}
        <span />
      </div>
      <div className="action-row">
        <button onClick={props.onUndo} disabled={disabled || !canUndo} title="Undo (U or Ctrl+Z)">
          Undo
        </button>
        <button onClick={props.onRestart} disabled={disabled} title="Restart (R)">
          Restart
        </button>
        <button onClick={props.onHint} disabled={disabled || paused} title="Hint (H)">
          Hint
        </button>
        <button onClick={props.onPause} disabled={disabled && !paused} title="Pause (P)">
          {paused ? 'Resume' : 'Pause'}
        </button>
      </div>
      {hintDir && <p className="hint">Suggested move: {LABEL[hintDir]} ({ARROWS[hintDir]})</p>}
    </div>
  );

  function dirButton(dir: Dir) {
    const allowed = legal.includes(dir) && !disabled && !paused;
    return (
      <button
        key={dir}
        className={`dir ${hintDir === dir ? 'hinted' : ''}`}
        onClick={() => props.onMove(dir)}
        disabled={!allowed}
        aria-label={`Roll ${LABEL[dir]}`}
        title={`Roll ${LABEL[dir]} (arrow key or ${dir[0]})`}
      >
        {ARROWS[dir]}
      </button>
    );
  }
}
